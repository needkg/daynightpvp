package org.callv2.daynightpvp.command;

import org.bukkit.Bukkit;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.ranking.Period;
import org.callv2.daynightpvp.ranking.RankingService;
import org.callv2.daynightpvp.ranking.Row;
import org.callv2.daynightpvp.ranking.WorldStats;

import static org.callv2.daynightpvp.command.CommandText.say;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** /dnp top and /dnp ranking: the leaderboard for players and its tools for administrators. */
final class RankingCommands {

    private RankingCommands() {
    }

    /** @param args the whole command line, starting with the subcommand */
    static void run(DayNightPvP plugin, CommandSender sender, Route.Action action, String[] args) {
        String[] rest = Arrays.copyOfRange(args, 1, args.length);
        switch (action) {
            case TOP -> handle(plugin, sender, RankingArgs.top(rest, plugin.config().worlds()::containsKey));
            default -> handle(plugin, sender, RankingArgs.ranking(rest));
        }
    }

    private static void handle(DayNightPvP plugin, CommandSender sender, RankingArgs.Parsed parsed) {
        RankingService ranking = plugin.ranking();
        if (parsed instanceof RankingArgs.Usage usage) {
            say(plugin, sender, usageKey(usage.topic()));
        } else if (parsed instanceof RankingArgs.Top top) {
            top(plugin, sender, ranking, top);
        } else if (parsed instanceof RankingArgs.Stats s) {
            stats(plugin, sender, ranking, s);
        } else if (ranking == null || !ranking.enabled()) {
            say(plugin, sender, "ranking.disabled");
        } else if (!ranking.available()) {
            say(plugin, sender, "ranking.unavailable");
        } else if (parsed instanceof RankingArgs.Reset r) {
            reset(plugin, sender, ranking, r);
        } else if (parsed instanceof RankingArgs.Remove r) {
            remove(plugin, sender, ranking, r);
        } else if (parsed instanceof RankingArgs.Restore r) {
            restore(plugin, sender, ranking, r);
        }
    }

    // the keys are spelled out so KeyUsageTest can see that each one is used
    private static String usageKey(RankingArgs.Topic topic) {
        return switch (topic) {
            case OVERVIEW -> "ranking.usage";
            case RESET -> "ranking.reset.usage";
            case REMOVE -> "ranking.remove.usage";
            case RESTORE -> "ranking.restore.usage";
            case TOP -> "ranking.top-usage";
        };
    }

    private static void top(DayNightPvP plugin, CommandSender sender, RankingService ranking, RankingArgs.Top top) {
        if (ranking == null || !ranking.enabled()) {
            say(plugin, sender, "ranking.top.disabled");
            return;
        }
        if (!ranking.available()) {
            say(plugin, sender, "ranking.top.unavailable");
            return;
        }
        if (top.worldOrNull() != null && !plugin.config().worlds().containsKey(top.worldOrNull())) {
            say(plugin, sender, "ranking.top.world-unknown", top.worldOrNull());
            return;
        }
        String period = ranking.periodKey(top.period());
        List<Row> rows = ranking.cachedTop(period, top.worldOrNull());
        if (rows.isEmpty()) {
            say(plugin, sender, "ranking.top.empty");
            return;
        }
        say(plugin, sender, "ranking.top.header", scopeText(plugin, top.worldOrNull()), periodText(plugin, top.period()));
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            say(plugin, sender, "ranking.top.line", i + 1, r.name(), r.kills(), r.deaths());
        }
    }

    private static void stats(DayNightPvP plugin, CommandSender sender, RankingService ranking, RankingArgs.Stats s) {
        if (ranking == null || !ranking.enabled()) {
            say(plugin, sender, "ranking.top.disabled");
            return;
        }
        if (!ranking.available()) {
            say(plugin, sender, "ranking.top.unavailable");
            return;
        }
        ranking.findByName(s.player()).thenCompose(found -> {
            if (found.isEmpty()) return CompletableFuture.completedFuture((List<WorldStats>) null);
            return ranking.stats(found.get());
        }).thenAccept(list -> onMain(plugin, () -> {
            if (list == null || list.isEmpty()) {
                say(plugin, sender, "ranking.stats.none", s.player());
                return;
            }
            say(plugin, sender, "ranking.stats.header", s.player());
            int kills = 0, deaths = 0;
            for (WorldStats w : list) {
                say(plugin, sender, "ranking.stats.world-line", w.world(), w.kills(), w.deaths());
                kills += w.kills();
                deaths += w.deaths();
            }
            say(plugin, sender, "ranking.stats.total-line", kills, deaths);
        })).exceptionally(ex -> failed(plugin, sender, "ranking.top.error"));
    }

    private static void reset(DayNightPvP plugin, CommandSender sender, RankingService ranking, RankingArgs.Reset r) {
        String scope = scopeText(plugin, r.worldOrNull());
        String period = periodText(plugin, r.period());
        if (!r.confirmed()) {
            askConfirm(plugin, sender, "ranking.reset.confirm-click", "ranking.reset.confirm-needed", RankingArgs.confirmCommand(r), scope, period);
            return;
        }
        ranking.reset(ranking.periodKey(r.period()), r.worldOrNull())
                .thenAccept(rows -> onMain(plugin, () -> say(plugin, sender, "ranking.reset.done", rows)))
                .exceptionally(ex -> failed(plugin, sender, "ranking.error"));
    }

    private static void remove(DayNightPvP plugin, CommandSender sender, RankingService ranking, RankingArgs.Remove r) {
        if (!r.confirmed()) {
            askConfirm(plugin, sender, "ranking.remove.confirm-click", "ranking.remove.confirm-needed", RankingArgs.confirmCommand(r), r.player());
            return;
        }
        withPlayer(plugin, sender, ranking, r.player(), ranking::remove, "ranking.remove.done");
    }

    /** Players get a button that runs the command; the console cannot click, so it is told what to type. */
    private static void askConfirm(DayNightPvP plugin, CommandSender sender, String clickKey, String typeKey,
                                    String command, Object... args) {
        if (!(sender instanceof Player player)) {
            Object[] withCommand = Arrays.copyOf(args, args.length + 1);
            withCommand[args.length] = command;
            say(plugin, sender, typeKey, withCommand);
            return;
        }
        BaseComponent button = TextComponent.fromLegacy(plugin.lang().get("ranking.confirm-button"));
        button.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command));
        button.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(plugin.lang().get("ranking.confirm-hover", command))));
        TextComponent line = new TextComponent();
        line.addExtra(TextComponent.fromLegacy(plugin.lang().get(clickKey, args)));
        line.addExtra(" ");
        line.addExtra(button);
        player.spigot().sendMessage(line);
    }

    private static void restore(DayNightPvP plugin, CommandSender sender, RankingService ranking, RankingArgs.Restore r) {
        withPlayer(plugin, sender, ranking, r.player(), ranking::restore, "ranking.restore.done");
    }

    private static void withPlayer(DayNightPvP plugin, CommandSender sender, RankingService ranking, String name,
                                   Function<UUID, CompletableFuture<Void>> action, String doneKey) {
        ranking.findByName(name).thenCompose(found -> {
            if (found.isEmpty()) return CompletableFuture.completedFuture(false);
            return action.apply(found.get()).thenApply(v -> true);
        }).thenAccept(done -> onMain(plugin, () -> say(plugin, sender, done ? doneKey : "ranking.player-unknown", name)))
                .exceptionally(ex -> failed(plugin, sender, "ranking.error"));
    }

    private static String scopeText(DayNightPvP plugin, String worldOrNull) {
        return worldOrNull == null ? plugin.lang().get("ranking.scope.all") : worldOrNull;
    }

    private static String periodText(DayNightPvP plugin, Period period) {
        return plugin.lang().get(period == Period.ALL ? "ranking.period.all" : "ranking.period.week");
    }

    private static Void failed(DayNightPvP plugin, CommandSender sender, String key) {
        onMain(plugin, () -> say(plugin, sender, key));
        return null;
    }

    /** The database answers on its own thread; messages go out on the main one. */
    private static void onMain(DayNightPvP plugin, Runnable task) {
        if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, task);
    }

    static List<String> tab(DayNightPvP plugin, Route.Action action, String[] args) {
        List<String> options = new ArrayList<>();
        int n = args.length;
        switch (action) {
            case TOP -> {
                if (n <= 3) {
                    options.addAll(List.of("week", "all"));
                    options.addAll(plugin.config().worlds().keySet());
                }
                if (n == 2) options.addAll(CommandText.onlinePlayers());
            }
            default -> {
                if (n == 2) {
                    options.addAll(List.of("reset", "remove", "restore"));
                } else if (args[1].equalsIgnoreCase("reset")) {
                    if (n == 3) options.addAll(List.of("week", "all"));
                    else if (n == 4) options.addAll(plugin.config().worlds().keySet());
                    if (n >= 4) options.add("confirm");
                } else if (n == 3) {
                    options.addAll(CommandText.onlinePlayers());
                } else if (n == 4 && args[1].equalsIgnoreCase("remove")) {
                    options.add("confirm");
                }
            }
        }
        return CommandText.matching(options, args[n - 1]);
    }

}
