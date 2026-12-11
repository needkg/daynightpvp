package org.callv2.daynightpvp.command;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.Permissions;
import org.callv2.daynightpvp.notify.StatusText;
import org.callv2.daynightpvp.time.PhaseService;

import java.util.ArrayList;
import java.util.List;

/** /dnp (alias /daynightpvp): {@link Route} decides what each sender may do. */
public final class DnpCommand implements CommandExecutor, TabCompleter {

    private final DayNightPvP plugin;

    public DnpCommand(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean admin = sender.hasPermission(Permissions.ADMIN);
        boolean status = admin || sender.hasPermission(Permissions.STATUS);
        boolean top = admin || sender.hasPermission(Permissions.TOP);
        // Route only answers with a player action (menu, own status, cancel) for a Player
        Route.Action action = Route.of(sender instanceof Player, admin, status, top, args);
        switch (action) {
            case HELP -> help(sender);
            case STATUS_ALL -> statusAll(sender, args);
            case STATUS_OWN -> statusOwn((Player) sender);
            case RELOAD -> ReloadAction.run(plugin, sender);
            case OPEN_MENU -> plugin.gui().openMain((Player) sender);
            case CANCEL -> {
                if (!plugin.gui().prompt().cancel((Player) sender)) say(sender, "commands.errors.not-found");
            }
            case WHY -> WhyCommand.run(plugin, sender, args);
            case PVP -> PvpCommand.run(plugin, sender, args);
            case TOP, STATS, RANKING -> RankingCommands.run(plugin, sender, action, args);
            case DENIED -> say(sender, "commands.errors.no-permission");
            case NOT_FOUND -> say(sender, "commands.errors.not-found");
        }
        return true;
    }

    private void help(CommandSender sender) {
        say(sender, "commands.help.title");
        line(sender, "/dnp help", "commands.help.help");
        line(sender, "/dnp status [world]", "commands.help.status");
        line(sender, "/dnp reload", "commands.help.reload");
        line(sender, "/dnp pvp <world> always|never|auto [duration]", "commands.help.pvp");
        line(sender, "/dnp why [player]", "commands.help.why");
        line(sender, "/dnp top [week|all] [world]", "commands.help.top");
        line(sender, "/dnp stats <player>", "commands.help.stats");
        line(sender, "/dnp ranking reset|remove|restore", "commands.help.ranking");
        // only an administrator or the console reaches help, and the console has no menu to open
        if (sender instanceof Player) say(sender, "commands.help.menu");
    }

    private void line(CommandSender sender, String usage, String descKey) {
        say(sender, "commands.help.line", usage, plugin.lang().get(descKey));
    }

    private void statusAll(CommandSender sender, String[] args) {
        PhaseService phases = plugin.phases();
        List<World> worlds = new ArrayList<>();
        if (args.length > 1) {
            World w = Bukkit.getWorld(args[1]);
            if (w == null || !phases.isManaged(w)) {
                say(sender, "commands.world.not-configured", args[1]);
                return;
            }
            worlds.add(w);
        } else {
            for (World w : Bukkit.getWorlds()) if (phases.isManaged(w)) worlds.add(w);
        }
        if (worlds.isEmpty()) {
            say(sender, "status.none");
            return;
        }
        say(sender, "status.header");
        for (World w : worlds) {
            say(sender, "status.world", w.getName(), StatusText.phase(plugin, w), StatusText.pvp(plugin, w), StatusText.timeLeft(plugin, w));
            StatusText.override(plugin, w).ifPresent(sender::sendMessage);
        }
    }

    private void statusOwn(Player player) {
        PhaseService phases = plugin.phases();
        World w = player.getWorld();
        if (!phases.isManaged(w)) {
            say(player, "status.player.unmanaged");
            return;
        }
        // a world with no time source has no phase to report: phase() would only guess one
        boolean timed = phases.progress(w).isPresent();
        if (timed) say(player, "status.player.phase", StatusText.phase(plugin, w));
        say(player, "status.player.combat", StatusText.pvp(plugin, w));
        if (timed) say(player, "status.player.time-left", StatusText.timeLeft(plugin, w));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        boolean admin = sender.hasPermission(Permissions.ADMIN);
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            if (admin) options.add("help");
            if (admin || sender.hasPermission(Permissions.STATUS)) options.add("status");
            if (admin) options.addAll(List.of("reload", "pvp", "why", "stats", "ranking"));
            if (admin || sender.hasPermission(Permissions.TOP)) options.add("top");
        } else if (args.length == 2 && admin && args[0].equalsIgnoreCase("status")) {
            options.addAll(plugin.config().worlds().keySet());
        } else if (args.length >= 2 && (admin || sender.hasPermission(Permissions.TOP)) && args[0].equalsIgnoreCase("top")) {
            return RankingCommands.tab(plugin, Route.Action.TOP, args);
        } else if (args.length >= 2 && admin && args[0].equalsIgnoreCase("stats")) {
            return RankingCommands.tab(plugin, Route.Action.STATS, args);
        } else if (args.length >= 2 && admin && args[0].equalsIgnoreCase("ranking")) {
            return RankingCommands.tab(plugin, Route.Action.RANKING, args);
        } else if (args.length >= 2 && admin && args[0].equalsIgnoreCase("pvp")) {
            return PvpCommand.tab(plugin, args);
        } else if (args.length == 2 && admin && args[0].equalsIgnoreCase("why")) {
            options.addAll(CommandText.onlinePlayers());
        }
        return CommandText.matching(options, args.length == 0 ? "" : args[args.length - 1]);
    }

    private void say(CommandSender sender, String key, Object... args) {
        sender.sendMessage(plugin.lang().get(key, args));
    }
}
