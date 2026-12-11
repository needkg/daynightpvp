package org.callv2.daynightpvp.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileTemplateTest {

    private static final String RENDERED = ProfileTemplate.render();

    private static YamlConfiguration parse(String text) {
        return YamlConfiguration.loadConfiguration(new StringReader(text));
    }

    @Test
    void everyProfileSettingRoundTripsToItsDefault() {
        YamlConfiguration y = parse(RENDERED);
        for (Setting s : Settings.ALL) {
            if (Settings.WORLD_ONLY.contains(s.key())) continue;
            assertEquals(s.def(), y.get(s.key()), s.key());
        }
    }

    @Test
    void worldOnlySettingsAreNotListed() {
        YamlConfiguration y = parse(RENDERED);
        for (String key : Settings.WORLD_ONLY) {
            assertFalse(y.contains(key), key);
            assertFalse(RENDERED.contains(key.substring(key.lastIndexOf('.') + 1) + ":"), key);
        }
        assertTrue(y.contains("time.night-starts-at"));
    }

    @Test
    void topLevelSectionsFollowTheDocumentedOrder() {
        assertEquals(List.of("time", "sleep", "pvp", "protection", "difficulty", "notify", "death-penalty", "ranks", "ranking"),
                new ArrayList<>(parse(RENDERED).getKeys(false)));
    }

    @Test
    void sectionsAreSeparatedByBlankLinesAndTitled() {
        List<String> lines = List.of(RENDERED.split("\n", -1));
        for (String section : List.of("pvp", "protection", "difficulty", "notify", "death-penalty", "ranks", "ranking")) {
            int at = lines.indexOf(section + ":");
            assertTrue(at > 1, section + " is present");
            int top = at;
            while (top > 0 && lines.get(top - 1).startsWith("#")) top--;
            assertTrue(top < at, section + " has a title comment");
            assertEquals("", lines.get(top - 1), section + " is preceded by a blank line");
        }
    }

    @Test
    void everyDescriptionAppearsAndRemovedKeysDoNot() {
        String text = RENDERED;
        for (Setting s : Settings.ALL) {
            if (Settings.WORLD_ONLY.contains(s.key())) continue;
            for (String line : ProfileTemplate.describe(s)) assertTrue(text.contains("# " + line), s.key());
        }
        assertFalse(text.contains("rewards"));
    }
}
