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
        Path p = dir.resolve(rel);
        Files.createDirectories(p.getParent());
        Files.writeString(p, "");
    }

    @Test
    void emptyDirIsFreshAndEverythingIsMissing() {
        assertTrue(Bootstrap.isFresh(data()));
        assertEquals(List.of("config.yml", "profiles/default.yml", "worlds/world.yml",
                "lang/en-US.yml", "lang/pt-BR.yml", "lang/es-ES.yml", "lang/ru-RU.yml"), Bootstrap.missing(data(), true));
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
        assertEquals(List.of("lang/en-US.yml", "lang/es-ES.yml", "lang/ru-RU.yml"), Bootstrap.missing(data(), false));
    }

    @Test
    void worldIsOnlyListedWhenSeeding() {
        assertFalse(Bootstrap.missing(data(), false).contains("worlds/world.yml"));
        assertTrue(Bootstrap.missing(data(), true).contains("worlds/world.yml"));
    }
}
