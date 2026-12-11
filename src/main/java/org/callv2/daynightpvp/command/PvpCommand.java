package org.callv2.daynightpvp.command;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.notify.StatusText;
import org.callv2.daynightpvp.time.PvpOverrides.Mode;

import static org.callv2.daynightpvp.command.CommandText.say;

import java.util.ArrayList;
import java.util.List;

/** /dnp pvp: forces combat on or off in one world for a while, or hands the world back to its normal rule. */
final class PvpCommand {

    private PvpCommand() {
    }

    static void run(DayNightPvP plugin, CommandSender sender, String[] args) {
        switch (PvpArgs.parse(args)) {
            case PvpArgs.Usage u -> {
                switch (u.reason()) {
                    case OVERVIEW -> say(plugin, sender, "override.usage");
                    case NEEDS_STATE -> say(plugin, sender, "override.usage-state", u.worldOrNull());
                    case AUTO_HAS_NO_TIME -> say(plugin, sender, "override.usage-auto", u.worldOrNull());
                }
            }
            case PvpArgs.BadDuration b -> say(plugin, sender, "override.bad-duration");
            case PvpArgs.Clear c -> {
                World w = managed(plugin, sender, c.world());
                if (w == null) return;
                if (!plugin.phases().clearOverride(w)) {
                    say(plugin, sender, "override.none-to-clear", w.getName());
                    return;
                }
                plugin.notifier().announceOverride(w, null, null);
                say(plugin, sender, "override.cleared", w.getName());
            }
            case PvpArgs.Set s -> {
                World w = managed(plugin, sender, s.world());
                if (w == null) return;
                plugin.phases().setOverride(w, s.mode(), s.forOrNull());
                plugin.notifier().announceOverride(w, s.mode(), s.forOrNull());
                String state = plugin.lang().get(s.mode() == Mode.ALWAYS ? "override.state.always" : "override.state.never");
                if (s.forOrNull() == null) say(plugin, sender, "override.set-open", w.getName(), state);
                else say(plugin, sender, "override.set-timed", w.getName(), state, StatusText.duration(plugin, s.forOrNull()));
            }
        }
    }

    private static World managed(DayNightPvP plugin, CommandSender sender, String name) {
        World w = Bukkit.getWorld(name);
        if (w == null || !plugin.phases().isManaged(w)) {
            say(plugin, sender, "override.not-managed", name);
            return null;
        }
        return w;
    }

    static List<String> tab(DayNightPvP plugin, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 2) options.addAll(plugin.config().worlds().keySet());
        else if (args.length == 3) options.addAll(List.of("always", "never", "auto"));
        return CommandText.matching(options, args[args.length - 1]);
    }
}
