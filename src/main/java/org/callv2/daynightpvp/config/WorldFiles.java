package org.callv2.daynightpvp.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/** Reads and writes worlds/&lt;world&gt;.yml for the in-game commands; one file per managed world. */
public final class WorldFiles {

    private WorldFiles() {
    }

    /** The file that manages this world, or null. Matches the file name first, then the optional "world:" key. */
    public static File find(File dataDir, String world) {
        File direct = new File(dataDir, "worlds/" + ConfigStore.encodeFileName(world) + ".yml");
        if (direct.isFile()) return direct;
        File[] files = new File(dataDir, "worlds").listFiles(f -> f.isFile() && f.getName().endsWith(".yml"));
        if (files == null) return null;
        for (File f : files) {
            YamlConfiguration y = new YamlConfiguration();
            try {
                y.load(f);
            } catch (IOException | InvalidConfigurationException e) {
                continue;
            }
            if (world.equals(y.getString("world"))) return f;
        }
        return null;
    }

    /** Creates the file with the profile and the given overrides (dotted keys); fails if the world already has one. */
    public static void create(File dataDir, String world, String profile, Map<String, Object> overrides) throws IOException {
        File file = new File(dataDir, "worlds/" + ConfigStore.encodeFileName(world) + ".yml");
        if (file.exists()) throw new IOException("worlds/" + file.getName() + " already exists");
        YamlConfiguration y = new YamlConfiguration();
        y.set("profile", profile);
        overrides.forEach(y::set);
        Files.createDirectories(file.getParentFile().toPath());
        y.save(file);
    }

    /** Moves the file to worlds/.removed/ so it can be restored by hand; returns the new location. */
    public static File remove(File dataDir, String world) throws IOException {
        File file = find(dataDir, world);
        if (file == null) throw new IOException("no file manages world '" + world + "'");
        File dir = new File(dataDir, "worlds/.removed");
        Files.createDirectories(dir.toPath());
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String base = file.getName().substring(0, file.getName().length() - ".yml".length());
        File target = new File(dir, base + "-" + stamp + ".yml");
        Files.move(file.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    /** Sets one override in the world's file, or removes it when value is null (empty parent sections go too). */
    public static void setOverride(File dataDir, String world, String key, Object value) throws IOException {
        File file = find(dataDir, world);
        if (file == null) throw new IOException("no file manages world '" + world + "'");
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(file);
        } catch (InvalidConfigurationException e) {
            throw new IOException("worlds/" + file.getName() + " is not valid YAML", e);
        }
        y.set(key, value);
        if (value == null) {
            String parent = key;
            while (parent.contains(".")) {
                parent = parent.substring(0, parent.lastIndexOf('.'));
                ConfigurationSection section = y.getConfigurationSection(parent);
                if (section == null || !section.getKeys(false).isEmpty()) break;
                y.set(parent, null);
            }
        }
        y.save(file);
    }
}
