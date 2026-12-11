package org.callv2.daynightpvp.command;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;

/** /dnp why [player]: switches the blocked-hit monitor of the administrator who typed it. */
final class WhyCommand {

    private WhyCommand() {
    }

    static void run(DayNightPvP plugin, CommandSender sender, String[] args) {
        if (!(sender instanceof Player admin)) {
            CommandText.say(plugin, sender, "why.console-only");
            return;
        }
        Player filter = null;
        if (args.length > 1 && !plugin.why().isWatching(admin)) {
            filter = Bukkit.getPlayerExact(args[1]);
            if (filter == null) {
                CommandText.say(plugin, admin, "why.player-not-found", args[1]);
                return;
            }
        }
        boolean on = plugin.why().toggle(admin, filter);
        if (!on) CommandText.say(plugin, admin, "why.disabled");
        else if (filter == null) CommandText.say(plugin, admin, "why.enabled");
        else CommandText.say(plugin, admin, "why.enabled-filter", filter.getName());
    }
}
