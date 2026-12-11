package org.callv2.daynightpvp.pvp;

import java.util.Collection;

/** The math for the money lost on death. */
public final class LossMath {

    private static final String PREFIX = "dnp.losemoney.";

    private LossMath() {
    }

    /** Whether the node could be a dnp.losemoney.N one; lets a caller skip lowercasing the thousands of others. */
    public static boolean isLossNode(String node) {
        return node.regionMatches(true, 0, PREFIX, 0, PREFIX.length());
    }

    /** Highest N (1-100) among the dnp.losemoney.N nodes; other suffixes (wildcards, junk) are ignored. 0 = none. */
    public static int percent(Collection<String> grantedNodes) {
        int best = 0;
        for (String node : grantedNodes) {
            if (!node.startsWith(PREFIX)) continue;
            try {
                int n = Integer.parseInt(node.substring(PREFIX.length()));
                if (n >= 1 && n <= 100) best = Math.max(best, n);
            } catch (NumberFormatException ignored) {
                // a non-numeric suffix is not a percentage node
            }
        }
        return best;
    }

    /** balance * percent%, rounded to cents, capped by max when max is above 0. Never negative. */
    public static double amount(double balance, int percent, double max) {
        if (balance <= 0 || percent <= 0) return 0;
        double amount = Math.round(balance * percent) / 100.0;
        if (max > 0) amount = Math.min(amount, max);
        return amount;
    }
}
