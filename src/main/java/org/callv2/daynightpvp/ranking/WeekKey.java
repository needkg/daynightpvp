package org.callv2.daynightpvp.ranking;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/** The period names the ranking stores: ALL, or an ISO week such as 2026-W49. */
public final class WeekKey {

    public static final String ALL = "ALL";

    /** An ISO week as the instants that bound it, so the key can be reused until {@code untilMs}. */
    public record Window(String key, long fromMs, long untilMs) {
        public boolean contains(long nowMs) {
            return nowMs >= fromMs && nowMs < untilMs;
        }
    }

    private WeekKey() {
    }

    /** The ISO week (Monday to Sunday) that the instant falls in, as seen from {@code zone}. */
    public static String of(Instant when, ZoneId zone) {
        ZonedDateTime t = when.atZone(zone);
        // Locale.ROOT: the key is stored and compared as text, so it must not follow the server's digits
        return String.format(Locale.ROOT, "%d-W%02d", t.get(IsoFields.WEEK_BASED_YEAR), t.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
    }

    /** The week that contains the instant, with the moments it starts and ends (midnight of Monday in {@code zone}). */
    public static Window windowOf(Instant when, ZoneId zone) {
        ZonedDateTime t = when.atZone(zone);
        long from = t.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay(zone).toInstant().toEpochMilli();
        long until = t.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atStartOfDay(zone).toInstant().toEpochMilli();
        return new Window(of(when, zone), from, until);
    }
}
