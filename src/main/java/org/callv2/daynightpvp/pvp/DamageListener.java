package org.callv2.daynightpvp.pvp;

import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectTypeCategory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.WorldSettings;

import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;

/** Cancels player-versus-player damage that {@link PvpGate} refuses, whatever the source. */
public final class DamageListener implements Listener {

    private static final long MESSAGE_COOLDOWN_MS = 2000;

    private final DayNightPvP plugin;
    private final PvpGate gate;
    private final Cooldown<UUID> messages = new Cooldown<>();

    public DamageListener(DayNightPvP plugin, PvpGate gate) {
        this.plugin = plugin;
        this.gate = gate;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Player attacker = attackerOf(e.getDamager());
        if (attacker == null || attacker.equals(victim)) return;
        if (blocked(attacker, victim)) {
            if (plugin.why().active()) plugin.why().markOwnCancel(e);
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSplash(PotionSplashEvent e) {
        if (!(e.getPotion().getShooter() instanceof Player attacker) || !harmful(e.getPotion().getEffects())) return;
        for (LivingEntity target : e.getAffectedEntities()) {
            if (blocks(attacker, target)) {
                e.setIntensity(target, 0);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCloud(AreaEffectCloudApplyEvent e) {
        AreaEffectCloud cloud = e.getEntity();
        if (!(cloud.getSource() instanceof Player attacker)) return;
        Collection<PotionEffect> effects = new ArrayList<>(cloud.getCustomEffects());
        if (cloud.getBasePotionType() != null) effects.addAll(cloud.getBasePotionType().getPotionEffects());
        if (!harmful(effects)) return;
        e.getAffectedEntities().removeIf(t -> blocks(attacker, t));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        messages.remove(e.getPlayer().getUniqueId());
        plugin.why().remove(e.getPlayer().getUniqueId());
    }

    /** The player who caused the damage: direct, shooter, pet owner or TNT igniter; null otherwise. */
    static Player attackerOf(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) return p;
        if (damager instanceof Tameable pet && pet.isTamed() && pet.getOwner() instanceof Player p) return p;
        if (damager instanceof TNTPrimed tnt && tnt.getSource() instanceof Player p) return p;
        return null;
    }

    private static boolean harmful(Collection<PotionEffect> effects) {
        return effects.stream().anyMatch(fx -> fx.getType().getCategory() == PotionEffectTypeCategory.HARMFUL);
    }

    private boolean blocks(Player attacker, Entity target) {
        return target instanceof Player victim && !victim.equals(attacker) && blocked(attacker, victim);
    }

    private boolean blocked(Player attacker, Player victim) {
        PvpRules.Result r = gate.check(attacker, victim);
        if (r.allowed()) {
            // a plain allowed hit by a protected player ends their protection
            if (r == PvpRules.Result.ALLOW) plugin.protection().end(attacker);
            return false;
        }
        BlockCause cause = BlockCause.of(r, plugin.phases().effectiveMode(victim.getWorld()));
        if (plugin.why().active()) {
            plugin.why().report(attacker, victim, cause, plugin.protection().remainingSeconds(victim), System.currentTimeMillis());
        }
        notifyBlocked(attacker, victim, r, cause);
        return true;
    }

    private void notifyBlocked(Player attacker, Player victim, PvpRules.Result r, BlockCause cause) {
        if (r == PvpRules.Result.BLOCK_WORLD) {
            WorldSettings s = plugin.settings(victim.getWorld());
            if (s == null || !s.bool("notify.chat.pvp-blocked")) return;
        }
        if (!messages.tryAcquire(attacker.getUniqueId(), System.currentTimeMillis(), MESSAGE_COOLDOWN_MS)) return;
        attacker.sendMessage(plugin.lang().get(cause.attackerKey()));
    }
}
