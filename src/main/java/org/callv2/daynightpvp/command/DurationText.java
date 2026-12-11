package org.callv2.daynightpvp.command;

import java.time.Duration;

/** A duration in words, with the unit names of the language in use. */
public final class DurationText {

    public record Units(String hour, String hours, String minute, String minutes, String and) {
    }

    private DurationText() {
    }

    /** Rounds up to the minute, so a few seconds left still read as one minute. */
    public static String format(Duration d, Units u) {
        long total = Math.max(1, (d.toSeconds() + 59) / 60);
        long h = total / 60, m = total % 60;
        String hourPart = h == 0 ? null : h + " " + (h == 1 ? u.hour() : u.hours());
        String minutePart = m == 0 ? null : m + " " + (m == 1 ? u.minute() : u.minutes());
        if (hourPart == null) return minutePart;
        return minutePart == null ? hourPart : hourPart + " " + u.and() + " " + minutePart;
    }
}
