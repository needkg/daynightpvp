package org.callv2.daynightpvp.pvp;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeepMathTest {

    @Test
    void keptCountRoundsHalfUp() {
        assertEquals(0, KeepMath.keptCount(0, 100));
        assertEquals(1, KeepMath.keptCount(1, 50));
        assertEquals(2, KeepMath.keptCount(3, 50));
        assertEquals(1, KeepMath.keptCount(4, 25));
        assertEquals(0, KeepMath.keptCount(5, 0));
        assertEquals(5, KeepMath.keptCount(5, 100));
    }

    @Test
    void pickReturnsDistinctIndicesInRange() {
        Set<Integer> kept = KeepMath.pick(5, 40, new Random(1));
        assertEquals(2, kept.size());
        assertTrue(kept.stream().allMatch(i -> i >= 0 && i < 5));
        assertEquals(Set.of(0, 1, 2, 3, 4), KeepMath.pick(5, 100, new Random(1)));
        assertTrue(KeepMath.pick(5, 0, new Random(1)).isEmpty());
        assertTrue(KeepMath.pick(0, 50, new Random(1)).isEmpty());
    }

    @Test
    void keptAmountIsExactWhenThePercentDividesTheStack() {
        assertEquals(48, KeepMath.keptAmount(64, 75, new Random(1)));
        assertEquals(64, KeepMath.keptAmount(64, 100, new Random(1)));
        assertEquals(0, KeepMath.keptAmount(64, 0, new Random(1)));
    }

    @Test
    void keptAmountRollsTheFractionalItem() {
        Random rng = new Random(7);
        int total = 0;
        for (int i = 0; i < 10_000; i++) {
            int kept = KeepMath.keptAmount(3, 50, rng);
            assertTrue(kept == 1 || kept == 2, "kept " + kept);
            total += kept;
        }
        assertTrue(total > 14_500 && total < 15_500, "mean should be 1.5, total " + total);
    }

    @Test
    void aSingleItemIsKeptWithTheGivenChance() {
        Random rng = new Random(11);
        int kept = 0;
        for (int i = 0; i < 10_000; i++) kept += KeepMath.keptAmount(1, 30, rng);
        assertTrue(kept > 2_700 && kept < 3_300, "kept " + kept);
        assertEquals(0, KeepMath.keptAmount(1, 0, rng));
        assertEquals(1, KeepMath.keptAmount(1, 100, rng));
    }

    @Test
    void wholeStacksAreEitherKeptOrLostAndTheCountFollowsThePercent() {
        int[] amounts = {64, 32, 16, 8};
        int[] kept = KeepMath.keptAmounts(amounts, 50, false, new Random(3));
        int stacksKept = 0;
        for (int i = 0; i < amounts.length; i++) {
            assertTrue(kept[i] == 0 || kept[i] == amounts[i], "stack " + i + " kept " + kept[i]);
            if (kept[i] > 0) stacksKept++;
        }
        assertEquals(2, stacksKept);
    }

    @Test
    void splitStacksKeepThePercentOfEachStack() {
        assertEquals(List.of(32, 16), java.util.stream.IntStream.of(KeepMath.keptAmounts(new int[]{64, 32}, 50, true, new Random(3))).boxed().toList());
    }

    @Test
    void zeroPercentKeepsNothingAndFullPercentKeepsEverything() {
        int[] amounts = {64, 1, 7};
        assertEquals(List.of(0, 0, 0), java.util.stream.IntStream.of(KeepMath.keptAmounts(amounts, 0, true, new Random(3))).boxed().toList());
        assertEquals(List.of(64, 1, 7), java.util.stream.IntStream.of(KeepMath.keptAmounts(amounts, 100, false, new Random(3))).boxed().toList());
    }
}
