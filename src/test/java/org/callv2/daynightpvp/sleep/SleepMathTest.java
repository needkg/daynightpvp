package org.callv2.daynightpvp.sleep;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SleepMathTest {

    @Test
    void neededRoundsUp() {
        assertEquals(3, SleepMath.needed(5, 50));
        assertEquals(2, SleepMath.needed(4, 50));
        assertEquals(3, SleepMath.needed(3, 100));
        assertEquals(1, SleepMath.needed(1, 1));
        assertEquals(1, SleepMath.needed(7, 1));
        assertEquals(0, SleepMath.needed(0, 50));
        assertEquals(0, SleepMath.needed(-1, 50));
    }

    @Test
    void enoughNeedsSomeoneEligibleAndSomeoneAsleep() {
        assertFalse(SleepMath.enough(0, 5, 50));
        assertFalse(SleepMath.enough(2, 5, 50));
        assertTrue(SleepMath.enough(3, 5, 50));
        assertTrue(SleepMath.enough(1, 1, 100));
        assertFalse(SleepMath.enough(0, 0, 50));
        assertFalse(SleepMath.enough(1, 0, 50));
        assertTrue(SleepMath.enough(5, 5, 100));
        assertFalse(SleepMath.enough(4, 5, 100));
    }

    @Test
    void aLonePlayerCanAlwaysPassTheNightByDeepSleeping() {
        for (int percent = 1; percent <= 100; percent++) assertTrue(SleepMath.enough(1, 1, percent), "percent " + percent);
    }
}
