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

    /** The tier's value when it sets the key, otherwise the world's; tier may be null. */
    public int integer(String key, Tier tier) {
        return ((Number) get(key, tier)).intValue();
    }

    public boolean bool(String key, Tier tier) {
        return (Boolean) get(key, tier);
    }

    private Object get(String key, Tier tier) {
        return tier != null && tier.layer().containsKey(key) ? tier.layer().get(key) : get(key);
    }

    public double dbl(String key) {
        return ((Number) get(key)).doubleValue();
    }

    public String string(String key) {
        return (String) get(key);
    }

    @SuppressWarnings("unchecked")
    public List<Integer> ints(String key) {
        return (List<Integer>) get(key);
    }
}
