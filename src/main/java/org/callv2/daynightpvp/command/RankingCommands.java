package org.callv2.daynightpvp.command;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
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
            case TOP -> handle(plugin, sender, RankingArgs.top(rest, plugin.config().worlds()::containsKey), "ranking.top-usage");
            default -> handle(plugin, sender, RankingArgs.ranking(rest), "ranking.usage");
        }
    }

    private static void handle(DayNightPvP plugin, CommandSender sender, RankingArgs.Parsed parsed, String usageKey) {
        RankingService ranking = plugin.ranking();
        if (parsed instanceof RankingArgs.Usage) {
            say(plugin, sender, usageKey);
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
            say(plugin, sender, "ranking.reset.confirm-needed", scope, period,
                    "/dnp ranking reset " + r.period().word() + (r.worldOrNull() == null ? "" : " " + r.worldOrNull()) + " confirm");
            return;
        }
        ranking.reset(ranking.periodKey(r.period()), r.worldOrNull())
                .thenAccept(rows -> onMain(plugin, () -> say(plugin, sender, "ranking.reset.done", rows)))
                .exceptionally(ex -> failed(plugin, sender, "ranking.error"));
    }

    private static void remove(DayNightPvP plugin, CommandSender sender, RankingService ranking, RankingArgs.Remove r) {
        if (!r.confirmed()) {
            say(plugin, sender, "ranking.remove.confirm-needed", r.player(), "/dnp ranking remove " + r.player() + " confirm");
            return;
        }
        withPlayer(plugin, sender, ranking, r.player(), ranking::remove, "ranking.remove.done");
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
