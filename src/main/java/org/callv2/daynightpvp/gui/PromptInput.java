package org.callv2.daynightpvp.gui;

import java.util.Collection;

public final class PromptInput {

    private PromptInput() {
    }

    /** True when the whole message, trimmed and ignoring case, is one of the cancel words. */
    public static boolean isCancel(String text, Collection<String> words) {
        String typed = text.strip();
        return words.stream().anyMatch(typed::equalsIgnoreCase);
    }
}
