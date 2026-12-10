package org.callv2.daynightpvp.notify;

import org.bukkit.World;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.api.PvpPhase;

/** The phase, PvP state and time-left labels shown by /dnp status and the PlaceholderAPI expansion. */
public final class StatusText {

    private StatusText() {
    }

    public static String phase(DayNightPvP plugin, World w) {
        return plugin.lang().get(plugin.phases().phase(w) == PvpPhase.DAY ? "placeholder-phase-day" : "placeholder-phase-night");
    }

    public static String pvp(DayNightPvP plugin, World w) {
        return plugin.lang().get(plugin.phases().pvpAllowed(w) ? "placeholder-pvp-enabled" : "placeholder-pvp-disabled");
    }

    public static String timeLeft(DayNightPvP plugin, World w) {
        return plugin.phases().timeUntilChange(w).map(NotifyMath::clock).orElseGet(() -> plugin.lang().get("placeholder-time-paused"));
    }
}
