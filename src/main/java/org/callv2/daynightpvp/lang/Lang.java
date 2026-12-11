package org.callv2.daynightpvp.lang;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Message catalog: the chosen language, falling back per key to the bundled en-US, then to the key itself. */
public final class Lang {

    public static final String FALLBACK = "en-US";
    private static final String PREFIX = "prefix";

    // colors and the <prefix> marker are applied once at load; only {n} arguments are substituted per message
    private final Map<String, String> primary;
    private final Map<String, String> fallback;

    Lang(YamlConfiguration primary, YamlConfiguration fallback) {
        this.fallback = colorized(fallback);
        this.primary = primary == fallback ? this.fallback : colorized(primary);
        String prefix = this.primary.getOrDefault(PREFIX, this.fallback.getOrDefault(PREFIX, ""));
        expandPrefix(this.fallback, prefix);
        if (this.primary != this.fallback) expandPrefix(this.primary, prefix);
    }

    /**
     * @param langDir  plugins/DayNightPvP/lang
     * @param bundled  opens a bundled lang resource by code, or returns null
     */
    public static Lang load(File langDir, String code, Function<String, InputStream> bundled) {
        YamlConfiguration fallback = fromStream(bundled.apply(FALLBACK));
        File file = new File(langDir, code + ".yml");
        YamlConfiguration primary = file.isFile() ? fromFile(file) : fromStream(bundled.apply(code));
        return new Lang(primary == null ? fallback : primary, fallback);
    }

    /** Message with {0}, {1}... replaced and colors applied; arguments are inserted as given (not colorized). */
    public String get(String key, Object... args) {
        String raw = primary.get(key);
        if (raw == null) raw = fallback.get(key);
        if (raw == null) return key;
        for (int i = 0; i < args.length; i++) {
            raw = raw.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return raw;
    }

    private static Map<String, String> colorized(YamlConfiguration y) {
        Map<String, String> out = new HashMap<>();
        for (String key : y.getKeys(true)) {
            if (y.isString(key)) out.put(key, Colors.colorize(y.getString(key)));
        }
        return out;
    }

    // the marker never reaches a player raw: no prefix anywhere means it vanishes
    private static void expandPrefix(Map<String, String> messages, String prefix) {
        messages.replaceAll((key, text) -> key.equals(PREFIX) ? text : text.replace("<prefix>", prefix));
    }

    private static YamlConfiguration fromFile(File f) {
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(f);
            return y;
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            return null;
        }
    }

    private static YamlConfiguration fromStream(InputStream in) {
        YamlConfiguration y = new YamlConfiguration();
        if (in == null) return y;
        try (in; InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            y.load(r);
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            // an unreadable bundled file behaves like an empty one: keys resolve to themselves
        }
        return y;
    }
}
