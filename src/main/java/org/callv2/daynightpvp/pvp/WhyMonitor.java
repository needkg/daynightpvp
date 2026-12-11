package org.callv2.daynightpvp.pvp;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.callv2.daynightpvp.DayNightPvP;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/** Administrators who asked to see why each hit between players was blocked or allowed, as it happens. Main thread only. */
public final class WhyMonitor {

    static final long GROUP_MS = 3000;
    static final long ALLOWED_GROUP_MS = 30_000;
    private static final long PRUNE_MS = 60_000;

    private record GroupKey(UUID attacker, UUID victim, HitCause cause) {
    }

    private final DayNightPvP plugin;
    // administrator -> the player they follow, or null for everyone
    private final Map<UUID, UUID> watchers = new HashMap<>();
    private final Cooldown<GroupKey> grouped = new Cooldown<>();
    // by identity: another plugin's nested damage() call runs the same handlers for a different event
    private final Map<Event, HitCause> decisions = new IdentityHashMap<>();
    private long lastPrune;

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
            decisions.clear();
        }
    }

    static boolean matches(UUID filterOrNull, UUID attacker, UUID victim) {
        return filterOrNull == null || filterOrNull.equals(attacker) || filterOrNull.equals(victim);
    }

    /** Remembers why this plugin decided {@code e} that way, for the MONITOR listener to compare with how the hit ended. */
    public void decided(Event e, HitCause cause) {
        decisions.put(e, cause);
    }

    /** What {@link #decided} remembered for {@code e}, forgetting it; null when this plugin did not decide that event. */
    public HitCause take(Event e) {
        return decisions.remove(e);
    }

    /** Allowed hits are the normal case in a fight, so each pair hears about them less often than about blocks. */
    static long windowMs(HitCause cause) {
        return cause.allowed() ? ALLOWED_GROUP_MS : GROUP_MS;
    }

    public void report(Player attacker, Player victim, HitCause cause, int detailSeconds, long nowMs) {
        UUID a = attacker.getUniqueId(), v = victim.getUniqueId();
        if (watchers.values().stream().noneMatch(filter -> matches(filter, a, v))) return;
        if (nowMs - lastPrune >= PRUNE_MS) {
            grouped.prune(nowMs, PRUNE_MS);
            lastPrune = nowMs;
        }
        if (!grouped.tryAcquire(new GroupKey(a, v, cause), nowMs, windowMs(cause))) return;
        String text = plugin.lang().get(cause.monitorKey(), attacker.getName(), victim.getName(), detailSeconds);
        for (Map.Entry<UUID, UUID> w : watchers.entrySet()) {
            if (!matches(w.getValue(), a, v)) continue;
            Player admin = Bukkit.getPlayer(w.getKey());
            if (admin != null) admin.sendMessage(text);
        }
    }
}
