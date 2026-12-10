package org.callv2.daynightpvp.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Default-file work: archive a 1.x configuration on first start, and create any default file that is missing (also on reload). */
public final class Bootstrap {

    public static final List<String> BUNDLED_LANGS = List.of("en-US", "pt-BR");
    private static final String DEFAULT_PROFILE_FILE = "profiles/" + ConfigStore.DEFAULT_PROFILE + ".yml";

    private Bootstrap() {
    }

    public static void prepare(JavaPlugin plugin) {
        File dir = plugin.getDataFolder();
        boolean fresh = isFresh(dir);
        if (is1x(dir)) {
            archive(plugin, dir);
            fresh = isFresh(dir);
        }
        restore(plugin, fresh);
    }

    /** Unlike {@link #prepare}, never archives 1.x files; returns only the files that exist after the attempt. */
    public static List<String> restoreMissing(JavaPlugin plugin) {
        return restore(plugin, isFresh(plugin.getDataFolder()));
    }

    /** True when there is neither a config.yml nor a worlds/ folder: an empty worlds/ is a choice, not a fresh install. */
    static boolean isFresh(File dir) {
        return !new File(dir, "config.yml").exists() && !new File(dir, "worlds").exists();
    }

    /** Paths are relative to dir. */
    static List<String> missing(File dir, boolean seedWorld) {
        List<String> wanted = new ArrayList<>();
        wanted.add("config.yml");
        wanted.add(DEFAULT_PROFILE_FILE);
        if (seedWorld) wanted.add("worlds/world.yml");
        // an existing ranks/ folder, even an empty one, is a choice: only a missing folder gets the example back
        if (!new File(dir, "ranks").exists()) wanted.add("ranks/vip.yml");
        for (String code : BUNDLED_LANGS) wanted.add("lang/" + code + ".yml");
        wanted.removeIf(rel -> new File(dir, rel).exists());
        return wanted;
    }

    private static List<String> restore(JavaPlugin plugin, boolean seedWorld) {
        File dir = plugin.getDataFolder();
        List<String> restored = new ArrayList<>();
        for (String rel : missing(dir, seedWorld)) {
            if (rel.equals(DEFAULT_PROFILE_FILE)) writeDefaultProfile(plugin);
            else plugin.saveResource(rel, false);
            // a write that failed must not be reported as restored
            if (new File(dir, rel).isFile()) restored.add(rel);
        }
        return restored;
    }

    /** A 1.x folder has a config.yml with a "version" key and no "config-version". */
    static boolean is1x(File dir) {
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

    /** Moves config.yml and lang/ into backup-1.x (or backup-1.x-2, ...: an existing backup is never touched). */
    static Path archive1x(File dir) throws IOException {
        Path backup = dir.toPath().resolve("backup-1.x");
        for (int n = 2; Files.exists(backup); n++) backup = dir.toPath().resolve("backup-1.x-" + n);
        Files.createDirectories(backup);
        Files.move(new File(dir, "config.yml").toPath(), backup.resolve("config.yml"));
        File lang = new File(dir, "lang");
        if (lang.isDirectory()) Files.move(lang.toPath(), backup.resolve("lang"));
        return backup;
    }

    private static void archive(JavaPlugin plugin, File dir) {
        try {
            Path backup = archive1x(dir);
            plugin.getLogger().warning("Found a 1.x configuration. It was moved to " + backup.getFileName() + "/ and new files were created: 2.0 uses a new layout, so copy your settings over by hand.");
        } catch (IOException e) {
            plugin.getLogger().severe("Could not archive the 1.x configuration, the files were left untouched: " + e.getMessage());
        }
    }

    /** The default profile is generated from the settings table, so it always lists every key with its range. */
    private static void writeDefaultProfile(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), DEFAULT_PROFILE_FILE);
        try {
            Files.createDirectories(file.getParentFile().toPath());
            Files.writeString(file.toPath(), ProfileTemplate.render());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not write " + file.getName() + ", built-in defaults will be used: " + e.getMessage());
        }
    }
}
