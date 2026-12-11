package org.callv2.daynightpvp.command;

import java.time.Duration;

/** A duration in words, with the unit names of the language in use. */
public final class DurationText {

    /**
     * @param hour         the form after 1 (and 21, 31... when {@code eastSlavic})
     * @param hoursFew     the form after 2 to 4 (and 22 to 24...); used only when {@code eastSlavic}
     * @param eastSlavic   whether the language has three forms (Russian), instead of one for 1 and one for the rest
     */
    public record Units(String hour, String hours, String hoursFew, String minute, String minutes, String minutesFew,
                        String and, boolean eastSlavic) {
    }

    private DurationText() {
    }

    /** Rounds up to the minute, so a few seconds left still read as one minute. */
    public static String format(Duration d, Units u) {
        long total = Math.max(1, (d.toSeconds() + 59) / 60);
        long h = total / 60, m = total % 60;
        String hourPart = h == 0 ? null : h + " " + word(h, u.hour(), u.hoursFew(), u.hours(), u.eastSlavic());
        String minutePart = m == 0 ? null : m + " " + word(m, u.minute(), u.minutesFew(), u.minutes(), u.eastSlavic());
        if (hourPart == null) return minutePart;
        return minutePart == null ? hourPart : hourPart + " " + u.and() + " " + minutePart;
    }

    private static String word(long n, String one, String few, String many, boolean eastSlavic) {
        if (!eastSlavic) return n == 1 ? one : many;
        long lastTwo = n % 100, last = n % 10;
        if (last == 1 && lastTwo != 11) return one;
        return last >= 2 && last <= 4 && (lastTwo < 12 || lastTwo > 14) ? few : many;
    }
}
