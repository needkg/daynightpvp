package org.callv2.daynightpvp;

import org.bukkit.configuration.file.YamlConfiguration;
import org.callv2.daynightpvp.config.ProfileTemplate;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Texts admins and players read are written for them, not for whoever debugs the plugin. */
class TextRulesTest {

    private static final List<String> CODES = List.of("en-US", "pt-BR");
    /** Distributed files outside lang/ and the generated default profile. */
    private static final List<String> STATIC_FILES = List.of("config.yml", "worlds/world.yml", "ranks/vip.yml", "plugin.yml");
    private static final Pattern IMPLEMENTATION_TERM = Pattern.compile(
            "\\b(?:tick|thread|cache|throttle|delay|interval|cooldown|intervalo|atraso)s?\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS);
    /** Abbreviations and contractions, including a number glued to an "s" for seconds. */
    private static final Pattern ABBREVIATION = Pattern.compile(
            "(?<!\\w)(?:e\\.g\\.|i\\.e\\.|etc\\.|N/[AD])(?!\\w)|\\{\\d\\}s\\b|\\b\\w+n't\\b", Pattern.CASE_INSENSITIVE);
    /** Portuguese words typed without their accents. */
    private static final Pattern MISSING_ACCENT = Pattern.compile(
            "\\b(?:nao|voce|voces)\\b|\\w+(?:cao|coes)\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS);
    /** "&7Interval" has no word boundary before the I, so color codes become spaces before scanning. */
    private static final Pattern COLOR_CODE = Pattern.compile("&(?:#[0-9a-fA-F]{6}|[0-9a-fk-orA-FK-OR])");
    /** The prefix ends in dark gray, so the text after it must set its own color. */
    private static final Pattern PREFIXED_MESSAGE = Pattern.compile("<prefix> &(?:[0-9a-f]|#[0-9a-fA-F]{6}).*", Pattern.DOTALL);
    /** Fragments inserted into commands.help.line, so they are not messages by themselves. */
    private static final List<String> HELP_DESCRIPTIONS = List.of("commands.help.help", "commands.help.status", "commands.help.reload", "commands.help.pvp", "commands.help.why", "commands.help.top", "commands.help.stats", "commands.help.ranking");
    private static final List<String> PLAYER_GROUPS = List.of("phase", "pvp-blocked", "protection", "death", "placeholders", "sleep");

    private static String resourceText(String path) throws IOException {
        try (var in = TextRulesTest.class.getResourceAsStream("/" + path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String bundledText(String code) throws IOException {
        return resourceText("lang/" + code + ".yml");
    }

    private static YamlConfiguration lang(String code) throws IOException {
        return YamlConfiguration.loadConfiguration(new StringReader(bundledText(code)));
    }

    private static void scan(Pattern pattern, String source, String text, List<String> found) {
        String[] lines = text.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            Matcher m = pattern.matcher(COLOR_CODE.matcher(lines[i]).replaceAll(" "));
            while (m.find()) found.add(source + ":" + (i + 1) + " '" + m.group() + "' in: " + lines[i].strip());
        }
    }

    /** Raw file text, so comments (which admins read too) are covered along with the values. */
    @Test
    void noImplementationTermsInLangOrDistributedFiles() throws IOException {
        List<String> found = new ArrayList<>();
        for (String code : CODES) scan(IMPLEMENTATION_TERM, "lang/" + code + ".yml", bundledText(code), found);
        scan(IMPLEMENTATION_TERM, "profiles/default.yml", ProfileTemplate.render(), found);
        for (String file : STATIC_FILES) scan(IMPLEMENTATION_TERM, file, resourceText(file), found);
        assertTrue(found.isEmpty(), "implementation terms in texts people read:\n" + String.join("\n", found));
    }

    @Test
    void noAbbreviationsInTextsPeopleRead() throws IOException {
        List<String> found = new ArrayList<>();
        for (String code : CODES) scan(ABBREVIATION, "lang/" + code + ".yml", bundledText(code), found);
        scan(ABBREVIATION, "profiles/default.yml", ProfileTemplate.render(), found);
        for (String file : STATIC_FILES) scan(ABBREVIATION, file, resourceText(file), found);
        assertTrue(found.isEmpty(), "abbreviations in texts people read:\n" + String.join("\n", found));
    }

    @Test
    void portugueseTextKeepsItsAccents() throws IOException {
        List<String> found = new ArrayList<>();
        scan(MISSING_ACCENT, "lang/pt-BR.yml", bundledText("pt-BR"), found);
        assertTrue(found.isEmpty(), "words missing their accents:\n" + String.join("\n", found));
    }

    @Test
    void adminChatMessagesCarryThePrefixAndPlayerMessagesDoNot() throws IOException {
        List<String> bad = new ArrayList<>();
        for (String code : CODES) {
            YamlConfiguration y = lang(code);
            for (String key : y.getKeys(true)) {
                if (!y.isString(key)) continue;
                String text = y.getString(key);
                boolean admin = (key.startsWith("gui.feedback.") || key.startsWith("gui.input."))
                        && !key.endsWith("-button") && !key.endsWith("-word")
                        || key.startsWith("commands.help.") && !HELP_DESCRIPTIONS.contains(key)
                        || adminOnlyMessage(key);
                if (admin && !text.contains("<prefix>")) bad.add(code + ": " + key + " is a message to administrators and needs <prefix>");
                boolean player = PLAYER_GROUPS.contains(key.split("\\.")[0]) || key.startsWith("status.player.");
                if (player && (text.contains("<prefix>") || text.contains("DayNightPvP"))) {
                    bad.add(code + ": " + key + " is a message to players and must not name the plugin");
                }
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** Only administrators and the console reach these; update.click is a link, so it cannot carry the prefix. */
    private static boolean adminOnlyMessage(String key) {
        return key.startsWith("commands.reload.") || key.startsWith("commands.world.")
                || key.startsWith("status.") && !key.startsWith("status.player.")
                || key.startsWith("update.") && !key.equals("update.click");
    }

    @Test
    void aquaIsOnlyForPlayerNames() throws IOException {
        List<String> bad = new ArrayList<>();
        for (String code : CODES) {
            YamlConfiguration y = lang(code);
            for (String key : y.getKeys(true)) {
                if (y.isString(key) && y.getString(key).contains("&b{") && !key.startsWith("death.") && !key.startsWith("why.") && !key.startsWith("ranking.")) {
                    bad.add(code + ": " + key + " colors a value aqua, which is reserved for player names");
                }
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    @Test
    void everyPrefixedMessageSetsItsOwnColorRightAfterThePrefix() throws IOException {
        List<String> bad = new ArrayList<>();
        for (String code : CODES) {
            YamlConfiguration y = lang(code);
            for (String key : y.getKeys(true)) {
                if (y.isString(key) && y.getString(key).contains("<prefix>") && !PREFIXED_MESSAGE.matcher(y.getString(key)).matches()) {
                    bad.add(code + ": " + key + " must read '<prefix> &<color>...'");
                }
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }
}
