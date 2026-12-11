package org.callv2.daynightpvp.integration;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.RegionGroup;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import org.bukkit.Location;

import java.util.function.Predicate;

/** The allow-pvp-on-day region flag. Only loaded when WorldGuard is present. */
final class WorldGuardHook implements Predicate<Location> {

    private static StateFlag flag;

    /** Must run in onLoad, before WorldGuard locks its registry. */
    static void registerFlag() {
        FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
        StateFlag created = new StateFlag("allow-pvp-on-day", false, RegionGroup.ALL);
        try {
            registry.register(created);
            flag = created;
        } catch (Exception conflict) {
            // another plugin (or a reload) already registered it: reuse that one
            if (registry.get("allow-pvp-on-day") instanceof StateFlag existing) flag = existing;
            else throw conflict;
        }
    }

    /** True when a region's own pvp flag forbids combat at the location. */
    static boolean pvpDenied(Location location) {
        // testState reads an unset flag as denied; only an explicit DENY means WorldGuard blocks combat here
        return WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery()
                .queryState(BukkitAdapter.adapt(location), null, Flags.PVP) == StateFlag.State.DENY;
    }

    @Override
    public boolean test(Location location) {
        return WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery()
                .testState(BukkitAdapter.adapt(location), null, flag);
    }
}
