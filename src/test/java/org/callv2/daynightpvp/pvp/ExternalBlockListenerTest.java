package org.callv2.daynightpvp.pvp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExternalBlockListenerTest {

    @Test
    void worldGuardDenialIsNamed() {
        assertEquals(BlockCause.WORLDGUARD, ExternalBlockListener.externalCause(true));
    }

    @Test
    void anythingElseIsAnotherPlugin() {
        assertEquals(BlockCause.OTHER_PLUGIN, ExternalBlockListener.externalCause(false));
    }
}
