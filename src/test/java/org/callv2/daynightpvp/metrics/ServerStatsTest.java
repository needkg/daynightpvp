package org.callv2.daynightpvp.metrics;

import org.callv2.daynightpvp.config.WorldSettings;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerStatsTest {

    private static WorldSettings world(Map<String, Object> values) {
        return new WorldSettings("w", "default", Map.of(), values);
    }

    @Test
    void worldsAreGroupedIntoBuckets() {
        assertEquals("0", ServerStats.worldsBucket(0));
        assertEquals("1", ServerStats.worldsBucket(1));
        assertEquals("2-3", ServerStats.worldsBucket(2));
        assertEquals("2-3", ServerStats.worldsBucket(3));
        assertEquals("4-10", ServerStats.worldsBucket(4));
        assertEquals("4-10", ServerStats.worldsBucket(10));
        assertEquals("11+", ServerStats.worldsBucket(11));
    }

    @Test
    void tiersAreGroupedIntoBuckets() {
        assertEquals("0", ServerStats.tiersBucket(0));
        assertEquals("1", ServerStats.tiersBucket(1));
        assertEquals("2-5", ServerStats.tiersBucket(2));
        assertEquals("2-5", ServerStats.tiersBucket(5));
        assertEquals("6+", ServerStats.tiersBucket(6));
    }

    @Test
    void aLanguageTheAdministratorMadeIsNeverSent() {
        Set<String> bundled = Set.of("en-US", "pt-BR", "es-ES", "ru-RU");
        assertEquals("pt-BR", ServerStats.language("pt-BR", bundled::contains));
        assertEquals("custom", ServerStats.language("my-own-language", bundled::contains));
    }

    @Test
    void pvpModesCountWorldsPerMode() {
        List<WorldSettings> worlds = List.of(
                world(Map.of()),
                world(Map.of("pvp.mode", "always")),
                world(Map.of("pvp.mode", "never")),
                world(Map.of("pvp.mode", "never")));
        assertEquals(Map.of("cycle", 1, "always", 1, "never", 2), ServerStats.pvpModes(worlds));
        assertTrue(ServerStats.pvpModes(List.of()).isEmpty());
    }

    @Test
    void aWorldWithOnlyDefaultsReportsTheFeaturesThatAreOnByDefault() {
        assertEquals(Map.of("Title", 1, "Sound", 1), ServerStats.features(List.of(world(Map.of()))));
    }

    @Test
    void aFeatureCountsOnceEvenWhenSeveralWorldsUseIt() {
        WorldSettings a = world(Map.of("time.custom-cycle.enabled", true, "notify.boss-bar.enabled", true));
        WorldSettings b = world(Map.of("time.custom-cycle.enabled", true));
        Map<String, Integer> features = ServerStats.features(List.of(a, b));
        assertEquals(1, features.get("Custom day length"));
        assertEquals(1, features.get("Boss bar"));
    }

    @Test
    void eachFeatureFollowsItsOwnSetting() {
        Map<String, Object> all = Map.ofEntries(
                Map.entry("time.custom-cycle.enabled", true),
                Map.entry("sleep.allowed", false),
                Map.entry("sleep.animation.enabled", true),
                Map.entry("protection.newbie-seconds", 60L),
                Map.entry("protection.respawn-seconds", 5L),
                Map.entry("pvp.keep.armor", 10L),
                Map.entry("death-penalty.enabled", true),
                Map.entry("notify.countdown.enabled", true),
                Map.entry("notify.boss-bar.enabled", true),
                Map.entry("notify.title.enabled", false),
                Map.entry("notify.sound.enabled", false),
                Map.entry("difficulty.enabled", true));
        Map<String, Integer> features = ServerStats.features(List.of(world(all)));
        assertEquals(Set.of("Custom day length", "Sleep control", "Sleep animation", "New-player protection",
                "Respawn protection", "Partial keep", "Money loss", "Countdown", "Boss bar", "Automatic difficulty"),
                features.keySet());
    }

    @Test
    void sleepControlAlsoCountsAPercentBelowAHundred() {
        assertTrue(ServerStats.features(List.of(world(Map.of("sleep.players-needed-percent", 50L)))).containsKey("Sleep control"));
        assertFalse(ServerStats.features(List.of(world(Map.of()))).containsKey("Sleep control"));
    }

    @Test
    void noWorldsMeansNoFeatures() {
        assertTrue(ServerStats.features(List.of()).isEmpty());
    }

    @Test
    void integrationsListsOnlyTheOnesThatAreRunning() {
        assertEquals(Map.of("WorldGuard", 1, "Vault", 1), ServerStats.integrations(true, false, true, false));
        assertTrue(ServerStats.integrations(false, false, false, false).isEmpty());
    }
}
