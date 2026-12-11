package org.callv2.daynightpvp.config;

import org.callv2.daynightpvp.config.Checks.Context;
import org.callv2.daynightpvp.config.Checks.Outcome;
import org.callv2.daynightpvp.config.Checks.Rejection;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChecksTest {

    private static final Context NONE = new Context(k -> false, Set.of());

    private static Outcome check(String key, String text, Context ctx) {
        return Checks.validate(Settings.get(key), text, ctx);
    }

    private static void assertRejected(Rejection expected, Outcome actual) {
        assertFalse(actual.ok());
        assertEquals(expected, actual.rejection());
    }

    @Test
    void wholeNumberRequiredAndRangeReported() {
        assertRejected(Rejection.NOT_A_WHOLE_NUMBER, check("time.night-starts-at", "abc", NONE));
        assertRejected(Rejection.OUT_OF_RANGE, check("time.night-starts-at", "0", NONE));
        assertRejected(Rejection.OUT_OF_RANGE, check("time.night-starts-at", "24000", NONE));
        Outcome ok = check("time.night-starts-at", "9000", NONE);
        assertTrue(ok.ok());
        assertEquals(9000L, ok.value());
        assertNull(ok.rejection());
    }

    @Test
    void decimalsAcceptDotAndRejectText() {
        Outcome ok = check("notify.sound.day.volume", "0.5", NONE);
        assertTrue(ok.ok());
        assertEquals(0.5, ok.value());
        assertRejected(Rejection.NOT_A_NUMBER, check("notify.sound.day.volume", "x", NONE));
        assertRejected(Rejection.NOT_A_NUMBER, check("notify.sound.day.volume", "NaN", NONE));
        assertRejected(Rejection.OUT_OF_RANGE, check("notify.sound.day.volume", "2", NONE));
    }

    @Test
    void booleanAndEnumAreNormalized() {
        assertEquals(true, check("notify.sound.enabled", "TRUE", NONE).value());
        assertRejected(Rejection.NOT_TRUE_OR_FALSE, check("notify.sound.enabled", "yes", NONE));
        assertEquals("always", check("pvp.mode", "ALWAYS", NONE).value());
        assertRejected(Rejection.NOT_AN_OPTION, check("pvp.mode", "sometimes", NONE));
    }

    @Test
    void soundIsNormalizedAndMustExist() {
        Context ctx = new Context(k -> k.equals("minecraft:entity.chicken.ambient"), Set.of());
        for (String text : new String[] {"entity.chicken.ambient", "Minecraft:Entity.Chicken.Ambient"}) {
            Outcome ok = check("notify.sound.day.name", text, ctx);
            assertTrue(ok.ok(), text);
            assertEquals("minecraft:entity.chicken.ambient", ok.value(), text);
        }
        for (String text : new String[] {"nope", "entity chicken", "&centity.chicken.ambient"}) {
            assertRejected(Rejection.UNKNOWN_SOUND, check("notify.sound.day.name", text, ctx));
        }
        assertRejected(Rejection.EMPTY, check("notify.sound.day.name", "", ctx));
        assertRejected(Rejection.EMPTY, check("notify.sound.day.name", "  ", ctx));
    }

    @Test
    void soundKeyNormalizesOrGivesNull() {
        assertEquals("minecraft:block.note_block.bell", Checks.soundKey(" Block.Note_Block.Bell "));
        assertEquals("custom:a/b", Checks.soundKey("custom:a/b"));
        assertNull(Checks.soundKey(""));
        assertNull(Checks.soundKey(null));
        assertNull(Checks.soundKey("a:b:c"));
        assertNull(Checks.soundKey("x y"));
    }

    @Test
    void soundKeyLowercasingIgnoresTheServerLocale() {
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr"));
        try {
            assertEquals("minecraft:entity.experience_orb.pickup", Checks.soundKey("ENTITY.EXPERIENCE_ORB.PICKUP"));
        } finally {
            Locale.setDefault(saved);
        }
    }

    @Test
    void followWorldMustBeInTheFollowableSet() {
        Context ctx = new Context(k -> false, Set.of("nether"));
        Outcome ok = check("time.follow-world", "nether", ctx);
        assertTrue(ok.ok());
        assertEquals("nether", ok.value());
        assertRejected(Rejection.NOT_A_FOLLOWABLE_WORLD, check("time.follow-world", "world", ctx));
        assertRejected(Rejection.EMPTY, check("time.follow-world", "", ctx));
    }

    @Test
    void followableExcludesSelfLoopsAndClocklessChains() {
        Map<String, String> follow = Map.of("world", "", "nether", "world", "end", "nether", "lonely", "");
        Map<String, Boolean> clock = Map.of("world", true, "nether", false, "end", false, "lonely", false);
        assertEquals(Set.of(), Checks.followable("world", follow, clock));
        assertEquals(Set.of("world", "nether", "end"), Checks.followable("lonely", follow, clock));
        Set<String> forNether = Checks.followable("nether", follow, clock);
        assertTrue(forNether.contains("world"));
        assertFalse(forNether.contains("end"));
        assertFalse(forNether.contains("nether"));
    }

    @Test
    void followableIgnoresChainsThatLoopAmongOthersOrLeaveTheManagedWorlds() {
        Map<String, String> follow = Map.of("a", "b", "b", "a", "c", "ghost", "d", "", "me", "");
        Map<String, Boolean> clock = Map.of("a", true, "b", true, "c", true, "d", true, "me", false);
        assertEquals(Set.of("d"), Checks.followable("me", follow, clock));
    }

    @Test
    void listItemUsesTheElementRange() {
        Setting list = Settings.get("notify.countdown.seconds");
        Outcome ok = Checks.validateListItem(list, "30");
        assertTrue(ok.ok());
        assertEquals(30L, ok.value());
        assertRejected(Rejection.OUT_OF_RANGE, Checks.validateListItem(list, "0"));
        assertRejected(Rejection.OUT_OF_RANGE, Checks.validateListItem(list, "86401"));
        assertRejected(Rejection.NOT_A_WHOLE_NUMBER, Checks.validateListItem(list, "x"));
        assertRejected(Rejection.EMPTY, Checks.validateListItem(list, " "));
    }

    @Test
    void numberValidationWorksWithoutASetting() {
        Outcome whole = Checks.validateNumber(false, 0, 1000, "40");
        assertTrue(whole.ok());
        assertEquals(40L, whole.value());
        assertRejected(Rejection.OUT_OF_RANGE, Checks.validateNumber(false, 0, 1000, "1001"));
        assertRejected(Rejection.NOT_A_WHOLE_NUMBER, Checks.validateNumber(false, 0, 1000, "x"));
        assertRejected(Rejection.NOT_A_WHOLE_NUMBER, Checks.validateNumber(false, 0, 1000, "2.5"));

        Outcome decimal = Checks.validateNumber(true, 0.0, null, "2.5");
        assertTrue(decimal.ok());
        assertEquals(2.5, decimal.value());
        assertRejected(Rejection.OUT_OF_RANGE, Checks.validateNumber(true, 0.0, null, "-1"));
        assertRejected(Rejection.NOT_A_NUMBER, Checks.validateNumber(true, 0.0, null, "x"));
        assertTrue(Checks.validateNumber(false, null, null, "-5").ok());
    }
}
