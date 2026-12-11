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
    void aWorldWithASlashInItsNameCanBeAddedAndRemovedEvenWhenItsFileIsBroken() throws IOException {
        WorldFiles.create(data(), "dim/sub", "default", Map.of());
        Files.writeString(dir.resolve("worlds/dim%2Fsub.yml"), "pvp: [unclosed\n");
        assertTrue(ConfigStore.load(data()).brokenWorlds().contains("dim/sub"));
        assertEquals(".removed", WorldFiles.remove(data(), "dim/sub").getParentFile().getName());
        assertTrue(ConfigStore.load(data()).brokenWorlds().isEmpty());
    }

    @Test
    void ownProfileIsWhatTheFileSaysEvenWhenTheLoaderFallsBackToDefault() throws IOException {
        Files.createDirectories(dir.resolve("worlds"));
        Files.writeString(dir.resolve("worlds/typo.yml"), "profile: defualt\n");
        Files.writeString(dir.resolve("worlds/none.yml"), "pvp:\n  mode: always\n");
        WorldFiles.create(data(), "dim/sub", "extra", Map.of());
        assertEquals("defualt", WorldFiles.ownProfile(data(), "typo"));
        assertEquals("default", ConfigStore.load(data()).worlds().get("typo").profile());
        assertNull(WorldFiles.ownProfile(data(), "none"));
        assertEquals("extra", WorldFiles.ownProfile(data(), "dim/sub"));
        assertNull(WorldFiles.ownProfile(data(), "missing"));
        Files.writeString(dir.resolve("worlds/dim%2Fsub.yml"), "profile: [unclosed\n");
        assertNull(WorldFiles.ownProfile(data(), "dim/sub"));
    }

    @Test
    void pickingDefaultRewritesAMisspelledProfile() throws IOException {
        Files.createDirectories(dir.resolve("worlds"));
        Files.writeString(dir.resolve("worlds/typo.yml"), "profile: defualt\n");
        WorldFiles.setProfile(data(), "typo", "default");
        assertEquals("default", WorldFiles.ownProfile(data(), "typo"));
    }

    @Test
    void aFileDeletedByHandLeavesNoFileAndNoWorldAfterTheNextLoad() throws IOException {
        WorldFiles.create(data(), "dim/sub", "default", Map.of());
        Files.writeString(dir.resolve("worlds/dim%2Fsub.yml"), "pvp: [unclosed\n");
        ConfigStore.Loaded before = ConfigStore.load(data());
        assertTrue(before.brokenWorlds().contains("dim/sub"));
        assertTrue(Files.deleteIfExists(dir.resolve("worlds/dim%2Fsub.yml")));
        assertNull(WorldFiles.find(data(), "dim/sub"));
        ConfigStore.Loaded after = ConfigStore.load(data(), before);
        assertFalse(after.worlds().containsKey("dim/sub"));
        assertTrue(after.brokenWorlds().isEmpty());
        assertThrows(IOException.class, () -> WorldFiles.remove(data(), "dim/sub"));
    }

    @Test
    void setProfileRewritesOnlyTheProfileKey() throws IOException {
        WorldFiles.create(data(), "dim/sub", "default", Map.of("pvp.mode", "always"));
        ConfigFiles.createProfile(data(), "extra");
        WorldFiles.setProfile(data(), "dim/sub", "extra");
        WorldSettings ws = ConfigStore.load(data()).worlds().get("dim/sub");
        assertEquals("extra", ws.profile());
        assertEquals("always", ws.string("pvp.mode"));
        assertThrows(IOException.class, () -> WorldFiles.setProfile(data(), "missing", "extra"));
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
