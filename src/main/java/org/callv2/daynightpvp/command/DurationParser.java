package org.callv2.daynightpvp.command;

import java.time.Duration;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads durations such as 30m, 2h and 1h30m, from one minute to seven days. */
public final class DurationParser {

    private static final Pattern FORMAT = Pattern.compile("(?:(\\d{1,5})h)?(?:(\\d{1,5})m)?");
    private static final Duration MIN = Duration.ofMinutes(1);
    private static final Duration MAX = Duration.ofDays(7);

    private DurationParser() {
    }

    public static Optional<Duration> parse(String text) {
        Matcher m = FORMAT.matcher(text);
        if (text.isEmpty() || !m.matches()) return Optional.empty();
        long hours = m.group(1) == null ? 0 : Long.parseLong(m.group(1));
        long minutes = m.group(2) == null ? 0 : Long.parseLong(m.group(2));
        Duration d = Duration.ofHours(hours).plusMinutes(minutes);
        return d.compareTo(MIN) < 0 || d.compareTo(MAX) > 0 ? Optional.empty() : Optional.of(d);
    }
}
