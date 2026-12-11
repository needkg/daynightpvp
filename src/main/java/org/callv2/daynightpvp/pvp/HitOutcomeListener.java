package org.callv2.daynightpvp.pvp;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.callv2.daynightpvp.DayNightPvP;

import java.util.function.BooleanSupplier;

/**
 * Tells the /dnp why monitor how each hit between players ended once every plugin has had its say: cancelled by
 * another plugin, or allowed. Hits this plugin blocked are reported by {@link DamageListener}.
 */
public final class HitOutcomeListener implements Listener {

    private final DayNightPvP plugin;

    public HitOutcomeListener(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    // DamageListener ignores cancelled events, so a hit cancelled earlier never reaches it: MONITOR sees them all
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void onDamage(EntityDamageByEntityEvent e) {
        var why = plugin.why();
        if (!why.active()) return;
        HitCause decided = why.take(e);
        if (!(e.getEntity() instanceof Player victim)) return;
        Player attacker = DamageListener.attackerOf(e.getDamager());
        if (attacker == null || attacker.equals(victim) || plugin.settings(victim.getWorld()) == null) return;
        var hooks = plugin.integrations();
        HitCause cause = outcome(e.isCancelled(), decided, () -> hooks.pvpFlagDenies(victim.getLocation()),
                () -> hooks.inClaim(victim.getLocation()) || hooks.inClaim(attacker.getLocation()));
        if (cause != null) why.report(attacker, victim, cause, 0, System.currentTimeMillis());
    }

    /**
     * What the monitor should say about a hit once it ended, or null when it was already told.
     *
     * @param decided what this plugin decided for the hit, or null when it never saw it
     */
    static HitCause outcome(boolean cancelled, HitCause decided, BooleanSupplier worldGuardDenies, BooleanSupplier inClaim) {
        if (cancelled) {
            // a block of ours was reported when it happened
            return decided != null && !decided.allowed() ? null : externalCause(worldGuardDenies.getAsBoolean(), inClaim.getAsBoolean());
        }
        return decided != null && decided.allowed() ? decided : HitCause.ALLOWED_BY_OTHER_PLUGIN;
    }

    // a guess: a hit cancelled by someone else inside a claim is most likely GriefPrevention's own protection
    static HitCause externalCause(boolean worldGuardDenies, boolean inClaim) {
        if (worldGuardDenies) return HitCause.WORLDGUARD;
        return inClaim ? HitCause.GRIEFPREVENTION : HitCause.OTHER_PLUGIN;
    }
}
