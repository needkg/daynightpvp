package org.callv2.daynightpvp.pvp;

/** Which rule decides a hit. They are checked in order and the first one that applies wins. */
public final class PvpRules {

    public enum Result {
        ALLOW_BYPASS(null), ALLOW_FLAG(null), ALLOW(null),
        BLOCK_SELF_IMMUNE("pvp-blocked.self-immune"),
        BLOCK_VICTIM_IMMUNE("pvp-blocked.target-immune"),
        BLOCK_VICTIM_PROTECTED("pvp-blocked.target-protected"),
        BLOCK_SAFE_ZONE("pvp-blocked.safe-zone"),
        BLOCK_WORLD("pvp-blocked.daytime"),
        BLOCK_CLAIM("pvp-blocked.claim");

        private final String messageKey;

        Result(String messageKey) {
            this.messageKey = messageKey;
        }

        public boolean allowed() {
            return messageKey == null;
        }

        /** Lang key told to the attacker, or null when the hit is allowed. */
        public String messageKey() {
            return messageKey;
        }
    }

    /**
     * @param dayFlagAllows WorldGuard allow-pvp-on-day is active for both players; the caller must only set it during the day
     * @param worldAllows   the world's PvP state: never = false, cycle = false during the day
     * @param claimBlocks   a GriefPrevention claim protects one of them (already gated by the config)
     */
    public record Facts(boolean attackerImmune, boolean victimImmune, boolean victimProtected, boolean attackerBypass,
                        boolean safeZone, boolean dayFlagAllows, boolean worldAllows, boolean claimBlocks) {
    }

    private PvpRules() {
    }

    public static Result decide(Facts f) {
        if (f.attackerImmune()) return Result.BLOCK_SELF_IMMUNE;
        if (f.victimImmune()) return Result.BLOCK_VICTIM_IMMUNE;
        if (f.victimProtected()) return Result.BLOCK_VICTIM_PROTECTED;
        if (f.attackerBypass()) return Result.ALLOW_BYPASS;
        if (f.safeZone()) return Result.BLOCK_SAFE_ZONE;
        if (f.dayFlagAllows()) return Result.ALLOW_FLAG;
        if (!f.worldAllows()) return Result.BLOCK_WORLD;
        if (f.claimBlocks()) return Result.BLOCK_CLAIM;
        return Result.ALLOW;
    }
}
