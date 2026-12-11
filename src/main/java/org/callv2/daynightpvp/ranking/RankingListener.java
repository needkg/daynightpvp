package org.callv2.daynightpvp.ranking;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.WorldSettings;

/** Hands every death caused by another player to the ranking. */
public final class RankingListener implements Listener {

    private final DayNightPvP plugin;

    public RankingListener(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    // MONITOR: other plugins may still change or cancel the death, and only what really happened should count
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        Player killer = victim.getKiller();
        RankingService ranking = plugin.ranking();
        if (ranking == null || killer == null || killer.equals(victim)) return;
        WorldSettings s = plugin.settings(victim.getWorld());
        if (s == null) return;
        ranking.record(killer.getUniqueId(), killer.getName(), victim.getUniqueId(), victim.getName(),
                victim.getWorld().getName(), s.integer("ranking.repeat-kill-minutes"));
    }
}
