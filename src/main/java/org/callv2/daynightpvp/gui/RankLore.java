package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Rank;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

/** The text of the rank items; no Bukkit, so it is tested directly. */
final class RankLore {

    private RankLore() {
    }

    /** A rank in the list: its priority and the permission that gives it, then the way in. */
    static List<String> listing(Lang lang, Rank rank) {
        return Lore.of(List.of(
                List.of(lang.get("gui.lore.priority", rank.priority()), lang.get("gui.lore.permission", Rank.permission(rank.name()))),
                List.of(lang.get("gui.lore.click-open"))));
    }

    static List<String> priorityItem(Lang lang, int priority) {
        return Lore.of(List.of(Wrap.lines(lang.get("gui.lore.priority-help"), Items.LORE_WIDTH),
                List.of(lang.get("gui.lore.priority", priority), lang.get("gui.lore.minimum", RankPriority.MIN),
                        lang.get("gui.lore.maximum", RankPriority.MAX)),
                List.of(lang.get("gui.lore.click-change"))));
    }

    static List<String> permissionItem(Lang lang, String rank) {
        return Lore.of(List.of(Wrap.lines(lang.get("gui.lore.permission-help"), Items.LORE_WIDTH),
                List.of(lang.get("gui.lore.permission", Rank.permission(rank)))));
    }

    static List<String> settingsButton(Lang lang) {
        return Lore.of(List.of(Wrap.lines(lang.get("gui.lore.rank-settings-help"), Items.LORE_WIDTH),
                List.of(lang.get("gui.lore.click-open"))));
    }

    static List<String> duplicateButton(Lang lang) {
        return Lore.of(List.of(Wrap.lines(lang.get("gui.lore.duplicate-rank"), Items.LORE_WIDTH),
                List.of(lang.get("gui.lore.click-duplicate-rank"))));
    }

    static List<String> deleteButton(Lang lang) {
        return Lore.of(List.of(deleteQuestion(lang), List.of(lang.get("gui.lore.click-delete-rank"))));
    }

    /** What deleting does, for the button and for the confirmation. */
    static List<String> deleteQuestion(Lang lang) {
        return Wrap.lines(lang.get("gui.lore.delete-rank"), Items.LORE_WIDTH);
    }
}
