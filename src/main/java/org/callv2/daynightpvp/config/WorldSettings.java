package org.callv2.daynightpvp.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Immutable, fully resolved settings of one managed world: world override > profile > built-in default. */
public final class WorldSettings {

    public enum Source { WORLD, PROFILE, DEFAULT }

    private final String world;
    private final String profile;
    private final Map<String, Object> values = new HashMap<>();
    private final Map<String, Source> sources = new HashMap<>();

    /** Layers hold only validated values for known keys (see ConfigStore#readLayer). */
    public WorldSettings(String world, String profile, Map<String, Object> profileLayer, Map<String, Object> worldLayer) {
        this.world = world;
        this.profile = profile;
        for (Setting s : Settings.ALL) {
            if (worldLayer.containsKey(s.key())) {
                values.put(s.key(), worldLayer.get(s.key()));
                sources.put(s.key(), Source.WORLD);
            } else if (profileLayer.containsKey(s.key())) {
                values.put(s.key(), profileLayer.get(s.key()));
                sources.put(s.key(), Source.PROFILE);
            } else {
                values.put(s.key(), s.def());
                sources.put(s.key(), Source.DEFAULT);
            }
        }
    }

    public String world() {
        return world;
    }

    public String profile() {
        return profile;
    }

    public Source source(String key) {
        Source s = sources.get(key);
        if (s == null) throw new IllegalArgumentException("Unknown setting: " + key);
        return s;
    }

    public Object get(String key) {
        Object v = values.get(key);
        if (v == null) throw new IllegalArgumentException("Unknown setting: " + key);
        return v;
    }

    public boolean bool(String key) {
        return (Boolean) get(key);
    }

    public int integer(String key) {
        return ((Number) get(key)).intValue();
    }

    /** The rank's value when it sets the key, otherwise the world's; rank may be null. */
    public int integer(String key, Rank rank) {
        return ((Number) get(key, rank)).intValue();
    }

    public boolean bool(String key, Rank rank) {
        return (Boolean) get(key, rank);
    }

    private Object get(String key, Rank rank) {
        return rank != null && rank.layer().containsKey(key) ? rank.layer().get(key) : get(key);
    }

    public double dbl(String key) {
        return ((Number) get(key)).doubleValue();
    }

    public String string(String key) {
        return (String) get(key);
    }

    @SuppressWarnings("unchecked")
    public List<String> strings(String key) {
        return (List<String>) get(key);
    }

    @SuppressWarnings("unchecked")
    public List<Integer> ints(String key) {
        return (List<Integer>) get(key);
    }
}
