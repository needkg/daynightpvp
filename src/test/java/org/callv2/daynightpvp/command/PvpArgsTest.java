package org.callv2.daynightpvp.command;

import org.callv2.daynightpvp.command.PvpArgs.BadDuration;
import org.callv2.daynightpvp.command.PvpArgs.Clear;
import org.callv2.daynightpvp.command.PvpArgs.Set;
import org.callv2.daynightpvp.command.PvpArgs.Reason;
import org.callv2.daynightpvp.command.PvpArgs.Usage;
import org.callv2.daynightpvp.time.PvpOverrides.Mode;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PvpArgsTest {

    private static String[] a(String... s) {
        return s;
    }

    @Test
    void forcesAModeForAWorld() {
        assertEquals(new Set("world", Mode.ALWAYS, null), PvpArgs.parse(a("pvp", "world", "always")));
        assertEquals(new Set("world", Mode.NEVER, Duration.ofMinutes(90)), PvpArgs.parse(a("pvp", "world", "NEVER", "1h30m")));
    }

    @Test
    void autoClears() {
        assertEquals(new Clear("world_nether"), PvpArgs.parse(a("pvp", "world_nether", "auto")));
    }

    @Test
    void autoWithADurationIsAUsageError() {
        assertEquals(new Usage(Reason.AUTO_HAS_NO_TIME, "world"), PvpArgs.parse(a("pvp", "world", "auto", "30m")));
    }

    @Test
    void anInvalidDurationIsReportedAsSuch() {
        assertEquals(new BadDuration(), PvpArgs.parse(a("pvp", "world", "always", "0m")));
        assertEquals(new BadDuration(), PvpArgs.parse(a("pvp", "world", "never", "5xyz")));
    }

    @Test
    void aMissingOrUnknownStateAsksForOneAndKeepsTheWorld() {
        assertEquals(new Usage(Reason.NEEDS_STATE, "world"), PvpArgs.parse(a("pvp", "world")));
        assertEquals(new Usage(Reason.NEEDS_STATE, "world"), PvpArgs.parse(a("pvp", "world", "sometimes")));
    }

    @Test
    void aMissingWorldOrTooManyWordsShowsTheWholeCommand() {
        assertEquals(new Usage(Reason.OVERVIEW, null), PvpArgs.parse(a("pvp")));
        assertEquals(new Usage(Reason.OVERVIEW, null), PvpArgs.parse(a("pvp", "world", "always", "30m", "extra")));
    }
}
