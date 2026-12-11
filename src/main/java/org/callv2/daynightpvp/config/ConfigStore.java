package org.callv2.daynightpvp.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Reads config.yml, profiles/ and worlds/ into immutable snapshots. Never throws on bad user input: it warns and falls back. */
public final class ConfigStore {

    public static final String DEFAULT_PROFILE = "default";
    private static final Pattern TIER_NAME = Pattern.compile(NameRules.SLUG_CHARS + "+");
    private static final Pattern LANG_CODE = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    public static boolean isLangCode(String s) {
        return LANG_CODE.matcher(s).matches();
    }
    private static final String INVALID_FILE_CHARS = "/\\:*?\"<>|%";

    /**
     * @param brokenWorlds worlds whose file exists but could not be parsed (callers keep the last good settings).
     * @param profiles     validated layer of every profile file by name, used or not; always has "default".
     */
    public record Loaded(String language, boolean updateChecker, Map<String, WorldSettings> worlds,
                         Set<String> brokenWorlds, List<String> warnings, Map<String, Tier> tiers,
                         Map<String, Map<String, Object>> profiles, RankingConfig ranking) {
    }

    private ConfigStore() {
    }

    public static Loaded load(File dir) {
        return load(dir, null);
    }

    /**
     * @param previous the settings in use now, or null. A world file that no longer parses keeps its last good
     *                 settings from here instead of silently dropping the world.
     */
    public static Loaded load(File dir, Loaded previous) {
        List<String> warnings = new ArrayList<>();

        String language = "en-US";
        boolean updateChecker = true;
        RankingConfig ranking = RankingConfig.defaults();
        File configFile = new File(dir, "config.yml");
        if (configFile.isFile()) {
            YamlConfiguration y = read(configFile, warnings);
            if (y != null) {
                String lang = y.getString("language", "en-US");
                if (isLangCode(lang)) {
                    language = lang;
                } else {
                    warnings.add("config.yml: language '" + lang + "' is not a valid language code, using en-US");
                }
                if (y.isBoolean("update-checker")) {
                    updateChecker = y.getBoolean("update-checker");
                } else if (y.contains("update-checker")) {
                    warnings.add("config.yml: update-checker must be true or false, using true");
                }
                ranking = RankingConfig.read(y, warnings);
            }
        }

        Map<String, Map<String, Object>> profiles = new HashMap<>();
        for (File f : yamlFiles(new File(dir, "profiles"))) {
            String name = stripExt(f.getName());
            YamlConfiguration y = read(f, warnings);
            profiles.put(name, y == null ? Map.of() : readLayer(y, "profiles/" + f.getName(), warnings));
        }
        profiles.putIfAbsent(DEFAULT_PROFILE, Map.of());

        Map<String, WorldSettings> worlds = new LinkedHashMap<>();
        Set<String> broken = new LinkedHashSet<>();
        Set<String> seenLower = new LinkedHashSet<>();
        for (File f : yamlFiles(new File(dir, "worlds"))) {
            String rel = "worlds/" + f.getName();
            String fileWorld = decodeFileName(stripExt(f.getName()));
            YamlConfiguration y = read(f, warnings);
            if (y == null) {
                broken.add(fileWorld);
                continue;
            }
            String world = y.getString("world", fileWorld);
            if (!seenLower.add(world.toLowerCase(Locale.ROOT))) {
                warnings.add(rel + ": world '" + world + "' is already defined by another file, ignoring this one");
                continue;
            }
            String profile = y.getString("profile", DEFAULT_PROFILE);
            if (!profiles.containsKey(profile)) {
                warnings.add(rel + ": profile '" + profile + "' does not exist, using '" + DEFAULT_PROFILE + "'");
                profile = DEFAULT_PROFILE;
            }
            worlds.put(world, new WorldSettings(world, profile, profiles.get(profile), readLayer(y, rel, warnings)));
        }
        if (previous != null) {
            for (String name : broken) {
                WorldSettings old = previous.worlds().get(name);
                if (old != null) worlds.put(name, old);
            }
        }
        return new Loaded(language, updateChecker, worlds, broken, warnings, loadTiers(dir, previous, warnings),
                Map.copyOf(profiles), ranking);
    }

    private static Map<String, Tier> loadTiers(File dir, Loaded previous, List<String> warnings) {
        Map<String, Tier> tiers = new LinkedHashMap<>();
        for (File f : yamlFiles(new File(dir, "tiers"))) {
            String rel = "tiers/" + f.getName();
            String name = stripExt(f.getName()).toLowerCase(Locale.ROOT);
            if (!TIER_NAME.matcher(name).matches()) {
                warnings.add(rel + ": tier names may only use letters, digits, '_' and '-' (ignored)");
                continue;
            }
            // the menu and the permission use the lowercase name, so a file named otherwise could not be found again to be edited
            if (!f.getName().equals(name + ".yml")) {
                warnings.add(rel + ": the file name of a tier must be in lowercase, so this tier was ignored. Please rename the file to "
                        + name + ".yml and reload the plugin.");
                continue;
            }
            if (tiers.containsKey(name)) {
                warnings.add(rel + ": tier '" + name + "' is already defined by another file, ignoring this one");
                continue;
            }
            YamlConfiguration y = read(f, warnings);
            if (y != null) {
                tiers.put(name, readTier(y, name, rel, warnings));
            } else if (previous != null && previous.tiers().containsKey(name)) {
                tiers.put(name, previous.tiers().get(name));
            }
        }
        return tiers;
    }

    private static Tier readTier(YamlConfiguration y, String name, String rel, List<String> warnings) {
        int priority = 0;
        if (y.isInt("priority")) priority = y.getInt("priority");
        else if (y.contains("priority")) warnings.add(rel + ": 'priority' must be a whole number (using 0)");
        Map<String, Object> layer = new HashMap<>();
        readLayer(y, rel, warnings, Set.of("priority")).forEach((key, value) -> {
            if (Settings.PER_PLAYER.contains(key)) layer.put(key, value);
            else warnings.add(rel + ": '" + key + "' cannot be set in a tier (ignored)");
        });
        return new Tier(name, priority, Map.copyOf(layer));
    }

    /** Validated values of the known keys present in the file; invalid or unknown keys produce a warning. */
    static Map<String, Object> readLayer(YamlConfiguration y, String where, List<String> warnings) {
        return readLayer(y, where, warnings, Set.of());
    }

    /** @param extraTopLevel file keys that are not settings but must not be reported as unknown. */
    private static Map<String, Object> readLayer(YamlConfiguration y, String where, List<String> warnings, Set<String> extraTopLevel) {
        Map<String, Object> layer = new HashMap<>();
        for (Setting s : Settings.ALL) {
            if (!y.contains(s.key())) continue;
            try {
                layer.put(s.key(), s.check(y.get(s.key())));
            } catch (IllegalArgumentException e) {
                warnings.add(where + ": '" + s.key() + "' " + e.getMessage() + " (ignored)");
            }
        }
        for (String path : y.getKeys(true)) {
            if (path.equals("profile") || path.equals("world") || path.equals("events") || path.startsWith("events.")
                    || extraTopLevel.contains(path)) continue;
            if (Settings.get(path) != null || Settings.isSection(path)) continue;
            if (isInsideSetting(path)) continue;
            warnings.add(where + ": unknown setting '" + path + "' (ignored)");
        }
        return layer;
    }

    /** Children of list-valued settings never appear as keys, but a section under a known leaf would. */
    private static boolean isInsideSetting(String path) {
        int i = path.lastIndexOf('.');
        while (i > 0) {
            if (Settings.get(path.substring(0, i)) != null) return true;
            i = path.lastIndexOf('.', i - 1);
        }
        return false;
    }

    private static YamlConfiguration read(File f, List<String> warnings) {
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(f);
            return y;
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            warnings.add(f.getParentFile().getName() + "/" + f.getName() + ": cannot be read (" + firstLine(e.getMessage()) + ")");
            return null;
        }
    }

    private static String firstLine(String s) {
        if (s == null) return "unknown error";
        int n = s.indexOf('\n');
        return n < 0 ? s : s.substring(0, n);
    }

    public static List<File> yamlFiles(File dir) {
        File[] files = dir.listFiles(f -> f.isFile() && f.getName().endsWith(".yml"));
        if (files == null) return List.of();
        return Arrays.stream(files).sorted(Comparator.comparing(File::getName)).toList();
    }

    public static String stripExt(String name) {
        return name.substring(0, name.length() - ".yml".length());
    }

    /** File-name form of a world name: characters invalid in file names (and '%') become %XX. */
    public static String encodeFileName(String world) {
        StringBuilder sb = new StringBuilder();
        for (char c : world.toCharArray()) {
            if (c < 0x20 || INVALID_FILE_CHARS.indexOf(c) >= 0) {
                sb.append('%').append(String.format("%02X", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String decodeFileName(String name) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] bytes = name.getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] == '%' && i + 2 < bytes.length && isHex(bytes[i + 1]) && isHex(bytes[i + 2])) {
                out.write(Integer.parseInt(new String(bytes, i + 1, 2, StandardCharsets.US_ASCII), 16));
                i += 2;
            } else {
                out.write(bytes[i]);
            }
        }
        return out.toString(StandardCharsets.UTF_8);
    }

    private static boolean isHex(byte b) {
        return Character.digit((char) b, 16) >= 0;
    }
}
