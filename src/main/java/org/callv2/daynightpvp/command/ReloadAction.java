package org.callv2.daynightpvp.command;

import org.bukkit.command.CommandSender;
import org.callv2.daynightpvp.DayNightPvP;

import java.util.List;
import java.util.stream.Collectors;

/** What /dnp reload and the menu's Reload button do. */
public final class ReloadAction {

    private ReloadAction() {
    }

    public static void run(DayNightPvP plugin, CommandSender who) {
        List<String> restored = plugin.restoreDefaults();
        plugin.reloadAll();
        // arguments are not colorized by Lang, so the yellow of a file name is written here
        if (!restored.isEmpty()) who.sendMessage(plugin.lang().get("commands.reload.restored", restored.stream().map(f -> "§e" + f).collect(Collectors.joining("\n"))));
        who.sendMessage(plugin.lang().get("commands.reload.done"));
        if (plugin.config().worlds().isEmpty()) {
            who.sendMessage(plugin.lang().get("commands.reload.no-worlds"));
            plugin.getLogger().warning("No world is managed yet. To add one, an administrator can type /dnp in the game to open the menu, then click Worlds.");
        }
    }
}
