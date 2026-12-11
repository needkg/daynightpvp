package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsageTest {

    private static WorldSettings world(String name, String profile) {
        return new WorldSettings(name, profile, Map.of(), Map.of());
    }

    @Test
    void worldsUsingListsOnlyThatProfileSorted() {
        List<WorldSettings> worlds = List.of(world("b", "x"), world("a", "x"), world("c", "default"));
        assertEquals(List.of("a", "b"), Usage.worldsUsing(worlds, "x"));
        assertTrue(Usage.worldsUsing(worlds, "unknown").isEmpty());
    }

    @Test
    void aWorldThatSetsTheKeyItselfIsNotAffectedByTheProfile() {
        List<WorldSettings> worlds = List.of(world("a", "x"), world("b", "x"), world("c", "default"),
                new WorldSettings("d", "x", Map.of(), Map.of("pvp.mode", "never")));
        assertEquals(2, Usage.affected(worlds, "x", "pvp.mode"));
        assertEquals(3, Usage.affected(worlds, "x", "time.night-starts-at"));
        assertEquals(0, Usage.affected(worlds, "unused", "pvp.mode"));
    }

    @Test
    void profilesAreListedWithTheDefaultFirstThenByName() {
        assertEquals(List.of("default", "Alpha", "beta", "zed"), Usage.ordered(List.of("zed", "beta", "default", "Alpha")));
        assertEquals(List.of("alpha", "beta"), Usage.ordered(List.of("beta", "alpha")));
        assertTrue(Usage.ordered(List.of()).isEmpty());
    }

    @Test
    void limitKeepsTheFirstNames() {
        List<String> ten = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10");
        assertEquals(ten.subList(0, 8), Usage.limit(ten, 8));
        assertEquals(ten, Usage.limit(ten, 20));
    }
}
