package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.lang.Colors;
import org.callv2.daynightpvp.lang.Lang;

import java.util.ArrayList;
import java.util.List;

public final class Lore {

    public static final String SEPARATOR = Colors.colorize("&8&m----------------------------");

    private Lore() {
    }

    /** The text of a lang key, wrapped to the lore width. */
    public static List<String> wrapped(Lang lang, String key) {
        return Wrap.lines(lang.get(key), Items.LORE_WIDTH);
    }

    /** A description followed by one action line, the lore of a plain button. */
    public static List<String> described(Lang lang, String descriptionKey, String actionKey) {
        return of(List.of(wrapped(lang, descriptionKey), List.of(lang.get(actionKey))));
    }

    /** Joins blocks with a separator between them (never at the ends); empty blocks are skipped. */
    public static List<String> of(List<List<String>> blocks) {
        List<String> out = new ArrayList<>();
        for (List<String> block : blocks) {
            if (block.isEmpty()) continue;
            if (!out.isEmpty()) out.add(SEPARATOR);
            out.addAll(block);
        }
        return out;
    }
}
