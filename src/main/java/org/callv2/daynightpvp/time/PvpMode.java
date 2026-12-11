package org.callv2.daynightpvp.time;

import java.util.Locale;

/** How a world decides combat: only at night, always, or never. The config and the commands spell it in lower case. */
public enum PvpMode {
    CYCLE, ALWAYS, NEVER;

    /** @param word a value of {@code pvp.mode}, already validated against its options */
    public static PvpMode of(String word) {
        return valueOf(word.toUpperCase(Locale.ROOT));
    }

    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }
}
