package org.callv2.daynightpvp.pvp;

import org.callv2.daynightpvp.time.PvpMode;

import java.util.Locale;

/** Why a hit between players was blocked or allowed, as the attacker and the /dnp why monitor tell it. */
public enum HitCause {
    SELF_IMMUNE("pvp-blocked.self-immune", false),
    TARGET_IMMUNE("pvp-blocked.target-immune", false),
    TARGET_PROTECTED("pvp-blocked.target-protected", false),
    WORLD_DAY_ONLY("pvp-blocked.daytime", false),
    WORLD_DISABLED("pvp-blocked.disabled", false),
    CLAIM("pvp-blocked.claim", false),
    // other plugins have their own message for the attacker
    WORLDGUARD(null, false),
    GRIEFPREVENTION(null, false),
    OTHER_PLUGIN(null, false),
    // allowed hits are only told to administrators
    ALLOWED_BYPASS(null, true),
    ALLOWED_DAY_FLAG(null, true),
    ALLOWED_NIGHT(null, true),
    ALLOWED_ALWAYS(null, true),
    ALLOWED_BY_OTHER_PLUGIN(null, true);

    private final String attackerKey;
    private final boolean allowed;
    private final String monitorKey;

    HitCause(String attackerKey, boolean allowed) {
        this.attackerKey = attackerKey;
        this.allowed = allowed;
        this.monitorKey = "why.cause." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** @param effectiveMode the world's pvp mode right now, override included */
    public static HitCause of(PvpRules.Result result, PvpMode effectiveMode) {
        return switch (result) {
            case BLOCK_SELF_IMMUNE -> SELF_IMMUNE;
            case BLOCK_VICTIM_IMMUNE -> TARGET_IMMUNE;
            case BLOCK_VICTIM_PROTECTED -> TARGET_PROTECTED;
            case BLOCK_WORLD -> effectiveMode == PvpMode.CYCLE ? WORLD_DAY_ONLY : WORLD_DISABLED;
            case BLOCK_CLAIM -> CLAIM;
            case ALLOW_BYPASS -> ALLOWED_BYPASS;
            case ALLOW_FLAG -> ALLOWED_DAY_FLAG;
            case ALLOW -> effectiveMode == PvpMode.CYCLE ? ALLOWED_NIGHT : ALLOWED_ALWAYS;
        };
    }

    /** Lang key of the message told to the attacker, or null when another plugin owns that message or the hit was allowed. */
    public String attackerKey() {
        return attackerKey;
    }

    public boolean allowed() {
        return allowed;
    }

    public String monitorKey() {
        return monitorKey;
    }
}
