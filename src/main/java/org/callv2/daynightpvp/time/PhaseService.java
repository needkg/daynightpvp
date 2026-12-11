package org.callv2.daynightpvp.time;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.callv2.daynightpvp.api.PvpPhase;
import org.callv2.daynightpvp.api.PvpPhaseChangeEvent;
import org.callv2.daynightpvp.config.WorldSettings;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * Day/night state of the managed worlds. The phase is always read from the world clock on demand; the 20-tick task
 * only detects changes to fire {@link PvpPhaseChangeEvent}. Main thread only.
 */
public final class PhaseService implements Listener {

    private record Snapshot(String leader, PvpPhase phase, long time, long game) {
    }

    /** Everything the per-tick custom clock needs, resolved once per reload. The fractional accumulator survives reloads. */
    private static final class CustomClock {
        final int dayEnd;
        final double dayRate;
        final double nightRate;
        double acc;
        /** Set while a sleep is fast-forwarding the night; it replaces the normal rate until the sunrise. */
        Forced forced;
        /** A clock made only for one fast-forward, in a world that otherwise runs on the game's own time. */
        boolean temporary;

        CustomClock(int dayEnd, double dayRate, double nightRate, double acc) {
            this.dayEnd = dayEnd;
            this.dayRate = dayRate;
            this.nightRate = nightRate;
            this.acc = acc;
        }
    }

    private static final class Forced {
        long left;
        final double rate;
        final Progress progress;
        final Runnable onDone;

        Forced(long left, double rate, Progress progress, Runnable onDone) {
            this.left = left;
            this.rate = rate;
            this.progress = progress;
            this.onDone = onDone;
        }
    }

    /** Told how a fast-forwarded night is going: the time of day now, and how many server ticks the animation still takes. */
    public interface Progress {
        void step(long timeOfDay, int ticksLeft);
    }

    /** What {@link #skipNight} did: nothing, the night passed at once, or it is passing over the next few seconds. */
    public enum Skip {
        REFUSED, INSTANT, ANIMATED
    }

    private final Plugin plugin;
    private final File stateFile;
    // Saved advance_time values per world. World names may hold '.', so the path separator is a control char.
    private final YamlConfiguration state = new YamlConfiguration();
    private final Map<String, Snapshot> last = new HashMap<>();
    private final Set<String> warned = new HashSet<>();
    private Map<String, WorldSettings> settings = Map.of();
    private Map<String, String> leaders = Map.of();
    private Map<String, CustomClock> clocks = Map.of();
    private final PvpOverrides overrides = new PvpOverrides();
    private BukkitTask task;
    private long ticks;

    public PhaseService(Plugin plugin) {
        this.plugin = plugin;
        this.stateFile = new File(plugin.getDataFolder(), "data/state.yml");
        state.options().pathSeparator('\u0001');
        if (stateFile.exists()) {
            try {
                state.load(stateFile);
            } catch (IOException | InvalidConfigurationException e) {
                plugin.getLogger().warning("Could not read data/state.yml, saved game rules will not be restored: " + e.getMessage());
            }
        }
    }

    /** Applies a freshly loaded configuration; worlds that stay managed keep their phase and are not renotified. */
    public void reload(Map<String, WorldSettings> worlds) {
        settings = worlds;
        overrides.retainOnly(worlds.keySet());
        warned.clear();
        refresh();
        check();
        if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, this::onTick, 1, 1);
    }

    /** Stops the clock and gives every world its original advance_time back. */
    public void stop() {
        if (task != null) task.cancel();
        task = null;
        clocks.values().forEach(c -> c.forced = null);
        for (String name : new ArrayList<>(state.getKeys(false))) {
            World w = Bukkit.getWorld(name);
            if (w != null) restore(w);
        }
    }

    public boolean isManaged(World world) {
        return settings.containsKey(world.getName());
    }

    /** Whether the world is managed and ticks its own clock, so its night can be passed by sleeping. */
    public boolean ownsClock(World world) {
        String name = world.getName();
        return settings.containsKey(name) && name.equals(leaders.get(name)) && hasClock(world);
    }

    public boolean isSkipping(World world) {
        CustomClock c = clocks.get(world.getName());
        return c != null && c.forced != null;
    }

    /**
     * Passes the night up to the next sunrise and then runs {@code onDone}. With {@code animationSeconds} above 0 the
     * clock runs fast for that long; a world on the game's own time gets a temporary clock, and advance_time is
     * handed back when it ends. With 0 seconds, or without the game rule, the time is set at once.
     */
    public Skip skipNight(World world, int animationSeconds, Progress progress, Runnable onDone) {
        if (!ownsClock(world) || isSkipping(world)) return Skip.REFUSED;
        String name = world.getName();
        long left = PhaseMath.ticksToDawn(world.getTime());
        CustomClock clock = clocks.get(name);
        if (animationSeconds <= 0 || clock == null && !GameRules.available()) {
            jumpToDawn(world, left, onDone);
            return Skip.INSTANT;
        }
        if (clock == null) {
            clock = temporaryClock();
            clocks.put(name, clock);
            reconcile(world, true);
        }
        clock.forced = new Forced(left, PhaseMath.animationRate(left, animationSeconds), progress, onDone);
        return Skip.ANIMATED;
    }

    /** What a hit needs to know about a world, read from the clock at the moment it is asked and never kept. */
    public record State(PvpPhase phase, PvpMode mode, boolean allowed) {
    }

    /** Phase, mode and whether PvP is allowed, from a single lookup of the clock world and of the override. */
    public State state(World world) {
        WorldSettings s = settings.get(world.getName());
        if (s == null) return new State(PvpPhase.NIGHT, PvpMode.ALWAYS, true);
        PvpMode mode = modeOf(s, world.getName());
        World src = source(world);
        if (src == null) return new State(PvpPhase.NIGHT, mode, mode != PvpMode.NEVER); // no clock to cycle on
        PvpPhase phase = PhaseMath.phase(src.getTime(), dayEnd(settings.get(src.getName())));
        return new State(phase, mode, PhaseMath.allowed(mode, phase));
    }

    /** Live phase of a managed world; NIGHT when the world has no clock to read. */
    public PvpPhase phase(World world) {
        return state(world).phase();
    }

    /** The pvp mode that rules the world right now: cycle, always or never. */
    public PvpMode effectiveMode(World world) {
        WorldSettings s = settings.get(world.getName());
        return s == null ? PvpMode.ALWAYS : modeOf(s, world.getName());
    }

    private PvpMode modeOf(WorldSettings s, String world) {
        PvpOverrides.Mode forced = overrides.active(world, System.currentTimeMillis());
        if (forced == null) return PvpMode.of(s.string("pvp.mode"));
        return forced == PvpOverrides.Mode.ALWAYS ? PvpMode.ALWAYS : PvpMode.NEVER;
    }

    /** Forces combat on or off in a managed world until {@code forOrNull} has passed, or until it is cleared when null. */
    public void setOverride(World world, PvpOverrides.Mode mode, Duration forOrNull) {
        long now = System.currentTimeMillis();
        overrides.set(world.getName(), mode, forOrNull == null ? 0 : now + forOrNull.toMillis());
    }

    public boolean clearOverride(World world) {
        return overrides.clear(world.getName());
    }

    public Optional<PvpOverrides.Entry> override(World world) {
        return overrides.get(world.getName(), System.currentTimeMillis());
    }

    /** Time until the override of the world ends; empty when there is none or it has no end. */
    public Optional<Duration> overrideTimeLeft(World world) {
        long ms = overrides.remainingMs(world.getName(), System.currentTimeMillis());
        return ms > 0 ? Optional.of(Duration.ofMillis(ms)) : Optional.empty();
    }

    /** Worlds whose override ended since the last call. */
    public List<World> expireOverrides() {
        List<World> ended = new ArrayList<>();
        for (String name : overrides.expire(System.currentTimeMillis())) {
            World w = Bukkit.getWorld(name);
            if (w != null) ended.add(w);
        }
        return ended;
    }

    /** Whether the world rules allow PvP right now (zones, protections and plugins are not considered). */
    public boolean pvpAllowed(World world) {
        return state(world).allowed();
    }

    /** @param left time until the phase flips; empty while the clock is stopped */
    public record View(PvpPhase phase, Optional<Duration> left, double progress) {
    }

    /** Phase, time left and progress from one read of the clock; empty when the world has no clock to read. */
    public Optional<View> view(World world) {
        World src = source(world);
        if (src == null) return Optional.empty();
        WorldSettings s = settings.get(src.getName());
        long t = src.getTime();
        PvpPhase phase = PhaseMath.phase(t, dayEnd(s));
        double rate = rate(s, src, phase);
        Optional<Duration> left = rate <= 0 ? Optional.empty()
                : Optional.of(Duration.ofMillis(Math.round(PhaseMath.ticksToBoundary(t, dayEnd(s)) / rate * 50)));
        return Optional.of(new View(phase, left, PhaseMath.progress(t, dayEnd(s))));
    }

    /** Estimated real time until the phase flips; empty when the clock is stopped or the world has none. */
    public Optional<Duration> timeUntilChange(World world) {
        return view(world).flatMap(View::left);
    }

    /** Fraction of the current phase already elapsed; empty when the world has no clock to read. */
    public OptionalDouble progress(World world) {
        return view(world).map(v -> OptionalDouble.of(v.progress())).orElse(OptionalDouble.empty());
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent e) {
        later();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldUnload(WorldUnloadEvent e) {
        overrides.clear(e.getWorld().getName());
        later();
    }

    /** The world list only reflects a load/unload once the event has finished. */
    private void later() {
        Bukkit.getScheduler().runTask(plugin, () -> {
            refresh();
            check();
        });
    }

    private void onTick() {
        ticks++;
        for (Map.Entry<String, CustomClock> e : clocks.entrySet()) advance(e.getKey(), e.getValue());
        // A temporary clock ends with its fast-forward and hands advance_time back to the world.
        clocks.entrySet().removeIf(e -> {
            if (!e.getValue().temporary || e.getValue().forced != null) return false;
            World w = Bukkit.getWorld(e.getKey());
            if (w != null) reconcile(w, false);
            return true;
        });
        if (ticks % 20 == 0) check();
    }

    private static CustomClock temporaryClock() {
        CustomClock clock = new CustomClock(0, 0, 0, 0);
        clock.temporary = true;
        return clock;
    }

    /** Moves the clock by hand for time.custom-cycle.enabled, carrying the fractional ticks over to the next tick. */
    private void advance(String name, CustomClock c) {
        World w = Bukkit.getWorld(name); // looked up each tick: an unloaded world must not be ticked
        if (w == null) return;
        long t = w.getTime();
        Forced f = c.forced;
        double rate = f != null ? f.rate : PhaseMath.phase(t, c.dayEnd) == PvpPhase.DAY ? c.dayRate : c.nightRate;
        PhaseMath.Step step = PhaseMath.clockStep(c.acc, rate, f != null ? f.left : Long.MAX_VALUE);
        c.acc = step.carry();
        if (step.advance() > 0) {
            try {
                w.setTime(t + step.advance());
                if (f != null) f.left -= step.advance();
            } catch (IllegalArgumentException e) {
                warnOnce("World '" + name + "' refused setTime (no clock?), time.custom-cycle.enabled cannot work there.");
                if (f != null) f.left = 0; // finish now rather than retry forever
            }
        }
        if (f == null) return;
        if (f.left <= 0) {
            c.forced = null;
            f.onDone.run();
        } else if ((ticks & 3) == 0) {
            f.progress.step(w.getTime(), (int) Math.round(f.left / f.rate));
        }
    }

    /** Ends a fast-forward that cannot continue (reload): the sunrise comes at once; nothing happens if the world is gone. */
    private void finishNow(String name, Forced f) {
        World w = Bukkit.getWorld(name);
        if (w != null && hasClock(w)) jumpToDawn(w, f.left, f.onDone);
    }

    private static void jumpToDawn(World world, long ticksLeft, Runnable onDone) {
        world.setTime(world.getTime() + ticksLeft);
        onDone.run();
    }

    private void check() {
        for (Map.Entry<String, WorldSettings> e : settings.entrySet()) {
            String name = e.getKey();
            World w = Bukkit.getWorld(name);
            if (w == null) {
                last.remove(name);
                continue;
            }
            String leader = leaders.get(name);
            World src = leader == null ? null : Bukkit.getWorld(leader);
            // Leader just unloaded: its phase is unknown until the queued refresh() picks a new one, so keep the last snapshot.
            if (leader != null && src == null) continue;
            PvpPhase now = phase(w);
            long time = src == null ? 0 : src.getTime();
            long game = src == null ? 0 : src.getGameTime();
            Snapshot prev = last.get(name);
            if (prev == null || !Objects.equals(prev.leader(), leader)) {
                fire(w, now, now, PvpPhaseChangeEvent.Cause.LOAD);
            } else if (prev.phase() != now) {
                fire(w, prev.phase(), now, natural(prev, src, time, game) ? PvpPhaseChangeEvent.Cause.NATURAL : PvpPhaseChangeEvent.Cause.TIME_CHANGE);
            }
            last.put(name, new Snapshot(leader, now, time, game));
        }
        last.keySet().removeIf(k -> !settings.containsKey(k));
    }

    private boolean natural(Snapshot prev, World src, long time, long game) {
        WorldSettings s = settings.get(src.getName());
        double day = rate(s, src, PvpPhase.DAY);
        double night = rate(s, src, PvpPhase.NIGHT);
        long delta = Math.floorMod(time - prev.time(), (long) PhaseMath.DAY_TICKS);
        return PhaseMath.isNatural(delta, game - prev.game(), Math.min(day, night), Math.max(day, night));
    }

    private void fire(World world, PvpPhase from, PvpPhase to, PvpPhaseChangeEvent.Cause cause) {
        Bukkit.getPluginManager().callEvent(new PvpPhaseChangeEvent(world, from, to, cause));
    }

    /** Recomputes who follows whom and which worlds need the custom clock; call after any config or world change. */
    private void refresh() {
        List<String> warnings = new ArrayList<>();
        leaders = PhaseMath.resolveLeaders(followMap(settings), clockMap(settings), warnings);
        warnings.forEach(this::warnOnce);

        List<String> custom = new ArrayList<>();
        for (Map.Entry<String, String> e : leaders.entrySet()) {
            WorldSettings s = settings.get(e.getKey());
            if (!e.getKey().equals(e.getValue())) {
                if (s.integer("time.night-starts-at") != settings.get(e.getValue()).integer("time.night-starts-at")) {
                    warnOnce("World '" + e.getKey() + "' follows '" + e.getValue() + "': its own time.night-starts-at is ignored.");
                }
            } else if (s.bool("time.custom-cycle.enabled")) {
                custom.add(e.getKey());
            }
        }
        if (!custom.isEmpty() && !GameRules.available()) {
            warnOnce("time.custom-cycle.enabled needs the advance_time game rule, which this server does not expose; it is disabled.");
            custom.clear();
        }
        Map<String, CustomClock> next = new HashMap<>();
        for (String name : custom) {
            WorldSettings s = settings.get(name);
            int dayEnd = dayEnd(s);
            CustomClock old = clocks.get(name);
            next.put(name, new CustomClock(dayEnd, customRate(s, PvpPhase.DAY), customRate(s, PvpPhase.NIGHT), old == null ? 0 : old.acc));
        }
        for (Map.Entry<String, CustomClock> e : clocks.entrySet()) {
            Forced f = e.getValue().forced;
            if (f == null) continue;
            String name = e.getKey();
            WorldSettings s = settings.get(name);
            if (s == null || !s.bool("sleep.animation.enabled")) {
                finishNow(name, f);
                continue;
            }
            CustomClock target = next.get(name);
            if (target == null && name.equals(leaders.get(name)) && Bukkit.getWorld(name) != null) {
                target = temporaryClock();
                next.put(name, target);
            }
            if (target != null) target.forced = f;
            else finishNow(name, f);
        }
        clocks = next;

        for (World w : Bukkit.getWorlds()) reconcile(w, clocks.containsKey(w.getName()));
        for (Map.Entry<String, String> e : leaders.entrySet()) {
            World src = Bukkit.getWorld(e.getValue());
            if (e.getKey().equals(e.getValue()) && !clocks.containsKey(e.getValue()) && src != null
                    && Boolean.FALSE.equals(GameRules.advanceTime(src))) {
                warnOnce("World '" + e.getValue() + "' has its time stopped (advance_time is false), so its phase will not change.");
            }
        }
    }

    /** Takes over or hands back the advance_time rule; the original value lives in data/state.yml until restored. */
    private void reconcile(World w, boolean wanted) {
        String name = w.getName();
        if (wanted) {
            if (!state.contains(name)) {
                Boolean current = GameRules.advanceTime(w);
                state.set(name, current == null || current);
                saveState();
            }
            GameRules.setAdvanceTime(w, false);
        } else if (state.contains(name)) {
            restore(w);
        }
    }

    private void restore(World w) {
        GameRules.setAdvanceTime(w, state.getBoolean(w.getName(), true));
        state.set(w.getName(), null);
        saveState();
    }

    private void saveState() {
        try {
            File dir = stateFile.getParentFile();
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
            state.save(stateFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not write data/state.yml: " + e.getMessage());
        }
    }

    private World source(World world) {
        String leader = leaders.get(world.getName());
        return leader == null ? null : Bukkit.getWorld(leader);
    }

    private double rate(WorldSettings s, World src, PvpPhase phase) {
        Boolean advancing = GameRules.advanceTime(src);
        return PhaseMath.rate(phase, dayEnd(s), s.bool("time.custom-cycle.enabled") && GameRules.available(),
                s.integer("time.custom-cycle.day-seconds"), s.integer("time.custom-cycle.night-seconds"), advancing == null || advancing);
    }

    /** Ticks gained per server tick when the plugin drives the clock itself. */
    private static double customRate(WorldSettings s, PvpPhase phase) {
        return PhaseMath.rate(phase, dayEnd(s), true, s.integer("time.custom-cycle.day-seconds"), s.integer("time.custom-cycle.night-seconds"), true);
    }

    private static int dayEnd(WorldSettings s) {
        return s.integer("time.night-starts-at");
    }

    /** Which world each configured world asks to follow. */
    public static Map<String, String> followMap(Map<String, WorldSettings> worlds) {
        Map<String, String> follow = new HashMap<>();
        worlds.forEach((name, s) -> follow.put(name, s.string("time.follow-world")));
        return follow;
    }

    /** Whether each loaded configured world ticks a clock; worlds that are not loaded are left out. */
    public static Map<String, Boolean> clockMap(Map<String, WorldSettings> worlds) {
        Map<String, Boolean> clock = new HashMap<>();
        for (String name : worlds.keySet()) {
            World w = Bukkit.getWorld(name);
            if (w != null) clock.put(name, hasClock(w));
        }
        return clock;
    }

    /** Overworld and End tick a clock; the Nether and custom dimensions do not (setTime throws on Paper). */
    public static boolean hasClock(World w) {
        return w.getEnvironment() == World.Environment.NORMAL || w.getEnvironment() == World.Environment.THE_END;
    }

    private void warnOnce(String message) {
        if (warned.add(message)) plugin.getLogger().warning(message);
    }
}
