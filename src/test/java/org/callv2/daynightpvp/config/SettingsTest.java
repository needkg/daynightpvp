package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    void sleepSettingsKeepTheMinecraftBehaviour() {
        assertEquals(true, Settings.get("sleep.allowed").def());
        assertEquals(100, Settings.get("sleep.players-needed-percent").def());
        assertEquals(false, Settings.get("sleep.animation.enabled").def());
        assertEquals(10, Settings.get("sleep.animation.seconds").def());
        assertEquals(true, Settings.get("sleep.progress.chat").def());
        assertEquals(false, Settings.get("sleep.progress.action-bar").def());
        Setting percent = Settings.get("sleep.players-needed-percent");
        assertEquals(1L, percent.check(1));
        assertEquals(100L, percent.check(100));
        assertThrows(IllegalArgumentException.class, () -> percent.check(0));
        assertThrows(IllegalArgumentException.class, () -> percent.check(101));
        Setting seconds = Settings.get("sleep.animation.seconds");
        assertEquals(120L, seconds.check(120));
        assertThrows(IllegalArgumentException.class, () -> seconds.check(0));
        assertThrows(IllegalArgumentException.class, () -> seconds.check(121));
        Setting format = Settings.get("sleep.animation.clock-format");
        assertEquals("24h", format.def());
        assertEquals(List.of("24h", "12h"), format.options());
        assertEquals("12h", format.check("12h"));
        assertThrows(IllegalArgumentException.class, () -> format.check("13h"));
        assertTrue(Settings.isSection("sleep"));
        assertTrue(Settings.isSection("sleep.progress"));
    }

    @Test
    void perPlayerKeysAllExist() {
        for (String key : Settings.PER_PLAYER) assertTrue(Settings.get(key) != null, key);
    }

    @Test
    void titleDurationsAreSecondsAsDecimals() {
        for (String part : List.of("fade-in", "stay", "fade-out")) {
            Setting s = Settings.get("notify.title." + part);
            assertNotNull(s, part);
            assertEquals(Setting.Type.DOUBLE, s.type(), part);
            assertEquals(1.0, s.def(), part);
            assertEquals(0.5, s.check("0.5"), part);
            assertThrows(IllegalArgumentException.class, () -> s.check(31));
            assertThrows(IllegalArgumentException.class, () -> s.check(-1));
            assertEquals(30.0, s.check(30), part);
        }
    }

    @Test
    void soundPitchIsBetweenHalfAndTwo() {
        for (String phase : List.of("day", "night")) {
            Setting s = Settings.get("notify.sound." + phase + ".pitch");
            assertNotNull(s, phase);
            assertEquals(Setting.Type.DOUBLE, s.type(), phase);
            assertEquals(1.0, s.def(), phase);
            assertThrows(IllegalArgumentException.class, () -> s.check(0.4));
            assertThrows(IllegalArgumentException.class, () -> s.check(2.1));
            assertEquals(0.5, s.check(0.5), phase);
            assertEquals(2.0, s.check(2), phase);
        }
    }

    @Test
    void worldOnlyKeysExistAndAreNotPerPlayer() {
        for (String key : Settings.WORLD_ONLY) {
            assertNotNull(Settings.get(key), key);
            assertFalse(Settings.PER_PLAYER.contains(key), key);
        }
    }
}
