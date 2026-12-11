package org.callv2.daynightpvp.pvp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CooldownTest {

    @Test
    void firstAcquireWins() {
        assertTrue(new Cooldown<String>().tryAcquire("a", 1000, 600_000));
    }

    @Test
    void secondInsideWindowIsRefusedAndDoesNotRestartTheWindow() {
        Cooldown<String> c = new Cooldown<>();
        assertTrue(c.tryAcquire("a", 1000, 600_000));
        assertFalse(c.tryAcquire("a", 500_000, 600_000));
        assertTrue(c.tryAcquire("a", 601_000, 600_000));
    }

    @Test
    void keysAreIndependent() {
        Cooldown<List<String>> c = new Cooldown<>();
        assertTrue(c.tryAcquire(List.of("a", "b"), 0, 1000));
        assertTrue(c.tryAcquire(List.of("b", "a"), 0, 1000));
    }

    @Test
    void zeroWindowAlwaysAcquires() {
        Cooldown<String> c = new Cooldown<>();
        assertTrue(c.tryAcquire("a", 0, 0));
        assertTrue(c.tryAcquire("a", 0, 0));
    }

    @Test
    void pruneDropsOldKeysOnly() {
        Cooldown<String> c = new Cooldown<>();
        c.tryAcquire("old", 0, 10);
        c.tryAcquire("new", 900, 10);
        c.prune(1000, 500);
        assertEquals(1, c.size());
        c.clear();
        assertEquals(0, c.size());
    }
}
