package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldFilesTest {

    @TempDir
    Path dir;

    private File data() {
        return dir.toFile();
    }

    @Test
    void createdWorldIsReadBackWithItsOverrides() throws IOException {
        WorldFiles.create(data(), "world_nether", "default", Map.of("pvp.mode", "always"));
        ConfigStore.Loaded l = ConfigStore.load(data());
        assertEquals("always", l.worlds().get("world_nether").string("pvp.mode"));
        assertTrue(l.warnings().isEmpty(), l.warnings().toString());
        assertThrows(IOException.class, () -> WorldFiles.create(data(), "world_nether", "default", Map.of()));
    }

    @Test
    void overrideRoundTripAndPruning() throws IOException {
        WorldFiles.create(data(), "world", "default", Map.of());
        WorldFiles.setOverride(data(), "world", "time.night-starts-at", 9000L);
        assertEquals(9000, ConfigStore.load(data()).worlds().get("world").integer("time.night-starts-at"));

        WorldFiles.setOverride(data(), "world", "time.night-starts-at", null);
        File f = WorldFiles.find(data(), "world");
        assertEquals("profile: default", Files.readString(f.toPath()).trim());
        assertEquals(12000, ConfigStore.load(data()).worlds().get("world").integer("time.night-starts-at"));
    }

    @Test
    void removeMovesTheFileOutOfTheManagedSet() throws IOException {
        WorldFiles.create(data(), "world", "default", Map.of());
        File moved = WorldFiles.remove(data(), "world");
        assertTrue(moved.isFile());
        assertEquals(".removed", moved.getParentFile().getName());
        assertFalse(ConfigStore.load(data()).worlds().containsKey("world"));
        assertNull(WorldFiles.find(data(), "world"));
        assertThrows(IOException.class, () -> WorldFiles.remove(data(), "world"));
    }

    @Test
    void findHandlesEncodedNamesAndTheWorldKey() throws IOException {
        WorldFiles.create(data(), "dim/sub", "default", Map.of());
        assertNotNull(WorldFiles.find(data(), "dim/sub"));
        Files.writeString(dir.resolve("worlds/custom.yml"), "world: Other_World\nprofile: default\n");
        assertEquals("custom.yml", WorldFiles.find(data(), "Other_World").getName());
        assertNull(WorldFiles.find(data(), "missing"));
    }
}
