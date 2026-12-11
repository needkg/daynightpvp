package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.ConfigFiles;
import org.callv2.daynightpvp.config.ConfigFiles.Folder;
import org.callv2.daynightpvp.config.Tier;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Settings;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** A tier file: only the per-player keys, and a key it does not set follows the world the player is in. */
public final class TierTarget implements EditTarget {

    private static final List<Setting> SETTINGS = Settings.ALL.stream()
            .filter(s -> Settings.PER_PLAYER.contains(s.key())).toList();

    private final File dataDir;
    private final Tier tier;

    TierTarget(File dataDir, Tier tier) {
        this.dataDir = dataDir;
        this.tier = tier;
    }

    @Override
    public Kind kind() {
        return Kind.TIER;
    }

    @Override
    public String name() {
        return tier.name();
    }

    @Override
    public List<Setting> settings() {
        return SETTINGS;
    }

    @Override
    public Object value(String key) {
        requireEditable(key);
        return tier.layer().get(key);
    }

    @Override
    public Origin origin(String key) {
        requireEditable(key);
        return new Origin(tier.layer().containsKey(key) ? Origin.Type.OWN : Origin.Type.WORLD_VALUE, null);
    }

    @Override
    public void set(String key, Object value) throws IOException {
        requireEditable(key);
        ConfigFiles.set(dataDir, Folder.TIERS, tier.name(), key, value);
    }

    public int priority() {
        return tier.priority();
    }

    public void setPriority(int priority) throws IOException {
        ConfigFiles.set(dataDir, Folder.TIERS, tier.name(), "priority", priority);
    }
}
