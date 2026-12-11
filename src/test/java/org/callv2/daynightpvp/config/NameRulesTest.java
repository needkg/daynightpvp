package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NameRulesTest {

    @Test
    void acceptsOnlyLowercaseSlugs() {
        for (String ok : List.of("vip", "vip_2", "a-b")) {
            assertEquals(NameRules.Result.OK, NameRules.check(ok, List.of()), ok);
        }
        for (String bad : List.of("../x", "a b", "&cvip", "VIP", "", "a".repeat(33))) {
            assertEquals(NameRules.Result.INVALID, NameRules.check(bad, List.of()), bad);
        }
        assertEquals(NameRules.Result.OK, NameRules.check("a".repeat(32), List.of()));
        assertEquals(NameRules.Result.TAKEN, NameRules.check("vip", List.of("Vip")));
    }
}
