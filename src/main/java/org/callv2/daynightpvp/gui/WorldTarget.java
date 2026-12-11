package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Settings;
import org.callv2.daynightpvp.config.WorldFiles;
import org.callv2.daynightpvp.config.WorldSettings;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** A world's own file: every key can be overridden there. */
public final class WorldTarget implements EditTarget {

    private final File dataDir;
    private final WorldSettings world;

    WorldTarget(File dataDir, WorldSettings world) {
        this.dataDir = dataDir;
        this.world = world;
    }

    @Override
    public Kind kind() {
        return Kind.WORLD;
    }

    @Override
    public String name() {
        return world.world();
    }

    @Override
    public List<Setting> settings() {
        return Settings.ALL;
    }

    @Override
    public Object value(String key) {
        requireEditable(key);
        return world.get(key);
    }

    @Override
    public Origin origin(String key) {
        requireEditable(key);
        return switch (world.source(key)) {
            case WORLD -> new Origin(Origin.Type.OWN, null);
            case PROFILE -> new Origin(Origin.Type.INHERITED, world.profile());
            case DEFAULT -> new Origin(Origin.Type.DEFAULT, null);
        };
    }

    @Override
    public void set(String key, Object value) throws IOException {
        requireEditable(key);
        WorldFiles.setOverride(dataDir, world.world(), key, value);
    }
}
