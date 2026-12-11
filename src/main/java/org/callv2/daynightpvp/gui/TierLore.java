package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Tier;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

/** The text of the tier items; no Bukkit, so it is tested directly. */
final class TierLore {

    private TierLore() {
    }

    /** A tier in the list: its priority and the permission that gives it, then the way in. */
    static List<String> listing(Lang lang, Tier tier) {
        return Lore.of(List.of(
                List.of(lang.get("gui.lore.priority", tier.priority()), lang.get("gui.lore.permission", Tier.permission(tier.name()))),
                List.of(lang.get("gui.lore.click-open"))));
    }

    static List<String> priorityItem(Lang lang, int priority) {
        return Lore.of(List.of(Lore.wrapped(lang, "gui.lore.priority-help"),
                List.of(lang.get("gui.lore.priority", priority), lang.get("gui.lore.minimum", TierPriority.MIN),
                        lang.get("gui.lore.maximum", TierPriority.MAX)),
                List.of(lang.get("gui.lore.click-change"))));
    }

    static List<String> permissionItem(Lang lang, String tier) {
        return Lore.of(List.of(Lore.wrapped(lang, "gui.lore.permission-help"),
                List.of(lang.get("gui.lore.permission", Tier.permission(tier)))));
    }

    static List<String> settingsButton(Lang lang) {
        return Lore.of(List.of(Lore.wrapped(lang, "gui.lore.tier-settings-help"),
                List.of(lang.get("gui.lore.click-open"))));
    }

    static List<String> duplicateButton(Lang lang) {
        return Lore.of(List.of(Lore.wrapped(lang, "gui.lore.duplicate-tier"),
                List.of(lang.get("gui.lore.click-duplicate-tier"))));
    }

    static List<String> deleteButton(Lang lang) {
        return Lore.of(List.of(deleteQuestion(lang), List.of(lang.get("gui.lore.click-delete-tier"))));
    }

    /** What deleting does, for the button and for the confirmation. */
    static List<String> deleteQuestion(Lang lang) {
        return Lore.wrapped(lang, "gui.lore.delete-tier");
    }
}
