package org.callv2.daynightpvp.pvp;

import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectTypeCategory;
import org.bukkit.projectiles.BlockProjectileSource;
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
        if (attacker == null) {
            if (firedByDispenser(e.getDamager()) && !gate.checkDispenser(victim).allowed()) e.setCancelled(true);
            return;
        }
        if (attacker.equals(victim)) return;
        if (!evaluate(attacker, victim, e).allowed()) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSplash(PotionSplashEvent e) {
        if (!harmful(e.getPotion().getEffects())) return;
        if (e.getPotion().getShooter() instanceof BlockProjectileSource) {
            for (LivingEntity target : e.getAffectedEntities()) {
                if (target instanceof Player victim && !gate.checkDispenser(victim).allowed()) e.setIntensity(target, 0);
            }
            return;
        }
        if (!(e.getPotion().getShooter() instanceof Player attacker)) return;
        for (LivingEntity target : e.getAffectedEntities()) {
            if (blocks(attacker, target)) {
                e.setIntensity(target, 0);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCloud(AreaEffectCloudApplyEvent e) {
        AreaEffectCloud cloud = e.getEntity();
        boolean dispenser = cloud.getSource() instanceof BlockProjectileSource;
        if (!dispenser && !(cloud.getSource() instanceof Player)) return;
        Collection<PotionEffect> effects = new ArrayList<>(cloud.getCustomEffects());
        if (cloud.getBasePotionType() != null) effects.addAll(cloud.getBasePotionType().getPotionEffects());
        if (!harmful(effects)) return;
        if (dispenser) {
            e.getAffectedEntities().removeIf(t -> t instanceof Player victim && !gate.checkDispenser(victim).allowed());
        } else {
            Player attacker = (Player) cloud.getSource();
            e.getAffectedEntities().removeIf(t -> blocks(attacker, t));
        }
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

    private static boolean firedByDispenser(Entity damager) {
        return damager instanceof Projectile proj && proj.getShooter() instanceof BlockProjectileSource;
    }

    private static boolean harmful(Collection<PotionEffect> effects) {
        return effects.stream().anyMatch(fx -> fx.getType().getCategory() == PotionEffectTypeCategory.HARMFUL);
    }

    private boolean blocks(Player attacker, Entity target) {
        return target instanceof Player victim && !victim.equals(attacker) && !evaluate(attacker, victim, null).allowed();
    }

    /**
     * Runs the rules and what follows from the outcome: a plain allowed hit ends the attacker's protection, a block is
     * told to the monitor and to the attacker. The caller cancels the damage.
     *
     * @param source the damage event to remember the decision for, or null when there is none (potions and clouds)
     */
    private PvpRules.Result evaluate(Player attacker, Player victim, Event source) {
        PvpRules.Result r = gate.check(attacker, victim);
        // a plain allowed hit by a protected player ends their protection
        if (r == PvpRules.Result.ALLOW) plugin.protection().end(attacker);
        var why = plugin.why();
        boolean watched = why.active();
        if (r.allowed() && !watched) return r;
        HitCause cause = HitCause.of(r, plugin.phases().effectiveMode(victim.getWorld()));
        if (watched && source != null) why.decided(source, cause);
        if (r.allowed()) return r;
        if (watched) why.report(attacker, victim, cause, plugin.protection().remainingSeconds(victim), System.currentTimeMillis());
        notifyBlocked(attacker, victim, r, cause);
        return r;
    }

    private void notifyBlocked(Player attacker, Player victim, PvpRules.Result r, HitCause cause) {
        if (r == PvpRules.Result.BLOCK_WORLD) {
            WorldSettings s = plugin.settings(victim.getWorld());
            if (s == null || !s.bool("notify.chat.pvp-blocked")) return;
        }
        if (!messages.tryAcquire(attacker.getUniqueId(), System.currentTimeMillis(), MESSAGE_COOLDOWN_MS)) return;
        attacker.sendMessage(plugin.lang().get(cause.attackerKey()));
    }
}
