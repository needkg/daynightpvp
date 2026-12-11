package org.callv2.daynightpvp.config;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/** Validates text typed by an admin against a {@link Setting}, with typed rejections the UI turns into messages. */
public final class Checks {

    public enum Rejection {
        EMPTY, NOT_A_WHOLE_NUMBER, NOT_A_NUMBER, OUT_OF_RANGE, NOT_TRUE_OR_FALSE, NOT_AN_OPTION,
        UNKNOWN_SOUND, NOT_A_FOLLOWABLE_WORLD, DUPLICATE
    }

    /** {@code value} is the normalized value when accepted, otherwise {@code rejection} says why not. */
    public record Outcome(Object value, Rejection rejection) {
        public boolean ok() {
            return rejection == null;
        }
    }

    /** What only the running server knows: which sounds exist and which worlds may be followed. */
    public record Context(Predicate<String> soundExists, Set<String> followable) {
    }

    private static final Pattern SOUND_KEY = Pattern.compile("(?:([a-z0-9._-]+):)?([a-z0-9/._-]+)");

    private Checks() {
    }

    public static Outcome validate(Setting s, String text, Context ctx) {
        if (!s.isScalar()) throw new IllegalArgumentException(s.key() + " is a list; use validateListItem");
        if (isBlank(text)) return reject(Rejection.EMPTY);
        String t = text.trim();
        return switch (s.type()) {
            case INT -> validateNumber(false, s.min(), s.max(), t);
            case DOUBLE -> validateNumber(true, s.min(), s.max(), t);
            case BOOL -> normalized(s, t, Rejection.NOT_TRUE_OR_FALSE);
            case ENUM -> normalized(s, t, Rejection.NOT_AN_OPTION);
            default -> validateText(s, t, ctx);
        };
    }

    /** One element of an integer list, checked against the list setting's per-element range. */
    public static Outcome validateListItem(Setting list, String text) {
        if (list.type() != Setting.Type.INT_LIST) throw new IllegalArgumentException(list.key() + " is not an integer list");
        return validateNumber(false, list.min(), list.max(), text);
    }

    /** {@code min}/{@code max} may be null (unbounded); whole numbers give a Long, decimals a Double. */
    public static Outcome validateNumber(boolean decimal, Number min, Number max, String text) {
        if (isBlank(text)) return reject(Rejection.EMPTY);
        String t = text.trim();
        if (decimal) {
            double d;
            try {
                d = Double.parseDouble(t);
            } catch (NumberFormatException e) {
                return reject(Rejection.NOT_A_NUMBER);
            }
            if (!Double.isFinite(d)) return reject(Rejection.NOT_A_NUMBER);
            boolean out = (min != null && d < min.doubleValue()) || (max != null && d > max.doubleValue());
            return out ? reject(Rejection.OUT_OF_RANGE) : new Outcome(d, null);
        }
        long v;
        try {
            v = Long.parseLong(t);
        } catch (NumberFormatException e) {
            return reject(Rejection.NOT_A_WHOLE_NUMBER);
        }
        boolean out = (min != null && v < min.longValue()) || (max != null && v > max.longValue());
        return out ? reject(Rejection.OUT_OF_RANGE) : new Outcome(v, null);
    }

    /** {@code minecraft:<path>} in lowercase, or null when the text cannot be a sound key. */
    public static String soundKey(String raw) {
        if (raw == null) return null;
        var m = SOUND_KEY.matcher(raw.trim().toLowerCase(Locale.ROOT));
        if (!m.matches()) return null;
        return (m.group(1) == null ? "minecraft" : m.group(1)) + ":" + m.group(2);
    }

    /**
     * Managed worlds (keys of {@code follow}) that {@code self} may follow: not itself, and a follow chain that never
     * comes back to {@code self} and ends at a loaded world with a clock, as {@code PhaseMath.resolveLeaders} resolves it.
     */
    public static Set<String> followable(String self, Map<String, String> follow, Map<String, Boolean> clock) {
        Set<String> out = new TreeSet<>();
        for (String candidate : follow.keySet()) {
            if (candidate.equals(self)) continue;
            Set<String> seen = new HashSet<>();
            String cur = candidate;
            while (true) {
                if (cur.equals(self) || !seen.add(cur)) break;
                String next = follow.get(cur);
                if (next == null) break;
                if (next.isEmpty()) {
                    if (clock.getOrDefault(cur, false)) out.add(candidate);
                    break;
                }
                cur = next;
            }
        }
        return out;
    }

    private static Outcome validateText(Setting s, String t, Context ctx) {
        return switch (s.format()) {
            case WORLD_REF -> {
                for (String w : ctx.followable()) {
                    if (w.equalsIgnoreCase(t)) yield new Outcome(w, null);
                }
                yield reject(Rejection.NOT_A_FOLLOWABLE_WORLD);
            }
            case SOUND_NAME -> {
                String key = soundKey(t);
                yield key != null && ctx.soundExists().test(key) ? new Outcome(key, null) : reject(Rejection.UNKNOWN_SOUND);
            }
            case PLAIN -> new Outcome(t, null);
        };
    }

    /** BOOL and ENUM go through {@link Setting#check}, whose only failure for scalar text is a wrong value. */
    private static Outcome normalized(Setting s, String t, Rejection onFail) {
        try {
            return new Outcome(s.check(t), null);
        } catch (IllegalArgumentException e) {
            return reject(onFail);
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private static Outcome reject(Rejection r) {
        return new Outcome(null, r);
    }
}
