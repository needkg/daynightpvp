package org.callv2.daynightpvp.gui;

import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NumberScreenClickTest {

    /** Clicking the same button fast makes the client send a second event for the same click, so it must not count. */
    @Test
    void onlyAPlainLeftClickPressesAButton() {
        assertTrue(NumberScreen.pressesButton(ClickType.LEFT));
        for (ClickType type : ClickType.values()) {
            if (type != ClickType.LEFT) assertFalse(NumberScreen.pressesButton(type), type.name());
        }
    }
}
