package org.callv2.daynightpvp.time;

import org.callv2.daynightpvp.time.PvpOverrides.Mode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PvpOverridesTest {

    @Test
    void setAndGet() {
        PvpOverrides o = new PvpOverrides();
        o.set("w", Mode.ALWAYS, 5000);
        assertEquals(Mode.ALWAYS, o.get("w", 100).orElseThrow().mode());
        assertTrue(o.get("other", 100).isEmpty());
    }

    @Test
    void activeAgreesWithGet() {
        PvpOverrides o = new PvpOverrides();
        o.set("w", Mode.NEVER, 1000);
        o.set("open", Mode.ALWAYS, 0);
        assertEquals(Mode.NEVER, o.active("w", 999));
        assertNull(o.active("w", 1000));
        assertEquals(Mode.ALWAYS, o.active("open", Long.MAX_VALUE));
        assertNull(o.active("other", 0));
    }

    @Test
    void expiredReadsAsAbsent() {
        PvpOverrides o = new PvpOverrides();
        o.set("w", Mode.NEVER, 1000);
        assertTrue(o.get("w", 1000).isEmpty());
        assertTrue(o.get("w", 999).isPresent());
    }

    @Test
    void expireReturnsOnlyEndedWorlds() {
        PvpOverrides o = new PvpOverrides();
        o.set("a", Mode.NEVER, 1000);
        o.set("b", Mode.NEVER, 5000);
        o.set("c", Mode.ALWAYS, 0);
        assertEquals(List.of("a"), o.expire(2000));
        assertTrue(o.expire(2000).isEmpty());
        assertTrue(o.get("b", 2000).isPresent());
    }

    @Test
    void openEndedNeverExpires() {
        PvpOverrides o = new PvpOverrides();
        o.set("w", Mode.ALWAYS, 0);
        assertTrue(o.expire(Long.MAX_VALUE).isEmpty());
        assertTrue(o.get("w", Long.MAX_VALUE).isPresent());
    }

    @Test
    void clearReportsWhetherThereWasOne() {
        PvpOverrides o = new PvpOverrides();
        o.set("w", Mode.NEVER, 0);
        assertTrue(o.clear("w"));
        assertFalse(o.clear("w"));
    }

    @Test
    void retainOnlyDropsOthers() {
        PvpOverrides o = new PvpOverrides();
        o.set("keep", Mode.NEVER, 0);
        o.set("drop", Mode.NEVER, 0);
        o.retainOnly(Set.of("keep"));
        assertTrue(o.get("keep", 0).isPresent());
        assertTrue(o.get("drop", 0).isEmpty());
    }

    @Test
    void remainingMs() {
        PvpOverrides o = new PvpOverrides();
        o.set("timed", Mode.NEVER, 10_000);
        o.set("open", Mode.NEVER, 0);
        assertEquals(4000, o.remainingMs("timed", 6000));
        assertEquals(0, o.remainingMs("open", 6000));
        assertEquals(0, o.remainingMs("none", 6000));
    }
}
