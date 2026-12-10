package org.callv2.daynightpvp.gui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromptInputTest {

    private static final List<String> WORDS = List.of("cancelar", "cancel");

    @Test
    void cancelWordMatchesWholeMessageIgnoringCaseAndEdgeSpaces() {
        assertTrue(PromptInput.isCancel("cancelar", WORDS));
        assertTrue(PromptInput.isCancel("  Cancel ", WORDS));
        assertFalse(PromptInput.isCancel("cancelar tudo", WORDS));
        assertFalse(PromptInput.isCancel("12000", WORDS));
    }
}
