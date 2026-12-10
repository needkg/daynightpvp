package org.callv2.daynightpvp.gui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PagerTest {

    @Test
    void sizesAtTheBoundaries() {
        Pager empty = Pager.of(0, 0);
        assertEquals(1, empty.rows());
        assertEquals(1, empty.pages());
        assertEquals(18, empty.size());

        assertEquals(1, Pager.of(9, 0).rows());
        assertEquals(2, Pager.of(10, 0).rows());

        Pager full = Pager.of(45, 0);
        assertEquals(5, full.rows());
        assertEquals(1, full.pages());
        assertEquals(54, full.size());

        assertEquals(2, Pager.of(46, 0).pages());
        Pager last = Pager.of(46, 1);
        assertEquals(45, last.from());
        assertEquals(46, last.to());
        assertEquals(1, last.rows());

        assertEquals(1, Pager.of(46, 99).page());
        assertEquals(0, Pager.of(46, -3).page());
    }

    @Test
    void slotsMapToItemsAndControls() {
        Pager second = Pager.of(50, 1);
        assertEquals(45, second.itemAt(0));
        assertEquals(49, second.itemAt(4));
        assertEquals(-1, second.itemAt(5));
        assertEquals(-1, second.itemAt(9));
        assertEquals(-1, second.itemAt(-1));
        assertEquals(-1, second.controlAt(4));
        assertEquals(Pager.BACK, second.controlAt(9));
        assertEquals(Pager.NEXT, second.controlAt(9 + Pager.NEXT));
        assertEquals(Pager.ACTION, second.controlAt(17));
        assertEquals(-1, second.controlAt(18));
    }
}
