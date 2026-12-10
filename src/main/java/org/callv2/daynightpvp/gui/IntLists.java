package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.config.Setting;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** List edits for integer-list settings, which keep their numbers from the largest to the smallest. */
final class IntLists {

    private IntLists() {
    }

    /** The numbers of a stored list value, largest first and without repeats; anything that is not a list is empty. */
    static List<Integer> parse(Object value) {
        if (!(value instanceof List<?> list)) return List.of();
        return sorted(list.stream().filter(Number.class::isInstance).map(o -> ((Number) o).intValue()));
    }

    /** Checks a typed number for the list: the setting's own range first, then whether it is already there. */
    static Checks.Outcome check(Setting list, String text, List<Integer> current) {
        Checks.Outcome outcome = Checks.validateListItem(list, text);
        if (outcome.ok() && current.contains(((Number) outcome.value()).intValue())) {
            return new Checks.Outcome(null, Checks.Rejection.DUPLICATE);
        }
        return outcome;
    }

    /** Adds the number when it is not there yet. */
    static List<Integer> with(List<Integer> list, int value) {
        return sorted(Stream.concat(list.stream(), Stream.of(value)));
    }

    static List<Integer> without(List<Integer> list, int value) {
        return sorted(list.stream().filter(n -> n != value));
    }

    private static List<Integer> sorted(Stream<Integer> numbers) {
        return numbers.distinct().sorted(Comparator.reverseOrder()).toList();
    }
}
