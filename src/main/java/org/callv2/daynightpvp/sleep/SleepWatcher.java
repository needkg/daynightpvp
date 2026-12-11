package org.callv2.daynightpvp.sleep;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.world.TimeSkipEvent;
import org.bukkit.scheduler.BukkitTask;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.WorldSettings;
import org.callv2.daynightpvp.pvp.Cooldown;
import org.callv2.daynightpvp.time.PhaseService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Counts who is asleep in the worlds where the plugin decides whether the night passes, and passes it when enough
 * players are. Only worlds someone lay down in are looked at. Main thread only.
 */
public final class SleepWatcher implements Listener {

    private static final long REFUSED_MESSAGE_GAP_MS = 10_000;
    /** How long a player has to stay in bed before the game counts them as asleep; Player#isDeeplySleeping is Paper-only. */
    private static final int DEEP_SLEEP_TICKS = 100;
    /** What the players of a world were last told, so the same count is never announced twice. */
    private record Announced(int inBed, int needed) {
    }

    private record Counts(int inBed, int deep, int eligible) {
    }

    /** Placeholder for a world nobody was told about yet. */
    private static final Announced UNANNOUNCED = new Announced(-1, -1);

    private final DayNightPvP plugin;
    /** The worlds someone lay down in, each with what its players were last told. */
    private final Map<String, Announced> active = new HashMap<>();
    private final Cooldown<UUID> refusedMessages = new Cooldown<>();
    private BukkitTask task;

    public SleepWatcher(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    public void start() {
        // every tick: where advance_time is off the game wakes everyone on the very tick the last sleeper reaches deep sleep
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        active.clear();
        refusedMessages.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBedEnter(PlayerBedEnterEvent e) {
        if (e.getBedEnterResult() != PlayerBedEnterEvent.BedEnterResult.OK) return;
        Player player = e.getPlayer();
        World world = player.getWorld();
        if (!plugin.phases().ownsClock(world)) return;
        active.putIfAbsent(world.getName(), UNANNOUNCED);
        long now = System.currentTimeMillis();
        refusedMessages.prune(now, REFUSED_MESSAGE_GAP_MS);
        if (!plugin.settings(world).bool("sleep.allowed")
                && refusedMessages.tryAcquire(player.getUniqueId(), now, REFUSED_MESSAGE_GAP_MS)) {
            plugin.notifier().sleepRefused(player);
        }
    }

    /** The plugin passes the night itself, so the game's own skip has to be cancelled or the night would pass twice. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onTimeSkip(TimeSkipEvent e) {
        if (plugin.phases().ownsClock(e.getWorld()) && SkipReasons.isNightSkip(e)) e.setCancelled(true);
    }

    private void tick() {
        if (active.isEmpty()) return;
        for (String name : new ArrayList<>(active.keySet())) {
            World world = Bukkit.getWorld(name);
            WorldSettings s = world != null && plugin.phases().ownsClock(world) ? plugin.settings(world) : null;
            if (s == null || !s.bool("sleep.allowed")) {
                active.remove(name);
                continue;
            }
            Counts counts = count(world);
            if (counts.inBed() == 0) {
                active.remove(name);
            } else if (!plugin.phases().isSkipping(world)) {
                evaluate(world, s, counts);
            }
        }
    }

    private void evaluate(World world, WorldSettings s, Counts counts) {
        int percent = s.integer("sleep.players-needed-percent");
        Announced now = new Announced(counts.inBed(), SleepMath.needed(counts.eligible(), percent));
        if (!now.equals(active.put(world.getName(), now))) plugin.notifier().sleepProgress(world, s, now.inBed(), now.needed());
        if (!SleepMath.enough(counts.deep(), counts.eligible(), percent)) return;
        int seconds = s.bool("sleep.animation.enabled") ? s.integer("sleep.animation.seconds") : 0;
        PhaseService.Skip result = plugin.phases().skipNight(world, seconds, (time, ticksLeft) -> {
            WorldSettings current = plugin.settings(world);
            if (current != null) plugin.notifier().sleepClock(world, current, time, ticksLeft);
        }, () -> {
            world.setStorm(false);
            world.setThundering(false);
        });
        if (result == PhaseService.Skip.REFUSED) return;
        if (result == PhaseService.Skip.ANIMATED) plugin.notifier().sleepTitle(world, s, seconds, world.getTime());
        active.remove(world.getName());
    }

    /** Spectators and players the game ignores for sleeping do not count, as in the game itself. */
    private static Counts count(World world) {
        int inBed = 0, deep = 0, eligible = 0;
        for (Player p : world.getPlayers()) {
            if (p.getGameMode() == GameMode.SPECTATOR || p.isSleepingIgnored()) continue;
            eligible++;
            if (!p.isSleeping()) continue;
            inBed++;
            if (p.getSleepTicks() >= DEEP_SLEEP_TICKS) deep++;
        }
        return new Counts(inBed, deep, eligible);
    }
}
