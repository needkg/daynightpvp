package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.lang.Lang;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileLoreTest {

    private static final Lang EN = lang("en-US");
    private static final Lang PT = lang("pt-BR");
    private static final String RULE = Lore.SEPARATOR.replaceAll("§.", "");

    private static Lang lang(String code) {
        return Lang.load(new File("missing"), code, c -> ProfileLoreTest.class.getResourceAsStream("/lang/" + c + ".yml"));
    }

    private static List<String> plain(List<String> lines) {
        return lines.stream().map(l -> l.replaceAll("§.", "")).toList();
    }

    @Test
    void aListedProfileShowsTheCountThenTheWorldsThenTheWayIn() {
        assertEquals(List.of("Worlds using it: 2", "Used by:", "a", "b", RULE, "Click to open."),
                plain(ProfileLore.listing(EN, List.of("a", "b"))));
        assertEquals(List.of("Worlds using it: 0", RULE, "Click to open."), plain(ProfileLore.listing(EN, List.of())));
    }

    @Test
    void aListedProfileCutsLongListsAtEightWorlds() {
        List<String> names = IntStream.rangeClosed(1, 10).mapToObj(n -> "w" + n).toList();
        List<String> lines = plain(ProfileLore.listing(EN, names));
        assertEquals(List.of("w1", "w2", "w3", "w4", "w5", "w6", "w7", "w8"), lines.subList(2, 10));
        assertEquals("And 2 more", lines.get(10));
    }

    @Test
    void theBlockingWorldsAreOneChatLineEachWithTheCountOfTheRest() {
        String lines = ProfileLore.blockingWorlds(EN, List.of("nether", "world"));
        assertEquals("§enether\n§eworld", lines);
        List<String> ten = IntStream.rangeClosed(1, 10).mapToObj(n -> "w" + n).toList();
        List<String> split = List.of(ProfileLore.blockingWorlds(EN, ten).split("\n"));
        assertEquals(9, split.size());
        assertEquals("§7And §e2§7 more", split.getLast());
    }

    @Test
    void theButtonsSeparateDescriptionAndActionAndWrapToTheLoreWidth() {
        for (Lang lang : List.of(EN, PT)) {
            for (List<String> lore : List.of(plain(ProfileLore.duplicateButton(lang)), plain(ProfileLore.deleteButton(lang)))) {
                assertTrue(lore.stream().allMatch(l -> l.length() <= Items.LORE_WIDTH), lore.toString());
                assertEquals(RULE, lore.get(lore.size() - 2), lore.toString());
            }
        }
        List<String> delete = plain(ProfileLore.deleteButton(EN));
        assertEquals("Click to delete this profile.", delete.getLast());
        assertEquals(2, delete.stream().filter(RULE::equals).count());
        assertEquals("Click to duplicate this profile.", plain(ProfileLore.duplicateButton(EN)).getLast());
    }

    @Test
    void theDeletionQuestionDoesNotRepeatTheRule() {
        String text = String.join(" ", plain(ProfileLore.deleteQuestion(EN)));
        assertTrue(text.contains("profiles/.removed"), text);
        assertFalse(text.contains("cannot be deleted"), text);
    }
}
