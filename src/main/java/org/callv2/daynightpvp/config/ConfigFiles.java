package org.callv2.daynightpvp.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** File operations on profiles/ and tiers/ (and any one YAML file): create, copy, remove, edit one key. */
public final class ConfigFiles {

    public enum Folder {
        PROFILES("profiles"), TIERS("tiers");

        private final String dir;

        Folder(String dir) {
            this.dir = dir;
        }

        public String dir() {
            return dir;
        }
    }

    private ConfigFiles() {
    }

    /** @throws IllegalArgumentException if the name could point outside the folder */
    public static File file(File dataDir, Folder folder, String name) {
        if (name.contains("/") || name.contains("\\") || name.contains("..")) {
            throw new IllegalArgumentException("invalid file name: " + name);
        }
        return new File(dataDir, folder.dir + "/" + name + ".yml");
    }

    public static void createProfile(File dataDir, String name) throws IOException {
        createNew(file(dataDir, Folder.PROFILES, name), ProfileTemplate.render());
    }

    public static void createTier(File dataDir, String name) throws IOException {
        createNew(file(dataDir, Folder.TIERS, name), "priority: 0\n");
    }

    /** Fails if {@code to} exists or {@code from} does not. */
    public static void duplicate(File dataDir, Folder folder, String from, String to) throws IOException {
        Files.copy(file(dataDir, folder, from).toPath(), file(dataDir, folder, to).toPath());
    }

    /** Moves the file to {@code <folder>/.removed/} so it can be restored by hand; returns the new location. */
    public static File remove(File dataDir, Folder folder, String name) throws IOException {
        File file = file(dataDir, folder, name);
        if (!file.isFile()) throw new IOException(folder.dir + "/" + file.getName() + " does not exist");
        return moveToRemoved(file);
    }

    /** Fails when a copy of the same name was already moved in the same second, so the earlier copy is never overwritten. */
    public static File moveToRemoved(File file) throws IOException {
        return moveToRemoved(file, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")));
    }

    static File moveToRemoved(File file, String stamp) throws IOException {
        File dir = new File(file.getParentFile(), ".removed");
        Files.createDirectories(dir.toPath());
        File target = new File(dir, ConfigStore.stripExt(file.getName()) + "-" + stamp + ".yml");
        Files.move(file.toPath(), target.toPath());
        return target;
    }

    /** The parsed YAML file, or null when it cannot be read or is not valid YAML. */
    public static YamlConfiguration tryLoad(File file) {
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(file);
            return y;
        } catch (IOException | InvalidConfigurationException e) {
            return null;
        }
    }

    public static void set(File dataDir, Folder folder, String name, String key, Object value) throws IOException {
        setIn(file(dataDir, folder, name), key, value);
    }

    /** Sets one dotted key, or removes it when value is null (empty parent sections go too). Creates a missing file. */
    public static void setIn(File file, String key, Object value) throws IOException {
        YamlConfiguration y = new YamlConfiguration();
        if (file.exists()) {
            try {
                y.load(file);
            } catch (InvalidConfigurationException e) {
                throw new IOException(file.getParentFile().getName() + "/" + file.getName() + " is not valid YAML", e);
            }
        } else {
            Files.createDirectories(file.getParentFile().toPath());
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

    private static void createNew(File file, String content) throws IOException {
        Files.createDirectories(file.getParentFile().toPath());
        Files.writeString(file.toPath(), content, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    }
}
