package org.callv2.daynightpvp.config;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

/** First-start work: migrate a 1.x configuration if there is one, then create any default file that is missing. */
public final class Bootstrap {

    public static final List<String> BUNDLED_LANGS = List.of("en-US", "pt-BR", "es-ES", "ru-RU");

    private Bootstrap() {
    }

    public static void prepare(JavaPlugin plugin) {
        File dir = plugin.getDataFolder();
        boolean fresh = !new File(dir, "config.yml").exists() && !new File(dir, "worlds").exists();
        if (Migration1x.needed(dir)) {
            migrate(plugin, dir);
            fresh = !new File(dir, "worlds").exists();
        }
        saveIfMissing(plugin, "config.yml");
        writeDefaultProfile(plugin);
        if (fresh) saveIfMissing(plugin, "worlds/world.yml");
        for (String code : BUNDLED_LANGS) saveIfMissing(plugin, "lang/" + code + ".yml");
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
        File file = new File(plugin.getDataFolder(), "profiles/" + ConfigStore.DEFAULT_PROFILE + ".yml");
        if (file.exists()) return;
        try {
            Files.createDirectories(file.getParentFile().toPath());
            Files.writeString(file.toPath(), ProfileTemplate.render());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not write " + file.getName() + ", built-in defaults will be used: " + e.getMessage());
        }
    }

    /** Never overwrites an existing file. */
    private static void saveIfMissing(JavaPlugin plugin, String resource) {
        if (!new File(plugin.getDataFolder(), resource).exists()) plugin.saveResource(resource, false);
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
