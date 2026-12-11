package org.callv2.daynightpvp.notify;

import org.bukkit.World;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.api.PvpPhase;
import org.callv2.daynightpvp.command.DurationText;
import org.callv2.daynightpvp.time.PvpOverrides;

import java.time.Duration;
import java.util.Optional;

/** The phase, PvP state and time-left labels shown by /dnp status and the PlaceholderAPI expansion. */
public final class StatusText {

    private StatusText() {
    }

    public static String phase(DayNightPvP plugin, World w) {
        return plugin.lang().get(plugin.phases().phase(w) == PvpPhase.DAY ? "placeholders.phase.day" : "placeholders.phase.night");
    }

    public static String pvp(DayNightPvP plugin, World w) {
        return plugin.lang().get(plugin.phases().pvpAllowed(w) ? "placeholders.pvp.enabled" : "placeholders.pvp.disabled");
    }

    public static String timeLeft(DayNightPvP plugin, World w) {
        return plugin.phases().timeUntilChange(w).map(NotifyMath::clock).orElseGet(() -> plugin.lang().get("placeholders.time-paused"));
    }

    /** A duration in words, in the language in use. */
    public static String duration(DayNightPvP plugin, Duration d) {
        var lang = plugin.lang();
        return DurationText.format(d, new DurationText.Units(lang.get("override.units.hour"), lang.get("override.units.hours"),
                lang.get("override.units.hours-few"), lang.get("override.units.minute"), lang.get("override.units.minutes"),
                lang.get("override.units.minutes-few"), lang.get("override.units.and"),
                Boolean.parseBoolean(lang.get("override.units.three-forms"))));
    }

    /** The status line about a combat change an administrator made in the world, when there is one. */
    public static Optional<String> override(DayNightPvP plugin, World w) {
        return plugin.phases().override(w).map(e -> {
            String state = plugin.lang().get(e.mode() == PvpOverrides.Mode.ALWAYS ? "override.state.always" : "override.state.never");
            return plugin.phases().overrideTimeLeft(w)
                    .map(left -> plugin.lang().get("status.override-timed", w.getName(), state, duration(plugin, left)))
                    .orElseGet(() -> plugin.lang().get("status.override-open", w.getName(), state));
        });
    }
}
