package org.callv2.daynightpvp.lang;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LangTest {

    @TempDir
    Path dir;

    private static InputStream bundled(String code) {
        return LangTest.class.getResourceAsStream("/lang/" + code + ".yml");
    }

    private static Set<String> keys(String code) throws IOException {
        YamlConfiguration y = new YamlConfiguration();
        try (InputStreamReader r = new InputStreamReader(bundled(code), StandardCharsets.UTF_8)) {
            y.load(r);
        } catch (org.bukkit.configuration.InvalidConfigurationException e) {
            throw new AssertionError(code + " is not valid YAML", e);
        }
        return y.getKeys(true).stream().filter(k -> !y.isConfigurationSection(k)).collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void colorsConvertAmpersandAndHex() {
        assertEquals("§aHi §lthere", Colors.colorize("&aHi &lthere"));
        assertEquals("§x§f§f§0§0§a§bX", Colors.colorize("&#ff00abX"));
        assertEquals("a & b", Colors.colorize("a & b"));
    }

    @Test
    void everyBundledLanguageIsValidAndOnlyUsesKeysKnownToEnglish() throws IOException {
        Set<String> en = keys("en-US");
        for (String code : List.of("pt-BR", "es-ES", "ru-RU")) assertEquals(en, keys(code), code + " must have exactly the keys of en-US");
        assertTrue(en.contains("pvp-blocked.daytime"));
        assertTrue(en.contains("placeholders.pvp.disabled"));
    }

    @Test
    void missingKeysFallBackToEnglishThenToTheKey() throws IOException {
        Files.writeString(dir.resolve("xx-XX.yml"), "phase:\n  day:\n    title: \"&bCUSTOM {0}\"\n");
        Lang lang = Lang.load(dir.toFile(), "xx-XX", LangTest::bundled);
        assertEquals("§bCUSTOM 7", lang.get("phase.day.title", 7));
        assertEquals("§8[§c§l!§8] §7Combat is §cnot allowed §7during daytime", lang.get("pvp-blocked.daytime"));
        assertEquals("no-such-key", lang.get("no-such-key"));
    }

    @Test
    void argumentsAreInsertedAsGivenNotColorized() throws IOException {
        Files.writeString(dir.resolve("xx-XX.yml"), "phase:\n  day:\n    title: \"&bHi {0}\"\n");
        Lang lang = Lang.load(dir.toFile(), "xx-XX", LangTest::bundled);
        assertEquals("§bHi &cBob", lang.get("phase.day.title", "&cBob"));
    }

    @Test
    void unknownLanguageUsesEnglish() {
        Lang lang = Lang.load(new File(dir.toFile(), "none"), "zz-ZZ", LangTest::bundled);
        assertEquals("§a§lDAYBREAK", lang.get("phase.day.title"));
    }

    @Test
    void oldFlatKeysFallBackToEnglish() throws IOException {
        Files.writeString(dir.resolve("xx-XX.yml"), "notify-day-title: \"x\"\n");
        Lang lang = Lang.load(dir.toFile(), "xx-XX", LangTest::bundled);
        assertEquals("§a§lDAYBREAK", lang.get("phase.day.title"));
    }

    @Test
    void sectionReplacedByScalarFallsBackToEnglish() throws IOException {
        Files.writeString(dir.resolve("xx-XX.yml"), "phase: \"oops\"\n");
        Lang lang = Lang.load(dir.toFile(), "xx-XX", LangTest::bundled);
        assertEquals("§a§lDAYBREAK", lang.get("phase.day.title"));
    }

    @Test
    void brokenYamlFallsBackToEnglish() throws IOException {
        Files.writeString(dir.resolve("xx-XX.yml"), "phase:\n  day:\n bad: [\n");
        Lang lang = Lang.load(dir.toFile(), "xx-XX", LangTest::bundled);
        assertEquals("§a§lDAYBREAK", lang.get("phase.day.title"));
    }

    @Test
    void prefixMarkerIsExpandedFromTheLangFile() throws IOException {
        Files.writeString(dir.resolve("xx-XX.yml"), "prefix: \"&8[&bX&8]\"\nmsg: \"<prefix> hi\"\n");
        Lang lang = Lang.load(dir.toFile(), "xx-XX", LangTest::bundled);
        assertEquals("§8[§bX§8] hi", lang.get("msg"));
    }

    @Test
    void prefixFallsBackToEnglishWhenTheLanguageHasNone() throws IOException {
        Files.writeString(dir.resolve("xx-XX.yml"), "msg: \"<prefix> hi\"\n");
        Lang lang = Lang.load(dir.toFile(), "xx-XX", LangTest::bundled);
        assertEquals("§8[§b§lDayNightPvP§8] hi", lang.get("msg"));
    }

    @Test
    void markerWithoutAnyPrefixDisappears() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("msg", "<prefix>x");
        assertEquals("x", new Lang(y, y).get("msg"));
    }
}
