package org.callv2.daynightpvp.pvp;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.api.PvpPhase;
import org.callv2.daynightpvp.config.WorldSettings;

/** Collects the facts for one hit and runs {@link PvpRules}. No messages, no side effects. */
public final class PvpGate {

    private final DayNightPvP plugin;

    public PvpGate(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    public PvpRules.Result check(Player attacker, Player victim) {
        World world = victim.getWorld();
        WorldSettings s = plugin.settings(world);
        if (s == null) return PvpRules.Result.ALLOW;
        var protection = plugin.protection();
        boolean attackerImmune = attacker.hasPermission("dnp.immune");
        boolean victimImmune = victim.hasPermission("dnp.immune");
        boolean victimProtected = protection.isProtected(victim);
        boolean bypass = attacker.hasPermission("dnp.bypass");
        if (attackerImmune || victimImmune || victimProtected || bypass) {
            // decided by the first four rules: skip the zone, WorldGuard and GriefPrevention lookups
            return PvpRules.decide(new PvpRules.Facts(attackerImmune, victimImmune, victimProtected, bypass,
                    false, false, true, false));
        }
        Location at = attacker.getLocation(), vt = victim.getLocation();
        boolean day = plugin.phases().phase(world) == PvpPhase.DAY;
        boolean worldAllows = plugin.phases().pvpAllowed(world);
        var hooks = plugin.integrations();
        return PvpRules.decide(new PvpRules.Facts(false, false, false, false,
                protection.inSafeZone(at) || protection.inSafeZone(vt),
                day && hooks.dayFlagAllows(at) && hooks.dayFlagAllows(vt),
                worldAllows,
                worldAllows && !s.bool("grief-prevention.allow-pvp-in-claims") && (hooks.inClaim(at) || hooks.inClaim(vt))));
    }
}
