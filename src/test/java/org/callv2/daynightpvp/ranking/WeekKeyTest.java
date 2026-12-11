package org.callv2.daynightpvp.ranking;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WeekKeyTest {

    private static final ZoneId UTC = ZoneId.of("UTC");

    private static String of(String instant, ZoneId zone) {
        return WeekKey.of(Instant.parse(instant), zone);
    }

    @Test
    void isoWeeksRunMondayToSunday() {
        assertEquals("2026-W01", of("2026-01-01T12:00:00Z", UTC));
        assertEquals("2026-W01", of("2025-12-29T00:00:00Z", UTC));
        assertEquals("2026-W49", of("2026-12-06T23:30:00Z", UTC));
    }

    @Test
    void theWeekBasedYearCanDifferFromTheCalendarYear() {
        assertEquals("2026-W53", of("2026-12-31T12:00:00Z", UTC));
        assertEquals("2026-W53", of("2027-01-01T12:00:00Z", UTC));
        assertEquals("2027-W01", of("2027-01-04T00:00:00Z", UTC));
    }

    @Test
    void theTimeZoneDecidesWhereTheWeekEnds() {
        assertEquals("2026-W50", of("2026-12-06T23:30:00Z", ZoneId.of("Asia/Tokyo")));
    }

    @Test
    void theWindowRunsFromMondayMidnightToTheNextOne() {
        WeekKey.Window w = WeekKey.windowOf(Instant.parse("2026-12-09T15:00:00Z"), UTC);
        assertEquals("2026-W50", w.key());
        assertEquals(Instant.parse("2026-12-07T00:00:00Z").toEpochMilli(), w.fromMs());
        assertEquals(Instant.parse("2026-12-14T00:00:00Z").toEpochMilli(), w.untilMs());
        assertEquals(true, w.contains(w.fromMs()));
        assertEquals(false, w.contains(w.untilMs()));
    }

    @Test
    void theWindowFollowsTheZoneAndItsDaylightSavingChanges() {
        ZoneId ny = ZoneId.of("America/New_York");
        WeekKey.Window w = WeekKey.windowOf(Instant.parse("2026-11-03T12:00:00Z"), ny);
        assertEquals(Instant.parse("2026-11-02T05:00:00Z").toEpochMilli(), w.fromMs());
        assertEquals(Instant.parse("2026-11-09T05:00:00Z").toEpochMilli(), w.untilMs());
        // the clocks go back on 2026-11-01, so this week starts at UTC-4 and ends at UTC-5
        WeekKey.Window before =WeekKey.windowOf(Instant.parse("2026-10-29T12:00:00Z"), ny);
        assertEquals(Instant.parse("2026-10-26T04:00:00Z").toEpochMilli(), before.fromMs());
        assertEquals(Instant.parse("2026-11-02T05:00:00Z").toEpochMilli(), before.untilMs());
    }

    @Test
    void weekNumbersAreZeroPadded() {
        assertEquals("2026-W02", of("2026-01-05T00:00:00Z", UTC));
    }

    @Test
    void allIsItsOwnPeriod() {
        assertEquals("ALL", WeekKey.ALL);
    }
}
