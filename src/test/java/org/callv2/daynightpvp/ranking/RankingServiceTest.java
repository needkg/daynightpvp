package org.callv2.daynightpvp.ranking;

import org.callv2.daynightpvp.config.RankingConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankingServiceTest {

    private static final UUID ANA = UUID.randomUUID(), BETO = UUID.randomUUID();
    private static final long T0 = Instant.parse("2026-12-07T12:00:00Z").toEpochMilli(); // a Monday, ISO week 50
    private static final String WEEK = "2026-W50";

    /** An in-memory store that can be told to fail. */
    private static final class FakeStore implements RankingStore {
        final List<Delta> applied = new ArrayList<>();
        final Set<UUID> excluded = new java.util.HashSet<>();
        int reads;
        final List<String> pruned = new ArrayList<>();
        boolean failApply, closed;
        List<Row> rows = List.of();

        @Override public void apply(List<Delta> d) throws SQLException {
            if (failApply) throw new SQLException("down");
            applied.addAll(d);
        }
        @Override public List<Row> top(String p, String w, int l) { reads++; return rows; }
        @Override public Map<UUID, int[]> totals(String p, String w, Collection<UUID> u) { reads++; return Map.of(ANA, new int[]{3, 1}); }
        @Override public List<WorldStats> statsByWorld(UUID u) { reads++; return List.of(); }
        @Override public Set<UUID> excluded() { return excluded; }
        @Override public void setExcluded(UUID u, boolean e) { if (e) excluded.add(u); else excluded.remove(u); }
        @Override public void removeStats(UUID u) { applied.removeIf(d -> d.uuid().equals(u)); }
        @Override public int reset(String p, String w) { return 0; }
        @Override public void pruneWeeksBefore(String w) { pruned.add(w); }
        @Override public Optional<UUID> findByName(String n) { return Optional.empty(); }
        @Override public void close() { closed = true; }
    }

    private final AtomicLong now = new AtomicLong(T0);
    private final List<String> logs = new ArrayList<>();
    private FakeStore store;
    private RankingService service;
    private boolean opens;

    private RankingConfig config(boolean enabled) {
        RankingConfig d = RankingConfig.defaults();
        return new RankingConfig(enabled, d.timezone(), d.retentionWeeks(), d.db());
    }

    private RankingService make(boolean enabled) {
        RankingService.Env env = new RankingService.Env(() -> List.of("world"), () -> List.of(ANA), now::get, logs::add, Runnable::run);
        return new RankingService(config(enabled), () -> {
            if (!opens) throw new SQLException("cannot open");
            return store;
        }, env);
    }

    @BeforeEach
    void setUp() {
        store = new FakeStore();
        opens = true;
        service = make(true);
        service.start();
    }

    @Test
    void recordQueuesFourDeltasForTheTwoPeriods() throws Exception {
        service.record(ANA, "Ana", BETO, "Beto", "world", 10);
        service.flush();
        assertEquals(4, store.applied.size());
        assertTrue(store.applied.contains(new Delta(ANA, "Ana", "world", "ALL", 1, 0)));
        assertTrue(store.applied.contains(new Delta(ANA, "Ana", "world", WEEK, 1, 0)));
        assertTrue(store.applied.contains(new Delta(BETO, "Beto", "world", "ALL", 0, 1)));
        assertTrue(store.applied.contains(new Delta(BETO, "Beto", "world", WEEK, 0, 1)));
    }

    @Test
    void sameKillerAndVictimInsideTheWindowCountsOnce() {
        service.record(ANA, "Ana", BETO, "Beto", "world", 10);
        now.addAndGet(5 * 60_000);
        service.record(ANA, "Ana", BETO, "Beto", "world", 10);
        service.flush();
        assertEquals(4, store.applied.size());
        now.addAndGet(6 * 60_000);
        service.record(ANA, "Ana", BETO, "Beto", "world", 10);
        service.flush();
        assertEquals(8, store.applied.size());
    }

    @Test
    void theReversePairIsIndependent() {
        service.record(ANA, "Ana", BETO, "Beto", "world", 10);
        service.record(BETO, "Beto", ANA, "Ana", "world", 10);
        service.flush();
        // one row per player and period, each with the kill and the death
        assertEquals(4, store.applied.size());
        assertTrue(store.applied.contains(new Delta(ANA, "Ana", "world", "ALL", 1, 1)));
        assertTrue(store.applied.contains(new Delta(BETO, "Beto", "world", WEEK, 1, 1)));
    }

    @Test
    void windowZeroCountsEveryKill() {
        service.record(ANA, "Ana", BETO, "Beto", "world", 0);
        service.record(ANA, "Ana", BETO, "Beto", "world", 0);
        service.flush();
        assertTrue(store.applied.contains(new Delta(ANA, "Ana", "world", "ALL", 2, 0)));
        assertTrue(store.applied.contains(new Delta(BETO, "Beto", "world", "ALL", 0, 2)));
    }

    @Test
    void mergeAddsTheAmountsOfTheSameRowAndKeepsTheLatestName() {
        List<Delta> merged = RankingService.merge(List.of(
                new Delta(ANA, "Old", "w", "ALL", 1, 0), new Delta(BETO, "Beto", "w", "ALL", 0, 1),
                new Delta(ANA, "New", "w", "ALL", 2, 3), new Delta(ANA, "New", "w2", "ALL", 1, 0)));
        assertEquals(List.of(new Delta(ANA, "New", "w", "ALL", 3, 3), new Delta(BETO, "Beto", "w", "ALL", 0, 1),
                new Delta(ANA, "New", "w2", "ALL", 1, 0)), merged);
    }

    @Test
    void anUnchangedCacheIsNotReadAgainUntilTheFallbackComesDue() {
        service.refreshCache();
        int reads = store.reads;
        service.refreshCache();
        assertEquals(reads, store.reads);
        now.addAndGet(RankingService.FALLBACK_REFRESH_MS + 1);
        service.refreshCache();
        assertTrue(store.reads > reads);
    }

    @Test
    void oldWeeksAreDeletedAgainWhenANewWeekStartsNotOnEveryRefresh() {
        int atOpen = store.pruned.size();
        service.refreshCache();
        service.refreshCache();
        assertEquals(atOpen, store.pruned.size());
        now.addAndGet(7 * 24 * 60 * 60_000L);
        service.refreshCache();
        assertEquals(atOpen + 1, store.pruned.size());
        service.refreshCache();
        assertEquals(atOpen + 1, store.pruned.size());
    }

    @Test
    void savingResultsMakesTheNextRefreshRead() {
        service.refreshCache();
        int reads = store.reads;
        service.record(ANA, "Ana", BETO, "Beto", "world", 0);
        service.flush();
        service.refreshCache();
        assertTrue(store.reads > reads);
    }

    @Test
    void theCurrentWeekFollowsTheClockEvenThoughItIsRemembered() {
        assertEquals(WEEK, service.currentWeek());
        assertEquals(WEEK, service.currentWeek());
        now.addAndGet(7 * 24 * 60 * 60_000L);
        assertEquals("2026-W51", service.currentWeek());
        now.addAndGet(-14 * 24 * 60 * 60_000L);
        assertEquals("2026-W49", service.currentWeek());
    }

    @Test
    void aKillerOrVictimWhoIsExcludedIsSkippedAndDoesNotUseUpTheWindow() throws Exception {
        service.remove(BETO).get();
        service.record(ANA, "Ana", BETO, "Beto", "world", 10);
        service.record(BETO, "Beto", ANA, "Ana", "world", 10);
        service.flush();
        assertTrue(store.applied.isEmpty());
        service.restore(BETO).get();
        service.record(ANA, "Ana", BETO, "Beto", "world", 10);
        service.flush();
        assertEquals(4, store.applied.size());
    }

    @Test
    void anOtherwiseCountingKillAgainstYourselfIsIgnored() {
        service.record(ANA, "Ana", ANA, "Ana", "world", 0);
        service.flush();
        assertTrue(store.applied.isEmpty());
    }

    @Test
    void rankingDisabledRecordsNothingAndNeverOpensTheStore() {
        opens = false;
        RankingService off = make(false);
        off.start();
        off.record(ANA, "Ana", BETO, "Beto", "world", 0);
        off.flush();
        assertFalse(off.enabled());
        assertFalse(off.available());
        assertTrue(logs.isEmpty());
    }

    @Test
    void theQueueDropsTheOldestAboveTenThousandItems() {
        for (int i = 0; i < 2600; i++) service.record(UUID.randomUUID(), "k" + i, UUID.randomUUID(), "v" + i, "world", 0);
        assertEquals(10_000, service.queued());
    }

    @Test
    void aFailedFlushMakesTheServiceUnavailableKeepsTheDeltasAndDoesNotThrow() {
        service.record(ANA, "Ana", BETO, "Beto", "world", 0);
        store.failApply = true;
        service.flush();
        assertFalse(service.available());
        assertEquals(4, service.queued());
        assertEquals(1, logs.size());
    }

    @Test
    void failuresAreLoggedAtMostOnceEveryTenMinutes() {
        opens = false;
        RankingService down = make(true);
        down.start();
        assertEquals(1, logs.size());
        down.refreshCache();
        down.refreshCache();
        assertEquals(1, logs.size());
        now.addAndGet(11 * 60_000);
        down.refreshCache();
        assertEquals(2, logs.size());
    }

    @Test
    void theServiceReopensTheStoreOnTheNextRefreshOnceTheDatabaseIsBack() {
        opens = false;
        RankingService late = make(true);
        late.start();
        assertFalse(late.available());
        opens = true;
        late.refreshCache();
        assertTrue(late.available());
    }

    @Test
    void anOpenFailureAtStartLeavesTheServiceUnavailableWithoutThrowing() {
        opens = false;
        RankingService down = make(true);
        down.start();
        assertFalse(down.available());
        down.record(ANA, "Ana", BETO, "Beto", "world", 0);
        down.flush();
    }

    @Test
    void theCacheAnswersWithoutTouchingTheStore() {
        store.rows = List.of(new Row(ANA, "Ana", 3, 1));
        service.refreshCache();
        int reads = store.reads;
        assertEquals(List.of(new Row(ANA, "Ana", 3, 1)), service.cachedTop("ALL", null));
        assertEquals(List.of(new Row(ANA, "Ana", 3, 1)), service.cachedTop(WEEK, "world"));
        assertEquals(3, service.cachedTotals(ANA, "ALL", null).orElseThrow()[0]);
        assertEquals(3, service.cachedTotals(ANA, WEEK, "world").orElseThrow()[0]);
        assertTrue(service.cachedTop("ALL", "never-seen").isEmpty());
        assertEquals(reads, store.reads);
    }

    @Test
    void removingAPlayerDropsTheirQueuedDeltasAndExcludesThem() throws Exception {
        service.record(ANA, "Ana", BETO, "Beto", "world", 0);
        service.remove(ANA).get();
        service.flush();
        assertTrue(store.applied.stream().noneMatch(d -> d.uuid().equals(ANA)));
        assertTrue(store.excluded.contains(ANA));
    }

    @Test
    void resetSavesPendingKillsOnTheDatabaseThreadNotOnTheCaller() {
        List<Runnable> queued = new ArrayList<>();
        RankingService.Env env = new RankingService.Env(() -> List.of("world"), () -> List.of(ANA), now::get, logs::add, queued::add);
        RankingService deferred = new RankingService(config(true), () -> store, env);
        deferred.start();
        deferred.record(ANA, "Ana", BETO, "Beto", "world", 0);

        deferred.reset(WEEK, null);

        assertTrue(store.applied.isEmpty(), "the caller must not write to the database");
        queued.forEach(Runnable::run);
        assertEquals(4, store.applied.size());
    }

    @Test
    void stopFlushesAndClosesTheStore() {
        service.record(ANA, "Ana", BETO, "Beto", "world", 0);
        service.stop();
        assertEquals(4, store.applied.size());
        assertTrue(store.closed);
    }
}
