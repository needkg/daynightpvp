package org.callv2.daynightpvp.command;

import org.callv2.daynightpvp.command.DurationText.Units;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DurationTextTest {

    private static final Units EN = new Units("hour", "hours", "minute", "minutes", "and");
    private static final Units PT = new Units("hora", "horas", "minuto", "minutos", "e");

    @Test
    void english() {
        assertEquals("1 hour and 30 minutes", DurationText.format(Duration.ofMinutes(90), EN));
        assertEquals("2 hours", DurationText.format(Duration.ofMinutes(120), EN));
        assertEquals("1 minute", DurationText.format(Duration.ofMinutes(1), EN));
        assertEquals("45 minutes", DurationText.format(Duration.ofMinutes(45), EN));
    }

    @Test
    void portuguese() {
        assertEquals("1 hora e 30 minutos", DurationText.format(Duration.ofMinutes(90), PT));
        assertEquals("2 horas", DurationText.format(Duration.ofMinutes(120), PT));
        assertEquals("1 minuto", DurationText.format(Duration.ofMinutes(1), PT));
    }

    @Test
    void roundsUpToTheMinute() {
        assertEquals("1 minute", DurationText.format(Duration.ofSeconds(1), EN));
        assertEquals("2 minutes", DurationText.format(Duration.ofSeconds(61), EN));
    }
}
