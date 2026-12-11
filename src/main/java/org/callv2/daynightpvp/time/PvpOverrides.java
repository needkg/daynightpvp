package org.callv2.daynightpvp.time;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** PvP states that administrators forced on worlds, kept in memory only. The caller supplies the clock. */
public final class PvpOverrides {

    public enum Mode { ALWAYS, NEVER }

    /** @param expiresAtMs 0 when the override has no end */
    public record Entry(Mode mode, long expiresAtMs) {
        boolean endedAt(long nowMs) {
            return expiresAtMs != 0 && nowMs >= expiresAtMs;
        }
    }

    private final Map<String, Entry> entries = new HashMap<>();

    public void set(String world, Mode mode, long expiresAtMs) {
        entries.put(world, new Entry(mode, expiresAtMs));
    }

    public Optional<Entry> get(String world, long nowMs) {
        Entry e = entries.get(world);
        return e == null || e.endedAt(nowMs) ? Optional.empty() : Optional.of(e);
    }

    /** Same as {@link #get} for the damage path, which asks on every hit and rarely finds an override. */
    public Mode active(String world, long nowMs) {
        Entry e = entries.get(world);
        return e == null || e.endedAt(nowMs) ? null : e.mode();
    }

    public boolean clear(String world) {
        return entries.remove(world) != null;
    }

    /** Removes the overrides that ended and returns their worlds, so the caller can tell the players. */
    public List<String> expire(long nowMs) {
        List<String> ended = new ArrayList<>();
        entries.entrySet().removeIf(en -> {
            if (!en.getValue().endedAt(nowMs)) return false;
            ended.add(en.getKey());
            return true;
        });
        return ended;
    }

    public void retainOnly(Set<String> worlds) {
        entries.keySet().retainAll(worlds);
    }

    public long remainingMs(String world, long nowMs) {
        Entry e = entries.get(world);
        return e == null || e.expiresAtMs() == 0 ? 0 : Math.max(0, e.expiresAtMs() - nowMs);
    }
}
