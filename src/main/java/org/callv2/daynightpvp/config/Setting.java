package org.callv2.daynightpvp.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One configurable key: its type, default and accepted range.
 * Single source of truth for validation, defaults, the menu and the generated default profile.
 */
public record Setting(String key, Type type, Object def, Number min, Number max, List<String> options, String description,
                      Format format, Scope scope) {

    public enum Type { BOOL, INT, DOUBLE, STRING, ENUM, INT_LIST }

    /** How a STRING is checked and asked for: free text, a managed world, or a sound from the registry. */
    public enum Format { PLAIN, WORLD_REF, SOUND_NAME }

    /** Where a value may be set: only in a world file, in a profile or world file, or also in a rank file. */
    public enum Scope { WORLD_ONLY, SHARED, RANKABLE }

    public Setting(String key, Type type, Object def, Number min, Number max, List<String> options, String description) {
        this(key, type, def, min, max, options, description, Format.PLAIN, Scope.SHARED);
    }

    public Setting withFormat(Format format) {
        return new Setting(key, type, def, min, max, options, description, format, scope);
    }

    public Setting withScope(Scope scope) {
        return new Setting(key, type, def, min, max, options, description, format, scope);
    }

    public boolean isScalar() {
        return type != Type.INT_LIST;
    }

    /** Validates and normalizes a raw YAML value (or text typed in the menu); throws with a user-facing reason. */
    public Object check(Object raw) {
        if (raw == null) {
            throw new IllegalArgumentException("missing value");
        }
        return switch (type) {
            case BOOL -> toBool(raw);
            case INT -> inRange(toLong(raw));
            case DOUBLE -> inRange(toDouble(raw));
            case STRING -> scalarText(raw);
            case ENUM -> toEnum(scalarText(raw));
            case INT_LIST -> {
                List<Integer> out = new ArrayList<>();
                for (Object o : list(raw)) out.add((int) inRange(toLong(o)));
                yield List.copyOf(out);
            }
        };
    }

    private static boolean toBool(Object raw) {
        if (raw instanceof Boolean b) return b;
        if (raw instanceof String s) {
            if (s.equalsIgnoreCase("true")) return true;
            if (s.equalsIgnoreCase("false")) return false;
        }
        throw new IllegalArgumentException("expected true or false");
    }

    private static long toLong(Object raw) {
        if (raw instanceof Integer || raw instanceof Long) return ((Number) raw).longValue();
        if (raw instanceof String s) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
                // reported below
            }
        }
        throw new IllegalArgumentException("expected a whole number");
    }

    private static double toDouble(Object raw) {
        double d;
        if (raw instanceof Number n) {
            d = n.doubleValue();
        } else if (raw instanceof String s) {
            try {
                d = Double.parseDouble(s.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("expected a number");
            }
        } else {
            throw new IllegalArgumentException("expected a number");
        }
        if (!Double.isFinite(d)) throw new IllegalArgumentException("expected a finite number");
        return d;
    }

    private long inRange(long v) {
        if ((min != null && v < min.longValue()) || (max != null && v > max.longValue())) {
            throw new IllegalArgumentException("out of range " + min + ".." + max);
        }
        return v;
    }

    private double inRange(double v) {
        if ((min != null && v < min.doubleValue()) || (max != null && v > max.doubleValue())) {
            throw new IllegalArgumentException("out of range " + min + ".." + max);
        }
        return v;
    }

    private static String scalarText(Object raw) {
        if (raw instanceof List<?> || raw instanceof Map<?, ?>) {
            throw new IllegalArgumentException("expected a single value");
        }
        return String.valueOf(raw);
    }

    private static List<?> list(Object raw) {
        if (raw instanceof List<?> l) return l;
        throw new IllegalArgumentException("expected a list");
    }

    private String toEnum(String text) {
        for (String o : options) {
            if (o.equalsIgnoreCase(text.trim())) return o;
        }
        throw new IllegalArgumentException("expected one of " + String.join(", ", options));
    }
}
