package org.callv2.daynightpvp.pvp;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.callv2.daynightpvp.DayNightPvP;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Administrators who asked to see every blocked hit between players as it happens. Main thread only. */
public final class WhyMonitor {

    static final long GROUP_MS = 3000;

    private final DayNightPvP plugin;
    // administrator -> the player they follow, or null for everyone
    private final Map<UUID, UUID> watchers = new HashMap<>();
    private final Cooldown<List<UUID>> grouped = new Cooldown<>();
    private Event ownCancel;

    public WhyMonitor(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    /** Hot paths call this first so nothing else runs while nobody is watching. */
    public boolean active() {
        return !watchers.isEmpty();
    }

    /** Turns the monitor of {@code admin} on (following {@code filterOrNull}) or off; returns whether it is on now. */
    public boolean toggle(Player admin, Player filterOrNull) {
        if (watchers.containsKey(admin.getUniqueId())) {
            remove(admin.getUniqueId());
            return false;
        }
        watchers.put(admin.getUniqueId(), filterOrNull == null ? null : filterOrNull.getUniqueId());
        return true;
    }

    public boolean isWatching(Player admin) {
        return watchers.containsKey(admin.getUniqueId());
    }

    public void remove(UUID admin) {
        watchers.remove(admin);
        if (watchers.isEmpty()) {
            grouped.clear();
            ownCancel = null; // otherwise the last cancelled hit, and the players it names, stays reachable
        }
    }

    static boolean matches(UUID filterOrNull, UUID attacker, UUID victim) {
        return filterOrNull == null || filterOrNull.equals(attacker) || filterOrNull.equals(victim);
    }

    /** Remembers the event this plugin cancelled, so the MONITOR listener can tell it from another plugin's cancel. */
    public void markOwnCancel(Event e) {
        ownCancel = e;
    }

    public boolean isOwnCancel(Event e) {
        return ownCancel == e;
    }

    public void report(Player attacker, Player victim, BlockCause cause, int detailSeconds, long nowMs) {
        grouped.prune(nowMs, 60_000);
        if (!grouped.tryAcquire(List.of(attacker.getUniqueId(), victim.getUniqueId()), nowMs, GROUP_MS)) return;
        String text = plugin.lang().get(cause.monitorKey(), attacker.getName(), victim.getName(), detailSeconds);
        for (Map.Entry<UUID, UUID> w : watchers.entrySet()) {
            if (!matches(w.getValue(), attacker.getUniqueId(), victim.getUniqueId())) continue;
            Player admin = Bukkit.getPlayer(w.getKey());
            if (admin != null) admin.sendMessage(text);
        }
    }
}
