package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Tier;
import org.callv2.daynightpvp.lang.Lang;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TierLoreTest {

    private static final Lang EN = lang("en-US");
    private static final Lang PT = lang("pt-BR");
    private static final String RULE = Lore.SEPARATOR.replaceAll("§.", "");

    private static Lang lang(String code) {
        return Lang.load(new File("missing"), code, c -> TierLoreTest.class.getResourceAsStream("/lang/" + c + ".yml"));
    }

    private static List<String> plain(List<String> lines) {
        return lines.stream().map(l -> l.replaceAll("§.", "")).toList();
    }

    private static Tier tier(String name, int priority) {
        return new Tier(name, priority, Map.of());
    }

    @Test
    void aListedTierShowsItsPriorityAndItsPermissionThenTheWayIn() {
        List<String> lore = TierLore.listing(EN, tier("vip", 10));
        assertEquals(List.of("Priority: 10", "Permission: dnp.tier.vip", RULE, "Click to open."), plain(lore));
        assertTrue(lore.get(0).endsWith("§e10"), "the number is yellow: " + lore.get(0));
        assertTrue(lore.get(1).endsWith("§ednp.tier.vip"), "the permission is yellow: " + lore.get(1));
        assertEquals(List.of("Prioridade: 10", "Permissão: dnp.tier.vip", RULE, "Clique para abrir."), plain(TierLore.listing(PT, tier("vip", 10))));
    }

    @Test
    void aFourDigitPriorityIsShownWithoutASeparator() {
        assertEquals("Priority: 1000", plain(TierLore.listing(EN, tier("top", 1000))).getFirst());
    }

    @Test
    void thePriorityItemExplainsThenShowsTheValueAndTheRangeThenTheAction() {
        for (Lang lang : List.of(EN, PT)) {
            List<String> lore = plain(TierLore.priorityItem(lang, 7));
            assertTrue(lore.stream().allMatch(l -> l.length() <= Items.LORE_WIDTH), lore.toString());
            assertEquals(2, lore.stream().filter(RULE::equals).count(), lore.toString());
            int details = lore.indexOf(RULE) + 1;
            assertTrue(lore.get(details).endsWith(" 7"), lore.toString());
            assertTrue(lore.get(details + 1).endsWith(" 0"), lore.toString());
            assertTrue(lore.get(details + 2).endsWith(" 1000"), lore.toString());
        }
        assertEquals("Click to change.", plain(TierLore.priorityItem(EN, 7)).getLast());
    }

    @Test
    void thePermissionItemExplainsThenShowsTheNameInYellowAndOffersNoAction() {
        for (Lang lang : List.of(EN, PT)) {
            List<String> lore = TierLore.permissionItem(lang, "vip");
            List<String> plain = plain(lore);
            assertTrue(plain.stream().allMatch(l -> l.length() <= Items.LORE_WIDTH), plain.toString());
            assertEquals(1, plain.stream().filter(RULE::equals).count());
            assertTrue(plain.getLast().endsWith("dnp.tier.vip"), plain.toString());
            assertTrue(lore.getLast().endsWith("§ednp.tier.vip"), lore.getLast());
        }
        assertEquals("Permission: dnp.tier.vip", plain(TierLore.permissionItem(EN, "vip")).getLast());
    }

    @Test
    void theButtonsSeparateTheirDescriptionFromTheActionAndWrapToTheLoreWidth() {
        for (Lang lang : List.of(EN, PT)) {
            for (List<String> lore : List.of(TierLore.settingsButton(lang), TierLore.duplicateButton(lang), TierLore.deleteButton(lang))) {
                List<String> plain = plain(lore);
                assertTrue(plain.stream().allMatch(l -> l.length() <= Items.LORE_WIDTH), plain.toString());
                assertEquals(RULE, plain.get(plain.size() - 2), plain.toString());
                assertTrue(lore.stream().allMatch(l -> l.startsWith("§")), "every line sets its own color");
            }
        }
        assertEquals("Click to open.", plain(TierLore.settingsButton(EN)).getLast());
        assertEquals("Click to duplicate this tier.", plain(TierLore.duplicateButton(EN)).getLast());
        assertEquals("Click to delete this tier.", plain(TierLore.deleteButton(EN)).getLast());
    }

    @Test
    void theDeletionQuestionNamesTheFolderTheFileGoesTo() {
        for (Lang lang : List.of(EN, PT)) {
            String text = String.join(" ", plain(TierLore.deleteQuestion(lang)));
            assertTrue(text.contains("tiers/.removed"), text);
            assertFalse(text.contains(RULE), text);
        }
    }
}
