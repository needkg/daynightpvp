package org.callv2.daynightpvp.notify;

import org.junit.jupiter.api.Test;

import org.callv2.daynightpvp.time.PvpMode;

import java.time.Duration;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class NotifyMathTest {

    private static final List<Integer> MARKS = List.of(60, 30, 10, 5, 4, 3, 2, 1);

    @Test
    void countdownFiresOnTheMarkOnce() {
        assertEquals(OptionalInt.of(30), NotifyMath.countdownDue(Duration.ofMillis(29_500), MARKS, Integer.MAX_VALUE));
        assertEquals(OptionalInt.empty(), NotifyMath.countdownDue(Duration.ofSeconds(30), MARKS, 30));
    }

    @Test
    void countdownIgnoresOtherSeconds() {
        assertEquals(OptionalInt.empty(), NotifyMath.countdownDue(Duration.ofSeconds(45), MARKS, Integer.MAX_VALUE));
        assertEquals(OptionalInt.empty(), NotifyMath.countdownDue(Duration.ZERO, MARKS, Integer.MAX_VALUE));
    }

    @Test
    void ticksRoundSecondsToTwentiethsOfASecond() {
        assertEquals(20, NotifyMath.ticks(1.0));
        assertEquals(10, NotifyMath.ticks(0.5));
        assertEquals(0, NotifyMath.ticks(0));
        assertEquals(1, NotifyMath.ticks(0.04));
        assertEquals(600, NotifyMath.ticks(30));
    }

    @Test
    void clockFormatsAndRoundsUp() {
        assertEquals("00:00", NotifyMath.clock(Duration.ZERO));
        assertEquals("00:01", NotifyMath.clock(Duration.ofMillis(100)));
        assertEquals("09:59", NotifyMath.clock(Duration.ofMillis(598_500)));
        assertEquals("59:59", NotifyMath.clock(Duration.ofSeconds(3599)));
        assertEquals("1:00:00", NotifyMath.clock(Duration.ofHours(1)));
        assertEquals("2:03:04", NotifyMath.clock(Duration.ofSeconds(2 * 3600 + 3 * 60 + 4)));
    }

    @Test
    void phaseAnnouncementsOnlyMakeSenseWhenCombatFollowsTheClock() {
        assertTrue(NotifyMath.announcesPhase(PvpMode.CYCLE));
        assertFalse(NotifyMath.announcesPhase(PvpMode.ALWAYS));
        assertFalse(NotifyMath.announcesPhase(PvpMode.NEVER));
    }
}
