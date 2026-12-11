package org.callv2.daynightpvp.time;

import org.callv2.daynightpvp.api.PvpPhase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PhaseMathTest {

    @Test
    void progressRunsFromZeroToOneInEachPhase() {
        assertEquals(0.0, PhaseMath.progress(0, 12000), 1e-9);
        assertEquals(0.5, PhaseMath.progress(6000, 12000), 1e-9);
        assertEquals(0.0, PhaseMath.progress(12000, 12000), 1e-9);
        assertEquals(0.5, PhaseMath.progress(18000, 12000), 1e-9);
    }

    @Test
    void phaseSwitchesAtDayEnd() {
        assertEquals(PvpPhase.DAY, PhaseMath.phase(0, 12000));
        assertEquals(PvpPhase.DAY, PhaseMath.phase(11999, 12000));
        assertEquals(PvpPhase.NIGHT, PhaseMath.phase(12000, 12000));
        assertEquals(PvpPhase.NIGHT, PhaseMath.phase(23999, 12000));
        assertEquals(PvpPhase.DAY, PhaseMath.phase(24000, 12000)); // full-time style values wrap
    }

    @Test
    void ticksToDawnIsTheDistanceToTheNextZero() {
        assertEquals(12000, PhaseMath.ticksToDawn(12000));
        assertEquals(1, PhaseMath.ticksToDawn(23999));
        assertEquals(24000, PhaseMath.ticksToDawn(0));
        assertEquals(18000, PhaseMath.ticksToDawn(30000));
        assertEquals(1, PhaseMath.ticksToDawn(-1));
    }

    @Test
    void animationRateSpreadsTheTicksOverTheSeconds() {
        assertEquals(60.0, PhaseMath.animationRate(12000, 10), 1e-9);
        assertEquals(0.05, PhaseMath.animationRate(1, 1), 1e-9);
    }

    @Test
    void clockStepCarriesTheFraction() {
        PhaseMath.Step half = PhaseMath.clockStep(0.0, 0.5, 100);
        assertEquals(0, half.advance());
        assertEquals(0.5, half.carry(), 1e-9);
        PhaseMath.Step whole = PhaseMath.clockStep(0.5, 0.5, 100);
        assertEquals(1, whole.advance());
        assertEquals(0.0, whole.carry(), 1e-9);
        assertEquals(2, PhaseMath.clockStep(0.0, 3.7, 2).advance());
    }

    @Test
    void clockStepDropsWhatTheCapLeftOut() {
        PhaseMath.Step capped = PhaseMath.clockStep(0.0, 3.7, 2);
        assertEquals(2, capped.advance());
        assertEquals(0.0, capped.carry(), 1e-9);
        PhaseMath.Step free = PhaseMath.clockStep(0.0, 3.7, Long.MAX_VALUE);
        assertEquals(3, free.advance());
        assertEquals(0.7, free.carry(), 1e-9);
    }

    @Test
    void animationEndsExactlyAtDawnWithoutOvershoot() {
        for (long[] c : new long[][] {{12000, 10}, {10001, 7}, {1, 1}}) {
            long left = c[0];
            int seconds = (int) c[1];
            double rate = PhaseMath.animationRate(left, seconds);
            double carry = 0;
            long total = 0;
            int steps = 0;
            while (left > 0) {
                PhaseMath.Step s = PhaseMath.clockStep(carry, rate, left);
                carry = s.carry();
                left -= s.advance();
                total += s.advance();
                steps++;
                assertTrue(steps <= seconds * 20 + 1, "stalled at " + c[0] + " ticks over " + seconds + " seconds");
            }
            assertEquals(c[0], total);
        }
    }

    @Test
    void ticksToBoundaryWrapsAtMidnight() {
        assertEquals(12000, PhaseMath.ticksToBoundary(0, 12000));
        assertEquals(1, PhaseMath.ticksToBoundary(11999, 12000));
        assertEquals(12000, PhaseMath.ticksToBoundary(12000, 12000));
        assertEquals(1, PhaseMath.ticksToBoundary(23999, 12000));
        assertEquals(12000, PhaseMath.ticksToBoundary(6000, 18000)); // late day end
    }

    @Test
    void vanillaAndCustomRates() {
        assertEquals(1.0, PhaseMath.rate(PvpPhase.DAY, 12000, false, 600, 600, true));
        assertEquals(0.0, PhaseMath.rate(PvpPhase.DAY, 12000, false, 600, 600, false));
        // 12000 ticks over 600 s (12000 server ticks) is 1 per tick; a 300 s night is twice as fast
        assertEquals(1.0, PhaseMath.rate(PvpPhase.DAY, 12000, true, 600, 300, true));
        assertEquals(2.0, PhaseMath.rate(PvpPhase.NIGHT, 12000, true, 600, 300, true));
        // a day that ends at 6000 stretched over 600 s is slower than vanilla
        assertEquals(0.5, PhaseMath.rate(PvpPhase.DAY, 6000, true, 600, 600, true));
    }

    @Test
    void naturalAdvanceVersusJump() {
        assertTrue(PhaseMath.isNatural(20, 20, 1, 1));
        assertFalse(PhaseMath.isNatural(12000, 20, 1, 1)); // /time set night
        assertTrue(PhaseMath.isNatural(35, 20, 1, 2));      // crossed into a faster phase
        assertFalse(PhaseMath.isNatural(500, 20, 0, 0));    // paused clock cannot move on its own
    }

    @Test
    void modes() {
        assertTrue(PhaseMath.allowed(PvpMode.ALWAYS, PvpPhase.DAY));
        assertFalse(PhaseMath.allowed(PvpMode.NEVER, PvpPhase.NIGHT));
        assertFalse(PhaseMath.allowed(PvpMode.CYCLE, PvpPhase.DAY));
        assertTrue(PhaseMath.allowed(PvpMode.CYCLE, PvpPhase.NIGHT));
        assertEquals(PvpMode.NEVER, PvpMode.of("never"));
        assertEquals("cycle", PvpMode.CYCLE.word());
    }

    private static Map<String, String> leaders(Map<String, String> follow, Map<String, Boolean> clock, List<String> warnings) {
        return PhaseMath.resolveLeaders(follow, clock, warnings);
    }

    @Test
    void clockWorldLeadsItselfAndNetherFollowsIt() {
        List<String> w = new ArrayList<>();
        Map<String, String> l = leaders(
                Map.of("world", "", "nether", "world"),
                Map.of("world", true, "nether", false), w);
        assertEquals("world", l.get("world"));
        assertEquals("world", l.get("nether"));
        assertTrue(w.isEmpty());
    }

    @Test
    void chainsResolveToTheRoot() {
        Map<String, String> l = leaders(
                Map.of("a", "", "b", "a", "c", "b"),
                Map.of("a", true, "b", true, "c", false), new ArrayList<>());
        assertEquals("a", l.get("c"));
    }

    @Test
    void clocklessWorldWithoutFollowIsStaticWithWarning() {
        List<String> w = new ArrayList<>();
        Map<String, String> l = leaders(Map.of("nether", ""), Map.of("nether", false), w);
        assertFalse(l.containsKey("nether"));
        assertEquals(1, w.size());
    }

    @Test
    void loopsAndUnmanagedTargetsAreStaticWithWarning() {
        List<String> w = new ArrayList<>();
        Map<String, String> l = leaders(
                Map.of("a", "b", "b", "a", "c", "ghost"),
                Map.of("a", true, "b", true, "c", true), w);
        assertTrue(l.isEmpty());
        assertEquals(3, w.size());
    }

    @Test
    void unloadedTargetWaitsSilently() {
        List<String> w = new ArrayList<>();
        Map<String, String> l = leaders(
                Map.of("nether", "world", "world", ""),
                Map.of("nether", false), w); // world is managed but not loaded yet
        assertTrue(l.isEmpty());
        assertTrue(w.isEmpty());
    }

    @Test
    void unloadedWorldsAreSkipped() {
        assertTrue(leaders(Map.of("world", ""), Map.of(), new ArrayList<>()).isEmpty());
    }
}
