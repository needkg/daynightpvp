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
        return y.getKeys(false);
    }

    @Test
    void colorsConvertAmpersandAndHex() {
        assertEquals("§aHi §lthere", Colors.colorize("&aHi &lthere"));
        assertEquals("§x§f§f§0§0§a§bX", Colors.colorize("&#ff00abX"));
        assertEquals("a & b", Colors.colorize("a & b"));
    }

    @Test
    void legacyCodesAreConvertedBack() {
        assertEquals("&8[&a&l!&8] &7ok", Colors.fromLegacy("§8[§a§l!§8] §7ok"));
        assertEquals("&#ff00ab text", Colors.fromLegacy("§x§f§f§0§0§a§b text"));
    }

    @Test
    void everyBundledLanguageIsValidAndOnlyUsesKeysKnownToEnglish() throws IOException {
        Set<String> en = keys("en-US");
        for (String code : List.of("pt-BR", "es-ES", "ru-RU")) {
            Set<String> k = keys(code);
            assertTrue(en.containsAll(k), code + " has unknown keys: " + k.stream().filter(x -> !en.contains(x)).toList());
        }
        assertTrue(en.contains("lang-version"));
        assertTrue(en.contains("notify-safe-zone"));
        assertTrue(en.contains("placeholder-pvp-disabled"));
    }

    @Test
    void missingKeysFallBackToEnglishThenToTheKey() throws IOException {
        Files.writeString(dir.resolve("xx-XX.yml"), "notify-day-title: \"&bCUSTOM {0}\"\n");
        Lang lang = Lang.load(dir.toFile(), "xx-XX", LangTest::bundled);
        assertEquals("§bCUSTOM 7", lang.get("notify-day-title", 7));
        assertEquals("§8[§c§l!§8] §7Combat is §cnot allowed §7in this safe zone", lang.get("notify-safe-zone"));
        assertEquals("no-such-key", lang.get("no-such-key"));
    }

    @Test
    void argumentsAreInsertedAsGivenNotColorized() throws IOException {
        Files.writeString(dir.resolve("xx-XX.yml"), "notify-day-title: \"&bHi {0}\"\n");
        Lang lang = Lang.load(dir.toFile(), "xx-XX", LangTest::bundled);
        assertEquals("§bHi &cBob", lang.get("notify-day-title", "&cBob"));
    }

    @Test
    void unknownLanguageUsesEnglish() {
        Lang lang = Lang.load(new File(dir.toFile(), "none"), "zz-ZZ", LangTest::bundled);
        assertEquals("§a§lDAYBREAK", lang.get("notify-day-title"));
    }
}
