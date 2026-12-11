package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.lang.Colors;

import java.util.ArrayList;
import java.util.List;

public final class Lore {

    public static final String SEPARATOR = Colors.colorize("&8&m----------------------------");

    private Lore() {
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
