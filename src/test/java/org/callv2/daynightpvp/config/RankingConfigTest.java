package org.callv2.daynightpvp.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankingConfigTest {

    private static YamlConfiguration yaml(String text) throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(text);
        return y;
    }

    private static RankingConfig read(String text, List<String> warnings) throws Exception {
        return RankingConfig.read(yaml(text), warnings);
    }

    @Test
    void defaultsWhenAbsent() throws Exception {
        List<String> warnings = new ArrayList<>();
        RankingConfig c = read("language: en-US\n", warnings);
        assertEquals(RankingConfig.defaults(), c);
        assertTrue(warnings.isEmpty());
        assertTrue(c.enabled());
        assertEquals(ZoneId.of("UTC"), c.timezone());
        assertEquals(12, c.retentionWeeks());
        assertEquals("sqlite", c.db().type());
        assertEquals("dnp_", c.db().tablePrefix());
    }

    @Test
    void readsEveryKey() throws Exception {
        List<String> warnings = new ArrayList<>();
        RankingConfig c = read("""
                database:
                  type: MariaDB
                  sqlite-file: data/ignored.db
                  host: db.example.com
                  port: 3307
                  name: pvp_stats
                  user: dnp
                  password: secret
                  table-prefix: srv1_
                ranking:
                  enabled: true
                  timezone: America/Sao_Paulo
                  retention-weeks: 30
                """, warnings);
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertTrue(c.enabled());
        assertEquals(ZoneId.of("America/Sao_Paulo"), c.timezone());
        assertEquals(30, c.retentionWeeks());
        assertEquals(new RankingConfig.Db("mariadb", "db.example.com", 3307, "pvp_stats", "dnp", "secret", "srv1_"), c.db());
    }

    @Test
    void eachBadValueFallsBackToItsDefaultAndWarns() throws Exception {
        String[][] cases = {
                {"database:\n  type: oracle\n", "database.type"},
                {"database:\n  port: 70000\n", "database.port"},
                {"database:\n  port: abc\n", "database.port"},
                {"ranking:\n  retention-weeks: 0\n", "ranking.retention-weeks"},
                {"ranking:\n  retention-weeks: 9999\n", "ranking.retention-weeks"},
                {"database:\n  table-prefix: \"dnp;DROP\"\n", "database.table-prefix"},
                {"database:\n  table-prefix: \"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\"\n", "database.table-prefix"},
                {"ranking:\n  timezone: Mars/Base\n", "ranking.timezone"},
                {"ranking:\n  enabled: maybe\n", "ranking.enabled"},
                {"database:\n  host: \"a b\"\n", "database.host"},
                {"database:\n  name: \"x?allowMultiQueries=true\"\n", "database.name"},
        };
        for (String[] c : cases) {
            List<String> warnings = new ArrayList<>();
            assertEquals(RankingConfig.defaults(), read(c[0], warnings), c[0]);
            assertEquals(1, warnings.size(), c[0] + " " + warnings);
            assertTrue(warnings.get(0).contains(c[1]), warnings.get(0));
            assertTrue(warnings.get(0).startsWith("config.yml: "), warnings.get(0));
        }
    }

    @Test
    void theLeaderboardCanBeTurnedOff() throws Exception {
        List<String> warnings = new ArrayList<>();
        assertFalse(read("ranking:\n  enabled: false\n", warnings).enabled());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void passwordNeverAppearsInWarnings() throws Exception {
        List<String> warnings = new ArrayList<>();
        read("database:\n  password: hunter2\n  port: x\n  type: nope\n", warnings);
        assertFalse(warnings.isEmpty());
        for (String w : warnings) assertFalse(w.contains("hunter2"), w);
    }
}
