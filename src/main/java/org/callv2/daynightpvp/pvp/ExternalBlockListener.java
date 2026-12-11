package org.callv2.daynightpvp.pvp;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.callv2.daynightpvp.DayNightPvP;

/** Tells the /dnp why monitor about hits between players that another plugin cancelled before this plugin saw them. */
public final class ExternalBlockListener implements Listener {

    private final DayNightPvP plugin;

    public ExternalBlockListener(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    // DamageListener ignores cancelled events, so a hit cancelled earlier never reaches it: MONITOR sees them all
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void onDamage(EntityDamageByEntityEvent e) {
        var why = plugin.why();
        if (!why.active() || !e.isCancelled() || why.isOwnCancel(e)) return;
        if (!(e.getEntity() instanceof Player victim)) return;
        Player attacker = DamageListener.attackerOf(e.getDamager());
        if (attacker == null || attacker.equals(victim) || plugin.settings(victim.getWorld()) == null) return;
        BlockCause cause = externalCause(plugin.integrations().pvpFlagDenies(victim.getLocation()));
        why.report(attacker, victim, cause, 0, System.currentTimeMillis());
    }

    static BlockCause externalCause(boolean worldGuardDenies) {
        return worldGuardDenies ? BlockCause.WORLDGUARD : BlockCause.OTHER_PLUGIN;
    }
}
