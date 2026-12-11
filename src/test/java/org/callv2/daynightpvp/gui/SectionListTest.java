package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Tier;
import org.callv2.daynightpvp.config.Settings;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SectionListTest {

    private static final File UNUSED = new File("unused");

    @Test
    void worldAndProfileShowEveryGroupAndTiersOnlyThePerPlayerOnes() {
        List<String> all = List.of("time", "sleep", "pvp", "protection", "difficulty", "notify", "death-penalty", "tiers", "ranking");
        assertEquals(all, SectionList.sections(Settings.ALL));
        assertEquals(all, SectionList.sections(new ProfileTarget(UNUSED, "p", Map.of()).settings()));
        assertEquals(List.of("pvp", "protection"), SectionList.sections(new TierTarget(UNUSED, new Tier("vip", 1, Map.of())).settings()));
    }

    @Test
    void groupsAlwaysFitInTheMiddleRow() {
        assertTrue(SectionList.sections(Settings.ALL).size() <= 9, "a new group needs a second row of buttons");
    }

    @Test
    void aClickFindsTheSectionUnderItOrNone() {
        List<String> sections = List.of("time", "pvp", "notify");
        assertEquals("time", SectionList.sectionAt(sections, 12));
        assertEquals("pvp", SectionList.sectionAt(sections, 13));
        assertEquals("notify", SectionList.sectionAt(sections, 14));
        assertNull(SectionList.sectionAt(sections, 11));
        assertNull(SectionList.sectionAt(sections, 15));
        assertNull(SectionList.sectionAt(sections, 4));
    }

    @Test
    void buttonsAreCenteredInTheMiddleRow() {
        assertArrayEquals(new int[]{10, 11, 12, 13, 14, 15, 16}, SectionList.slots(7));
        assertArrayEquals(new int[]{11, 12, 13, 14}, SectionList.slots(4));
        assertArrayEquals(new int[]{12, 13}, SectionList.slots(2));
        assertArrayEquals(new int[]{13}, SectionList.slots(1));
        assertArrayEquals(new int[]{9, 10, 11, 12, 13, 14, 15, 16, 17}, SectionList.slots(9));
        assertThrows(IllegalArgumentException.class, () -> SectionList.slots(10));
    }
}
