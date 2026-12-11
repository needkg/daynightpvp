package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.ConfigFiles;
import org.callv2.daynightpvp.config.ConfigFiles.Folder;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Settings;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/** A profile file: every key except the world-only ones, with the built-in default as the fallback. */
public final class ProfileTarget implements EditTarget {

    private static final List<Setting> SETTINGS = Settings.ALL.stream()
            .filter(s -> !Settings.WORLD_ONLY.contains(s.key())).toList();

    private final File dataDir;
    private final String name;
    private final Map<String, Object> layer;

    ProfileTarget(File dataDir, String name, Map<String, Object> layer) {
        this.dataDir = dataDir;
        this.name = name;
        this.layer = layer;
    }

    @Override
    public Kind kind() {
        return Kind.PROFILE;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<Setting> settings() {
        return SETTINGS;
    }

    @Override
    public Object value(String key) {
        requireEditable(key);
        return layer.containsKey(key) ? layer.get(key) : Settings.get(key).def();
    }

    @Override
    public Origin origin(String key) {
        requireEditable(key);
        return new Origin(layer.containsKey(key) ? Origin.Type.OWN : Origin.Type.DEFAULT, null);
    }

    @Override
    public void set(String key, Object value) throws IOException {
        requireEditable(key);
        ConfigFiles.set(dataDir, Folder.PROFILES, name, key, value);
    }
}
