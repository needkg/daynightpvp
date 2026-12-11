package org.callv2.daynightpvp.pvp;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WhyMonitorTest {

    private static final UUID A = UUID.randomUUID(), B = UUID.randomUUID(), C = UUID.randomUUID();

    @Test
    void matchesWithoutFilterAcceptsEverything() {
        assertTrue(WhyMonitor.matches(null, A, B));
    }

    @Test
    void matchesFilterOnEitherSide() {
        assertTrue(WhyMonitor.matches(A, A, B));
        assertTrue(WhyMonitor.matches(B, A, B));
    }

    @Test
    void matchesRejectsOthers() {
        assertFalse(WhyMonitor.matches(C, A, B));
    }

    @Test
    void repeatedHitsAreGroupedForThreeSeconds() {
        assertEquals(3000, WhyMonitor.GROUP_MS);
    }
}
