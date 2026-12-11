package org.callv2.daynightpvp.command;

import org.callv2.daynightpvp.command.DurationText.Units;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DurationTextTest {

    private static final Units EN = new Units("hour", "hours", "hours", "minute", "minutes", "minutes", "and", false);
    private static final Units PT = new Units("hora", "horas", "horas", "minuto", "minutos", "minutos", "e", false);
    private static final Units RU = new Units("час", "часов", "часа", "минута", "минут", "минуты", "и", true);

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
    void englishDoesNotUseTheSingularForTwentyOne() {
        assertEquals("21 hours", DurationText.format(Duration.ofHours(21), EN));
        assertEquals("1 hour and 21 minutes", DurationText.format(Duration.ofMinutes(81), EN));
    }

    @Test
    void russianHasThreeFormsForHours() {
        assertEquals("1 час", DurationText.format(Duration.ofHours(1), RU));
        assertEquals("2 часа", DurationText.format(Duration.ofHours(2), RU));
        assertEquals("4 часа", DurationText.format(Duration.ofHours(4), RU));
        assertEquals("5 часов", DurationText.format(Duration.ofHours(5), RU));
        assertEquals("11 часов", DurationText.format(Duration.ofHours(11), RU));
        assertEquals("12 часов", DurationText.format(Duration.ofHours(12), RU));
        assertEquals("21 час", DurationText.format(Duration.ofHours(21), RU));
        assertEquals("22 часа", DurationText.format(Duration.ofHours(22), RU));
        assertEquals("168 часов", DurationText.format(Duration.ofDays(7), RU));
    }

    @Test
    void russianHasThreeFormsForMinutes() {
        assertEquals("1 минута", DurationText.format(Duration.ofMinutes(1), RU));
        assertEquals("3 минуты", DurationText.format(Duration.ofMinutes(3), RU));
        assertEquals("11 минут", DurationText.format(Duration.ofMinutes(11), RU));
        assertEquals("45 минут", DurationText.format(Duration.ofMinutes(45), RU));
        assertEquals("1 час и 21 минута", DurationText.format(Duration.ofMinutes(81), RU));
        assertEquals("2 часа и 30 минут", DurationText.format(Duration.ofMinutes(150), RU));
    }

    @Test
    void roundsUpToTheMinute() {
        assertEquals("1 minute", DurationText.format(Duration.ofSeconds(1), EN));
        assertEquals("2 minutes", DurationText.format(Duration.ofSeconds(61), EN));
    }
}
