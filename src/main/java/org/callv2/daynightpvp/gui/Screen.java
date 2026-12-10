package org.callv2.daynightpvp.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.callv2.daynightpvp.DayNightPvP;

/** A chest menu; the listener finds menus by this holder, never by the title. */
public abstract class Screen implements InventoryHolder {

    protected final DayNightPvP plugin;
    private Inventory inventory;

    protected Screen(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    /** Renders the screen from the current configuration; its inventory must use this screen as the holder. */
    public abstract Inventory build();

    /** Runs on the tick after the click, so it may open or close inventories; {@code slot} is in the top inventory and {@code type} can be any click. */
    public abstract void click(Player who, int slot, ClickType type);

    public final void open(Player who) {
        if (redirected(who)) return;
        inventory = build();
        who.openInventory(inventory);
    }

    /** Lets a screen whose subject disappeared send the player elsewhere instead of opening; true when it did. */
    protected boolean redirected(Player who) {
        return false;
    }

    /** The last inventory built; null until the screen is opened. */
    @Override
    public final Inventory getInventory() {
        return inventory;
    }
}
