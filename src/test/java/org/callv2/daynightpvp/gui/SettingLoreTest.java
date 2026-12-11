package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Tier;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Settings;
import org.callv2.daynightpvp.config.WorldSettings;
import org.callv2.daynightpvp.gui.EditTarget.Kind;
import org.callv2.daynightpvp.gui.EditTarget.Origin.Type;
import org.callv2.daynightpvp.lang.Lang;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingLoreTest {

    private static final Lang EN = lang("en-US");
    private static final Lang PT = lang("pt-BR");
    private static final File UNUSED = new File("unused");

    private static Lang lang(String code) {
        return Lang.load(new File("missing"), code, c -> SettingLoreTest.class.getResourceAsStream("/lang/" + c + ".yml"));
    }

    private static EditTarget world(Map<String, Object> profile, Map<String, Object> own) {
        return new WorldTarget(UNUSED, new WorldSettings("world", "pvp-night", profile, own));
    }

    private static EditTarget tier(Map<String, Object> layer) {
        return new TierTarget(UNUSED, new Tier("vip", 5, layer));
    }

    /** Lore without the color codes, so the assertions read like the text people see. */
    private static List<String> plain(List<String> lines) {
        return lines.stream().map(l -> l.replaceAll("§.", "")).toList();
    }

    private static List<String> lore(Lang lang, String key, EditTarget t) {
        return SettingLore.lore(lang, Settings.get(key), t);
    }

    private static String strip(String line) {
        return line.replaceAll("§.", "");
    }

    @Test
    void switchShowsOnOffInTheValueAndTheNameChangesColor() {
        EditTarget t = world(Map.of("pvp.keep.split-stacks", true), Map.of());
        Setting s = Settings.get("pvp.keep.split-stacks");
        assertTrue(plain(SettingLore.lore(EN, s, t)).contains("Current value: On"));
        assertEquals("§aSplit item stacks", SettingLore.name(EN, s, true));
        assertEquals("§cSplit item stacks", SettingLore.name(EN, s, false));
        assertEquals("§fSplit item stacks", SettingLore.name(EN, s, null));
        assertTrue(SettingLore.lore(EN, s, t).contains("§7Current value: §aOn"));
    }

    @Test
    void everySettingShowsItsNameInTheFile() {
        EditTarget t = world(Map.of(), Map.of());
        for (Setting s : Settings.ALL) {
            assertTrue(plain(SettingLore.lore(EN, s, t)).contains("Name in the file: " + s.key()), s.key());
            assertTrue(plain(SettingLore.lore(PT, s, t)).contains("Nome no arquivo: " + s.key()), s.key());
        }
    }

    @Test
    void theNameInTheFileIsYellowAndComesAfterTheOtherDetails() {
        List<String> lore = SettingLore.lore(EN, Settings.get("protection.newbie-seconds"), world(Map.of(), Map.of()));
        int name = lore.indexOf("§7Name in the file: §eprotection.newbie-seconds");
        assertTrue(name > 0);
        assertTrue(plain(lore).get(name - 1).startsWith("When zero"), "after the other details");
        assertEquals(Lore.SEPARATOR, lore.get(name + 1));
    }

    @Test
    void blocksAreDescriptionDetailsAndClickHints() {
        EditTarget t = world(Map.of("pvp.keep.split-stacks", true), Map.of());
        List<String> lore = SettingLore.lore(EN, Settings.get("pvp.keep.split-stacks"), t);
        long separators = lore.stream().filter(Lore.SEPARATOR::equals).count();
        assertEquals(2, separators);
        List<String> plain = plain(lore);
        assertEquals("Current value: On", plain.get(plain.indexOf(strip(Lore.SEPARATOR)) + 1));
        assertEquals("Click to change.", plain.getLast());
        assertTrue(lore.stream().allMatch(l -> l.startsWith("§")), "every line sets its own color");
    }

    @Test
    void sourceNamesTheProfileWhenInheritedAndOnlyOwnValuesCanBeRestored() {
        EditTarget inherited = world(Map.of("pvp.mode", "never"), Map.of());
        List<String> lore = plain(lore(EN, "pvp.mode", inherited));
        assertTrue(lore.contains("Source: Inherited from the profile pvp-night"));
        assertFalse(lore.contains("Right-click to restore the default."));

        EditTarget own = world(Map.of(), Map.of("pvp.mode", "always"));
        lore = plain(lore(EN, "pvp.mode", own));
        assertTrue(lore.contains("Source: Set in this world"));
        assertTrue(lore.contains("Right-click to restore the default."));

        assertTrue(plain(lore(EN, "pvp.keep.hotbar", inherited)).contains("Source: Default value of the plugin"));
    }

    @Test
    void aProfileSettingSaysHowManyWorldsAChangeReachesAmongTheDetails() {
        EditTarget profile = new ProfileTarget(UNUSED, "vip", Map.of("pvp.mode", "never"));
        List<String> lore = SettingLore.lore(EN, Settings.get("pvp.mode"), profile, 3);
        List<String> plain = plain(lore);
        assertTrue(plain.contains("Worlds affected: 3"), plain.toString());
        assertTrue(lore.contains("§7Worlds affected: §e3"), lore.toString());
        int rule = plain.indexOf(strip(Lore.SEPARATOR));
        List<String> afterRule = plain.subList(rule + 1, plain.size());
        assertTrue(afterRule.subList(0, afterRule.indexOf(strip(Lore.SEPARATOR))).contains("Worlds affected: 3"), "it is a detail line");
        assertTrue(plain(SettingLore.lore(PT, Settings.get("pvp.mode"), profile, 0)).contains("Mundos afetados: 0"));
    }

    @Test
    void worldAndTierSettingsHaveNoAffectedLine() {
        EditTarget world = world(Map.of(), Map.of());
        assertFalse(String.join("\n", plain(lore(EN, "pvp.mode", world))).contains("affected"));
        assertEquals(SettingLore.lore(EN, Settings.get("pvp.mode"), world), SettingLore.lore(EN, Settings.get("pvp.mode"), world, null));
    }

    @Test
    void sourceKeyCoversEveryKindAndOrigin() {
        assertEquals("gui.lore.source-own-world", SettingLore.sourceKey(Kind.WORLD, Type.OWN));
        assertEquals("gui.lore.source-own-profile", SettingLore.sourceKey(Kind.PROFILE, Type.OWN));
        assertEquals("gui.lore.source-own-tier", SettingLore.sourceKey(Kind.TIER, Type.OWN));
        assertEquals("gui.lore.source-inherited", SettingLore.sourceKey(Kind.WORLD, Type.INHERITED));
        assertEquals("gui.lore.source-default", SettingLore.sourceKey(Kind.PROFILE, Type.DEFAULT));
        assertEquals("gui.lore.source-world-value", SettingLore.sourceKey(Kind.TIER, Type.WORLD_VALUE));
        for (Kind kind : Kind.values()) {
            for (Type type : Type.values()) {
                String key = SettingLore.sourceKey(kind, type);
                assertNotNull(key);
                assertFalse(EN.get(key).equals(key), key + " has no text");
                assertFalse(PT.get(key).equals(key), key + " has no pt-BR text");
            }
        }
    }

    @Test
    void limitsAreShownOnlyWhenTheyExist() {
        EditTarget t = world(Map.of(), Map.of());
        List<String> night = plain(lore(EN, "time.night-starts-at", t));
        assertTrue(night.contains("Minimum: 1"));
        assertTrue(night.contains("Maximum: 23999"));

        List<String> money = plain(lore(EN, "death-penalty.max-amount", t));
        assertTrue(money.contains("Minimum: 0"));
        assertTrue(money.stream().noneMatch(l -> l.startsWith("Maximum")));
        assertTrue(money.contains("When zero: No limit"));
        assertTrue(plain(lore(EN, "protection.respawn-seconds", t)).contains("When zero: Off"));

        assertTrue(plain(lore(EN, "pvp.keep.split-stacks", t)).stream().noneMatch(l -> l.startsWith("Minimum")));
    }

    @Test
    void decimalsHaveNoFloatNoise() {
        EditTarget t = world(Map.of(), Map.of("notify.title.fade-in", 0.3));
        List<String> lore = plain(lore(EN, "notify.title.fade-in", t));
        assertTrue(lore.contains("Current value: 0.3"));
        assertTrue(lore.contains("Maximum: 30"));
        assertEquals("§e1", SettingLore.value(EN, Settings.get("notify.title.stay"), 1.0));
    }

    @Test
    void soundNameShowsSoundVolumeAndPitchOnThreeLines() {
        EditTarget t = world(Map.of(), Map.of("notify.sound.day.volume", 0.5, "notify.sound.day.pitch", 1.25));
        List<String> lore = lore(EN, "notify.sound.day.name", t);
        List<String> plain = plain(lore);
        assertTrue(plain.contains("Sound: minecraft:entity.chicken.ambient"));
        assertTrue(plain.contains("Volume: 0.5"));
        assertTrue(plain.contains("Pitch: 1.25"));
        assertTrue(lore.contains("§7Sound: §eminecraft:entity.chicken.ambient"));
        assertTrue(plain.stream().noneMatch(l -> l.startsWith("Current value")));

        List<String> night = plain(lore(EN, "notify.sound.night.name", t));
        assertTrue(night.contains("Sound: minecraft:entity.ghast.ambient"));
        assertTrue(night.contains("Pitch: 1"));
    }

    @Test
    void choiceListsEveryOptionOnItsOwnLineWithTheCurrentOneGreen() {
        EditTarget t = world(Map.of(), Map.of("pvp.mode", "always"));
        List<String> lore = lore(EN, "pvp.mode", t);
        assertTrue(lore.contains("§a» Always on"));
        assertTrue(lore.contains("§7  Follows day and night"));
        assertTrue(lore.contains("§7  Always off"));
        assertTrue(plain(lore).contains("Current value: Always on"));
        assertEquals(3, lore.stream().filter(l -> l.startsWith("§a»") || l.startsWith("§7  ")).count());
        assertEquals(3, lore.stream().filter(Lore.SEPARATOR::equals).count(), "the options are a block of their own");
    }

    @Test
    void emptyFollowWorldReadsNoneAndAWorldIsYellow() {
        assertTrue(plain(lore(EN, "time.follow-world", world(Map.of(), Map.of()))).contains("Current value: None"));
        List<String> lore = lore(EN, "time.follow-world", world(Map.of(), Map.of("time.follow-world", "world")));
        assertTrue(lore.contains("§7Current value: §eworld"));
    }

    @Test
    void countdownListsOneNumberPerLineAndCapsTheLength() {
        List<String> lore = plain(lore(EN, "notify.countdown.seconds", world(Map.of(), Map.of())));
        int heading = lore.indexOf("Numbers in the list:");
        assertEquals(List.of("60", "30", "10", "5", "4", "3", "2", "1"), lore.subList(heading + 1, heading + 9));
        assertTrue(lore.stream().noneMatch(l -> l.startsWith("Minimum")));

        List<Integer> many = List.of(100, 90, 80, 70, 60, 50, 40, 30, 20, 10);
        List<String> long10 = plain(lore(EN, "notify.countdown.seconds", world(Map.of(), Map.of("notify.countdown.seconds", many))));
        assertTrue(long10.contains("And 2 more"));
        assertFalse(long10.contains("20"));

        List<String> empty = plain(lore(EN, "notify.countdown.seconds", world(Map.of(), Map.of("notify.countdown.seconds", List.of()))));
        assertEquals("None", empty.get(empty.indexOf("Numbers in the list:") + 1));
    }

    @Test
    void tierKeyItDoesNotSetUsesTheWorldValue() {
        List<String> unset = plain(lore(EN, "pvp.keep.hotbar", tier(Map.of())));
        assertTrue(unset.contains("Current value: Uses the value of each world"));
        assertTrue(unset.contains("Source: The world the player is in"));
        assertFalse(unset.contains("Right-click to restore the default."));

        List<String> set = plain(lore(EN, "pvp.keep.hotbar", tier(Map.of("pvp.keep.hotbar", 50))));
        assertTrue(set.contains("Current value: 50"));
        assertTrue(set.contains("Source: Set in this tier"));
        assertTrue(set.contains("Right-click to use the value of each world again."));
        assertFalse(set.contains("Right-click to restore the default."));
        assertTrue(plain(lore(PT, "pvp.keep.hotbar", tier(Map.of("pvp.keep.hotbar", 50)))).contains("Clique com o botão direito para voltar a usar o valor de cada mundo."));
    }

    @Test
    void descriptionIsWrappedAndKeepsItsColors() {
        List<String> lore = lore(EN, "time.night-starts-at", world(Map.of(), Map.of()));
        int separator = lore.indexOf(Lore.SEPARATOR);
        assertTrue(separator > 1, "the description wraps into several lines");
        assertTrue(lore.subList(0, separator).stream().allMatch(l -> l.startsWith("§")));
        assertTrue(lore.subList(0, separator).stream().allMatch(l -> strip(l).length() <= Items.LORE_WIDTH));
    }

    @Test
    void portugueseTextsAreUsedWhenThatLanguageIsActive() {
        List<String> lore = plain(lore(PT, "pvp.keep.split-stacks", world(Map.of(), Map.of("pvp.keep.split-stacks", true))));
        assertTrue(lore.contains("Valor atual: Ativado"));
        assertTrue(lore.contains("Origem: Definido neste mundo"));
    }

    @Test
    void numberEditorShowsCurrentNewLimitsAndWhatZeroMeans() {
        List<String> lines = plain(SettingLore.numberLines(EN, false, 30L, 45L, 0, 604800, "Off"));
        assertEquals(List.of("Current value: 30", "New value: 45", "Minimum: 0", "Maximum: 604800", "When zero: Off"), lines);

        List<String> noMax = plain(SettingLore.numberLines(EN, true, 0.5, 0.75, 0.0, null, null));
        assertEquals(List.of("Current value: 0.5", "New value: 0.75", "Minimum: 0"), noMax);
        assertNull(SettingLore.zeroText(EN, Settings.get("pvp.mode")));
        assertEquals("Off", SettingLore.zeroText(EN, Settings.get("protection.newbie-seconds")));
    }

    @Test
    void savedAndRestoredMessagesFitOnOneLineWithTheirValues() {
        for (Lang lang : List.of(EN, PT)) {
            for (String key : List.of("saved", "restored", "restored-tier")) {
                String text = lang.get("gui.feedback." + key, "Label", "§aOn");
                assertFalse(text.contains("\n"), text);
                assertTrue(text.contains("Label"), text);
            }
            assertTrue(lang.get("gui.feedback.saved", "Label", "§aOn").contains("§aOn"));
        }
    }
}
