package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.config.Setting;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

/** Something the settings menu edits: a world file, a profile or a tier. Built from one loaded snapshot; reload after each change. */
public interface EditTarget {

    enum Kind { WORLD, PROFILE, TIER }

    /** @param from the profile name when the value is inherited, otherwise null */
    record Origin(Type type, String from) {
        public enum Type { OWN, INHERITED, DEFAULT, WORLD_VALUE }
    }

    Kind kind();

    String name();

    /** The keys this target can edit, in {@code Settings.ALL} order. */
    List<Setting> settings();

    /** The effective value, or null for a tier key the tier does not set. Numbers may be Integer, Long or Double: compare through Number. */
    Object value(String key);

    Origin origin(String key);

    /**
     * Writes the key to the target's file; null removes it.
     * @param value already validated; lists are {@code List<Integer>} or {@code List<String>}
     * @throws IllegalArgumentException if the key is not one of {@link #settings()}
     */
    void set(String key, Object value) throws IOException;

    /** Removes the key from the target's file, so the value falls back to what the origin chain gives. */
    default void restore(String key) throws IOException {
        set(key, null);
    }

    /** @throws IllegalArgumentException if the key is not one of {@link #settings()}; keeps world-only and unknown keys out of shared files */
    default void requireEditable(String key) {
        if (settings().stream().noneMatch(s -> s.key().equals(key))) {
            throw new IllegalArgumentException("Setting not editable here: " + key);
        }
    }

    /**
     * Empty when the snapshot has no such world, profile or tier (files deleted by hand are gone after a reload), and for a
     * world whose file cannot be read: its last settings are kept for play, but nothing can be written to the file.
     */
    static Optional<EditTarget> find(File dataDir, ConfigStore.Loaded cfg, Kind kind, String name) {
        return switch (kind) {
            case WORLD -> cfg.brokenWorlds().contains(name) ? Optional.empty()
                    : Optional.ofNullable(cfg.worlds().get(name)).<EditTarget>map(w -> new WorldTarget(dataDir, w));
            case PROFILE -> Optional.ofNullable(cfg.profiles().get(name)).<EditTarget>map(l -> new ProfileTarget(dataDir, name, l));
            case TIER -> Optional.ofNullable(cfg.tiers().get(name)).<EditTarget>map(r -> new TierTarget(dataDir, r));
        };
    }
}
