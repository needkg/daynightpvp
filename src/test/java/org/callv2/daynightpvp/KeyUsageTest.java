package org.callv2.daynightpvp;

import org.bukkit.configuration.file.YamlConfiguration;
import org.callv2.daynightpvp.config.Settings;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Key strings are literals the compiler cannot check: a typo or a missed rename would only show up in a running server. */
class KeyUsageTest {

    /** Setting keys and lang keys share root names (protection), so a literal is fine if either file knows it. */
    private static final Pattern KEY_LITERAL = Pattern.compile("\"((?:time|pvp|protection|difficulty|notify|death-penalty|ranks|sleep"
            + "|phase|pvp-blocked|death|status|placeholders|update|commands|gui|why|override)(?:\\.[a-z0-9-]+)+)\"");
    /** The menu builds these from Settings and Checks.Rejection; GuiLangCoverageTest checks that none is missing. */
    private static final Pattern BUILT_AT_RUNTIME = Pattern.compile("^gui\\.(?:settings|options|sections|reject)\\.");
    private static final Pattern REMOVED_LITERAL = Pattern.compile("\"(?:clock|economy|grief-prevention|rewards)\\.");
    private static final Pattern PERMISSION_LITERAL = Pattern.compile("\"(dnp\\.[a-z]+)\"");
    private static final Pattern DECLARED_PERMISSION = Pattern.compile("(?m)^  (dnp\\.[a-z]+):");

    private static final List<String> NAMES = new ArrayList<>();
    private static final List<String> CODE = new ArrayList<>();
    private static final YamlConfiguration EN;

    static {
        try (Stream<Path> s = Files.walk(Path.of("src/main/java"))) {
            for (Path p : s.filter(p -> p.toString().endsWith(".java")).toList()) {
                NAMES.add(p.getFileName().toString());
                CODE.add(Files.readString(p));
            }
            try (var in = KeyUsageTest.class.getResourceAsStream("/lang/en-US.yml")) {
                EN = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean known(String key) {
        return Settings.get(key) != null || Settings.isSection(key) || EN.contains(key);
    }

    @Test
    void keysUsedInCodeExist() {
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < CODE.size(); i++) {
            Matcher m = KEY_LITERAL.matcher(CODE.get(i));
            while (m.find()) {
                if (!known(m.group(1))) bad.add(NAMES.get(i) + ": " + m.group(1));
            }
        }
        assertTrue(bad.isEmpty(), "unknown setting or lang keys: " + bad);
    }

    /** Notifier builds these as "phase." + day|night + ... and "notify.sound." + day|night + ..., which no literal scan sees. */
    private static List<String> dynamicLangKeys() {
        return Stream.concat(
                Stream.of("day", "night").flatMap(p -> Stream.of("chat", "title", "subtitle").map(x -> "phase." + p + "." + x)),
                // BlockCause#monitorKey builds these from the enum names
                Stream.of("self-immune", "target-immune", "target-protected", "world-day-only", "world-disabled", "claim",
                        "worldguard", "other-plugin").map(x -> "why.cause." + x)).toList();
    }

    @Test
    void keysBuiltAtRuntimeExist() {
        for (String p : List.of("day", "night")) {
            assertNotNull(Settings.get("notify.sound." + p + ".name"));
            assertNotNull(Settings.get("notify.sound." + p + ".volume"));
            assertNotNull(Settings.get("notify.sound." + p + ".pitch"));
        }
        for (String key : dynamicLangKeys()) assertTrue(EN.isString(key), key);
    }

    @Test
    void everyEnglishKeyIsUsed() {
        String code = String.join("\n", CODE);
        Set<String> dynamic = new HashSet<>(dynamicLangKeys());
        List<String> unused = new ArrayList<>();
        for (String key : EN.getKeys(true)) {
            if (EN.isConfigurationSection(key) || key.equals("lang-version") || dynamic.contains(key)) continue;
            if (BUILT_AT_RUNTIME.matcher(key).find()) continue;
            if (!code.contains("\"" + key + "\"")) unused.add(key);
        }
        assertTrue(unused.isEmpty(), "en-US keys no code uses: " + unused);
    }

    @Test
    void permissionsUsedInCodeAreDeclared() throws IOException {
        Set<String> declared = new HashSet<>();
        Matcher d = DECLARED_PERMISSION.matcher(Files.readString(Path.of("src/main/resources/plugin.yml")));
        while (d.find()) declared.add(d.group(1));
        Set<String> used = new HashSet<>();
        for (String code : CODE) {
            Matcher m = PERMISSION_LITERAL.matcher(code);
            while (m.find()) used.add(m.group(1));
        }
        assertEquals(declared, used);
    }

    @Test
    void noRemovedSectionsLinger() {
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < CODE.size(); i++) {
            if (REMOVED_LITERAL.matcher(CODE.get(i)).find()) bad.add(NAMES.get(i));
        }
        assertTrue(bad.isEmpty(), "files still using removed sections: " + bad);
    }
}
