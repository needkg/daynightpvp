package org.callv2.daynightpvp.ranking;

import java.util.Locale;
import java.util.Optional;

/** The span a leaderboard covers. Commands and placeholders spell it {@code week} or {@code all}. */
public enum Period {
    WEEK, ALL;

    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Case-insensitive; empty when the text is neither word. */
    public static Optional<Period> parse(String text) {
        for (Period p : values()) {
            if (p.word().equalsIgnoreCase(text)) return Optional.of(p);
        }
        return Optional.empty();
    }
}
