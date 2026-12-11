package org.callv2.daynightpvp.command;

import org.callv2.daynightpvp.command.RankingArgs.Remove;
import org.callv2.daynightpvp.command.RankingArgs.Reset;
import org.callv2.daynightpvp.command.RankingArgs.Restore;
import org.callv2.daynightpvp.command.RankingArgs.Stats;
import org.callv2.daynightpvp.command.RankingArgs.Top;
import org.callv2.daynightpvp.command.RankingArgs.Usage;
import org.callv2.daynightpvp.ranking.Period;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankingArgsTest {

    private static String[] a(String... s) {
        return s;
    }

    @Test
    void topDefaultsToTheWeek() {
        assertEquals(new Top(Period.WEEK, null), RankingArgs.top(a()));
        assertEquals(new Top(Period.ALL, null), RankingArgs.top(a("all")));
        assertEquals(new Top(Period.WEEK, "world_nether"), RankingArgs.top(a("world_nether")));
    }

    @Test
    void topAcceptsThePeriodAndTheWorldInEitherOrder() {
        assertEquals(new Top(Period.WEEK, "world_nether"), RankingArgs.top(a("week", "world_nether")));
        assertEquals(new Top(Period.WEEK, "world_nether"), RankingArgs.top(a("world_nether", "week")));
        assertEquals(new Top(Period.ALL, "w"), RankingArgs.top(a("ALL", "w")));
    }

    @Test
    void topRefusesWhatItCannotRead() {
        assertEquals(new Usage(), RankingArgs.top(a("all", "confirm")));
        assertEquals(new Usage(), RankingArgs.top(a("week", "all")));
        assertEquals(new Usage(), RankingArgs.top(a("a", "b")));
        assertEquals(new Usage(), RankingArgs.top(a("week", "w", "extra")));
    }

    @Test
    void statsNeedsExactlyOnePlayer() {
        assertEquals(new Stats("Ana"), RankingArgs.stats(a("Ana")));
        assertEquals(new Usage(), RankingArgs.stats(a()));
        assertEquals(new Usage(), RankingArgs.stats(a("Ana", "Beto")));
    }

    @Test
    void resetNeedsAPeriodAndConfirmsLast() {
        assertEquals(new Reset(Period.WEEK, null, false), RankingArgs.ranking(a("reset", "week")));
        assertEquals(new Reset(Period.ALL, null, true), RankingArgs.ranking(a("reset", "all", "confirm")));
        assertEquals(new Reset(Period.ALL, "world", false), RankingArgs.ranking(a("reset", "all", "world")));
        assertEquals(new Reset(Period.ALL, "world", true), RankingArgs.ranking(a("reset", "all", "world", "confirm")));
    }

    @Test
    void removeAndRestore() {
        assertEquals(new Remove("Ana", false), RankingArgs.ranking(a("remove", "Ana")));
        assertEquals(new Remove("Ana", true), RankingArgs.ranking(a("remove", "Ana", "confirm")));
        assertEquals(new Restore("Ana"), RankingArgs.ranking(a("restore", "Ana")));
    }

    @Test
    void everythingElseIsUsage() {
        assertEquals(new Usage(), RankingArgs.ranking(a()));
        assertEquals(new Usage(), RankingArgs.ranking(a("reset")));
        assertEquals(new Usage(), RankingArgs.ranking(a("reset", "month")));
        assertEquals(new Usage(), RankingArgs.ranking(a("reset", "all", "confirm", "world")));
        assertEquals(new Usage(), RankingArgs.ranking(a("remove")));
        assertEquals(new Usage(), RankingArgs.ranking(a("remove", "confirm")));
        assertEquals(new Usage(), RankingArgs.ranking(a("restore", "Ana", "confirm")));
        assertEquals(new Usage(), RankingArgs.ranking(a("foo", "Ana")));
    }
}
