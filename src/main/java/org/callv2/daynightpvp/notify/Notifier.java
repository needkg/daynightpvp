package org.callv2.daynightpvp.notify;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitTask;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.api.PvpPhase;
import org.callv2.daynightpvp.api.PvpPhaseChangeEvent;
import org.callv2.daynightpvp.config.WorldSettings;
import org.callv2.daynightpvp.time.PhaseService;
import org.callv2.daynightpvp.time.PvpOverrides;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/** Phase-change chat/title/sound, difficulty, countdown and the time-remaining boss bar. Main thread only. */
public final class Notifier implements Listener {

    private final DayNightPvP plugin;
    private final Map<String, BossBar> bars = new HashMap<>();
    private final Map<String, Integer> announced = new HashMap<>();
    private final Set<String> warnedSounds = new HashSet<>();
    private BukkitTask task;

    public Notifier(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20, 20);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        bars.values().forEach(BossBar::removeAll);
        bars.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPhaseChange(PvpPhaseChangeEvent e) {
        World world = e.getWorld();
        WorldSettings s = plugin.settings(world);
        if (s == null) return;
        announced.remove(world.getName());
        applyDifficulty(world, s, e.getTo());
        if (e.getCause() == PvpPhaseChangeEvent.Cause.LOAD || e.getFrom() == e.getTo()) return;
        if (NotifyMath.announcesPhase(plugin.phases().effectiveMode(world))) notifyPlayers(world, s, e.getTo());
    }

    /** Sets every managed world to the difficulty of its current phase; used after a reload, when no phase event fires. */
    public void applyAllDifficulties() {
        for (Map.Entry<String, WorldSettings> en : plugin.config().worlds().entrySet()) {
            World world = Bukkit.getWorld(en.getKey());
            if (world != null) applyDifficulty(world, en.getValue(), plugin.phases().phase(world));
        }
    }

    private void applyDifficulty(World world, WorldSettings s, PvpPhase phase) {
        if (!s.bool("difficulty.enabled")) return;
        world.setDifficulty(Difficulty.valueOf(s.string(phase == PvpPhase.DAY ? "difficulty.day" : "difficulty.night")));
    }

    private void notifyPlayers(World world, WorldSettings s, PvpPhase phase) {
        String p = phase == PvpPhase.DAY ? "day" : "night";
        boolean chat = s.bool("notify.chat.phase-change");
        boolean title = s.bool("notify.title.enabled");
        Sound sound = s.bool("notify.sound.enabled") ? sound(s, p) : null;
        float volume = (float) s.dbl("notify.sound." + p + ".volume");
        float pitch = (float) s.dbl("notify.sound." + p + ".pitch");
        String chatText = chat ? plugin.lang().get("phase." + p + ".chat") : null;
        String titleText = title ? plugin.lang().get("phase." + p + ".title") : null;
        String subtitleText = title ? plugin.lang().get("phase." + p + ".subtitle") : null;
        int fadeIn = NotifyMath.ticks(s.dbl("notify.title.fade-in"));
        int stay = NotifyMath.ticks(s.dbl("notify.title.stay"));
        int fadeOut = NotifyMath.ticks(s.dbl("notify.title.fade-out"));
        for (Player pl : world.getPlayers()) {
            if (chat) pl.sendMessage(chatText);
            if (title) pl.sendTitle(titleText, subtitleText, fadeIn, stay, fadeOut);
            if (sound != null) pl.playSound(pl.getLocation(), sound, volume, pitch);
        }
    }

    private Sound sound(WorldSettings s, String p) {
        String key = s.string("notify.sound." + p + ".name");
        NamespacedKey nk = NamespacedKey.fromString(key);
        Sound found = nk == null ? null : Bukkit.getRegistry(Sound.class).get(nk);
        if (found == null && warnedSounds.add(key)) {
            plugin.getLogger().warning("World '" + s.world() + "': unknown sound '" + key + "' in notify.sound." + p + ".name; no sound will play.");
        }
        return found;
    }

    /**
     * Tells the players of a world that combat was forced on or off, or that it went back to the normal rule.
     *
     * @param modeOrNull null when the change ended
     * @param leftOrNull null when the change has no end
     */
    public void announceOverride(World world, PvpOverrides.Mode modeOrNull, Duration leftOrNull) {
        String msg;
        if (modeOrNull == null) {
            msg = plugin.lang().get("override.announce.ended");
        } else if (modeOrNull == PvpOverrides.Mode.ALWAYS) {
            msg = leftOrNull == null ? plugin.lang().get("override.announce.always-open")
                    : plugin.lang().get("override.announce.always-timed", StatusText.duration(plugin, leftOrNull));
        } else {
            msg = leftOrNull == null ? plugin.lang().get("override.announce.never-open")
                    : plugin.lang().get("override.announce.never-timed", StatusText.duration(plugin, leftOrNull));
        }
        world.getPlayers().forEach(pl -> pl.sendMessage(msg));
    }

    /** Told to a player who lies down where sleeping does not make the night pass. */
    public void sleepRefused(Player player) {
        player.sendMessage(plugin.lang().get("sleep.cannot-sleep"));
    }

    /** Tells the players of a world how many are asleep out of how many are needed, in the channels the world enables. */
    public void sleepProgress(World world, WorldSettings s, int asleep, int needed) {
        boolean chat = s.bool("sleep.progress.chat");
        boolean bar = s.bool("sleep.progress.action-bar");
        if (!chat && !bar) return;
        String chatText = chat ? plugin.lang().get("sleep.count.chat", asleep, needed) : null;
        BaseComponent[] barText = bar ? TextComponent.fromLegacyText(plugin.lang().get("sleep.count.action-bar", asleep, needed)) : null;
        for (Player pl : world.getPlayers()) {
            if (chat) pl.sendMessage(chatText);
            if (bar) pl.spigot().sendMessage(ChatMessageType.ACTION_BAR, barText);
        }
    }

    /** The title of a night that passes quickly, with the time of day it starts at; it stays up for the whole animation. */
    public void sleepTitle(World world, WorldSettings s, int seconds, long timeOfDay) {
        sendSleepTitle(world, s, timeOfDay, NotifyMath.ticks(s.dbl("notify.title.fade-in")), NotifyMath.ticks(seconds));
    }

    /** Shows the new time of day under the same title, without fading it in again. */
    public void sleepClock(World world, WorldSettings s, long timeOfDay, int ticksLeft) {
        sendSleepTitle(world, s, timeOfDay, 0, ticksLeft);
    }

    private void sendSleepTitle(World world, WorldSettings s, long timeOfDay, int fadeIn, int stay) {
        if (!s.bool("notify.title.enabled")) return;
        String title = plugin.lang().get("sleep.skip.title");
        String subtitle = plugin.lang().get("sleep.skip.subtitle", NotifyMath.gameClock(timeOfDay, "12h".equals(s.string("sleep.animation.clock-format"))));
        int fadeOut = NotifyMath.ticks(s.dbl("notify.title.fade-out"));
        for (Player pl : world.getPlayers()) pl.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
    }

    private void tick() {
        plugin.phases().expireOverrides().forEach(w -> announceOverride(w, null, null));
        Set<String> live = new HashSet<>();
        for (Map.Entry<String, WorldSettings> en : plugin.config().worlds().entrySet()) {
            World world = Bukkit.getWorld(en.getKey());
            if (world == null) continue;
            WorldSettings s = en.getValue();
            boolean countdown = s.bool("notify.countdown.enabled"), bar = s.bool("notify.boss-bar.enabled");
            if (!countdown && !bar) continue;
            if (!NotifyMath.announcesPhase(plugin.phases().effectiveMode(world))) continue;
            Optional<PhaseService.View> view = plugin.phases().view(world);
            if (view.isEmpty() || view.get().left().isEmpty()) continue; // paused or clockless: nothing to count down
            PhaseService.View v = view.get();
            if (countdown) countdown(world, s, v.phase(), v.left().get());
            if (bar) {
                updateBar(world, s, v, v.left().get());
                live.add(world.getName());
            }
        }
        bars.entrySet().removeIf(en -> {
            if (live.contains(en.getKey())) return false;
            en.getValue().removeAll();
            return true;
        });
    }

    private void countdown(World world, WorldSettings s, PvpPhase phase, Duration left) {
        OptionalInt due = NotifyMath.countdownDue(left, s.ints("notify.countdown.seconds"), announced.getOrDefault(world.getName(), Integer.MAX_VALUE));
        if (due.isEmpty()) return;
        announced.put(world.getName(), due.getAsInt());
        String msg = plugin.lang().get(phase == PvpPhase.DAY ? "phase.countdown.night" : "phase.countdown.day", due.getAsInt());
        world.getPlayers().forEach(pl -> pl.sendMessage(msg));
    }

    private void updateBar(World world, WorldSettings s, PhaseService.View view, Duration left) {
        boolean day = view.phase() == PvpPhase.DAY;
        BossBar bar = bars.computeIfAbsent(world.getName(), n -> Bukkit.createBossBar("", BarColor.WHITE, BarStyle.SOLID));
        BarColor color = BarColor.valueOf(s.string(day ? "notify.boss-bar.color.day" : "notify.boss-bar.color.night"));
        BarStyle style = BarStyle.valueOf(s.string("notify.boss-bar.style"));
        if (bar.getColor() != color) bar.setColor(color);
        if (bar.getStyle() != style) bar.setStyle(style);
        String title = plugin.lang().get(day ? "phase.boss-bar.until-night" : "phase.boss-bar.until-day", NotifyMath.clock(left));
        if (!title.equals(bar.getTitle())) bar.setTitle(title);
        bar.setProgress(Math.max(0, Math.min(1, view.progress())));
        Set<Player> inBar = new HashSet<>(bar.getPlayers());
        for (Player pl : world.getPlayers()) if (!inBar.remove(pl)) bar.addPlayer(pl);
        inBar.forEach(bar::removePlayer); // left over = no longer in this world
    }
}
