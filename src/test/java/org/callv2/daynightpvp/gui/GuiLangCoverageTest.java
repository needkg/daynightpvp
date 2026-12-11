package org.callv2.daynightpvp.gui;

import org.bukkit.configuration.file.YamlConfiguration;
import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Settings;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The menu builds these keys from Settings and Checks at run time, so no code literal ties them to the lang files. */
class GuiLangCoverageTest {

    private static final List<String> CODES = List.of("en-US", "pt-BR", "es-ES", "ru-RU");
    private static final Map<String, YamlConfiguration> LANGS = Map.of("en-US", load("en-US"), "pt-BR", load("pt-BR"),
            "es-ES", load("es-ES"), "ru-RU", load("ru-RU"));
    /** Admin chat messages start with the prefix, which ends in dark gray, so they must set their own color. */
    private static final Pattern ADMIN_MESSAGE = Pattern.compile("<prefix> &(?:[0-9a-f]|#[0-9a-fA-F]{6}).*", Pattern.DOTALL);
    /** Settings where 0 means something other than "zero" and the menu says so. */
    private static final List<String> ZERO_MEANS_SOMETHING = List.of("protection.newbie-seconds", "protection.respawn-seconds",
            "death-penalty.max-amount", "ranking.repeat-kill-minutes");

    /** For settings with no maximum, where "from {0} to {1}" would show a missing number. */
    private static final String OUT_OF_RANGE_MINIMUM = "gui.reject.out-of-range-minimum";
    /** A yellow span: the color code, the quantity and the return to the gray of the description. */
    private static final Pattern YELLOW_SPAN = Pattern.compile("&e[^&]*&7");

    private static YamlConfiguration load(String code) {
        try (var in = GuiLangCoverageTest.class.getResourceAsStream("/lang/" + code + ".yml")) {
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Set<String> sections() {
        Set<String> out = new LinkedHashSet<>();
        for (Setting s : Settings.ALL) out.add(s.key().split("\\.")[0]);
        return out;
    }

    private static String kebab(Checks.Rejection r) {
        return r.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static void assertAllPresent(List<String> keys) {
        List<String> missing = new ArrayList<>();
        for (String code : CODES) {
            for (String key : keys) {
                if (!LANGS.get(code).isString(key) || LANGS.get(code).getString(key).isBlank()) missing.add(code + ": " + key);
            }
        }
        assertTrue(missing.isEmpty(), "missing or empty texts: " + missing);
    }

    @Test
    void everySettingHasLabelAndDescription() {
        List<String> keys = new ArrayList<>();
        for (Setting s : Settings.ALL) {
            keys.add("gui.settings." + s.key() + ".label");
            keys.add("gui.settings." + s.key() + ".description");
        }
        assertAllPresent(keys);
    }

    @Test
    void settingsWhereZeroIsSpecialExplainWhatZeroMeans() {
        assertAllPresent(ZERO_MEANS_SOMETHING.stream().map(k -> "gui.settings." + k + ".zero").toList());
    }

    @Test
    void everyEnumOptionHasALabel() {
        List<String> keys = new ArrayList<>();
        for (Setting s : Settings.ALL) {
            for (String option : s.options()) keys.add("gui.options." + s.key() + "." + option);
        }
        assertFalse(keys.isEmpty(), "there are enum settings");
        assertAllPresent(keys);
    }

    @Test
    void everySectionHasLabelAndDescription() {
        List<String> keys = new ArrayList<>();
        for (String section : sections()) {
            keys.add("gui.sections." + section + ".label");
            keys.add("gui.sections." + section + ".description");
        }
        assertAllPresent(keys);
    }

    @Test
    void everyRejectionHasAMessage() {
        assertAllPresent(Arrays.stream(Checks.Rejection.values()).map(r -> "gui.reject." + kebab(r)).toList());
    }

    @Test
    void rejectionsAreAdminChatMessagesThatSayWhatToDoNext() {
        List<String> bad = new ArrayList<>();
        for (String code : CODES) {
            YamlConfiguration y = LANGS.get(code);
            for (Checks.Rejection r : Checks.Rejection.values()) {
                String text = y.getString("gui.reject." + kebab(r), "");
                if (!ADMIN_MESSAGE.matcher(text).matches()) bad.add(code + ": " + kebab(r) + " needs '<prefix> ' and a color code");
            }
            String range = y.getString("gui.reject.out-of-range", "");
            if (!range.contains("{0}") || !range.contains("{1}")) bad.add(code + ": out-of-range needs {0} and {1}");
            String minimum = y.getString(OUT_OF_RANGE_MINIMUM, "");
            if (!ADMIN_MESSAGE.matcher(minimum).matches()) bad.add(code + ": out-of-range-minimum needs '<prefix> ' and a color code");
            if (!minimum.contains("{0}") || minimum.contains("{1}")) bad.add(code + ": out-of-range-minimum needs {0} and no {1}");
            if (!y.getString("gui.reject.not-a-number", "").contains("0.5")) bad.add(code + ": not-a-number must show 0.5 as the format");
        }
        assertTrue(bad.isEmpty(), bad.toString());
    }

    private static List<String> descriptionKeys() {
        List<String> keys = new ArrayList<>();
        for (String section : sections()) keys.add("gui.sections." + section + ".description");
        for (Setting s : Settings.ALL) keys.add("gui.settings." + s.key() + ".description");
        return keys;
    }

    @Test
    void descriptionsReturnToGrayAfterEveryYellowSpan() {
        List<String> bad = new ArrayList<>();
        for (String code : CODES) {
            for (String key : descriptionKeys()) {
                String text = LANGS.get(code).getString(key, "");
                if (!text.startsWith("&7")) bad.add(code + ": " + key + " must start with &7");
                if (YELLOW_SPAN.matcher(text).replaceAll("").contains("&e")) bad.add(code + ": " + key + " has a &e that never returns to &7");
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    @Test
    void quantitiesInDescriptionsAreYellow() {
        List<String> bad = new ArrayList<>();
        for (String code : CODES) {
            for (String key : descriptionKeys()) {
                String outside = YELLOW_SPAN.matcher(LANGS.get(code).getString(key, "")).replaceAll("").replaceAll("&[0-9a-f]", "");
                if (outside.matches("(?s).*\\d.*")) bad.add(code + ": " + key + " has a number outside a yellow span: " + outside);
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    @Test
    void labelsOptionsAndZeroTextsHaveNoColorCodes() {
        List<String> bad = new ArrayList<>();
        for (String code : CODES) {
            YamlConfiguration y = LANGS.get(code);
            for (String section : sections()) addIfColored(bad, code, y, "gui.sections." + section + ".label");
            for (Setting s : Settings.ALL) {
                addIfColored(bad, code, y, "gui.settings." + s.key() + ".label");
                addIfColored(bad, code, y, "gui.settings." + s.key() + ".zero");
                for (String option : s.options()) addIfColored(bad, code, y, "gui.options." + s.key() + "." + option);
            }
        }
        assertTrue(bad.isEmpty(), "the menu colors these itself: " + bad);
    }

    private static void addIfColored(List<String> bad, String code, YamlConfiguration y, String key) {
        if (y.getString(key, "").contains("&")) bad.add(code + ": " + key);
    }

    /** Whether a key under one of the runtime-built families still names something that exists. */
    private static boolean known(String key) {
        String[] p = key.split("\\.");
        if (key.startsWith("gui.sections.")) {
            return p.length == 4 && sections().contains(p[2]) && List.of("label", "description").contains(p[3]);
        }
        if (key.startsWith("gui.reject.")) {
            return Arrays.stream(Checks.Rejection.values()).anyMatch(r -> key.equals("gui.reject." + kebab(r)))
                    || key.equals(OUT_OF_RANGE_MINIMUM);
        }
        String rest = key.substring(key.indexOf('.', 4) + 1);
        String tail = rest.substring(rest.lastIndexOf('.') + 1);
        Setting s = Settings.get(rest.substring(0, Math.max(0, rest.lastIndexOf('.'))));
        if (s == null) return false;
        if (key.startsWith("gui.options.")) return s.options().contains(tail);
        return tail.equals("zero") ? ZERO_MEANS_SOMETHING.contains(s.key()) : List.of("label", "description").contains(tail);
    }

    @Test
    void noKeyUnderTheRuntimeFamiliesIsStale() {
        List<String> stale = new ArrayList<>();
        for (String code : CODES) {
            YamlConfiguration y = LANGS.get(code);
            for (String key : y.getKeys(true)) {
                boolean family = key.startsWith("gui.settings.") || key.startsWith("gui.options.")
                        || key.startsWith("gui.sections.") || key.startsWith("gui.reject.");
                if (family && y.isString(key) && !known(key)) stale.add(code + ": " + key);
            }
        }
        assertTrue(stale.isEmpty(), "keys that name nothing the menu builds: " + stale);
    }
}
