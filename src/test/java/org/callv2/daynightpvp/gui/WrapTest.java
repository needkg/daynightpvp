package org.callv2.daynightpvp.gui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WrapTest {

    @Test
    void breaksOnWordBoundaries() {
        assertEquals(List.of("one two", "three four"), Wrap.lines("one two three four", 10));
    }

    @Test
    void continuationRepeatsActiveCodesAndIgnoresThemInWidth() {
        assertEquals(List.of("§7aaa bbb", "§7ccc"), Wrap.lines("§7aaa bbb ccc", 7));
    }

    @Test
    void hexColorHasNoWidthAndResetClearsCarriedCodes() {
        String hex = "§x§f§f§0§0§0§0";
        assertEquals(List.of(hex + "aaa bbb", hex + "ccc"), Wrap.lines(hex + "aaa bbb ccc", 7));
        assertEquals(List.of("§c§laaa§r bbb", "ccc"), Wrap.lines("§c§laaa§r bbb ccc", 7));
    }

    @Test
    void longWordStaysAlone() {
        assertEquals(List.of("supercalifragilistic", "x"), Wrap.lines("supercalifragilistic x", 5));
    }

    @Test
    void emptyTextGivesNoLines() {
        assertEquals(List.of(), Wrap.lines("", 10));
    }
}
