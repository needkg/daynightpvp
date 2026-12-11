package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Settings;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IntListsTest {

    @Test
    void parseSortsLargestFirstAndDropsRepeatsAndNonNumbers() {
        assertEquals(List.of(60, 10, 5), IntLists.parse(List.of(5, 60L, 10, 5, "x")));
        assertEquals(List.of(), IntLists.parse(null));
        assertEquals(List.of(), IntLists.parse("60"));
    }

    @Test
    void theDefaultCountdownIsAlreadyInOrder() {
        List<Integer> def = IntLists.parse(Settings.get("notify.countdown.seconds").def());
        assertEquals(List.of(60, 30, 10, 5, 4, 3, 2, 1), def);
    }

    @Test
    void addKeepsTheOrderAndIgnoresARepeat() {
        assertEquals(List.of(60, 45, 30, 10), IntLists.with(List.of(60, 30, 10), 45));
        assertEquals(List.of(60, 30, 10, 1), IntLists.with(List.of(60, 30, 10), 1));
        assertEquals(List.of(60, 30, 10), IntLists.with(List.of(60, 30, 10), 30));
        assertEquals(List.of(7), IntLists.with(List.of(), 7));
    }

    @Test
    void removeLeavesTheRestInOrderAndMayEmptyTheList() {
        assertEquals(List.of(60, 10), IntLists.without(List.of(60, 30, 10), 30));
        assertEquals(List.of(60, 30, 10), IntLists.without(List.of(60, 30, 10), 99));
        assertEquals(List.of(), IntLists.without(List.of(7), 7));
    }

    @Test
    void checkAcceptsNewNumbersInRangeAndRefusesRepeatsAndOutOfRangeOnes() {
        Setting countdown = Settings.get("notify.countdown.seconds");
        List<Integer> current = List.of(60, 30);

        Checks.Outcome ok = IntLists.check(countdown, " 45 ", current);
        assertEquals(45L, ok.value());
        assertEquals(Checks.Rejection.DUPLICATE, IntLists.check(countdown, "30", current).rejection());
        assertEquals(Checks.Rejection.OUT_OF_RANGE, IntLists.check(countdown, "0", current).rejection());
        assertEquals(Checks.Rejection.NOT_A_WHOLE_NUMBER, IntLists.check(countdown, "ten", current).rejection());
        assertEquals(Checks.Rejection.EMPTY, IntLists.check(countdown, " ", current).rejection());
    }
}
