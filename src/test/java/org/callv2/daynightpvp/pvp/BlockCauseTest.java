package org.callv2.daynightpvp.pvp;

import org.callv2.daynightpvp.pvp.PvpRules.Result;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BlockCauseTest {

    @Test
    void worldBlockSplitsByMode() {
        assertEquals(BlockCause.WORLD_DAY_ONLY, BlockCause.of(Result.BLOCK_WORLD, "cycle"));
        assertEquals(BlockCause.WORLD_DISABLED, BlockCause.of(Result.BLOCK_WORLD, "never"));
    }

    @Test
    void eachDnpResultMapsToItsCause() {
        assertEquals(BlockCause.SELF_IMMUNE, BlockCause.of(Result.BLOCK_SELF_IMMUNE, "cycle"));
        assertEquals(BlockCause.TARGET_IMMUNE, BlockCause.of(Result.BLOCK_VICTIM_IMMUNE, "cycle"));
        assertEquals(BlockCause.TARGET_PROTECTED, BlockCause.of(Result.BLOCK_VICTIM_PROTECTED, "cycle"));
        assertEquals(BlockCause.CLAIM, BlockCause.of(Result.BLOCK_CLAIM, "cycle"));
    }

    @Test
    void allowedResultIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> BlockCause.of(Result.ALLOW, "cycle"));
        assertThrows(IllegalArgumentException.class, () -> BlockCause.of(Result.ALLOW_BYPASS, "cycle"));
    }

    @Test
    void attackerKeyMatchesTheExistingMessages() {
        assertEquals("pvp-blocked.daytime", BlockCause.WORLD_DAY_ONLY.attackerKey());
        assertEquals("pvp-blocked.disabled", BlockCause.WORLD_DISABLED.attackerKey());
        assertEquals("pvp-blocked.self-immune", BlockCause.SELF_IMMUNE.attackerKey());
        assertEquals("pvp-blocked.target-immune", BlockCause.TARGET_IMMUNE.attackerKey());
        assertEquals("pvp-blocked.target-protected", BlockCause.TARGET_PROTECTED.attackerKey());
        assertEquals("pvp-blocked.claim", BlockCause.CLAIM.attackerKey());
        assertNull(BlockCause.OTHER_PLUGIN.attackerKey());
        assertNull(BlockCause.WORLDGUARD.attackerKey());
    }

    @Test
    void monitorKeyIsKebabCase() {
        assertEquals("why.cause.target-protected", BlockCause.TARGET_PROTECTED.monitorKey());
        assertEquals("why.cause.other-plugin", BlockCause.OTHER_PLUGIN.monitorKey());
    }
}
