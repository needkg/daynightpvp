package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.lang.Lang;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldLoreTest {

    private static final Lang EN = lang("en-US");
    private static final Lang PT = lang("pt-BR");

    private static Lang lang(String code) {
        return Lang.load(new File("missing"), code, c -> WorldLoreTest.class.getResourceAsStream("/lang/" + c + ".yml"));
    }

    /** Lore without the color codes, so the assertions read like the text people see. */
    private static List<String> plain(List<String> lines) {
        return lines.stream().map(l -> l.replaceAll("§.", "")).toList();
    }

    private static final String RULE = Lore.SEPARATOR.replaceAll("§.", "");

    @Test
    void aLoadedWorldShowsFourLabelledLinesThenTheAction() {
        List<String> lore = WorldLore.listing(EN, "dim/sub", "§aDay", "§aDisabled", "05:30");
        assertEquals(List.of("Profile: dim/sub", "Phase: Day", "Combat: Disabled", "Time left: 05:30", RULE, "Click to open."), plain(lore));
    }

    @Test
    void theProfileAndTheTimeAreYellowAndTheLabelsGray() {
        List<String> lore = WorldLore.listing(EN, "default", "§aDay", "§aDisabled", "05:30");
        assertEquals("§7Profile: §edefault", lore.get(0));
        assertEquals("§7Time left: §e05:30", lore.get(3));
    }

    @Test
    void aWorldThatIsNotLoadedHasNoPhaseOrCombatToShow() {
        List<String> lore = WorldLore.listing(EN, "default", null, null, null);
        assertEquals(List.of("Profile: default", "Phase: Not loaded", RULE, "Click to open."), plain(lore));
        assertEquals("§7Phase: §7Not loaded", lore.get(1));
    }

    @Test
    void aWorldWithoutDayAndNightSkipsTheTimeLeft() {
        List<String> lore = WorldLore.listing(EN, "default", WorldLore.noClock(EN), "§cEnabled", null);
        assertEquals(List.of("Profile: default", "Phase: No day and night", "Combat: Enabled", RULE, "Click to open."), plain(lore));
    }

    @Test
    void anUnreadableWorldShowsTheRedWarningAndOnlyTheRemovalWayOut() {
        List<String> lore = WorldLore.broken(EN);
        assertTrue(lore.get(0).startsWith("§c"));
        assertTrue(String.join(" ", plain(lore)).contains("could not be read"));
        assertEquals("Click to remove this world.", plain(lore).get(lore.size() - 1));
        assertTrue(plain(lore).stream().allMatch(l -> l.length() <= Items.LORE_WIDTH), "no line is wider than the lore width: " + plain(lore));
        assertTrue(plain(lore).indexOf(RULE) >= 2, "the warning is longer than one line, so it was wrapped: " + plain(lore));
    }

    @Test
    void theProfileMarkerIsACompleteSentenceOnOneLine() {
        for (Lang lang : List.of(EN, PT)) {
            List<String> lines = plain(WorldLore.profileItem(lang, List.of(), true));
            List<String> marker = lines.subList(0, lines.indexOf(RULE));
            assertEquals(1, marker.size(), "no orphan word on a second line: " + marker);
            assertTrue(marker.get(0).length() <= Items.LORE_WIDTH, marker.toString());
            assertTrue(marker.get(0).endsWith("."), "a complete sentence: " + marker);
        }
        assertEquals("The world uses this profile now.", plain(WorldLore.profileItem(EN, List.of(), true)).get(0));
        assertEquals("O mundo usa este perfil agora.", plain(WorldLore.profileItem(PT, List.of(), true)).get(0));
    }

    @Test
    void usedByShowsTheCountThenTheWorldsOnePerLine() {
        List<String> lines = WorldLore.usedBy(EN, List.of("dim/sub", "world"));
        assertEquals(List.of("Worlds using it: 2", "Used by:", "dim/sub", "world"), plain(lines));
        assertEquals("§7Worlds using it: §e2", lines.get(0));
        assertEquals("§edim/sub", lines.get(2));
    }

    @Test
    void usedByWithNoWorldsShowsOnlyTheCount() {
        assertEquals(List.of("Worlds using it: 0"), plain(WorldLore.usedBy(EN, List.of())));
    }

    @Test
    void usedByCutsLongListsAtEightAndSaysHowManyMore() {
        List<String> names = IntStream.rangeClosed(1, 11).mapToObj(n -> "w" + n).toList();
        List<String> lines = plain(WorldLore.usedBy(EN, names));
        assertEquals("Worlds using it: 11", lines.get(0));
        assertEquals(List.of("w1", "w2", "w3", "w4", "w5", "w6", "w7", "w8"), lines.subList(2, 10));
        assertEquals("And 3 more", lines.get(10));
        assertEquals(11, lines.size());
        assertFalse(lines.contains("w9"));
    }

    @Test
    void aProfileItemMarksTheCurrentOneAndEndsWithTheAction() {
        List<String> current = plain(WorldLore.profileItem(EN, List.of("world"), true));
        List<String> other = plain(WorldLore.profileItem(EN, List.of(), false));
        assertEquals(List.of("The world uses this profile now.", RULE, "Worlds using it: 1", "Used by:", "world", RULE, "Click to use this profile."), current);
        assertEquals(List.of("Worlds using it: 0", RULE, "Click to use this profile."), other);
    }

    @Test
    void theWorldScreenProfileButtonShowsTheProfileAndHowToChangeIt() {
        List<String> lore = plain(WorldLore.profileButton(EN, "default"));
        assertTrue(lore.contains("Profile: default"));
        assertEquals("Click to open.", lore.get(lore.size() - 1));
    }

    @Test
    void portugueseUsesTheSameShapeWithItsOwnLabels() {
        assertEquals(List.of("Perfil: default", "Fase: Dia", "Combate: Desativado", "Tempo restante: 05:30", RULE, "Clique para abrir."),
                plain(WorldLore.listing(PT, "default", "§aDia", "§aDesativado", "05:30")));
        assertEquals("Fase: Não carregado", plain(WorldLore.listing(PT, "default", null, null, null)).get(1));
    }
}
