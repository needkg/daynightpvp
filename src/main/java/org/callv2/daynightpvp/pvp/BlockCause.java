package org.callv2.daynightpvp.pvp;

import org.callv2.daynightpvp.time.PvpMode;

import java.util.Locale;

/** Why a hit between players was blocked, as the attacker and the /dnp why monitor tell it. */
public enum BlockCause {
    SELF_IMMUNE("pvp-blocked.self-immune"),
    TARGET_IMMUNE("pvp-blocked.target-immune"),
    TARGET_PROTECTED("pvp-blocked.target-protected"),
    WORLD_DAY_ONLY("pvp-blocked.daytime"),
    WORLD_DISABLED("pvp-blocked.disabled"),
    CLAIM("pvp-blocked.claim"),
    // other plugins have their own message for the attacker
    WORLDGUARD(null),
    OTHER_PLUGIN(null);

    private final String attackerKey;

    BlockCause(String attackerKey) {
        this.attackerKey = attackerKey;
    }

    /** @param effectiveMode the world's pvp mode right now, override included */
    public static BlockCause of(PvpRules.Result result, PvpMode effectiveMode) {
        return switch (result) {
            case BLOCK_SELF_IMMUNE -> SELF_IMMUNE;
            case BLOCK_VICTIM_IMMUNE -> TARGET_IMMUNE;
            case BLOCK_VICTIM_PROTECTED -> TARGET_PROTECTED;
            case BLOCK_WORLD -> effectiveMode == PvpMode.CYCLE ? WORLD_DAY_ONLY : WORLD_DISABLED;
            case BLOCK_CLAIM -> CLAIM;
            default -> throw new IllegalArgumentException(result + " does not block a hit");
        };
    }

    /** Lang key of the message told to the attacker, or null when another plugin owns that message. */
    public String attackerKey() {
        return attackerKey;
    }

    public String monitorKey() {
        return "why.cause." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
