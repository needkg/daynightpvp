package org.callv2.daynightpvp.integration;

import me.ryanhamshire.GriefPrevention.GriefPrevention;
import org.bukkit.Location;

import java.util.function.Predicate;

/** True when the location is inside any claim. Only loaded when GriefPrevention is present. */
final class GriefPreventionHook implements Predicate<Location> {
    @Override
    public boolean test(Location location) {
        return GriefPrevention.instance.dataStore.getClaimAt(location, true, null) != null;
    }
}
