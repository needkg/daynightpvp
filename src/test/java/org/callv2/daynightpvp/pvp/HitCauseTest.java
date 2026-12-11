package org.callv2.daynightpvp.pvp;

import org.callv2.daynightpvp.pvp.PvpRules.Result;
import org.callv2.daynightpvp.time.PvpMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HitCauseTest {

    @Test
    void worldBlockSplitsByMode() {
        assertEquals(HitCause.WORLD_DAY_ONLY, HitCause.of(Result.BLOCK_WORLD, PvpMode.CYCLE));
        assertEquals(HitCause.WORLD_DISABLED, HitCause.of(Result.BLOCK_WORLD, PvpMode.NEVER));
    }

    @Test
    void eachDnpResultMapsToItsCause() {
        assertEquals(HitCause.SELF_IMMUNE, HitCause.of(Result.BLOCK_SELF_IMMUNE, PvpMode.CYCLE));
        assertEquals(HitCause.TARGET_IMMUNE, HitCause.of(Result.BLOCK_VICTIM_IMMUNE, PvpMode.CYCLE));
        assertEquals(HitCause.TARGET_PROTECTED, HitCause.of(Result.BLOCK_VICTIM_PROTECTED, PvpMode.CYCLE));
        assertEquals(HitCause.CLAIM, HitCause.of(Result.BLOCK_CLAIM, PvpMode.CYCLE));
    }

    @Test
    void allowedResultsMapToTheirCauses() {
        assertEquals(HitCause.ALLOWED_BYPASS, HitCause.of(Result.ALLOW_BYPASS, PvpMode.CYCLE));
        assertEquals(HitCause.ALLOWED_DAY_FLAG, HitCause.of(Result.ALLOW_FLAG, PvpMode.CYCLE));
    }

    @Test
    void plainAllowFollowsTheWorldMode() {
        assertEquals(HitCause.ALLOWED_NIGHT, HitCause.of(Result.ALLOW, PvpMode.CYCLE));
        assertEquals(HitCause.ALLOWED_ALWAYS, HitCause.of(Result.ALLOW, PvpMode.ALWAYS));
    }

    @Test
    void attackerKeyMatchesTheExistingMessages() {
        assertEquals("pvp-blocked.daytime", HitCause.WORLD_DAY_ONLY.attackerKey());
        assertEquals("pvp-blocked.disabled", HitCause.WORLD_DISABLED.attackerKey());
        assertEquals("pvp-blocked.self-immune", HitCause.SELF_IMMUNE.attackerKey());
        assertEquals("pvp-blocked.target-immune", HitCause.TARGET_IMMUNE.attackerKey());
        assertEquals("pvp-blocked.target-protected", HitCause.TARGET_PROTECTED.attackerKey());
        assertEquals("pvp-blocked.claim", HitCause.CLAIM.attackerKey());
        assertNull(HitCause.OTHER_PLUGIN.attackerKey());
        assertNull(HitCause.WORLDGUARD.attackerKey());
    }

    @Test
    void anAllowedHitHasNoMessageForTheAttacker() {
        for (HitCause cause : HitCause.values()) {
            if (cause.allowed()) assertNull(cause.attackerKey(), cause.name());
        }
        assertTrue(HitCause.ALLOWED_BY_OTHER_PLUGIN.allowed());
        assertFalse(HitCause.OTHER_PLUGIN.allowed());
    }

    @Test
    void monitorKeyIsKebabCase() {
        assertEquals("why.cause.target-protected", HitCause.TARGET_PROTECTED.monitorKey());
        assertEquals("why.cause.other-plugin", HitCause.OTHER_PLUGIN.monitorKey());
        assertEquals("why.cause.allowed-by-other-plugin", HitCause.ALLOWED_BY_OTHER_PLUGIN.monitorKey());
    }
}
