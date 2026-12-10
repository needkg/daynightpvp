package org.callv2.daynightpvp.pvp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.WorldSettings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Newbie and respawn protection, plus the built-in safe zones.
 * Newbie time is kept in the player's data so it survives relogs; respawn time is in memory. Both only run down while online.
 */
public final class Protection implements Listener {

    private final DayNightPvP plugin;
    private final NamespacedKey newbieKey;
    private final Map<UUID, Integer> respawn = new HashMap<>();
    // online players' remaining newbie seconds; the player data is only rewritten on quit, stop and every minute
    private final Map<UUID, Integer> newbie = new HashMap<>();
    private long ticks;
    private Map<String, List<SafeZones.Box>> areas = Map.of();
    private BukkitTask task;

    public Protection(DayNightPvP plugin) {
        this.plugin = plugin;
        this.newbieKey = new NamespacedKey(plugin, "newbie_remaining");
    }

    public void start() {
        Bukkit.getOnlinePlayers().forEach(this::load);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (task != null) task.cancel();
        newbie.keySet().forEach(id -> {
            Player p = Bukkit.getPlayer(id);
            if (p != null) save(p);
        });
        newbie.clear();
    }

    /** Parses every world's safe cuboids; a malformed one is skipped with a warning. */
    public void reload() {
        Map<String, List<SafeZones.Box>> parsed = new HashMap<>();
        plugin.config().worlds().forEach((name, s) -> {
            List<SafeZones.Box> boxes = new ArrayList<>();
            for (String text : s.strings("pvp.safe-zone.areas")) {
                Optional<SafeZones.Box> box = SafeZones.parse(text);
                if (box.isPresent()) boxes.add(box.get());
                else plugin.getLogger().warning("World '" + name + "': ignoring safe area \"" + text + "\" (expected x1,y1,z1,x2,y2,z2)");
            }
            parsed.put(name, boxes);
        });
        areas = parsed;
    }

    public boolean isProtected(Player p) {
        return respawn.containsKey(p.getUniqueId()) || newbie.containsKey(p.getUniqueId());
    }

    /** Ends the player's protection early (they attacked); tells them only if they had any. */
    public void end(Player p) {
        boolean had = respawn.remove(p.getUniqueId()) != null;
        if (newbie.remove(p.getUniqueId()) != null) {
            p.getPersistentDataContainer().remove(newbieKey);
            had = true;
        }
        if (had) p.sendMessage(plugin.lang().get("notify-protection-ended"));
    }

    public boolean inSafeZone(Location loc) {
        World world = loc.getWorld();
        WorldSettings s = world == null ? null : plugin.settings(world);
        if (s == null) return false;
        int radius = s.integer("pvp.safe-zone.spawn-radius");
        if (radius > 0) {
            Location spawn = world.getSpawnLocation();
            if (SafeZones.inRadius(spawn.getBlockX(), spawn.getBlockZ(), radius, loc.getBlockX(), loc.getBlockZ())) return true;
        }
        for (SafeZones.Box b : areas.getOrDefault(world.getName(), List.of())) {
            if (b.contains(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ())) return true;
        }
        return false;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (p.hasPlayedBefore()) {
            load(p);
            return;
        }
        int seconds = seconds(p.getWorld(), "pvp.newbie-protection-seconds");
        if (seconds <= 0) return;
        newbie.put(p.getUniqueId(), seconds);
        save(p);
        p.sendMessage(plugin.lang().get("notify-protection-started", seconds));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        World world = e.getRespawnLocation().getWorld();
        int seconds = world == null ? 0 : seconds(world, "pvp.respawn-protection-seconds");
        if (seconds <= 0) return;
        respawn.put(e.getPlayer().getUniqueId(), seconds);
        e.getPlayer().sendMessage(plugin.lang().get("notify-protection-started", seconds));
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
        if (++ticks % 60 == 0) newbie.keySet().forEach(id -> {
            Player p = Bukkit.getPlayer(id);
            if (p != null) save(p);
        });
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
                p.sendMessage(plugin.lang().get("notify-protection-ended"));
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

    private int seconds(World world, String key) {
        WorldSettings s = plugin.settings(world);
        return s == null ? 0 : s.integer(key);
    }
}
