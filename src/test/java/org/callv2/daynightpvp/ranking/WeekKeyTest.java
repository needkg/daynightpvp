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
    void weekNumbersAreZeroPadded() {
        assertEquals("2026-W02", of("2026-01-05T00:00:00Z", UTC));
    }

    @Test
    void allIsItsOwnPeriod() {
        assertEquals("ALL", WeekKey.ALL);
    }
}
