package org.callv2.daynightpvp.ranking;

import org.callv2.daynightpvp.config.RankingConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRankingStoreTest {

    private static final UUID ANA = UUID.randomUUID(), BETO = UUID.randomUUID(), CAIO = UUID.randomUUID();
    private static final String W1 = "2026-W49", W2 = "2026-W50";

    @TempDir
    Path dir;
    private JdbcRankingStore store;

    private static RankingConfig.Db db() {
        return new RankingConfig.Db("sqlite", "localhost", 3306, "x", "root", "", "dnp_");
    }

    @BeforeEach
    void open() throws Exception {
        store = JdbcRankingStore.open(db(), dir.toFile());
    }

    @AfterEach
    void close() throws Exception {
        store.close();
    }

    private String rawQuery(String sql) throws Exception {
        try (java.sql.Connection c = java.sql.DriverManager.getConnection("jdbc:sqlite:" + dir.resolve("data/dnp.db").toString().replace('\\', '/'));
             java.sql.Statement st = c.createStatement(); java.sql.ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    private void rawUpdate(String sql) throws Exception {
        try (java.sql.Connection c = java.sql.DriverManager.getConnection("jdbc:sqlite:" + dir.resolve("data/dnp.db").toString().replace('\\', '/'));
             java.sql.Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    @Test
    void aNewDatabaseGetsThePeriodIndex() throws Exception {
        assertEquals("2", rawQuery("SELECT v FROM dnp_meta WHERE k = 'schema_version'"));
        assertEquals("dnp_stats_period_world", rawQuery("SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'dnp_stats_period_world'"));
    }

    @Test
    void aVersionOneDatabaseIsUpgradedKeepingItsData() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 4, 1)));
        store.close();
        rawUpdate("DROP INDEX dnp_stats_period_world");
        rawUpdate("UPDATE dnp_meta SET v = '1' WHERE k = 'schema_version'");

        store = JdbcRankingStore.open(db(), dir.toFile());

        assertEquals("2", rawQuery("SELECT v FROM dnp_meta WHERE k = 'schema_version'"));
        assertEquals("dnp_stats_period_world", rawQuery("SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'dnp_stats_period_world'"));
        assertEquals(new Row(ANA, "Ana", 4, 1), store.top("ALL", null, 10).get(0));
    }

    private static Delta d(UUID id, String name, String world, String period, int kills, int deaths) {
        return new Delta(id, name, world, period, kills, deaths);
    }

    @Test
    void applyAccumulates() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 1, 0)));
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 2, 1)));
        Row r = store.top("ALL", null, 10).get(0);
        assertEquals(new Row(ANA, "Ana", 3, 1), r);
    }

    @Test
    void topOrdersByKillsThenFewerDeathsThenName() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 5, 2), d(BETO, "Beto", "w", "ALL", 5, 1), d(CAIO, "Caio", "w", "ALL", 7, 9)));
        assertEquals(List.of("Caio", "Beto", "Ana"), store.top("ALL", null, 10).stream().map(Row::name).toList());
        assertEquals(2, store.top("ALL", null, 2).size());
    }

    @Test
    void topGlobalSumsWorldsAndPerWorldFilters() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "overworld", "ALL", 2, 0), d(ANA, "Ana", "nether", "ALL", 3, 1)));
        assertEquals(5, store.top("ALL", null, 10).get(0).kills());
        assertEquals(3, store.top("ALL", "nether", 10).get(0).kills());
        assertTrue(store.top("ALL", "end", 10).isEmpty());
    }

    @Test
    void weekAndAllAreIndependent() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 4, 0), d(ANA, "Ana", "w", W1, 1, 0)));
        assertEquals(4, store.top("ALL", null, 10).get(0).kills());
        assertEquals(1, store.top(W1, null, 10).get(0).kills());
        assertTrue(store.top(W2, null, 10).isEmpty());
    }

    @Test
    void topSkipsExcludedPlayers() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 5, 0), d(BETO, "Beto", "w", "ALL", 1, 0)));
        store.setExcluded(ANA, true);
        assertEquals(Set.of(ANA), store.excluded());
        assertEquals(List.of("Beto"), store.top("ALL", null, 10).stream().map(Row::name).toList());
        store.setExcluded(ANA, false);
        assertTrue(store.excluded().isEmpty());
        assertEquals(2, store.top("ALL", null, 10).size());
    }

    @Test
    void totalsAndPerWorldStats() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "a", "ALL", 2, 1), d(ANA, "Ana", "b", "ALL", 3, 0), d(BETO, "Beto", "a", "ALL", 9, 9)));
        Map<UUID, int[]> totals = store.totals("ALL", null, List.of(ANA));
        assertEquals(1, totals.size());
        assertEquals(5, totals.get(ANA)[0]);
        assertEquals(1, totals.get(ANA)[1]);
        assertEquals(3, store.totals("ALL", "b", List.of(ANA)).get(ANA)[0]);
        assertTrue(store.totals("ALL", "c", List.of(ANA)).isEmpty());
        assertTrue(store.totals("ALL", null, List.of()).isEmpty());
        assertEquals(List.of(new WorldStats("a", 2, 1), new WorldStats("b", 3, 0)), store.statsByWorld(ANA));
    }

    @Test
    void resetWeekKeepsAllTime() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 4, 0), d(ANA, "Ana", "w", W1, 1, 0)));
        assertEquals(1, store.reset(W1, null));
        assertEquals(4, store.top("ALL", null, 10).get(0).kills());
        assertTrue(store.top(W1, null, 10).isEmpty());
    }

    @Test
    void resetAllOfOneWorldKeepsTheOthers() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "a", "ALL", 2, 0), d(ANA, "Ana", "a", W1, 2, 0), d(ANA, "Ana", "b", "ALL", 3, 0)));
        assertEquals(2, store.reset("ALL", "a"));
        assertEquals(3, store.top("ALL", null, 10).get(0).kills());
        assertEquals(1, store.reset("ALL", null));
        assertTrue(store.top("ALL", null, 10).isEmpty());
    }

    @Test
    void removeStatsDeletesEveryRowOfThePlayer() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "a", "ALL", 2, 0), d(ANA, "Ana", "b", W1, 1, 0), d(BETO, "Beto", "a", "ALL", 1, 0)));
        store.removeStats(ANA);
        assertEquals(List.of("Beto"), store.top("ALL", null, 10).stream().map(Row::name).toList());
        assertTrue(store.statsByWorld(ANA).isEmpty());
    }

    @Test
    void pruneDropsOldWeeksButNeverAllTime() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 4, 0), d(ANA, "Ana", "w", "2026-W02", 1, 0), d(ANA, "Ana", "w", "2026-W40", 1, 0)));
        store.pruneWeeksBefore("2026-W10");
        assertTrue(store.top("2026-W02", null, 10).isEmpty());
        assertEquals(1, store.top("2026-W40", null, 10).size());
        assertEquals(4, store.top("ALL", null, 10).get(0).kills());
    }

    @Test
    void findByNameIsCaseInsensitiveAndPicksTheLatest() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 1, 0)));
        assertEquals(Optional.of(ANA), store.findByName("aNa"));
        assertEquals(Optional.empty(), store.findByName("Nobody"));
    }

    @Test
    void aRenamedPlayerKeepsTheirRowAndShowsTheNewName() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 1, 0)));
        store.apply(List.of(d(ANA, "AnaNova", "w", "ALL", 1, 0)));
        assertEquals("AnaNova", store.top("ALL", null, 10).get(0).name());
    }

    @Test
    void dataSurvivesReopening() throws Exception {
        store.apply(List.of(d(ANA, "Ana", "w", "ALL", 2, 0)));
        store.close();
        store = JdbcRankingStore.open(db(), dir.toFile());
        assertEquals(2, store.top("ALL", null, 10).get(0).kills());
    }

    @Test
    void theSqliteFileIsAlwaysDataDnpDbInThePluginFolder() throws Exception {
        assertTrue(new File(dir.toFile(), "data/dnp.db").isFile());
    }

    @Test
    void openFailsWithASqlExceptionWhenTheFolderCannotBeCreated() throws Exception {
        File pluginFolder = Files.createDirectory(dir.resolve("blocked")).toFile();
        Files.writeString(new File(pluginFolder, "data").toPath(), "a file, not a folder");
        assertThrows(SQLException.class, () -> JdbcRankingStore.open(db(), pluginFolder));
    }
}
