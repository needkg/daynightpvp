package org.callv2.daynightpvp.gui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OptionsTest {

    @Test
    void nextWraps() {
        List<String> options = List.of("a", "b", "c");
        assertEquals("a", Options.next(options, "c"));
        assertEquals("a", Options.next(options, "zzz"));
    }
}
