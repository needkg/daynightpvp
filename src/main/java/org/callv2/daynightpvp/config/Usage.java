package org.callv2.daynightpvp.config;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Which worlds use a profile, for the "in use by" lines of the menu. */
public final class Usage {

    private Usage() {
    }

    public static List<String> worldsUsing(Collection<WorldSettings> worlds, String profile) {
        return worlds.stream().filter(w -> w.profile().equals(profile)).map(WorldSettings::world).sorted().toList();
    }

    /** How many worlds would see a change to {@code key} in the profile: the ones that use it and do not set the key themselves. */
    public static int affected(Collection<WorldSettings> worlds, String profile, String key) {
        return (int) worlds.stream().filter(w -> w.profile().equals(profile) && w.source(key) != WorldSettings.Source.WORLD).count();
    }

    /** Profile names for the menu's lists: the default first, then the others by name. */
    public static List<String> ordered(Collection<String> profiles) {
        return profiles.stream()
                .sorted(Comparator.comparing((String p) -> !p.equals(ConfigStore.DEFAULT_PROFILE))
                        .thenComparing(p -> p.toLowerCase(Locale.ROOT)).thenComparing(Comparator.naturalOrder()))
                .toList();
    }

    /** The first {@code max} names; the caller computes "and N more" from {@code names.size() - max}. */
    public static List<String> limit(List<String> names, int max) {
        return names.subList(0, Math.min(max, names.size()));
    }
}
