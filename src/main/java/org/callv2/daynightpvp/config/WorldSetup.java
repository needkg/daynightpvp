package org.callv2.daynightpvp.config;

import java.util.Map;

/** What a newly managed world needs so its PvP still works when the world has no day/night clock. */
public final class WorldSetup {

    private WorldSetup() {
    }

    /** World-file settings to write for a new world; setTime throws or no-ops without a clock, so such worlds follow a leader or stay always-on. */
    public static Map<String, Object> overrides(boolean hasClock, String leaderOrNull) {
        if (hasClock) return Map.of();
        return leaderOrNull != null ? Map.of("time.follow-world", leaderOrNull) : Map.of("pvp.mode", "always");
    }
}
