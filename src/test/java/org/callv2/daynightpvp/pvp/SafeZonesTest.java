package org.callv2.daynightpvp.pvp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SafeZonesTest {

    @Test
    void parseOrdersCornersAndTrimsSpaces() {
        var box = SafeZones.parse("10, 70, -5, -10, 60, 5").orElseThrow();
        assertEquals(new SafeZones.Box(-10, 60, -5, 10, 70, 5), box);
    }

    @Test
    void parseRejectsAnythingButSixIntegers() {
        assertTrue(SafeZones.parse("1,2,3,4,5").isEmpty());
        assertTrue(SafeZones.parse("1,2,3,4,5,6,7").isEmpty());
        assertTrue(SafeZones.parse("1,2,3,4,5,x").isEmpty());
        assertTrue(SafeZones.parse("").isEmpty());
        assertTrue(SafeZones.parse("1.5,2,3,4,5,6").isEmpty());
    }

    @Test
    void boxIsInclusiveOnEveryFace() {
        var box = SafeZones.parse("0,0,0,10,10,10").orElseThrow();
        assertTrue(box.contains(0, 0, 0));
        assertTrue(box.contains(10, 10, 10));
        assertFalse(box.contains(11, 5, 5));
        assertFalse(box.contains(5, -1, 5));
        assertFalse(box.contains(5, 5, 11));
    }

    @Test
    void radiusIsHorizontalAndOffAtZero() {
        assertTrue(SafeZones.inRadius(0, 0, 10, 6, 8));
        assertFalse(SafeZones.inRadius(0, 0, 10, 7, 8));
        assertFalse(SafeZones.inRadius(0, 0, 0, 0, 0));
        assertTrue(SafeZones.inRadius(100, -100, 5, 103, -104));
        assertTrue(SafeZones.inRadius(0, 0, 30_000_000, 29_999_999, 0));
    }
}
