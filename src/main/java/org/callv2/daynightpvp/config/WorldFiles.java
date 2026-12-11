package org.callv2.daynightpvp.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Map;

/** Reads and writes worlds/&lt;world&gt;.yml for the in-game commands; one file per managed world. */
public final class WorldFiles {

    private WorldFiles() {
    }

    /** The file that manages this world, or null. Matches the file name first, then the optional "world:" key. */
    public static File find(File dataDir, String world) {
        File direct = new File(dataDir, "worlds/" + ConfigStore.encodeFileName(world) + ".yml");
        if (direct.isFile()) return direct;
        for (File f : ConfigStore.yamlFiles(new File(dataDir, "worlds"))) {
            YamlConfiguration y = ConfigFiles.tryLoad(f);
            if (y != null && world.equals(y.getString("world"))) return f;
        }
        return null;
    }

    /** The profile written in the world's own file, or null when there is no file, it cannot be read or it names none. */
    public static String ownProfile(File dataDir, String world) {
        File file = find(dataDir, world);
        if (file == null) return null;
        YamlConfiguration y = ConfigFiles.tryLoad(file);
        return y == null ? null : y.getString("profile");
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
        return ConfigFiles.moveToRemoved(existing(dataDir, world));
    }

    /** Sets one override in the world's file, or removes it when value is null (empty parent sections go too). */
    public static void setOverride(File dataDir, String world, String key, Object value) throws IOException {
        ConfigFiles.setIn(existing(dataDir, world), key, value);
    }

    /** Points the world's file at another profile; the other keys are left as they are. */
    public static void setProfile(File dataDir, String world, String profile) throws IOException {
        ConfigFiles.setIn(existing(dataDir, world), "profile", profile);
    }

    private static File existing(File dataDir, String world) throws IOException {
        File file = find(dataDir, world);
        if (file == null) throw new IOException("no file manages world '" + world + "'");
        return file;
    }
}
