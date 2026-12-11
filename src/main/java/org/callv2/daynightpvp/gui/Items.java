package org.callv2.daynightpvp.gui;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

public final class Items {

    /** Characters per lore line before wrapping. */
    public static final int LORE_WIDTH = 36;
    private static final int ROW = 9;

    private Items() {
    }

    /** Built on first use, not when the class loads: creating an item needs a running server, which unit tests do not have. */
    private static final class PaneHolder {
        static final ItemStack PANE = build();

        private static ItemStack build() {
            ItemStack item = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
            ItemMeta meta = item.getItemMeta();
            meta.setHideTooltip(true);
            item.setItemMeta(meta);
            return item;
        }
    }

    /** Black glass pane with no name and no tooltip, so empty slots look intentional. */
    public static ItemStack pane() {
        return PaneHolder.PANE.clone();
    }

    public static ItemStack button(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    /** The green button at the end of the control row, for the one extra action of a list screen (adding or creating). */
    public static void actionButton(Inventory inv, String name) {
        inv.setItem(inv.getSize() - ROW + Pager.ACTION, button(Material.LIME_DYE, name, List.of()));
    }

    /** Panes in every empty slot, for screens with a fixed size. */
    public static void fillEmpty(Inventory inv) {
        fillFrom(inv, 0);
    }

    /** Panes in the empty slots of the last row only, for list screens. */
    public static void fillControlRow(Inventory inv) {
        fillFrom(inv, inv.getSize() - ROW);
    }

    /** Control row of a list screen: Back, previous and next page where they apply, the page indicator and panes elsewhere. */
    public static void navigation(Inventory inv, Lang lang, Pager pager) {
        int row = inv.getSize() - ROW;
        inv.setItem(row + Pager.BACK, button(Material.ARROW, lang.get("gui.buttons.back"), List.of()));
        if (pager.page() > 0) inv.setItem(row + Pager.PREVIOUS, button(Material.ARROW, lang.get("gui.buttons.previous"), List.of()));
        inv.setItem(row + Pager.INDICATOR, button(Material.PAPER, lang.get("gui.buttons.page-indicator", pager.page() + 1, pager.pages()), List.of()));
        if (pager.page() < pager.pages() - 1) inv.setItem(row + Pager.NEXT, button(Material.ARROW, lang.get("gui.buttons.next"), List.of()));
        fillControlRow(inv);
    }

    private static void fillFrom(Inventory inv, int first) {
        for (int slot = first; slot < inv.getSize(); slot++) {
            if (inv.getItem(slot) == null) inv.setItem(slot, pane());
        }
    }
}
