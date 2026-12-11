package org.callv2.daynightpvp.pvp;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WhyMonitorTest {

    private static final UUID A = UUID.randomUUID(), B = UUID.randomUUID(), C = UUID.randomUUID();

    private static Event event() {
        return new Event() {
            @Override
            public HandlerList getHandlers() {
                return new HandlerList();
            }
        };
    }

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
    void allowedHitsAreGroupedForLongerThanBlocks() {
        assertTrue(WhyMonitor.windowMs(HitCause.ALLOWED_NIGHT) > WhyMonitor.windowMs(HitCause.CLAIM));
        assertEquals(WhyMonitor.windowMs(HitCause.CLAIM), WhyMonitor.windowMs(HitCause.OTHER_PLUGIN));
    }

    @Test
    void aDecisionIsTakenOnceForItsEvent() {
        WhyMonitor why = new WhyMonitor(null);
        Event e = event();
        why.decided(e, HitCause.CLAIM);
        assertEquals(HitCause.CLAIM, why.take(e));
        assertNull(why.take(e));
    }

    @Test
    void nestedEventsKeepTheirOwnDecisions() {
        WhyMonitor why = new WhyMonitor(null);
        Event outer = event(), nested = event();
        why.decided(outer, HitCause.ALLOWED_NIGHT);
        why.decided(nested, HitCause.CLAIM);
        assertEquals(HitCause.CLAIM, why.take(nested));
        assertEquals(HitCause.ALLOWED_NIGHT, why.take(outer));
    }

    @Test
    void anotherEventHasNoDecision() {
        WhyMonitor why = new WhyMonitor(null);
        why.decided(event(), HitCause.ALLOWED_NIGHT);
        assertNull(why.take(event()));
    }
}
