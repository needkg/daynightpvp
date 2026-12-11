package org.callv2.daynightpvp.pvp;

import java.util.HashMap;
import java.util.Map;

/** Per-key "at most once every window" gate. Main thread only; the caller supplies the clock. */
public final class Cooldown<K> {

    private final Map<K, Long> last = new HashMap<>();

    /** True and starts a new window when the key was never seen or its window has passed; a refusal does not extend the window. */
    public boolean tryAcquire(K key, long nowMs, long windowMs) {
        Long previous = last.get(key);
        if (previous != null && windowMs > 0 && nowMs - previous < windowMs) return false;
        last.put(key, nowMs);
        return true;
    }

    /** Callers prune on a timer so the map cannot grow with every key ever seen. */
    public void prune(long nowMs, long keepMs) {
        last.values().removeIf(t -> nowMs - t >= keepMs);
    }

    public void remove(K key) {
        last.remove(key);
    }

    public int size() {
        return last.size();
    }

    public void clear() {
        last.clear();
    }
}
