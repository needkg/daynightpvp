package org.callv2.daynightpvp.ranking;

import org.callv2.daynightpvp.config.RankingConfig;
import org.callv2.daynightpvp.pvp.Cooldown;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Counts kills and deaths and keeps the leaderboard. {@link #record} runs on the main thread and only queues; everything
 * that touches the database runs on the executor or on a timer. A database failure turns the ranking off, never the plugin.
 */
public final class RankingService {

    public static final int TOP_SIZE = 10;
    static final int MAX_QUEUE = 10_000;
    private static final long LOG_EVERY_MS = 10 * 60_000L;
    private static final long MAX_REPEAT_WINDOW_MS = 1440 * 60_000L;
    private static final char SEP = '\u0001';
    // Other servers may write to a shared database without this one knowing, so the cache is rebuilt now and then anyway.
    static final long FALLBACK_REFRESH_MS = 5 * 60_000L;

    public interface StoreFactory {
        RankingStore open() throws SQLException;
    }

    /** What the service needs from the server: the worlds and players to build the cache for, the clock, the log and the thread. */
    public record Env(Supplier<Collection<String>> worlds, Supplier<Collection<UUID>> online, LongSupplier now,
                      Consumer<String> log, Executor executor) {
    }

    private interface SqlCall<T> {
        T run(RankingStore store) throws SQLException;
    }

    private record Pair(UUID killer, UUID victim) {
    }

    private final RankingConfig config;
    private final StoreFactory factory;
    private final Env env;
    private final ArrayDeque<Delta> queue = new ArrayDeque<>();
    private final Cooldown<Pair> repeats = new Cooldown<>();
    private final Cooldown<String> logGate = new Cooldown<>();
    private volatile RankingStore store;
    private volatile Set<UUID> excluded = Set.of();
    private volatile Map<String, List<Row>> topCache = Map.of();
    private volatile Map<String, Map<UUID, int[]>> totalsCache = Map.of();  // key(period, world)
    private volatile WeekKey.Window week;
    // set whenever something this server changed (or a failure) makes the cache stale; read by the ranking thread
    private volatile boolean dirty = true;
    private long lastRefreshMs;
    private String lastRefreshWeek;
    private Set<UUID> lastRefreshOnline = Set.of();
    private Set<String> lastRefreshWorlds = Set.of();
    private int recorded;

    public RankingService(RankingConfig config, StoreFactory factory, Env env) {
        this.config = config;
        this.factory = factory;
        this.env = env;
    }

    public RankingConfig config() {
        return config;
    }

    public boolean enabled() {
        return config.enabled();
    }

    public boolean available() {
        return store != null;
    }

    /** The week key now; the week is only worked out again when the clock leaves the one remembered. */
    public String currentWeek() {
        long now = env.now().getAsLong();
        WeekKey.Window w = week;
        if (w == null || !w.contains(now)) {
            w = WeekKey.windowOf(Instant.ofEpochMilli(now), config.timezone());
            week = w;
        }
        return w.key();
    }

    /** The stored period key: {@link WeekKey#ALL} or the current week. */
    public String periodKey(Period period) {
        return period == Period.ALL ? WeekKey.ALL : currentWeek();
    }

    /** Opens the database. Blocks, so call it off the main thread. */
    public void start() {
        if (config.enabled()) tryOpen();
    }

    private synchronized void tryOpen() {
        if (store != null) return;
        try {
            RankingStore s = factory.open();
            s.pruneWeeksBefore(oldestKeptWeek());
            excluded = Set.copyOf(s.excluded());
            store = s;
            dirty = true;
        } catch (SQLException e) {
            fail("opening the database", e);
        }
    }

    private String oldestKeptWeek() {
        Instant oldest = Instant.ofEpochMilli(env.now().getAsLong()).minus(Duration.ofDays(7L * (config.retentionWeeks() - 1)));
        return WeekKey.of(oldest, config.timezone());
    }

    private synchronized void fail(String what, SQLException e) {
        RankingStore broken = store;
        store = null;
        dirty = true;
        if (broken != null) {
            try {
                broken.close();
            } catch (SQLException ignored) {
                // already failing
            }
        }
        if (logGate.tryAcquire("db", env.now().getAsLong(), LOG_EVERY_MS)) {
            env.log().accept("The leaderboard is unavailable (" + what + "): " + e.getMessage() + ". The rest of the plugin keeps working.");
        }
    }

    /** Main thread. Queues the kill and the death unless the ranking skips them. */
    public void record(UUID killer, String killerName, UUID victim, String victimName, String world, int repeatMinutes) {
        if (!config.enabled()) return;
        Set<UUID> out = excluded;
        // the repeat window is only spent by a kill that is otherwise going to count
        if (killer.equals(victim) || out.contains(killer) || out.contains(victim)) return;
        long now = env.now().getAsLong();
        if (++recorded % 100 == 0) repeats.prune(now, MAX_REPEAT_WINDOW_MS);
        if (!repeats.tryAcquire(new Pair(killer, victim), now, repeatMinutes * 60_000L)) return;
        String week = currentWeek();
        synchronized (queue) {
            for (String period : List.of(WeekKey.ALL, week)) {
                queue.addLast(new Delta(killer, killerName, world, period, 1, 0));
                queue.addLast(new Delta(victim, victimName, world, period, 0, 1));
            }
            while (queue.size() > MAX_QUEUE) queue.pollFirst();
        }
    }

    int queued() {
        synchronized (queue) {
            return queue.size();
        }
    }

    /** Sends the queue to the database; blocks, so it runs on a timer thread. */
    public void flush() {
        RankingStore s = store;
        if (s == null) return;
        List<Delta> batch;
        synchronized (queue) {
            batch = new ArrayList<>(queue);
            queue.clear();
        }
        Set<UUID> out = excluded;
        batch.removeIf(d -> out.contains(d.uuid()));
        if (batch.isEmpty()) return;
        try {
            s.apply(merge(batch));
            dirty = true;
        } catch (SQLException e) {
            synchronized (queue) {
                for (int i = batch.size() - 1; i >= 0; i--) queue.addFirst(batch.get(i));
                while (queue.size() > MAX_QUEUE) queue.pollFirst();
            }
            fail("saving results", e);
        }
    }

    /** One row per player, world and period, so a burst of kills is a handful of upserts. The name of the last delta wins. */
    static List<Delta> merge(List<Delta> deltas) {
        record Key(UUID uuid, String world, String period) {
        }
        Map<Key, Delta> merged = new LinkedHashMap<>();
        for (Delta d : deltas) {
            merged.merge(new Key(d.uuid(), d.world(), d.period()), d,
                    (a, b) -> new Delta(a.uuid(), b.name(), a.world(), a.period(), a.kills() + b.kills(), a.deaths() + b.deaths()));
        }
        return List.copyOf(merged.values());
    }

    /**
     * Rebuilds the cache that commands and placeholders read; also the moment a lost database is tried again. Does
     * nothing while the cache is current: nothing was written here, the week and the online players are the same, and
     * the slow fallback below has not come due (other servers sharing the database write too).
     */
    public void refreshCache() {
        if (!config.enabled()) return;
        if (store == null) tryOpen();
        RankingStore s = store;
        if (s == null) return;
        long now = env.now().getAsLong();
        String week = currentWeek();
        Set<UUID> online = Set.copyOf(env.online().get());
        Set<String> worlds = new TreeSet<>(env.worlds().get());
        if (!dirty && week.equals(lastRefreshWeek) && online.equals(lastRefreshOnline) && worlds.equals(lastRefreshWorlds)
                && now - lastRefreshMs < FALLBACK_REFRESH_MS) {
            return;
        }
        // cleared before reading, so a flush that lands during the reads marks the next refresh instead of being lost
        dirty = false;
        try {
            // the database was already pruned when it opened; a server that stays up for months needs it again each new week
            if (lastRefreshWeek != null && !week.equals(lastRefreshWeek)) s.pruneWeeksBefore(oldestKeptWeek());
            Map<String, List<Row>> top = new HashMap<>();
            Map<String, Map<UUID, int[]>> totals = new HashMap<>();
            for (String period : List.of(WeekKey.ALL, week)) {
                top.put(key(period, null), s.top(period, null, TOP_SIZE));
                for (String w : worlds) top.put(key(period, w), s.top(period, w, TOP_SIZE));
                totals.put(key(period, null), s.totals(period, null, online));
                for (String w : worlds) totals.put(key(period, w), s.totals(period, w, online));
            }
            topCache = top;
            totalsCache = totals;
            lastRefreshMs = now;
            lastRefreshWeek = week;
            lastRefreshOnline = online;
            lastRefreshWorlds = worlds;
        } catch (SQLException e) {
            fail("reading the results", e);
        }
    }

    private static String key(String period, String worldOrNull) {
        return period + SEP + (worldOrNull == null ? "" : worldOrNull);
    }

    public List<Row> cachedTop(String period, String worldOrNull) {
        return topCache.getOrDefault(key(period, worldOrNull), List.of());
    }

    /** Kills (index 0) and deaths (index 1) of an online player, or empty when they have none. */
    public Optional<int[]> cachedTotals(UUID uuid, String period, String worldOrNull) {
        return Optional.ofNullable(totalsCache.getOrDefault(key(period, worldOrNull), Map.of()).get(uuid));
    }

    private <T> CompletableFuture<T> run(SqlCall<T> call) {
        RankingStore s = store;
        if (s == null) return CompletableFuture.failedFuture(new IllegalStateException("the leaderboard is unavailable"));
        return CompletableFuture.supplyAsync(() -> {
            try {
                return call.run(s);
            } catch (SQLException e) {
                fail("running a command", e);
                throw new CompletionException(e);
            }
        }, env.executor());
    }

    public CompletableFuture<List<WorldStats>> stats(UUID uuid) {
        return run(s -> s.statsByWorld(uuid));
    }

    public CompletableFuture<Optional<UUID>> findByName(String name) {
        return run(s -> s.findByName(name));
    }

    /** @param period {@link WeekKey#ALL} or a week key; returns the rows deleted */
    public CompletableFuture<Integer> reset(String period, String worldOrNull) {
        return run(s -> {
            flush();
            int n = s.reset(period, worldOrNull);
            dirty = true;
            refreshCache();
            return n;
        });
    }

    /** Deletes the player's results and stops counting them until {@link #restore}. */
    public CompletableFuture<Void> remove(UUID uuid) {
        if (store == null) return CompletableFuture.failedFuture(new IllegalStateException("the leaderboard is unavailable"));
        Set<UUID> next = new HashSet<>(excluded);
        next.add(uuid);
        excluded = Set.copyOf(next);
        synchronized (queue) {
            queue.removeIf(d -> d.uuid().equals(uuid));
        }
        return run(s -> {
            s.setExcluded(uuid, true);
            s.removeStats(uuid);
            dirty = true;
            refreshCache();
            return null;
        });
    }

    public CompletableFuture<Void> restore(UUID uuid) {
        return run(s -> {
            s.setExcluded(uuid, false);
            Set<UUID> next = new HashSet<>(excluded);
            next.remove(uuid);
            excluded = Set.copyOf(next);
            dirty = true;
            refreshCache();
            return null;
        });
    }

    /** Saves what is queued and closes the database, waiting at most five seconds. */
    public void stop() {
        try {
            CompletableFuture.runAsync(() -> {
                flush();
                RankingStore s = store;
                store = null;
                if (s != null) {
                    try {
                        s.close();
                    } catch (SQLException ignored) {
                        // shutting down
                    }
                }
            }, env.executor()).get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            env.log().accept("The leaderboard could not be saved before shutting down: " + e.getMessage());
        }
    }
}
