package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RankTest {

    private static Rank rank(String name, int priority) {
        return new Rank(name, priority, Map.of());
    }

    @Test
    void highestPriorityAmongHeldRanksWins() {
        Map<String, Rank> ranks = Map.of("vip", rank("vip", 10), "member", rank("member", 5));
        assertEquals("vip", Rank.pick(Set.of("dnp.rank.member", "dnp.rank.vip")::contains, ranks).name());
    }

    @Test
    void equalPriorityFallsBackToTheNameInAlphabeticalOrder() {
        Map<String, Rank> ranks = Map.of("beta", rank("beta", 7), "alpha", rank("alpha", 7));
        assertEquals("alpha", Rank.pick(Set.of("dnp.rank.beta", "dnp.rank.alpha")::contains, ranks).name());
    }

    @Test
    void noMatchingNodeMeansNoRank() {
        Map<String, Rank> ranks = Map.of("vip", rank("vip", 10));
        assertNull(Rank.pick(Set.of("dnp.status", "dnp.rank.ghost")::contains, ranks));
        assertNull(Rank.pick(Set.of("dnp.rank.vip")::contains, Map.of()));
    }

    @Test
    void aWildcardGrantMatchesEveryRankSoThePriorityDecides() {
        Map<String, Rank> ranks = Map.of("vip", rank("vip", 10), "member", rank("member", 5));
        assertEquals("vip", Rank.pick(node -> node.startsWith("dnp.rank."), ranks).name());
    }

    @Test
    void thePermissionIsTheRankNameAfterThePrefix() {
        assertEquals("dnp.rank.vip", Rank.permission("vip"));
        assertEquals("dnp.rank.vip-plus", Rank.permission("vip-plus"));
    }

    @Test
    void ranksAreListedInTheOrderThePickPrefersThem() {
        List<Rank> ordered = Rank.ordered(List.of(rank("member", 5), rank("beta", 7), rank("vip", 10), rank("alpha", 7)));
        assertEquals(List.of("vip", "alpha", "beta", "member"), ordered.stream().map(Rank::name).toList());
        assertEquals(List.of(), Rank.ordered(List.of()));
    }
}
