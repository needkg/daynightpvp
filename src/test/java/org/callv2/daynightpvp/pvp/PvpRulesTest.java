package org.callv2.daynightpvp.pvp;

import org.callv2.daynightpvp.pvp.PvpRules.Facts;
import org.callv2.daynightpvp.pvp.PvpRules.Result;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PvpRulesTest {

    /** Everything off, PvP allowed by the world: the plain night hit. */
    private static final Facts NIGHT = new Facts(false, false, false, false, false, false, true, false);

    private static Result with(boolean selfImmune, boolean victimImmune, boolean protectedVictim, boolean bypass,
                               boolean safe, boolean flag, boolean world, boolean claim) {
        return PvpRules.decide(new Facts(selfImmune, victimImmune, protectedVictim, bypass, safe, flag, world, claim));
    }

    @Test
    void plainHitFollowsTheWorldState() {
        assertEquals(Result.ALLOW, PvpRules.decide(NIGHT));
        assertEquals(Result.BLOCK_WORLD, with(false, false, false, false, false, false, false, false));
    }

    @Test
    void immunityBeatsBypass() {
        assertEquals(Result.BLOCK_SELF_IMMUNE, with(true, true, true, true, true, true, true, true));
        assertEquals(Result.BLOCK_VICTIM_IMMUNE, with(false, true, true, true, false, false, true, false));
    }

    @Test
    void protectionBeatsBypassButBypassSkipsTheRest() {
        assertEquals(Result.BLOCK_VICTIM_PROTECTED, with(false, false, true, true, false, false, true, false));
        assertEquals(Result.ALLOW_BYPASS, with(false, false, false, true, true, false, false, true));
    }

    @Test
    void safeZoneBeatsTheDayFlagAndTheWorld() {
        assertEquals(Result.BLOCK_SAFE_ZONE, with(false, false, false, false, true, true, true, false));
    }

    @Test
    void dayFlagBeatsTheWorldStateAndTheClaim() {
        assertEquals(Result.ALLOW_FLAG, with(false, false, false, false, false, true, false, true));
        assertEquals(Result.BLOCK_WORLD, with(false, false, false, false, false, false, false, false));
    }

    @Test
    void claimOnlyBlocksWhenTheWorldAllows() {
        assertEquals(Result.BLOCK_CLAIM, with(false, false, false, false, false, false, true, true));
        assertEquals(Result.BLOCK_WORLD, with(false, false, false, false, false, false, false, true));
    }

    @Test
    void everyBlockHasAMessageAndNoAllowDoes() {
        for (Result r : Result.values()) assertEquals(r.allowed(), r.messageKey() == null);
        assertTrue(Result.ALLOW_FLAG.allowed());
        assertFalse(Result.BLOCK_CLAIM.allowed());
    }
}
