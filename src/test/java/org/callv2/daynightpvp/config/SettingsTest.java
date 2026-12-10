package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {

    @Test
    void keepKeysHaveTheSpecDefaults() {
        for (String slice : List.of("hotbar", "inventory", "armor", "offhand")) {
            Setting s = Settings.get("pvp.keep." + slice);
            assertNotNull(s, slice);
            assertEquals(Setting.Type.INT, s.type());
            assertEquals(0, s.def());
            assertThrows(IllegalArgumentException.class, () -> s.check(101));
            assertThrows(IllegalArgumentException.class, () -> s.check(-1));
            assertEquals(100L, s.check(100));
        }
        assertEquals(false, Settings.get("pvp.keep.split-stacks").def());
        assertEquals(true, Settings.get("ranks.enabled").def());
        assertNull(Settings.get("pvp.keep-inventory-on-death"));
    }

    @Test
    void perPlayerKeysAllExist() {
        for (String key : Settings.PER_PLAYER) assertTrue(Settings.get(key) != null, key);
    }
}
