package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TierTest {

    private static Tier tier(String name, int priority) {
        return new Tier(name, priority, Map.of());
    }

    @Test
    void highestPriorityAmongHeldTiersWins() {
        Map<String, Tier> tiers = Map.of("vip", tier("vip", 10), "member", tier("member", 5));
        assertEquals("vip", Tier.pick(Set.of("dnp.tier.member", "dnp.tier.vip")::contains, tiers).name());
    }

    @Test
    void equalPriorityFallsBackToTheNameInAlphabeticalOrder() {
        Map<String, Tier> tiers = Map.of("beta", tier("beta", 7), "alpha", tier("alpha", 7));
        assertEquals("alpha", Tier.pick(Set.of("dnp.tier.beta", "dnp.tier.alpha")::contains, tiers).name());
    }

    @Test
    void noMatchingNodeMeansNoTier() {
        Map<String, Tier> tiers = Map.of("vip", tier("vip", 10));
        assertNull(Tier.pick(Set.of("dnp.status", "dnp.tier.ghost")::contains, tiers));
        assertNull(Tier.pick(Set.of("dnp.tier.vip")::contains, Map.of()));
    }

    @Test
    void aWildcardGrantMatchesEveryTierSoThePriorityDecides() {
        Map<String, Tier> tiers = Map.of("vip", tier("vip", 10), "member", tier("member", 5));
        assertEquals("vip", Tier.pick(node -> node.startsWith("dnp.tier."), tiers).name());
    }

    @Test
    void thePermissionIsTheTierNameAfterThePrefix() {
        assertEquals("dnp.tier.vip", Tier.permission("vip"));
        assertEquals("dnp.tier.vip-plus", Tier.permission("vip-plus"));
    }

    @Test
    void tiersAreListedInTheOrderThePickPrefersThem() {
        List<Tier> ordered = Tier.ordered(List.of(tier("member", 5), tier("beta", 7), tier("vip", 10), tier("alpha", 7)));
        assertEquals(List.of("vip", "alpha", "beta", "member"), ordered.stream().map(Tier::name).toList());
        assertEquals(List.of(), Tier.ordered(List.of()));
    }
}
