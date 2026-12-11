package org.callv2.daynightpvp.config;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** A named set of per-player settings from tiers/&lt;name&gt;.yml, applied to players holding dnp.tier.&lt;name&gt;. */
public record Tier(String name, int priority, Map<String, Object> layer) {

    private static final String PREFIX = "dnp.tier.";
    private static final Comparator<Tier> BEST_FIRST = Comparator.comparingInt(Tier::priority).reversed().thenComparing(Tier::name);

    /** The held tier with the highest priority (ties: alphabetical), or null. {@code has} is Player#hasPermission, so wildcards work. */
    public static Tier pick(Predicate<String> has, Map<String, Tier> tiers) {
        return tiers.values().stream()
                .filter(r -> has.test(permission(r.name())))
                .min(BEST_FIRST)
                .orElse(null);
    }

    /** The permission that gives a player the tier of that name. */
    public static String permission(String tier) {
        return PREFIX + tier;
    }

    /** In the order {@link #pick} prefers them: highest priority first, ties alphabetical. */
    public static List<Tier> ordered(Collection<Tier> tiers) {
        return tiers.stream().sorted(BEST_FIRST).toList();
    }
}
