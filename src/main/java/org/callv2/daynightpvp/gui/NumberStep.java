package org.callv2.daynightpvp.gui;

import java.math.BigDecimal;

/** Step sizes and clamped arithmetic for the number editor buttons. */
public final class NumberStep {

    private NumberStep() {
    }

    /** Returns {small, large}; fine steps only when a decimal range spans at most 1. */
    public static double[] steps(boolean decimal, Number min, Number max) {
        boolean fine = decimal && min != null && max != null && max.doubleValue() - min.doubleValue() <= 1;
        return fine ? new double[]{0.01, 0.1} : new double[]{1, 10};
    }

    /** Adds delta and clamps to [min, max]; a null bound is open. Returns Long for integers, Double (2 places) for decimals. */
    public static Number add(boolean decimal, Number min, Number max, Number current, double delta) {
        if (!decimal) {
            long value = current.longValue() + Math.round(delta);
            if (min != null) value = Math.max(value, min.longValue());
            if (max != null) value = Math.min(value, max.longValue());
            return value;
        }
        // Rounding each step keeps repeated 0.1 additions from drifting (0.1 + 0.2 != 0.3 in binary).
        double value = Math.round((current.doubleValue() + delta) * 100) / 100.0;
        if (min != null) value = Math.max(value, min.doubleValue());
        if (max != null) value = Math.min(value, max.doubleValue());
        return value;
    }

    /** True when both numbers are the same value as the editor sees it; boxed kinds (Long, Integer, Double) may differ. */
    public static boolean unchanged(boolean decimal, Number a, Number b) {
        return decimal ? a.doubleValue() == b.doubleValue() : a.longValue() == b.longValue();
    }

    public static String format(boolean decimal, Number v) {
        if (!decimal) return Long.toString(v.longValue());
        return BigDecimal.valueOf(v.doubleValue()).stripTrailingZeros().toPlainString();
    }
}
