package org.callv2.daynightpvp.command;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Small helpers every subcommand shares. */
final class CommandText {

    private CommandText() {
    }

    static void say(DayNightPvP plugin, CommandSender sender, String key, Object... args) {
        sender.sendMessage(plugin.lang().get(key, args));
    }

    /** The options that start with what the person has typed so far, ignoring case. */
    static List<String> matching(Collection<String> options, String typed) {
        String lower = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }

    static List<String> onlinePlayers() {
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
    }
}
