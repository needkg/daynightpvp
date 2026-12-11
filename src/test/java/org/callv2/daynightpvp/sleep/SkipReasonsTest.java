package org.callv2.daynightpvp.sleep;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The reason enum lives in a different class on Paper and on Spigot, so it is only ever read by name. */
class SkipReasonsTest {

    enum SpigotReason { COMMAND, CUSTOM, NIGHT_SKIP }

    enum PaperReason { COMMAND, CUSTOM, NIGHT_SKIP }

    public static class SpigotLike {
        private final SpigotReason reason;

        SpigotLike(SpigotReason reason) {
            this.reason = reason;
        }

        public SpigotReason getSkipReason() {
            return reason;
        }
    }

    public static class PaperLike {
        private final PaperReason reason;

        PaperLike(PaperReason reason) {
            this.reason = reason;
        }

        public PaperReason getSkipReason() {
            return reason;
        }
    }

    @Test
    void recognisesTheNightSkipWhateverTypeTheReasonHas() {
        assertTrue(SkipReasons.isNightSkip(new SpigotLike(SpigotReason.NIGHT_SKIP)));
        assertTrue(SkipReasons.isNightSkip(new PaperLike(PaperReason.NIGHT_SKIP)));
    }

    @Test
    void otherReasonsAreNotTheNightSkip() {
        assertFalse(SkipReasons.isNightSkip(new SpigotLike(SpigotReason.COMMAND)));
        assertFalse(SkipReasons.isNightSkip(new PaperLike(PaperReason.CUSTOM)));
    }

    @Test
    void anEventWithoutAReasonIsNotTheNightSkip() {
        assertFalse(SkipReasons.isNightSkip(new Object()));
    }
}
