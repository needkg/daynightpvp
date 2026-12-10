package org.callv2.daynightpvp.gui;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldRowsTest {

    @Test
    void rowsAreManagedPlusUnreadableWorldsSortedWithoutCase() {
        List<WorldRows.Row> rows = WorldRows.rows(Set.of("world_nether", "dim/sub", "World"), Set.of("broken"));
        assertEquals(List.of(new WorldRows.Row("broken", true), new WorldRows.Row("dim/sub", false),
                new WorldRows.Row("World", false), new WorldRows.Row("world_nether", false)), rows);
    }

    @Test
    void anUnreadableWorldThatKeepsItsLastSettingsIsOneBrokenRow() {
        List<WorldRows.Row> rows = WorldRows.rows(Set.of("world", "dim/sub"), Set.of("dim/sub"));
        assertEquals(List.of(new WorldRows.Row("dim/sub", true), new WorldRows.Row("world", false)), rows);
    }

    @Test
    void noWorldsMeansNoRows() {
        assertTrue(WorldRows.rows(Set.of(), Set.of()).isEmpty());
    }

    @Test
    void addableKeepsTheServerOrderAndSkipsManagedAndUnreadableWorldsIgnoringCase() {
        List<String> loaded = List.of("world", "dim/sub", "world_nether", "Lobby", "world_the_end");
        List<String> addable = WorldRows.addable(loaded, Set.of("WORLD"), Set.of("world_nether"));
        assertEquals(List.of("dim/sub", "Lobby", "world_the_end"), addable);
    }

    @Test
    void leaderIsTheFirstLoadedWorldWithAClockThatIsManaged() {
        List<String> withClock = List.of("lobby", "dim/sub", "world");
        assertEquals("dim/sub", WorldRows.leader(withClock, Set.of("world", "dim/sub")));
        assertEquals("world", WorldRows.leader(withClock, Set.of("world")));
    }

    @Test
    void noManagedWorldWithAClockMeansNoLeader() {
        assertNull(WorldRows.leader(List.of("lobby", "world"), Set.of("world_nether")));
        assertNull(WorldRows.leader(List.of(), Set.of("world")));
    }
}
