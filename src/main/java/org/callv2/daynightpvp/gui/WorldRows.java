package org.callv2.daynightpvp.gui;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Which worlds the menu lists and how: pure name handling, so it is tested without a server. */
final class WorldRows {

    /** One line of the world list; {@code broken} when the world's file cannot be read. */
    record Row(String name, boolean broken) {
    }

    private WorldRows() {
    }

    /** Managed worlds plus the ones with an unreadable file, by name; an unreadable world that kept its last settings is still one row. */
    static List<Row> rows(Collection<String> managed, Collection<String> broken) {
        Set<String> names = new LinkedHashSet<>(managed);
        names.addAll(broken);
        return names.stream()
                .sorted(Comparator.comparing((String n) -> n.toLowerCase(Locale.ROOT)).thenComparing(Comparator.naturalOrder()))
                .map(n -> new Row(n, broken.contains(n)))
                .toList();
    }

    /** Loaded worlds, in server order, that no file manages yet; case is ignored because the configuration treats names that differ only by case as one world. */
    static List<String> addable(Collection<String> loaded, Collection<String> managed, Collection<String> broken) {
        Set<String> taken = lower(managed);
        taken.addAll(lower(broken));
        return loaded.stream().filter(n -> !taken.contains(n.toLowerCase(Locale.ROOT))).toList();
    }

    /** The first world (in server order) that has a clock and is managed, or null: a world without a clock follows it. */
    static String leader(List<String> loadedWithClock, Collection<String> managed) {
        return loadedWithClock.stream().filter(managed::contains).findFirst().orElse(null);
    }

    private static Set<String> lower(Collection<String> names) {
        return names.stream().map(n -> n.toLowerCase(Locale.ROOT)).collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
