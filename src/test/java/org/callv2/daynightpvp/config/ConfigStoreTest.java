package org.callv2.daynightpvp.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigStoreTest {

    @TempDir
    Path dir;

    private void write(String rel, String content) throws IOException {
        Path p = dir.resolve(rel);
        Files.createDirectories(p.getParent());
        Files.writeString(p, content);
    }

    @Test
    void settingChecksTypesAndRanges() {
        Setting dayEnd = Settings.get("time.night-starts-at");
        assertEquals(500L, dayEnd.check("500"));
        assertThrows(IllegalArgumentException.class, () -> dayEnd.check(24000));
        assertThrows(IllegalArgumentException.class, () -> dayEnd.check(12.5));
        assertEquals("always", Settings.get("pvp.mode").check("ALWAYS"));
        assertThrows(IllegalArgumentException.class, () -> Settings.get("pvp.mode").check("sometimes"));
        assertEquals(true, Settings.get("notify.chat.phase-change").check("TRUE"));
        assertThrows(IllegalArgumentException.class, () -> Settings.get("notify.sound.day.volume").check(1.5));
        assertThrows(IllegalArgumentException.class, () -> Settings.get("notify.countdown.seconds").check(java.util.List.of(0)));
    }

    @Test
    void worldOverridesProfileWhichOverridesDefault() throws IOException {
        write("profiles/default.yml", "time:\n  night-starts-at: 6000\nnotify:\n  title: { stay: 4 }\n");
        write("worlds/world.yml", "profile: default\ntime:\n  night-starts-at: 9000\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        WorldSettings w = l.worlds().get("world");
        assertEquals(9000, w.integer("time.night-starts-at"));
        assertEquals(WorldSettings.Source.WORLD, w.source("time.night-starts-at"));
        assertEquals(4.0, w.dbl("notify.title.stay"));
        assertEquals(WorldSettings.Source.PROFILE, w.source("notify.title.stay"));
        assertEquals(1.0, w.dbl("notify.title.fade-in"));
        assertEquals(WorldSettings.Source.DEFAULT, w.source("notify.title.fade-in"));
        assertTrue(l.warnings().isEmpty(), l.warnings().toString());
    }

    @Test
    void invalidValueFallsBackToNextLevelAndWarns() throws IOException {
        write("profiles/default.yml", "time: { night-starts-at: 7000 }\n");
        write("worlds/world.yml", "time:\n  night-starts-at: 99999\npvp:\n  mode: nonsense\nsurprise: 1\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        WorldSettings w = l.worlds().get("world");
        assertEquals(7000, w.integer("time.night-starts-at"));
        assertEquals("cycle", w.string("pvp.mode"));
        assertTrue(l.warnings().stream().anyMatch(s -> s.contains("time.night-starts-at")));
        assertTrue(l.warnings().stream().anyMatch(s -> s.contains("pvp.mode")));
        assertTrue(l.warnings().stream().anyMatch(s -> s.contains("unknown setting 'surprise'")));
    }

    @Test
    void preRenameKeysWarnAndFallBackToDefaults() throws IOException {
        write("worlds/world.yml", "pvp:\n  day-end: 7000\nclock:\n  custom-duration: true\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        WorldSettings w = l.worlds().get("world");
        assertEquals(12000, w.integer("time.night-starts-at"));
        assertFalse(w.bool("time.custom-cycle.enabled"));
        assertTrue(l.warnings().stream().anyMatch(s -> s.contains("unknown setting 'pvp.day-end'")));
        assertTrue(l.warnings().stream().anyMatch(s -> s.contains("unknown setting 'clock'")));
    }

    @Test
    void brokenYamlMarksWorldBrokenWithoutThrowing() throws IOException {
        write("worlds/good.yml", "profile: default\n");
        write("worlds/bad.yml", "pvp: [unclosed\n  : :\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertTrue(l.worlds().containsKey("good"));
        assertFalse(l.worlds().containsKey("bad"));
        assertTrue(l.brokenWorlds().contains("bad"));
    }

    @Test
    void missingProfileFallsBackToDefault() throws IOException {
        write("worlds/world.yml", "profile: ghost\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertEquals("default", l.worlds().get("world").profile());
        assertTrue(l.warnings().stream().anyMatch(s -> s.contains("ghost")));
    }

    @Test
    void worldKeyInsideFileWinsOverFileName() throws IOException {
        write("worlds/some%2Fname.yml", "profile: default\n");
        write("worlds/other.yml", "world: dim/Real\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertTrue(l.worlds().containsKey("some/name"));
        assertTrue(l.worlds().containsKey("dim/Real"));
    }

    @Test
    void duplicateWorldsDifferingOnlyByCaseKeepTheFirstFile() throws IOException {
        write("worlds/a.yml", "world: Nether\n");
        write("worlds/b.yml", "world: nether\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertEquals(1, l.worlds().size());
        assertTrue(l.warnings().stream().anyMatch(s -> s.contains("already defined")));
    }

    @Test
    void fileNameEncodingRoundTrips() {
        for (String name : new String[]{"world", "dim/sub", "a:b*c?", "100%", "mundo ç"}) {
            String enc = ConfigStore.encodeFileName(name);
            assertFalse(enc.matches(".*[/\\\\:*?\"<>|].*"), enc);
            assertEquals(name, ConfigStore.decodeFileName(enc));
        }
    }

    @Test
    void aWorldFileThatStopsParsingKeepsItsLastGoodSettings() throws IOException {
        write("worlds/world.yml", "time:\n  night-starts-at: 9000\n");
        write("worlds/other.yml", "time:\n  night-starts-at: 7000\n");
        ConfigStore.Loaded good = ConfigStore.load(dir.toFile());

        write("worlds/world.yml", "pvp: [unclosed\n");
        ConfigStore.Loaded now = ConfigStore.load(dir.toFile(), good);
        assertTrue(now.brokenWorlds().contains("world"));
        assertEquals(9000, now.worlds().get("world").integer("time.night-starts-at"));
        assertEquals(7000, now.worlds().get("other").integer("time.night-starts-at"));

        assertFalse(ConfigStore.load(dir.toFile()).worlds().containsKey("world"), "without a previous config the world is dropped");
    }

    @Test
    void globalConfigDefaultsAndLanguageValidation() throws IOException {
        ConfigStore.Loaded none = ConfigStore.load(dir.toFile());
        assertEquals("en-US", none.language());
        assertTrue(none.updateChecker());

        write("config.yml", "language: ../../evil\nupdate-checker: false\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertEquals("en-US", l.language());
        assertFalse(l.updateChecker());
        assertTrue(l.warnings().stream().anyMatch(s -> s.contains("language")));

        write("config.yml", "language: pt-BR\n");
        assertEquals("pt-BR", ConfigStore.load(new File(dir.toString())).language());
    }

    @Test
    void bundledFilesLoadCleanAndMatchTheBuiltInDefaults() throws IOException {
        write("profiles/default.yml", ProfileTemplate.render());
        for (String res : new String[]{"config.yml", "worlds/world.yml"}) {
            try (java.io.InputStream in = ConfigStoreTest.class.getResourceAsStream("/" + res)) {
                assertTrue(in != null, res);
                Path p = dir.resolve(res);
                Files.createDirectories(p.getParent());
                Files.copy(in, p);
            }
        }
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertTrue(l.warnings().isEmpty(), l.warnings().toString());
        WorldSettings w = l.worlds().get("world");
        for (Setting s : Settings.ALL) {
            WorldSettings.Source expected = Settings.WORLD_ONLY.contains(s.key()) ? WorldSettings.Source.DEFAULT : WorldSettings.Source.PROFILE;
            assertEquals(expected, w.source(s.key()), "profiles/default.yml must list " + s.key() + " unless only worlds set it");
            assertEquals(s.check(s.def()), w.get(s.key()), s.key());
        }
    }

    @Test
    void generatedProfileDocumentsEachSettingWithItsRange() {
        String text = ProfileTemplate.render();
        assertTrue(text.contains("# The difficulty the world uses during the day. It only applies when the difficulty change is enabled."), text);
        assertTrue(text.contains("# Accepted values: PEACEFUL, EASY, NORMAL, HARD"), text);
        assertTrue(text.contains("# Accepted values: 1 to 86400"), text);
        assertTrue(text.contains("# Accepted values: 0.0 or more"), text);
        assertTrue(text.startsWith("# Default profile."), text);
    }

    @Test
    void everySettingDefaultPassesItsOwnValidation() {
        for (Setting s : Settings.ALL) {
            Object checked = s.check(s.def());
            assertEquals(s.def() instanceof Number n && s.type() != Setting.Type.DOUBLE ? (Object) n.longValue() : s.def(), checked, s.key());
        }
    }

    @Test
    void rankFileLoadsItsPriorityAndPerPlayerKeys() throws IOException {
        write("ranks/vip.yml", "priority: 10\npvp:\n  keep:\n    hotbar: 100\nprotection:\n  respawn-seconds: 30\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        Rank vip = l.ranks().get("vip");
        assertEquals(10, vip.priority());
        assertEquals(java.util.Map.of("pvp.keep.hotbar", 100L, "protection.respawn-seconds", 30L), vip.layer());
        assertTrue(l.warnings().isEmpty(), l.warnings().toString());
    }

    @Test
    void rankKeepsLoadingWhenItSetsWorldKeysOrUnknownKeys() throws IOException {
        write("ranks/vip.yml", "pvp: { keep: { hotbar: 100 } }\ntime: { night-starts-at: 6000 }\nsurprise: 1\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertEquals(java.util.Map.of("pvp.keep.hotbar", 100L), l.ranks().get("vip").layer());
        assertEquals(2, l.warnings().stream().filter(w -> w.contains("ranks/vip.yml")).count(), l.warnings().toString());
    }

    @Test
    void theBundledExampleRankLoadsWithoutWarnings() throws IOException {
        try (var in = ConfigStoreTest.class.getResourceAsStream("/ranks/vip.yml")) {
            write("ranks/vip.yml", new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        }
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertEquals(10, l.ranks().get("vip").priority());
        assertEquals(Settings.PER_PLAYER.size(), l.ranks().get("vip").layer().size());
        assertTrue(l.warnings().isEmpty(), l.warnings().toString());
    }

    @Test
    void invalidPriorityIsZeroWithAWarning() throws IOException {
        write("ranks/vip.yml", "priority: abc\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertEquals(0, l.ranks().get("vip").priority());
        assertTrue(l.warnings().stream().anyMatch(w -> w.contains("priority")), l.warnings().toString());
    }

    @Test
    void invalidRankFileNamesAreSkippedWithAWarning() throws IOException {
        write("ranks/meu rank.yml", "priority: 1\n");
        write("ranks/vip.yml", "priority: 1\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertEquals(java.util.Set.of("vip"), l.ranks().keySet());
        assertTrue(l.warnings().stream().anyMatch(w -> w.contains("meu rank.yml")), l.warnings().toString());
    }

    @Test
    void aRankFileWithUppercaseLettersIsSkippedWithAWarningThatSaysWhatToDo() throws IOException {
        write("ranks/VIP.yml", "priority: 1\n");
        write("ranks/Gold.yml", "priority: 2\n");
        write("ranks/silver.yml", "priority: 3\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertEquals(java.util.Set.of("silver"), l.ranks().keySet());
        java.util.List<String> own = l.warnings().stream().filter(w -> w.startsWith("ranks/")).toList();
        assertEquals(2, own.size(), own.toString());
        assertTrue(own.stream().anyMatch(w -> w.startsWith("ranks/VIP.yml: ") && w.contains("rename the file to vip.yml")), own.toString());
        assertTrue(own.stream().anyMatch(w -> w.startsWith("ranks/Gold.yml: ") && w.contains("rename the file to gold.yml")), own.toString());
    }

    @Test
    void brokenRankFileKeepsThePreviousRankOnReload() throws IOException {
        write("ranks/vip.yml", "priority: 10\n");
        ConfigStore.Loaded before = ConfigStore.load(dir.toFile());
        write("ranks/vip.yml", "pvp: { keep: [unclosed\n");
        ConfigStore.Loaded kept = ConfigStore.load(dir.toFile(), before);
        assertEquals(10, kept.ranks().get("vip").priority());
        assertFalse(kept.warnings().isEmpty());
        assertTrue(ConfigStore.load(dir.toFile()).ranks().isEmpty());
    }

    @Test
    void profilesAreExposedIncludingUnusedOnes() throws IOException {
        write("profiles/extra.yml", "pvp:\n  mode: never\n");
        ConfigStore.Loaded l = ConfigStore.load(dir.toFile());
        assertTrue(l.profiles().containsKey("extra"));
        assertEquals("never", l.profiles().get("extra").get("pvp.mode"));
        assertTrue(l.profiles().containsKey("default"));
    }
}
