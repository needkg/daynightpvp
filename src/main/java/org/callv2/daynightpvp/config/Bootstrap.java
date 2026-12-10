package org.callv2.daynightpvp.config;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Default-file work: migrate a 1.x configuration on first start, and create any default file that is missing (also on reload). */
public final class Bootstrap {

    public static final List<String> BUNDLED_LANGS = List.of("en-US", "pt-BR", "es-ES", "ru-RU");
    private static final String DEFAULT_PROFILE_FILE = "profiles/" + ConfigStore.DEFAULT_PROFILE + ".yml";

    private Bootstrap() {
    }

    public static void prepare(JavaPlugin plugin) {
        File dir = plugin.getDataFolder();
        boolean fresh = isFresh(dir);
        if (Migration1x.needed(dir)) {
            migrate(plugin, dir);
            fresh = !new File(dir, "worlds").exists();
        }
        restore(plugin, fresh);
    }

    /** Unlike {@link #prepare}, never migrates 1.x files; returns only the files that exist after the attempt. */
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

    private static void migrate(JavaPlugin plugin, File dir) {
        try {
            Migration1x.Result r = Migration1x.run(dir, Bootstrap::soundKeyFromLegacyName, code -> plugin.getResource("lang/" + code + ".yml"));
            plugin.getLogger().info("Migrated the 1.x configuration (details in migration-report.txt):");
            r.report().forEach(line -> plugin.getLogger().info("  " + line));
        } catch (IOException e) {
            plugin.getLogger().severe("Could not migrate the 1.x configuration, the files were left untouched: " + e.getMessage());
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

    /** 1.x stored sounds as enum names (ENTITY_GHAST_AMBIENT); find the registry entry whose key matches. */
    static String soundKeyFromLegacyName(String legacy) {
        for (Sound s : Bukkit.getRegistry(Sound.class)) {
            NamespacedKey k = s.getKey();
            if (k.getKey().toUpperCase().replace('.', '_').equals(legacy)) return k.toString();
        }
        return null;
    }
}
