package org.callv2.daynightpvp.config;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** A named set of per-player settings from ranks/&lt;name&gt;.yml, applied to players holding dnp.rank.&lt;name&gt;. */
public record Rank(String name, int priority, Map<String, Object> layer) {

    private static final String PREFIX = "dnp.rank.";
    private static final Comparator<Rank> BEST_FIRST = Comparator.comparingInt(Rank::priority).reversed().thenComparing(Rank::name);

    /** The held rank with the highest priority (ties: alphabetical), or null. {@code has} is Player#hasPermission, so wildcards work. */
    public static Rank pick(Predicate<String> has, Map<String, Rank> ranks) {
        return ranks.values().stream()
                .filter(r -> has.test(permission(r.name())))
                .min(BEST_FIRST)
                .orElse(null);
    }

    /** The permission that gives a player the rank of that name. */
    public static String permission(String rank) {
        return PREFIX + rank;
    }

    /** In the order {@link #pick} prefers them: highest priority first, ties alphabetical. */
    public static List<Rank> ordered(Collection<Rank> ranks) {
        return ranks.stream().sorted(BEST_FIRST).toList();
    }
}
