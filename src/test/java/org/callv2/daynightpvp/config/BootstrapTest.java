package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BootstrapTest {

    @TempDir
    Path dir;

    private File data() {
        return dir.toFile();
    }

    private void touch(String rel) throws IOException {
        write(rel, "");
    }

    private void write(String rel, String content) throws IOException {
        Path p = dir.resolve(rel);
        Files.createDirectories(p.getParent());
        Files.writeString(p, content);
    }

    @Test
    void emptyDirIsFreshAndEverythingIsMissing() {
        assertTrue(Bootstrap.isFresh(data()));
        assertEquals(List.of("config.yml", "profiles/default.yml", "worlds/world.yml",
                "tiers/vip.yml", "lang/en-US.yml", "lang/pt-BR.yml", "lang/es-ES.yml", "lang/ru-RU.yml"),
                Bootstrap.missing(data(), true));
    }

    @Test
    void emptyWorldsFolderIsNotFresh() throws IOException {
        Files.createDirectories(dir.resolve("worlds"));
        assertFalse(Bootstrap.isFresh(data()));
    }

    @Test
    void configAloneIsNotFresh() throws IOException {
        touch("config.yml");
        assertFalse(Bootstrap.isFresh(data()));
    }

    @Test
    void existingFilesAreNotListed() throws IOException {
        touch("config.yml");
        touch("lang/pt-BR.yml");
        touch("profiles/default.yml");
        touch("tiers/vip.yml");
        assertEquals(List.of("lang/en-US.yml", "lang/es-ES.yml", "lang/ru-RU.yml"), Bootstrap.missing(data(), false));
    }

    @Test
    void worldIsOnlyListedWhenSeeding() {
        assertFalse(Bootstrap.missing(data(), false).contains("worlds/world.yml"));
        assertTrue(Bootstrap.missing(data(), true).contains("worlds/world.yml"));
    }

    @Test
    void exampleTierIsListedOnlyWhileTheTiersFolderIsMissing() throws IOException {
        assertTrue(Bootstrap.missing(data(), false).contains("tiers/vip.yml"));
        Files.createDirectories(dir.resolve("tiers"));
        assertFalse(Bootstrap.missing(data(), false).contains("tiers/vip.yml"));
        assertFalse(Bootstrap.missing(data(), true).contains("tiers/vip.yml"));
    }

    @Test
    void detects1xOnlyByVersionWithoutConfigVersion() throws IOException {
        assertFalse(Bootstrap.is1x(data()));
        write("config.yml", "version: 20\nlanguage: en-US\n");
        assertTrue(Bootstrap.is1x(data()));
        write("config.yml", "config-version: 2\n");
        assertFalse(Bootstrap.is1x(data()));
        write("config.yml", "version: 20\nconfig-version: 2\n");
        assertFalse(Bootstrap.is1x(data()));
    }

    @Test
    void unreadableConfigIsNotTreatedAs1x() throws IOException {
        write("config.yml", "version: [unclosed\n");
        assertFalse(Bootstrap.is1x(data()));
        assertTrue(Files.exists(dir.resolve("config.yml")));
    }

    @Test
    void archive1xMovesConfigAndLangAndLeavesAFreshFolder() throws IOException {
        write("config.yml", "version: 20\n");
        write("lang/en-US.yml", "version: 17\n");
        Path backup = Bootstrap.archive1x(data());
        assertEquals(dir.resolve("backup-1.x"), backup);
        assertTrue(Files.exists(dir.resolve("backup-1.x/config.yml")));
        assertTrue(Files.exists(dir.resolve("backup-1.x/lang/en-US.yml")));
        assertFalse(Files.exists(dir.resolve("config.yml")));
        assertFalse(Files.exists(dir.resolve("lang")));
        assertTrue(Bootstrap.isFresh(data()));
    }

    @Test
    void archive1xWithoutLangFolderStillWorks() throws IOException {
        write("config.yml", "version: 20\n");
        Bootstrap.archive1x(data());
        assertTrue(Files.exists(dir.resolve("backup-1.x/config.yml")));
        assertFalse(Files.exists(dir.resolve("backup-1.x/lang")));
    }

    @Test
    void archive1xNeverOverwritesAnExistingBackup() throws IOException {
        write("backup-1.x/config.yml", "keep-me");
        write("config.yml", "version: 20\n");
        Path backup = Bootstrap.archive1x(data());
        assertEquals("keep-me", Files.readString(dir.resolve("backup-1.x/config.yml")));
        assertEquals(dir.resolve("backup-1.x-2"), backup);
        assertTrue(Files.exists(dir.resolve("backup-1.x-2/config.yml")));
    }
}
