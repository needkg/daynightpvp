package org.callv2.daynightpvp.gui;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NumberStepTest {

    @Test
    void integerClampsToBounds() {
        assertArrayEquals(new double[]{1, 10}, NumberStep.steps(false, 1, 23999));
        assertEquals(23999L, NumberStep.add(false, 1, 23999, 23995L, 10));
        assertEquals(1L, NumberStep.add(false, 1, 23999, 5L, -10));
    }

    @Test
    void fineDecimalStepsDoNotDrift() {
        assertArrayEquals(new double[]{0.01, 0.1}, NumberStep.steps(true, 0.0, 1.0));
        assertEquals(1.0, NumberStep.add(true, 0.0, 1.0, 0.95, 0.1));
        assertEquals(0.3, NumberStep.add(true, 0.0, 1.0, 0.1, 0.2));
    }

    @Test
    void decimalWithoutMaximumUsesWholeSteps() {
        assertArrayEquals(new double[]{1, 10}, NumberStep.steps(true, 0.0, null));
        assertEquals(0.0, NumberStep.add(true, 0.0, null, 0.0, -1));
        assertEquals(15.0, NumberStep.add(true, 0.0, null, 5.0, 10));
    }

    @Test
    void unchangedComparesBoxedNumbersByTheirKind() {
        assertTrue(NumberStep.unchanged(false, 5L, 5));
        assertTrue(NumberStep.unchanged(false, 5, 5L));
        assertFalse(NumberStep.unchanged(false, 5L, 6));
        assertTrue(NumberStep.unchanged(true, 0.5, 0.5));
        assertTrue(NumberStep.unchanged(true, 1, 1.0));
        assertFalse(NumberStep.unchanged(true, 0.5, 0.51));
        assertFalse(NumberStep.unchanged(true, 5.0, 5.4));
    }

    @Test
    void formatDropsTrailingZerosWhateverTheLocale() {
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.GERMANY);
        try {
            assertEquals("1", NumberStep.format(true, 1.0));
            assertEquals("0.5", NumberStep.format(true, 0.5));
            assertEquals("12000", NumberStep.format(false, 12000L));
        } finally {
            Locale.setDefault(saved);
        }
    }
}
