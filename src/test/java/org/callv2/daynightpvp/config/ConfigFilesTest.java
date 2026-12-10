package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigFilesTest {

    @TempDir
    Path dir;

    private File data() {
        return dir.toFile();
    }

    @Test
    void createdProfileIsReadBackWithNoWarnings() throws IOException {
        ConfigFiles.createProfile(data(), "novo");
        ConfigStore.Loaded l = ConfigStore.load(data());
        assertTrue(l.profiles().containsKey("novo"));
        assertTrue(l.warnings().isEmpty(), l.warnings().toString());
        assertThrows(IOException.class, () -> ConfigFiles.createProfile(data(), "novo"));
    }

    @Test
    void createdRankHasPriorityZero() throws IOException {
        ConfigFiles.createRank(data(), "vip");
        ConfigStore.Loaded l = ConfigStore.load(data());
        assertEquals(0, l.ranks().get("vip").priority());
        assertTrue(l.warnings().isEmpty(), l.warnings().toString());
        assertThrows(IOException.class, () -> ConfigFiles.createRank(data(), "vip"));
    }

    @Test
    void duplicateCopiesTheContentAndRefusesAnExistingTarget() throws IOException {
        ConfigFiles.createProfile(data(), "default");
        ConfigFiles.duplicate(data(), ConfigFiles.Folder.PROFILES, "default", "copia");
        assertEquals(Files.readString(ConfigFiles.file(data(), ConfigFiles.Folder.PROFILES, "default").toPath()),
                Files.readString(ConfigFiles.file(data(), ConfigFiles.Folder.PROFILES, "copia").toPath()));
        assertThrows(IOException.class,
                () -> ConfigFiles.duplicate(data(), ConfigFiles.Folder.PROFILES, "default", "copia"));
        assertThrows(IOException.class,
                () -> ConfigFiles.duplicate(data(), ConfigFiles.Folder.PROFILES, "missing", "other"));
    }

    @Test
    void removeMovesToDotRemovedAndTheStoreForgetsIt() throws IOException {
        ConfigFiles.createProfile(data(), "novo");
        File moved = ConfigFiles.remove(data(), ConfigFiles.Folder.PROFILES, "novo");
        assertTrue(moved.isFile());
        assertEquals(new File(data(), "profiles/.removed"), moved.getParentFile());
        assertFalse(ConfigFiles.file(data(), ConfigFiles.Folder.PROFILES, "novo").exists());
        assertFalse(ConfigStore.load(data()).profiles().containsKey("novo"));
        assertThrows(IOException.class, () -> ConfigFiles.remove(data(), ConfigFiles.Folder.PROFILES, "novo"));
    }

    @Test
    void removingTheSameNameTwiceInOneSecondFailsInsteadOfOverwritingTheFirstCopy() throws IOException {
        File file = ConfigFiles.file(data(), ConfigFiles.Folder.PROFILES, "novo");
        Files.createDirectories(file.getParentFile().toPath());
        Files.writeString(file.toPath(), "first");
        File first = ConfigFiles.moveToRemoved(file, "20260101-000000");
        Files.writeString(file.toPath(), "second");
        assertThrows(IOException.class, () -> ConfigFiles.moveToRemoved(file, "20260101-000000"));
        assertEquals("first", Files.readString(first.toPath()));
        assertEquals("second", Files.readString(file.toPath()));
    }

    @Test
    void setAndRestorePruneEmptySections() throws IOException {
        ConfigFiles.createRank(data(), "vip");
        ConfigFiles.set(data(), ConfigFiles.Folder.RANKS, "vip", "pvp.keep.hotbar", 50L);
        assertEquals(50L, ConfigStore.load(data()).ranks().get("vip").layer().get("pvp.keep.hotbar"));

        ConfigFiles.set(data(), ConfigFiles.Folder.RANKS, "vip", "pvp.keep.hotbar", null);
        String text = Files.readString(ConfigFiles.file(data(), ConfigFiles.Folder.RANKS, "vip").toPath());
        assertEquals("priority: 0", text.trim());
    }

    @Test
    void setOnBrokenYamlThrowsAndLeavesTheFileUntouched() throws IOException {
        Path file = dir.resolve("profiles/x.yml");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "pvp: [");
        byte[] before = Files.readAllBytes(file);
        assertThrows(IOException.class,
                () -> ConfigFiles.set(data(), ConfigFiles.Folder.PROFILES, "x", "pvp.mode", "always"));
        assertArrayEquals(before, Files.readAllBytes(file));
    }

    @Test
    void setInKeepsComments() throws IOException {
        Path file = dir.resolve("config.yml");
        Files.writeString(file, "# keep me\nlanguage: en-US\n");
        ConfigFiles.setIn(file.toFile(), "language", "pt-BR");
        String text = Files.readString(file);
        assertTrue(text.contains("# keep me"), text);
        assertEquals("pt-BR", ConfigStore.load(data()).language());
    }

    @Test
    void setInCreatesAMissingFile() throws IOException {
        File file = new File(data(), "ranks/new.yml");
        ConfigFiles.setIn(file, "priority", 5L);
        assertEquals(5, ConfigStore.load(data()).ranks().get("new").priority());
    }

    @Test
    void fileRejectsPathSeparatorsAndDotDot() {
        for (String bad : new String[]{"../evil", "a/b", "a\\b", ".."}) {
            assertThrows(IllegalArgumentException.class, () -> ConfigFiles.file(data(), ConfigFiles.Folder.PROFILES, bad), bad);
        }
        assertEquals(new File(data(), "ranks/vip.yml"), ConfigFiles.file(data(), ConfigFiles.Folder.RANKS, "vip"));
    }
}
