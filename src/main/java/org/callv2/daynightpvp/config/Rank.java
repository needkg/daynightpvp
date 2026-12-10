package org.callv2.daynightpvp.config;

import java.util.Comparator;
import java.util.Map;
import java.util.function.Predicate;

/** A named set of per-player settings from ranks/&lt;name&gt;.yml, applied to players holding dnp.rank.&lt;name&gt;. */
public record Rank(String name, int priority, Map<String, Object> layer) {

    private static final String PREFIX = "dnp.rank.";
    private static final Comparator<Rank> BEST_FIRST = Comparator.comparingInt(Rank::priority).reversed().thenComparing(Rank::name);

    /** The held rank with the highest priority (ties: alphabetical), or null. {@code has} is Player#hasPermission, so wildcards work. */
    public static Rank pick(Predicate<String> has, Map<String, Rank> ranks) {
        return ranks.values().stream()
                .filter(r -> has.test(PREFIX + r.name()))
                .min(BEST_FIRST)
                .orElse(null);
    }
}
