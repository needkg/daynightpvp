package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.lang.Lang;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TierPriorityTest {

    private static final Lang EN = lang("en-US");
    private static final Lang PT = lang("pt-BR");

    private static Lang lang(String code) {
        return Lang.load(new File("missing"), code, c -> TierPriorityTest.class.getResourceAsStream("/lang/" + c + ".yml"));
    }

    @Test
    void theRangeIsZeroToOneThousandAndBothEndsAreAccepted() {
        assertEquals(0, TierPriority.MIN);
        assertEquals(1000, TierPriority.MAX);
        for (Number ok : List.<Number>of(0, 1, 10L, 999, 1000)) {
            assertEquals(Optional.empty(), TierPriority.refusal(EN, ok), ok.toString());
        }
    }

    @Test
    void aValueOutsideTheRangeIsRefusedWithTheRangeInBothLanguages() {
        for (Lang lang : List.of(EN, PT)) {
            String range = lang == EN ? "from 0 to 1000" : "de 0 a 1000";
            for (Number bad : List.<Number>of(-1, 1001, 5000L, Integer.MIN_VALUE)) {
                String text = TierPriority.refusal(lang, bad).orElseThrow(() -> new AssertionError("accepted: " + bad)).replaceAll("§.", "");
                assertTrue(text.contains(range), text);
            }
        }
    }

    @Test
    void theRefusalIsTheSameMessageATypedValueGets() {
        String text = TierPriority.refusal(EN, 1001).orElseThrow();
        assertTrue(text.endsWith("§7That value is §coutside the allowed range§7. Please type a value from §e0§7 to §e1000§7."), text);
    }
}
