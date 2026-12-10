package org.callv2.daynightpvp.integration;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.notify.StatusText;


/**
 * %dnp_pvp_status_current_world%, %dnp_phase_current_world%, %dnp_time_left_current_world% and the
 * same three with _world:&lt;name&gt; instead. Only loaded when PlaceholderAPI is present.
 */
final class DnpExpansion extends PlaceholderExpansion {

    private final DayNightPvP plugin;

    DnpExpansion(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "dnp";
    }

    @Override
    public String getAuthor() {
        return "needkg";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        int cut = params.indexOf("_current_world");
        String name = null;
        World world = null;
        if (cut > 0 && cut + "_current_world".length() == params.length()) {
            name = params.substring(0, cut);
            if (player != null && player.getPlayer() != null) world = player.getPlayer().getWorld();
        } else {
            cut = params.indexOf("_world:");
            if (cut > 0) {
                name = params.substring(0, cut);
                world = Bukkit.getWorld(params.substring(cut + "_world:".length()));
            }
        }
        if (name == null) return null;
        if (world == null || !plugin.phases().isManaged(world)) return plugin.lang().get("placeholders.world-unmanaged");
        return switch (name) {
            case "pvp_status" -> StatusText.pvp(plugin, world);
            case "phase" -> StatusText.phase(plugin, world);
            case "time_left" -> StatusText.timeLeft(plugin, world);
            default -> null;
        };
    }
}
