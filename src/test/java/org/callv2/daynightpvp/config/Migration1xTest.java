package org.callv2.daynightpvp.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Migration1xTest {

    @TempDir
    Path dir;

    private void copy(String resource, String target) throws IOException {
        try (InputStream in = Migration1xTest.class.getResourceAsStream(resource)) {
            assertNotNull(in, resource);
            Path p = dir.resolve(target);
            Files.createDirectories(p.getParent());
            Files.copy(in, p);
        }
    }

    private static InputStream bundled(String code) {
        return Migration1xTest.class.getResourceAsStream("/lang/" + code + ".yml");
    }

    private static String sound(String legacy) {
        return legacy.equals("NOT_A_REAL_SOUND") ? null : "minecraft:" + legacy.toLowerCase().replace('_', '.');
    }

    @BeforeEach
    void setUp() throws IOException {
        copy("/legacy/config-v20.yml", "config.yml");
        copy("/legacy/lang-pt-BR-v17.yml", "lang/pt-BR.yml");
        copy("/legacy/lang-ru-RU-v10.yml", "lang/ru-RU.yml");
    }

    @Test
    void detectsOnlyLegacyFolders() throws IOException {
        assertTrue(Migration1x.needed(dir.toFile()));
        Migration1x.run(dir.toFile(), Migration1xTest::sound, Migration1xTest::bundled);
        assertFalse(Migration1x.needed(dir.toFile()));
        assertFalse(Migration1x.needed(dir.resolve("nothing").toFile()));
    }

    @Test
    void migratesWorldsKeepingOnlyDifferencesAndLoadsWithoutWarnings() throws IOException {
        Migration1x.Result r = Migration1x.run(dir.toFile(), Migration1xTest::sound, Migration1xTest::bundled);
        assertTrue(r.migrated());

        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertEquals("pt-BR", l.language());
        assertFalse(l.updateChecker());
        assertEquals(5, l.worlds().size(), l.worlds().keySet().toString());
        assertTrue(l.warnings().isEmpty(), l.warnings().toString());

        // the shipped 1.x "world" block equals the 2.0 defaults: the file lists nothing but the profile
        YamlConfiguration world = YamlConfiguration.loadConfiguration(dir.resolve("worlds/world.yml").toFile());
        assertEquals(java.util.Set.of("profile"), world.getKeys(true));

        WorldSettings s = l.worlds().get("survival");
        assertTrue(s.bool("clock.custom-duration"));
        assertEquals(300, s.integer("clock.day-seconds"));
        assertEquals(900, s.integer("clock.night-seconds"));
        assertEquals(13000, s.integer("pvp.day-end"));
        assertTrue(s.bool("notify.boss-bar.enabled"));
        assertEquals("minecraft:entity.experience.orb.pickup", s.string("notify.sound.day.sound"));
        assertEquals(0.5, s.dbl("notify.sound.day.volume"));
        assertEquals("minecraft:entity.ghast.ambient", s.string("notify.sound.night.sound"));
        assertTrue(s.bool("economy.lose-money-on-death.enabled"));
        assertFalse(s.bool("economy.lose-money-on-death.only-at-night"));
        assertTrue(s.bool("grief-prevention.allow-pvp-in-claims"));

        assertEquals("never", l.worlds().get("eternal").string("pvp.mode"));
        assertEquals("always", l.worlds().get("free").string("pvp.mode"));

        WorldSettings sub = l.worlds().get("dim/sub");
        assertTrue(sub.bool("pvp.keep-inventory-when-killed-by-player"));
        assertEquals("EASY", sub.string("difficulty.day"));
        assertEquals("HARD", sub.string("difficulty.night"));

        String report = String.join("\n", r.report());
        assertTrue(report.contains("NOT_A_REAL_SOUND"), report);
        assertTrue(report.contains("BOGUS"), report);
        assertTrue(Files.isRegularFile(dir.resolve("worlds/dim%2Fsub.yml")));
    }

    @Test
    void backsUpOriginalsAndWritesAReport() throws IOException {
        Migration1x.run(dir.toFile(), Migration1xTest::sound, Migration1xTest::bundled);
        assertTrue(Files.readString(dir.resolve("backup-1.x/config.yml")).contains("version: 20"));
        assertTrue(Files.isRegularFile(dir.resolve("backup-1.x/lang/pt-BR.yml")));
        assertTrue(Files.isRegularFile(dir.resolve("migration-report.txt")));
        assertTrue(Files.readString(dir.resolve("config.yml")).contains("config-version: 2"));
    }

    @Test
    void convertsCustomLangAndReplacesOutdatedLang() throws IOException {
        Migration1x.run(dir.toFile(), Migration1xTest::sound, Migration1xTest::bundled);
        YamlConfiguration pt = YamlConfiguration.loadConfiguration(dir.resolve("lang/pt-BR.yml").toFile());
        assertEquals("&8[&a&l!&8] &7Dia customizado &8(&7{0}&8)", pt.getString("notify-day-chat"));
        assertEquals("&#ff00abDIA", pt.getString("notify-day-title"));
        assertEquals(2, pt.getInt("lang-version"));
        assertNotNull(pt.getString("notify-safe-zone"), "new 2.0 keys are present");
        assertFalse(Files.exists(dir.resolve("lang/ru-RU.yml")), "lang older than v16 is dropped to be re-created from the bundle");
    }

    @Test
    void lang16FromTheLastPublished1xKeepsOnlyWhatWasCustomized() throws IOException {
        YamlConfiguration pt = stockV16("pt-BR");
        pt.set("notify-day-chat", "&6Meu dia {0}");
        pt.save(dir.resolve("lang/pt-BR.yml").toFile());
        try (InputStream in = Migration1xTest.class.getResourceAsStream("/legacy/lang-v16/es-ES.yml")) {
            Files.copy(in, dir.resolve("lang/es-ES.yml"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }

        Migration1x.Result r = Migration1x.run(dir.toFile(), Migration1xTest::sound, Migration1xTest::bundled);

        YamlConfiguration bundledPt = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(bundled("pt-BR"), java.nio.charset.StandardCharsets.UTF_8));
        YamlConfiguration outPt = YamlConfiguration.loadConfiguration(dir.resolve("lang/pt-BR.yml").toFile());
        assertEquals("&6Meu dia {0}", outPt.getString("notify-day-chat"));
        assertEquals(bundledPt.getString("notify-night-chat"), outPt.getString("notify-night-chat"), "unmodified 1.2.9 text becomes the 2.0 default");
        assertEquals(2, outPt.getInt("lang-version"));

        YamlConfiguration bundledEs = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(bundled("es-ES"), java.nio.charset.StandardCharsets.UTF_8));
        YamlConfiguration outEs = YamlConfiguration.loadConfiguration(dir.resolve("lang/es-ES.yml").toFile());
        assertEquals(bundledEs.getString("notify-day-chat"), outEs.getString("notify-day-chat"));
        assertTrue(r.report().stream().anyMatch(s -> s.contains("pt-BR.yml") && s.contains("kept 1 customized")), r.report().toString());
        assertTrue(r.report().stream().anyMatch(s -> s.contains("es-ES.yml") && s.contains("kept 0 customized")), r.report().toString());
    }

    private static YamlConfiguration stockV16(String code) throws IOException {
        try (InputStream in = Migration1xTest.class.getResourceAsStream("/legacy/lang-v16/" + code + ".yml")) {
            return YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    @Test
    void runningTwiceKeepsTheFirstBackup() throws IOException {
        Migration1x.run(dir.toFile(), Migration1xTest::sound, Migration1xTest::bundled);
        copy("/legacy/config-v20.yml", "x.tmp");
        Files.move(dir.resolve("x.tmp"), dir.resolve("config.yml"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Migration1x.run(dir.toFile(), Migration1xTest::sound, Migration1xTest::bundled);
        File[] backups = dir.toFile().listFiles(f -> f.getName().startsWith("backup-1.x"));
        assertEquals(2, backups.length);
    }

    @Test
    void oldConfigVersionStartsFresh() throws IOException {
        Files.writeString(dir.resolve("config.yml"), "version: 12\nlanguage: es-ES\nworlds:\n  world:\n    automatic-pvp:\n      enabled: false\n");
        Migration1x.Result r = Migration1x.run(dir.toFile(), Migration1xTest::sound, Migration1xTest::bundled);
        assertTrue(r.report().stream().anyMatch(s -> s.contains("fresh")));
        assertFalse(Files.exists(dir.resolve("worlds")));
        assertEquals("es-ES", ConfigStore.load(dir.toFile()).language());
    }
}
