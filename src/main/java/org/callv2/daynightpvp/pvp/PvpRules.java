package org.callv2.daynightpvp.pvp;

/** Which rule decides a hit. They are checked in order and the first one that applies wins. */
public final class PvpRules {

    public enum Result {
        ALLOW_BYPASS(true), ALLOW_FLAG(true), ALLOW(true),
        BLOCK_SELF_IMMUNE(false), BLOCK_VICTIM_IMMUNE(false), BLOCK_VICTIM_PROTECTED(false), BLOCK_WORLD(false), BLOCK_CLAIM(false);

        private final boolean allowed;

        Result(boolean allowed) {
            this.allowed = allowed;
        }

        public boolean allowed() {
            return allowed;
        }
    }

    /**
     * @param dayFlagAllows WorldGuard allow-pvp-on-day is active for both players; the caller must only set it during the day
     * @param worldAllows   the world's PvP state: never = false, cycle = false during the day
     * @param claimBlocks   a GriefPrevention claim protects one of them (already gated by the config)
     */
    public record Facts(boolean attackerImmune, boolean victimImmune, boolean victimProtected, boolean attackerBypass,
                        boolean dayFlagAllows, boolean worldAllows, boolean claimBlocks) {
    }

    private PvpRules() {
    }

    public static Result decide(Facts f) {
        if (f.attackerImmune()) return Result.BLOCK_SELF_IMMUNE;
        if (f.victimImmune()) return Result.BLOCK_VICTIM_IMMUNE;
        if (f.victimProtected()) return Result.BLOCK_VICTIM_PROTECTED;
        if (f.attackerBypass()) return Result.ALLOW_BYPASS;
        if (f.dayFlagAllows()) return Result.ALLOW_FLAG;
        if (!f.worldAllows()) return Result.BLOCK_WORLD;
        if (f.claimBlocks()) return Result.BLOCK_CLAIM;
        return Result.ALLOW;
    }
}
