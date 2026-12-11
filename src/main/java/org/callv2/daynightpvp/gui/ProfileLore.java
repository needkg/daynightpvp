package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

/** The text of the profile screens' items and of the delete refusal; no Bukkit, so it is tested directly. */
final class ProfileLore {

    private ProfileLore() {
    }

    /** A profile in the list: how many worlds use it, which ones, and the way in. */
    static List<String> listing(Lang lang, List<String> worlds) {
        return Lore.of(List.of(WorldLore.usedBy(lang, worlds), List.of(lang.get("gui.lore.click-open"))));
    }

    static List<String> duplicateButton(Lang lang) {
        return Lore.of(List.of(Wrap.lines(lang.get("gui.lore.duplicate-profile"), Items.LORE_WIDTH),
                List.of(lang.get("gui.lore.click-duplicate"))));
    }

    static List<String> deleteButton(Lang lang) {
        return Lore.of(List.of(deleteQuestion(lang), Wrap.lines(lang.get("gui.lore.delete-profile-rule"), Items.LORE_WIDTH),
                List.of(lang.get("gui.lore.click-delete"))));
    }

    /** What deleting does, for the button and for the confirmation. */
    static List<String> deleteQuestion(Lang lang) {
        return Wrap.lines(lang.get("gui.lore.delete-profile"), Items.LORE_WIDTH);
    }

    /** The worlds that stop a deletion, one per line, as one chat message argument. */
    static String blockingWorlds(Lang lang, List<String> worlds) {
        return String.join("\n", WorldLore.worldLines(lang, worlds));
    }
}
