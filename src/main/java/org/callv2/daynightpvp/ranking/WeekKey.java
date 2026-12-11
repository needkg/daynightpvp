package org.callv2.daynightpvp.ranking;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.IsoFields;

/** The period names the ranking stores: ALL, or an ISO week such as 2026-W49. */
public final class WeekKey {

    public static final String ALL = "ALL";

    private WeekKey() {
    }

    /** The ISO week (Monday to Sunday) that the instant falls in, as seen from {@code zone}. */
    public static String of(Instant when, ZoneId zone) {
        ZonedDateTime t = when.atZone(zone);
        return String.format("%d-W%02d", t.get(IsoFields.WEEK_BASED_YEAR), t.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
    }
}
