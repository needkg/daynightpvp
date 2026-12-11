package org.callv2.daynightpvp.pvp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/** The math for the items kept when a player dies to another player. */
public final class KeepMath {

    private KeepMath() {
    }

    /** How many of {@code stacks} survive at {@code percent}, rounding half up. */
    public static int keptCount(int stacks, int percent) {
        return (stacks * percent + 50) / 100;
    }

    /**
     * Items kept out of one stack of {@code amount} at {@code percent}: the whole part, plus one more item with the
     * fraction as its chance, so the expected value is exactly the percent.
     */
    public static int keptAmount(int amount, int percent, RandomGenerator rng) {
        int exact = amount * percent;
        return exact / 100 + (rng.nextInt(100) < exact % 100 ? 1 : 0);
    }

    /** Items that stay of each stack in {@code amounts}: whole stacks (kept or lost) or, with {@code split}, a share of each. */
    public static int[] keptAmounts(int[] amounts, int percent, boolean split, RandomGenerator rng) {
        int[] kept = new int[amounts.length];
        if (split) {
            for (int i = 0; i < amounts.length; i++) kept[i] = keptAmount(amounts[i], percent, rng);
        } else {
            for (int i : pick(amounts.length, percent, rng)) kept[i] = amounts[i];
        }
        return kept;
    }

    /** Indices in [0, stacks) of the stacks that are kept, chosen at random without repeats. */
    public static Set<Integer> pick(int stacks, int percent, RandomGenerator rng) {
        List<Integer> all = new ArrayList<>(stacks);
        for (int i = 0; i < stacks; i++) all.add(i);
        Collections.shuffle(all, rng);
        return new HashSet<>(all.subList(0, keptCount(stacks, percent)));
    }
}
