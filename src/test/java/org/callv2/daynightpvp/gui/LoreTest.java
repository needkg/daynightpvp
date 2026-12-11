package org.callv2.daynightpvp.gui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoreTest {

    @Test
    void blocksAreSeparatedNotFramed() {
        assertEquals(List.of("a", Lore.SEPARATOR, "b"), Lore.of(List.of(List.of("a"), List.of("b"))));
        assertEquals(List.of("a", Lore.SEPARATOR, "c"), Lore.of(List.of(List.of("a"), List.of(), List.of("c"))));
        assertEquals(List.of("a"), Lore.of(List.of(List.of("a"))));
    }
}
