package org.callv2.daynightpvp.command;

import org.callv2.daynightpvp.command.RankingArgs.Remove;
import org.callv2.daynightpvp.command.RankingArgs.Reset;
import org.callv2.daynightpvp.command.RankingArgs.Restore;
import org.callv2.daynightpvp.command.RankingArgs.Stats;
import org.callv2.daynightpvp.command.RankingArgs.Top;
import org.callv2.daynightpvp.command.RankingArgs.Topic;
import org.callv2.daynightpvp.command.RankingArgs.Usage;
import org.callv2.daynightpvp.ranking.Period;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankingArgsTest {

    private static final Predicate<String> WORLDS = Set.of("world", "world_nether", "w")::contains;

    private static String[] a(String... s) {
        return s;
    }

    @Test
    void topDefaultsToTheWeek() {
        assertEquals(new Top(Period.WEEK, null), RankingArgs.top(a(), WORLDS));
        assertEquals(new Top(Period.ALL, null), RankingArgs.top(a("all"), WORLDS));
        assertEquals(new Top(Period.WEEK, "world_nether"), RankingArgs.top(a("world_nether"), WORLDS));
    }

    @Test
    void topAcceptsThePeriodAndTheWorldInEitherOrder() {
        assertEquals(new Top(Period.WEEK, "world_nether"), RankingArgs.top(a("week", "world_nether"), WORLDS));
        assertEquals(new Top(Period.WEEK, "world_nether"), RankingArgs.top(a("world_nether", "week"), WORLDS));
        assertEquals(new Top(Period.ALL, "w"), RankingArgs.top(a("ALL", "w"), WORLDS));
    }

    @Test
    void topRefusesWhatItCannotRead() {
        assertEquals(new Usage(Topic.TOP), RankingArgs.top(a("all", "confirm"), WORLDS));
        assertEquals(new Usage(Topic.TOP), RankingArgs.top(a("week", "all"), WORLDS));
        assertEquals(new Usage(Topic.TOP), RankingArgs.top(a("a", "b"), WORLDS));
        assertEquals(new Usage(Topic.TOP), RankingArgs.top(a("week", "w", "extra"), WORLDS));
    }

    @Test
    void aLoneWordThatIsNotAPeriodOrAWorldIsAPlayer() {
        assertEquals(new Stats("Ana"), RankingArgs.top(a("Ana"), WORLDS));
        assertEquals(new Top(Period.WEEK, "world"), RankingArgs.top(a("world"), WORLDS));
        assertEquals(new Top(Period.ALL, null), RankingArgs.top(a("all"), WORLDS));
        assertEquals(new Usage(Topic.TOP), RankingArgs.top(a("confirm"), WORLDS));
    }

    @Test
    void aPlayerCannotBeCombinedWithAPeriodOrAWorld() {
        assertEquals(new Usage(Topic.TOP), RankingArgs.top(a("Ana", "Beto"), WORLDS));
        assertEquals(new Usage(Topic.TOP), RankingArgs.top(a("week", "w", "Ana"), WORLDS));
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
        assertEquals(new Usage(Topic.OVERVIEW), RankingArgs.ranking(a()));
        assertEquals(new Usage(Topic.OVERVIEW), RankingArgs.ranking(a("foo", "Ana")));
    }

    @Test
    void eachSubcommandAsksForItsOwnArguments() {
        assertEquals(new Usage(Topic.RESET), RankingArgs.ranking(a("reset")));
        assertEquals(new Usage(Topic.RESET), RankingArgs.ranking(a("reset", "month")));
        assertEquals(new Usage(Topic.RESET), RankingArgs.ranking(a("reset", "all", "confirm", "world")));
        assertEquals(new Usage(Topic.REMOVE), RankingArgs.ranking(a("remove")));
        assertEquals(new Usage(Topic.REMOVE), RankingArgs.ranking(a("remove", "confirm")));
        assertEquals(new Usage(Topic.REMOVE), RankingArgs.ranking(a("remove", "Ana", "extra")));
        assertEquals(new Usage(Topic.RESTORE), RankingArgs.ranking(a("restore")));
        assertEquals(new Usage(Topic.RESTORE), RankingArgs.ranking(a("restore", "Ana", "confirm")));
    }

    @Test
    void confirmCommandForResetWithoutWorld() {
        assertEquals("/dnp ranking reset week confirm", RankingArgs.confirmCommand(new Reset(Period.WEEK, null, false)));
    }

    @Test
    void confirmCommandForResetWithWorld() {
        assertEquals("/dnp ranking reset all world_nether confirm",
                RankingArgs.confirmCommand(new Reset(Period.ALL, "world_nether", false)));
    }

    @Test
    void confirmCommandForRemove() {
        assertEquals("/dnp ranking remove Steve confirm", RankingArgs.confirmCommand(new Remove("Steve", false)));
    }

    @Test
    void confirmCommandsParseBackAsConfirmed() {
        for (Period period : Period.values()) {
            for (String world : new String[]{null, "w"}) {
                String[] tokens = tokens(RankingArgs.confirmCommand(new Reset(period, world, false)));
                assertEquals(new Reset(period, world, true), RankingArgs.ranking(tokens));
            }
        }
        assertEquals(new Remove("Steve", true), RankingArgs.ranking(tokens(RankingArgs.confirmCommand(new Remove("Steve", false)))));
    }

    private static String[] tokens(String command) {
        return command.substring("/dnp ranking ".length()).split(" ");
    }
}
