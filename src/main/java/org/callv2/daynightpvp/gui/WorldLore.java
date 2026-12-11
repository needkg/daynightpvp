package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Usage;
import org.callv2.daynightpvp.lang.Lang;

import java.util.ArrayList;
import java.util.List;

/** The text of the world and profile items, built from the lang file; no Bukkit, so it is tested directly. */
final class WorldLore {

    private static final String YELLOW = "§e";
    private static final String GRAY = "§7";
    private static final int USED_BY_LINES = 8;

    private WorldLore() {
    }

    /** What a world with no day and night of its own shows as its phase. */
    static String noClock(Lang lang) {
        return GRAY + lang.get("gui.lore.no-clock");
    }

    /** A managed world as one item; a null {@code phase} means the world is not loaded, and a null combat or time is left out. */
    static List<String> listing(Lang lang, String profile, String phase, String combat, String timeLeft) {
        List<String> details = new ArrayList<>();
        details.add(lang.get("gui.lore.profile", profile));
        details.add(lang.get("gui.lore.phase", phase == null ? GRAY + lang.get("gui.lore.not-loaded") : phase));
        if (combat != null) details.add(lang.get("gui.lore.combat", combat));
        if (timeLeft != null) details.add(lang.get("gui.lore.time-left", timeLeft));
        return Lore.of(List.of(details, List.of(lang.get("gui.lore.click-open"))));
    }

    /** A world whose file cannot be read: the warning, and removal as the only thing the item leads to. */
    static List<String> broken(Lang lang) {
        return Lore.of(List.of(Wrap.lines(lang.get("gui.lore.unreadable-file"), Items.LORE_WIDTH),
                List.of(lang.get("gui.lore.click-remove-world"))));
    }

    /** How many worlds use a profile and which ones, one per line, the long lists cut with "and N more". */
    static List<String> usedBy(Lang lang, List<String> worlds) {
        List<String> out = new ArrayList<>();
        out.add(lang.get("gui.lore.used-by-count", worlds.size()));
        if (worlds.isEmpty()) return out;
        out.add(lang.get("gui.lore.used-by"));
        out.addAll(worldLines(lang, worlds));
        return out;
    }

    /** The worlds one per line in yellow, the long lists cut with "And N more". */
    static List<String> worldLines(Lang lang, List<String> worlds) {
        List<String> out = new ArrayList<>();
        Usage.limit(worlds, USED_BY_LINES).forEach(w -> out.add(YELLOW + w));
        if (worlds.size() > USED_BY_LINES) out.add(lang.get("gui.lore.list-more", worlds.size() - USED_BY_LINES));
        return out;
    }

    /** A profile offered to a world; {@code current} marks the one the world already uses. */
    static List<String> profileItem(Lang lang, List<String> worlds, boolean current) {
        List<String> mark = current ? Wrap.lines(lang.get("gui.lore.current-profile"), Items.LORE_WIDTH) : List.of();
        return Lore.of(List.of(mark, usedBy(lang, worlds), List.of(lang.get("gui.lore.click-pick"))));
    }

    /** The Profile button of the world screen. */
    static List<String> profileButton(Lang lang, String profile) {
        return Lore.of(List.of(Wrap.lines(lang.get("gui.lore.profile-help"), Items.LORE_WIDTH),
                List.of(lang.get("gui.lore.profile", profile)), List.of(lang.get("gui.lore.click-open"))));
    }
}
