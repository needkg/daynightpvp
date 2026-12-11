package org.callv2.daynightpvp.pvp;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.Permissions;
import org.callv2.daynightpvp.api.PvpPhase;
import org.callv2.daynightpvp.config.WorldSettings;
import org.callv2.daynightpvp.time.PhaseService;

/** Collects the facts for one hit and runs {@link PvpRules}. No messages, no side effects. */
public final class PvpGate {

    private final DayNightPvP plugin;

    public PvpGate(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    /** A dispenser has no player behind it, so only what protects the victim is checked. */
    public PvpRules.Result checkDispenser(Player victim) {
        WorldSettings s = plugin.settings(victim.getWorld());
        if (s == null || !s.bool("pvp.block-traps")) return PvpRules.Result.ALLOW;
        return check(null, victim);
    }

    /** @param attacker the player who hit, or null when a dispenser did */
    public PvpRules.Result check(Player attacker, Player victim) {
        World world = victim.getWorld();
        WorldSettings s = plugin.settings(world);
        if (s == null) return PvpRules.Result.ALLOW;
        var protection = plugin.protection();
        boolean attackerImmune = attacker != null && attacker.hasPermission(Permissions.IMMUNE);
        boolean victimImmune = victim.hasPermission(Permissions.IMMUNE);
        boolean victimProtected = protection.isProtected(victim);
        boolean bypass = attacker != null && attacker.hasPermission(Permissions.BYPASS);
        if (attackerImmune || victimImmune || victimProtected || bypass) {
            // decided by the first four rules: skip the WorldGuard and GriefPrevention lookups
            return PvpRules.decide(new PvpRules.Facts(attackerImmune, victimImmune, victimProtected, bypass,
                    false, true, false));
        }
        PhaseService.State state = plugin.phases().state(world);
        var hooks = plugin.integrations();
        boolean checkFlag = state.phase() == PvpPhase.DAY && hooks.hasDayFlag();
        boolean checkClaims = state.allowed() && !s.bool("protection.allow-pvp-in-claims") && hooks.hasClaims();
        // locations are only read when a hook will use them
        Location at = attacker != null && (checkFlag || checkClaims) ? attacker.getLocation() : null;
        Location vt = checkFlag || checkClaims ? victim.getLocation() : null;
        return PvpRules.decide(new PvpRules.Facts(false, false, false, false,
                checkFlag && (at == null || hooks.dayFlagAllows(at)) && hooks.dayFlagAllows(vt),
                state.allowed(),
                checkClaims && ((at != null && hooks.inClaim(at)) || hooks.inClaim(vt))));
    }
}
