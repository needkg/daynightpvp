package org.callv2.daynightpvp;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BannerTest {

    private static final Pattern CODES = Pattern.compile("§.");

    private static List<String> lines(List<String> authors) {
        return Banner.lines("2.0.0", authors, "Paper 26.1.2", "25");
    }

    private static String plain(String line) {
        return CODES.matcher(line).replaceAll("");
    }

    @Test
    void theLogoSpellsDnpInFiveRows() {
        List<String> rows = lines(List.of("needkg")).subList(1, 6).stream().map(BannerTest::plain).toList();
        assertEquals(List.of(
                "    ____   _   _  ____  ",
                "   |  _ \\ | \\ | ||  _ \\ ",
                "   | | | ||  \\| || |_) |",
                "   | |_| || |\\  ||  __/ ",
                "   |____/ |_| \\_||_|    "), rows);
    }

    @Test
    void theInfoLinesCarryTheVersionTheAuthorsAndThePlatform() {
        List<String> all = lines(List.of("ana", "beto")).stream().map(BannerTest::plain).toList();
        assertTrue(all.contains("   DayNightPvP v2.0.0"));
        assertTrue(all.contains("   by ana, beto"));
        assertTrue(all.contains("   Running on Paper 26.1.2 with Java 25"));
    }

    @Test
    void theAuthorLineIsLeftOutWhenThereAreNoAuthors() {
        assertTrue(lines(List.of()).stream().map(BannerTest::plain).noneMatch(l -> l.contains("by ")));
    }

    @Test
    void everyLineIsPlainAsciiOnceTheColorCodesAreRemoved() {
        for (String line : lines(List.of("needkg"))) {
            assertTrue(plain(line).chars().allMatch(c -> c < 128), line);
            assertTrue(!line.contains("&"), "an '&' code was left unconverted: " + line);
        }
    }
}
