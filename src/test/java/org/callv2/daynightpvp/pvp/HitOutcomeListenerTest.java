package org.callv2.daynightpvp.pvp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HitOutcomeListenerTest {

    @Test
    void worldGuardDenialIsNamed() {
        assertEquals(HitCause.WORLDGUARD, HitOutcomeListener.externalCause(true, false));
        assertEquals(HitCause.WORLDGUARD, HitOutcomeListener.externalCause(true, true));
    }

    @Test
    void landProtectedByGriefPreventionIsNamed() {
        assertEquals(HitCause.GRIEFPREVENTION, HitOutcomeListener.externalCause(false, true));
    }

    @Test
    void anythingElseIsAnotherPlugin() {
        assertEquals(HitCause.OTHER_PLUGIN, HitOutcomeListener.externalCause(false, false));
    }

    @Test
    void ourOwnBlockWasAlreadyReported() {
        assertNull(HitOutcomeListener.outcome(true, HitCause.CLAIM, () -> true, () -> true));
    }

    @Test
    void aCancelWeDidNotMakeIsExternal() {
        assertEquals(HitCause.OTHER_PLUGIN, HitOutcomeListener.outcome(true, null, () -> false, () -> false));
        // we allowed it and a later plugin cancelled it
        assertEquals(HitCause.WORLDGUARD, HitOutcomeListener.outcome(true, HitCause.ALLOWED_NIGHT, () -> true, () -> false));
        assertEquals(HitCause.GRIEFPREVENTION, HitOutcomeListener.outcome(true, null, () -> false, () -> true));
    }

    @Test
    void aHitStillAllowedKeepsOurReason() {
        assertEquals(HitCause.ALLOWED_BYPASS, HitOutcomeListener.outcome(false, HitCause.ALLOWED_BYPASS, () -> false, () -> false));
    }

    @Test
    void aHitWeBlockedButWentThroughWasAllowedByAnotherPlugin() {
        assertEquals(HitCause.ALLOWED_BY_OTHER_PLUGIN, HitOutcomeListener.outcome(false, HitCause.WORLD_DAY_ONLY, () -> false, () -> false));
    }

    @Test
    void aHitWeNeverSawWasAllowedByAnotherPlugin() {
        // an earlier plugin cancelled it, so this plugin skipped it, and a later one uncancelled it
        assertEquals(HitCause.ALLOWED_BY_OTHER_PLUGIN, HitOutcomeListener.outcome(false, null, () -> false, () -> false));
    }
}
