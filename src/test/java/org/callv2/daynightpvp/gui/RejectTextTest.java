package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.config.Checks.Rejection;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Settings;
import org.callv2.daynightpvp.lang.Lang;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RejectTextTest {

    @Test
    void rangeWithBothEndsNamesBoth() {
        assertEquals(new RejectText.Message("gui.reject.out-of-range", List.of("1", "23999")),
                RejectText.of(Rejection.OUT_OF_RANGE, 1, 23999, false));
        assertEquals(new RejectText.Message("gui.reject.out-of-range", List.of("0.5", "2")),
                RejectText.of(Rejection.OUT_OF_RANGE, 0.5, 2.0, true));
    }

    @Test
    void settingWithoutMaximumAsksForTheMinimumOrMore() {
        Setting maxAmount = Settings.get("death-penalty.max-amount");
        assertEquals(new RejectText.Message("gui.reject.out-of-range-minimum", List.of("0")),
                RejectText.of(Rejection.OUT_OF_RANGE, maxAmount.min(), maxAmount.max(), true));
    }

    @Test
    void otherRejectionsUseTheirOwnKeyWithoutArguments() {
        assertEquals(new RejectText.Message("gui.reject.empty", List.of()), RejectText.of(Rejection.EMPTY, 1, 5, false));
        assertEquals(new RejectText.Message("gui.reject.not-a-followable-world", List.of()),
                RejectText.of(Rejection.NOT_A_FOLLOWABLE_WORLD, null, null, false));
        assertEquals(new RejectText.Message("gui.reject.duplicate", List.of()), RejectText.of(Rejection.DUPLICATE, 1, 5, false));
    }

    @Test
    void everyNumericSettingHasAMinimumForTheRangeMessage() {
        for (Setting s : Settings.ALL) {
            boolean numeric = s.type() == Setting.Type.INT || s.type() == Setting.Type.DOUBLE || s.type() == Setting.Type.INT_LIST;
            if (numeric) assertNotNull(s.min(), s.key() + " needs a minimum to show in an out-of-range message");
        }
    }

    @Test
    void textFillsTheArgumentsAndIsEmptyForAcceptedValues() {
        Lang lang = Lang.load(new File("missing"), "en-US", code -> RejectTextTest.class.getResourceAsStream("/lang/" + code + ".yml"));
        Checks.Outcome low = Checks.validateNumber(false, 1, 100, "0");
        String message = RejectText.text(lang, low, 1, 100, false).orElseThrow();
        assertTrue(message.contains("1") && message.contains("100"), message);
        assertTrue(RejectText.text(lang, Checks.validateNumber(false, 1, 100, "5"), 1, 100, false).isEmpty());
        Optional<String> noMax = RejectText.text(lang, Checks.validateNumber(true, 0.0, null, "-1"), 0.0, null, true);
        assertTrue(noMax.orElseThrow().contains("§e0§7"), noMax.orElseThrow());
    }
}
