package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSettingsTest {

    private static final WorldSettings WORLD = new WorldSettings("w", "default", Map.of(), Map.of("pvp.keep.armor", 20L));

    @Test
    void tierValueBeatsTheWorldValue() {
        Tier vip = new Tier("vip", 10, Map.of("pvp.keep.armor", 50L));
        assertEquals(50, WORLD.integer("pvp.keep.armor", vip));
    }

    @Test
    void withoutATierTheWorldValueApplies() {
        assertEquals(20, WORLD.integer("pvp.keep.armor", null));
    }

    @Test
    void tierCanTurnABooleanOn() {
        assertFalse(WORLD.bool("pvp.keep.split-stacks", null));
        assertTrue(WORLD.bool("pvp.keep.split-stacks", new Tier("vip", 1, Map.of("pvp.keep.split-stacks", true))));
    }

    @Test
    void keysTheTierDoesNotSetFallBackToTheWorld() {
        Tier vip = new Tier("vip", 10, Map.of("pvp.keep.armor", 50L));
        assertEquals(0, WORLD.integer("pvp.keep.hotbar", vip));
    }
}
