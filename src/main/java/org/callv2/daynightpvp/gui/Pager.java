package org.callv2.daynightpvp.gui;

/** Page math for list screens: up to 45 items per page plus one control row; {@code [from, to)} is the page slice. */
public record Pager(int page, int pages, int rows, int from, int to) {

    public static final int PAGE_ITEMS = 45;

    // Slot offsets inside the control row.
    public static final int BACK = 0;
    public static final int PREVIOUS = 3;
    public static final int INDICATOR = 4;
    public static final int NEXT = 5;
    public static final int ACTION = 8;

    public static Pager of(int items, int requestedPage) {
        int pages = Math.max(1, (items + PAGE_ITEMS - 1) / PAGE_ITEMS);
        int page = Math.clamp(requestedPage, 0, pages - 1);
        int from = page * PAGE_ITEMS;
        int to = Math.min(items, from + PAGE_ITEMS);
        int rows = Math.max(1, (to - from + 8) / 9);
        return new Pager(page, pages, rows, from, to);
    }

    public int size() {
        return (rows + 1) * 9;
    }

    /** Index of the item shown in the slot, or -1 for an empty slot or one of the control row. */
    public int itemAt(int slot) {
        int index = from + slot;
        return slot >= 0 && slot < rows * 9 && index < to ? index : -1;
    }

    /** Offset of the slot inside the control row ({@link #BACK}, {@link #NEXT}...), or -1 for a slot above it. */
    public int controlAt(int slot) {
        int offset = slot - rows * 9;
        return offset >= 0 && offset < 9 ? offset : -1;
    }
}
