package org.callv2.daynightpvp.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.callv2.daynightpvp.lang.Colors;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

/** One-shot conversion of a 1.x data folder (config.yml version 20, lang files version 16 or 17) to the 2.0 layout. */
public final class Migration1x {

    public static final int LEGACY_CONFIG_VERSION = 20;
    /** 1.2.9.0, the newest published 1.x, ships lang 16; 17 only exists in the unreleased 1.2.10. */
    public static final int MIN_LEGACY_LANG_VERSION = 16;
    private static final int STOCK_LANG_VERSION = 16;

    public record Result(boolean migrated, List<String> report) {
    }

    /** old key (under worlds.<w>) -> new key. Keys with special handling are not listed here. */
    private static final String[][] MAP = {
            {"day-night-duration.enabled", "clock.custom-duration"},
            {"day-night-duration.day-duration", "clock.day-seconds"},
            {"day-night-duration.night-duration", "clock.night-seconds"},
            {"boss-bar.time-remaining", "notify.boss-bar.enabled"},
            {"automatic-difficulty.enabled", "difficulty.enabled"},
            {"automatic-difficulty.day", "difficulty.day"},
            {"automatic-difficulty.night", "difficulty.night"},
            {"pvp-settings.keep-inventory-when-killed-by-player", "pvp.keep-inventory-when-killed-by-player"},
            {"notify-players.chat.day-night-starts", "notify.chat.phase-change"},
            {"notify-players.chat.hit-another-player-during-day", "notify.chat.blocked-hit"},
            {"notify-players.title.enabled", "notify.title.enabled"},
            {"notify-players.title.fade-in", "notify.title.fade-in"},
            {"notify-players.title.stay", "notify.title.stay"},
            {"notify-players.title.fade-out", "notify.title.fade-out"},
            {"notify-players.sound.enabled", "notify.sound.enabled"},
            {"notify-players.sound.day.sound", "notify.sound.day.sound"},
            {"notify-players.sound.day.volume", "notify.sound.day.volume"},
            {"notify-players.sound.night.sound", "notify.sound.night.sound"},
            {"notify-players.sound.night.volume", "notify.sound.night.volume"},
            {"vault.lose-money-on-death.enabled", "economy.lose-money-on-death.enabled"},
            {"vault.lose-money-on-death.only-at-night", "economy.lose-money-on-death.only-at-night"},
            {"vault.lose-money-on-death.killer-reward-money", "economy.lose-money-on-death.killer-reward-money"},
            {"grief-prevention.pvp-in-land", "grief-prevention.allow-pvp-in-claims"},
    };

    private Migration1x() {
    }

    /** A 1.x folder has config.yml with a "version" key and no "config-version". */
    public static boolean needed(File dir) {
        File f = new File(dir, "config.yml");
        if (!f.isFile()) return false;
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(f);
        } catch (IOException | InvalidConfigurationException e) {
            return false;
        }
        return y.contains("version") && !y.contains("config-version");
    }

    /**
     * @param soundKey   legacy enum name (ENTITY_GHAST_AMBIENT) to namespaced key, or null when unknown
     * @param bundledLang opens a bundled 2.0 lang resource by code, or null
     */
    public static Result run(File dir, Function<String, String> soundKey, Function<String, InputStream> bundledLang) throws IOException {
        List<String> report = new ArrayList<>();
        File configFile = new File(dir, "config.yml");
        YamlConfiguration old = new YamlConfiguration();
        try {
            old.load(configFile);
        } catch (InvalidConfigurationException e) {
            throw new IOException("config.yml is not readable: " + e.getMessage(), e);
        }

        File backup = backup(dir);
        report.add("Backed up the 1.x files to " + backup.getName() + "/");

        String language = old.getString("language", "en-US");
        boolean updateChecker = old.getBoolean("update-checker", true);
        int version = old.getInt("version", 0);
        ConfigurationSection oldWorlds = old.getConfigurationSection("worlds");

        convertLang(dir, backup, bundledLang, report);

        if (version < LEGACY_CONFIG_VERSION || oldWorlds == null) {
            report.add("config.yml is version " + version + " (older than " + LEGACY_CONFIG_VERSION + "): starting with a fresh configuration");
        } else {
            File worldsDir = new File(dir, "worlds");
            Files.createDirectories(worldsDir.toPath());
            for (String world : oldWorlds.getKeys(false)) {
                ConfigurationSection src = oldWorlds.getConfigurationSection(world);
                if (src == null) continue;
                convertWorld(world, src, worldsDir, soundKey, report);
            }
        }

        Files.writeString(configFile.toPath(), "# DayNightPvP - global settings (migrated from 1.x).\n"
                + "# Per-world settings live in worlds/<world>.yml; reusable groups of settings live in profiles/<name>.yml.\n\n"
                + "# Internal marker. Do not modify.\n"
                + "config-version: 2\n\n"
                + "update-checker: " + updateChecker + "\n\n"
                + "language: " + (ConfigStore.isLangCode(language) ? language : "en-US") + "\n");

        Files.writeString(new File(dir, "migration-report.txt").toPath(), String.join("\n", report) + "\n");
        return new Result(true, report);
    }

    private static File backup(File dir) throws IOException {
        File target = new File(dir, "backup-1.x");
        if (target.exists()) target = new File(dir, "backup-1.x-" + System.currentTimeMillis());
        Files.createDirectories(target.toPath());
        Files.copy(new File(dir, "config.yml").toPath(), new File(target, "config.yml").toPath(), StandardCopyOption.REPLACE_EXISTING);
        File lang = new File(dir, "lang");
        if (lang.isDirectory()) {
            Path dest = new File(target, "lang").toPath();
            Files.createDirectories(dest);
            try (Stream<Path> files = Files.list(lang.toPath())) {
                for (Path p : (Iterable<Path>) files::iterator) {
                    if (Files.isRegularFile(p)) Files.copy(p, dest.resolve(p.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        return target;
    }

    private static void convertWorld(String world, ConfigurationSection src, File worldsDir,
                                     Function<String, String> soundKey, List<String> report) throws IOException {
        YamlConfiguration out = new YamlConfiguration();
        out.options().setHeader(List.of("Migrated from 1.x. Only settings that differ from profiles/default.yml are listed."));
        out.set("profile", ConfigStore.DEFAULT_PROFILE);

        boolean automatic = src.getBoolean("automatic-pvp.enabled", true);
        if (!automatic) {
            out.set("pvp.mode", "always");
            report.add(world + ": automatic-pvp.enabled=false -> pvp.mode: always (1.x left PvP on in that case)");
        }
        if (src.contains("automatic-pvp.day-end")) {
            Object dayEnd = src.get("automatic-pvp.day-end");
            if (dayEnd instanceof Number n && n.longValue() >= 24000) {
                if (automatic) out.set("pvp.mode", "never");
                report.add(world + ": day-end " + n + " means the night never comes -> " + (automatic ? "pvp.mode: never" : "ignored"));
            } else {
                put(out, world, "pvp.day-end", dayEnd, report);
            }
        }

        for (String[] m : MAP) {
            if (!src.contains(m[0])) continue;
            Object value = src.get(m[0]);
            if (m[1].endsWith(".sound") && value instanceof String legacy) {
                String key = legacy.contains(":") ? legacy : soundKey.apply(legacy);
                if (key == null) {
                    report.add(world + ": sound '" + legacy + "' was not found, using the default for " + m[1]);
                    continue;
                }
                value = key;
            }
            put(out, world, m[1], value, report);
        }

        File file = new File(worldsDir, ConfigStore.encodeFileName(world) + ".yml");
        if (!ConfigStore.encodeFileName(world).equals(world)) out.set("world", world);
        out.save(file);
        report.add(world + ": wrote worlds/" + file.getName());
    }

    /** Writes the value only when it is valid and differs from the 2.0 default (which equals the 1.x shipped value). */
    private static void put(YamlConfiguration out, String world, String key, Object value, List<String> report) {
        Setting s = Settings.get(key);
        try {
            Object checked = s.check(value);
            if (!sameValue(checked, s.check(s.def()))) out.set(key, value instanceof Number n && s.type() == Setting.Type.INT ? (Object) n.intValue() : value);
        } catch (IllegalArgumentException e) {
            report.add(world + ": " + key + " = '" + value + "' is invalid (" + e.getMessage() + "), using the default");
        }
    }

    private static boolean sameValue(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) return x.doubleValue() == y.doubleValue();
        return Objects.equals(a, b);
    }

    private static void convertLang(File dir, File backup, Function<String, InputStream> bundledLang, List<String> report) throws IOException {
        File langDir = new File(dir, "lang");
        File[] files = langDir.listFiles(f -> f.isFile() && f.getName().endsWith(".yml"));
        if (files == null) return;
        for (File f : files) {
            String code = f.getName().substring(0, f.getName().length() - ".yml".length());
            YamlConfiguration old = new YamlConfiguration();
            try {
                old.load(f);
            } catch (IOException | InvalidConfigurationException e) {
                report.add("lang/" + f.getName() + ": unreadable, replaced by the bundled file");
                Files.delete(f.toPath());
                continue;
            }
            int version = old.getInt("version", 0);
            if (version < MIN_LEGACY_LANG_VERSION) {
                report.add("lang/" + f.getName() + ": older than version " + MIN_LEGACY_LANG_VERSION + ", replaced by the bundled file");
                Files.delete(f.toPath());
                continue;
            }
            YamlConfiguration merged = loadBundled(bundledLang, code);
            if (merged == null) merged = loadBundled(bundledLang, "en-US");
            if (merged == null) merged = new YamlConfiguration();
            // the 1.2.9.0 default texts are replaced by the 2.0 ones; only what the server changed is carried over
            YamlConfiguration stock = version == STOCK_LANG_VERSION ? loadStockLang(code) : null;
            int kept = 0;
            for (String key : old.getKeys(false)) {
                if (key.equals("version") || !old.isString(key)) continue;
                String text = Colors.fromLegacy(old.getString(key));
                if (stock != null && stock.isString(key) && Colors.fromLegacy(stock.getString(key)).equals(text)) continue;
                merged.set(key, text);
                kept++;
            }
            merged.set("lang-version", 2);
            merged.save(f);
            report.add("lang/" + f.getName() + ": kept " + kept + " customized messages in the 2.0 color syntax" + (stock != null ? " (unmodified 1.x texts use the 2.0 defaults)" : ""));
        }
    }

    /** The lang file exactly as 1.2.9.0 shipped it, or null for a language it did not ship. */
    private static YamlConfiguration loadStockLang(String code) throws IOException {
        return loadBundled(c -> Migration1x.class.getResourceAsStream("/legacy/lang-v16/" + c + ".yml"), code);
    }

    private static YamlConfiguration loadBundled(Function<String, InputStream> bundled, String code) throws IOException {
        InputStream in = bundled.apply(code);
        if (in == null) return null;
        YamlConfiguration y = new YamlConfiguration();
        try (in; InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            y.load(r);
        } catch (InvalidConfigurationException e) {
            return null;
        }
        return y;
    }
}
