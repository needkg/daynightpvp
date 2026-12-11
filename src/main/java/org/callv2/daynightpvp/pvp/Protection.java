package org.callv2.daynightpvp.pvp;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.WorldSettings;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Newbie and respawn protection.
 * Newbie time is kept in the player's data so it survives relogs; respawn time is in memory. Both only run down while online.
 */
public final class Protection implements Listener {

    private final DayNightPvP plugin;
    private final NamespacedKey newbieKey;
    private final NamespacedKey pendingKey;
    private final Map<UUID, Integer> respawn = new HashMap<>();
    // online players' remaining newbie seconds; the player data is only rewritten on quit, stop and every minute
    private final Map<UUID, Integer> newbie = new HashMap<>();
    private long ticks;
    private BukkitTask task;

    public Protection(DayNightPvP plugin) {
        this.plugin = plugin;
        this.newbieKey = new NamespacedKey(plugin, "newbie_remaining");
        this.pendingKey = new NamespacedKey(plugin, "newbie_pending");
    }

    public void start() {
        Bukkit.getOnlinePlayers().forEach(this::load);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (task != null) task.cancel();
        saveOnline();
        newbie.clear();
    }

    public boolean isProtected(Player p) {
        return respawn.containsKey(p.getUniqueId()) || newbie.containsKey(p.getUniqueId());
    }

    /** Seconds left of the longer of the player's protections; 0 when they have none. */
    public int remainingSeconds(Player p) {
        return Math.max(respawn.getOrDefault(p.getUniqueId(), 0), newbie.getOrDefault(p.getUniqueId(), 0));
    }

    /** Ends the player's protection early (they attacked); tells them only if they had any. */
    public void end(Player p) {
        p.getPersistentDataContainer().remove(pendingKey); // attacking before the grant forfeits it
        boolean had = respawn.remove(p.getUniqueId()) != null;
        if (newbie.remove(p.getUniqueId()) != null) {
            p.getPersistentDataContainer().remove(newbieKey);
            had = true;
        }
        if (had) p.sendMessage(plugin.lang().get("protection.ended"));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (p.hasPlayedBefore()) {
            load(p);
        } else {
            p.getPersistentDataContainer().set(pendingKey, PersistentDataType.BYTE, (byte) 1);
        }
        grantPending(p);
    }

    // First join can happen in a lobby the plugin does not manage, so the grant waits for the first managed world.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent e) {
        grantPending(e.getPlayer());
    }

    private void grantPending(Player p) {
        if (!p.getPersistentDataContainer().has(pendingKey, PersistentDataType.BYTE)) return;
        int seconds = seconds(p.getWorld(), "protection.newbie-seconds", null);
        if (seconds <= 0) return;
        p.getPersistentDataContainer().remove(pendingKey);
        newbie.put(p.getUniqueId(), seconds);
        save(p);
        p.sendMessage(plugin.lang().get("protection.started", seconds));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        int seconds = seconds(e.getRespawnLocation().getWorld(), "protection.respawn-seconds", e.getPlayer());
        if (seconds <= 0) return;
        respawn.put(e.getPlayer().getUniqueId(), seconds);
        e.getPlayer().sendMessage(plugin.lang().get("protection.started", seconds));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        respawn.remove(e.getPlayer().getUniqueId());
        save(e.getPlayer());
        newbie.remove(e.getPlayer().getUniqueId());
    }

    private void tick() {
        countDown(respawn, null);
        countDown(newbie, p -> p.getPersistentDataContainer().remove(newbieKey));
        if (++ticks % 60 == 0) saveOnline();
    }

    private void saveOnline() {
        for (UUID id : newbie.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) save(p);
        }
    }

    /** One second off every entry; an entry that reaches zero ends (and {@code onEnd} runs for that player). */
    private void countDown(Map<UUID, Integer> left, Consumer<Player> onEnd) {
        for (Iterator<Map.Entry<UUID, Integer>> it = left.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> en = it.next();
            Player p = Bukkit.getPlayer(en.getKey());
            if (p == null) {
                it.remove();
            } else if (en.getValue() <= 1) {
                it.remove();
                if (onEnd != null) onEnd.accept(p);
                p.sendMessage(plugin.lang().get("protection.ended"));
            } else {
                en.setValue(en.getValue() - 1);
            }
        }
    }

    private void load(Player p) {
        int v = p.getPersistentDataContainer().getOrDefault(newbieKey, PersistentDataType.INTEGER, 0);
        if (v > 0) newbie.put(p.getUniqueId(), v);
    }

    private void save(Player p) {
        Integer v = newbie.get(p.getUniqueId());
        if (v != null) p.getPersistentDataContainer().set(newbieKey, PersistentDataType.INTEGER, v);
    }

    /** The world's value of key, or the player's tier value when a player is given. */
    private int seconds(World world, String key, Player tierOf) {
        WorldSettings s = world == null ? null : plugin.settings(world);
        return s == null ? 0 : s.integer(key, tierOf == null ? null : plugin.tier(tierOf, s));
    }
}
