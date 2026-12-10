package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldSetupTest {

    @Test
    void clocklessWorldFollowsTheLeaderOrIsAlwaysOn() {
        assertEquals(Map.of(), WorldSetup.overrides(true, null));
        assertEquals(Map.of(), WorldSetup.overrides(true, "world"));
        assertEquals(Map.of("time.follow-world", "world"), WorldSetup.overrides(false, "world"));
        assertEquals(Map.of("pvp.mode", "always"), WorldSetup.overrides(false, null));
    }
}
