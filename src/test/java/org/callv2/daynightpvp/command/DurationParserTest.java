package org.callv2.daynightpvp.command;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DurationParserTest {

    @Test
    void acceptsMinutesHoursAndBoth() {
        assertEquals(Optional.of(Duration.ofMinutes(30)), DurationParser.parse("30m"));
        assertEquals(Optional.of(Duration.ofHours(2)), DurationParser.parse("2h"));
        assertEquals(Optional.of(Duration.ofMinutes(90)), DurationParser.parse("1h30m"));
        assertEquals(Optional.of(Duration.ofHours(1)), DurationParser.parse("1h0m"));
    }

    @Test
    void enforcesOneMinuteMinimumAndSevenDayMaximum() {
        assertEquals(Optional.of(Duration.ofDays(7)), DurationParser.parse("168h"));
        assertEquals(Optional.empty(), DurationParser.parse("169h"));
        assertEquals(Optional.empty(), DurationParser.parse("0m"));
        assertEquals(Optional.of(Duration.ofMinutes(1)), DurationParser.parse("1m"));
    }

    @Test
    void refusesEverythingElse() {
        for (String bad : new String[]{"7d", "90", "1d2h", "", "30M", "30m1h", " 30m", "30 m", "-5m", "1.5h", "h", "99999999999999999999m"}) {
            assertEquals(Optional.empty(), DurationParser.parse(bad), bad);
        }
    }
}
