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
    void everySettingRoundTripsToItsDefault() {
        YamlConfiguration y = parse(RENDERED);
        for (Setting s : Settings.ALL) {
            assertEquals(s.def(), y.get(s.key()), s.key());
        }
    }

    @Test
    void topLevelSectionsFollowTheDocumentedOrder() {
        assertEquals(List.of("time", "pvp", "protection", "difficulty", "notify", "death-penalty", "ranks"),
                new ArrayList<>(parse(RENDERED).getKeys(false)));
    }

    @Test
    void sectionsAreSeparatedByBlankLinesAndTitled() {
        List<String> lines = List.of(RENDERED.split("\n", -1));
        for (String section : List.of("pvp", "protection", "difficulty", "notify", "death-penalty", "ranks")) {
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
            assertTrue(text.contains(ProfileTemplate.describe(s)), s.key());
        }
        assertFalse(text.contains("rewards"));
    }
}
