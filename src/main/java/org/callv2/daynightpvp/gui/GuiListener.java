package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.Permissions;

/** Keeps items inside menus and routes clicks to the screen that was clicked. */
final class GuiListener implements Listener {

    private final DayNightPvP plugin;
    private final ChatPrompt prompt;

    GuiListener(DayNightPvP plugin, ChatPrompt prompt) {
        this.plugin = plugin;
        this.prompt = prompt;
    }

    // highest, so no other plugin can un-cancel a click on a menu
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof Screen screen)) return;
        // every click is cancelled, including shift-click, number keys and clicks in the player's own inventory
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player who)) return;
        int slot = e.getRawSlot();
        ClickType click = e.getClick();
        // the server forbids opening or closing inventories inside a click event, so screens react on the next tick
        Bukkit.getScheduler().runTask(plugin, () -> {
            // drops a click queued against a replaced layout; equals, not ==, in case the platform wraps inventories per call
            if (!top.equals(who.getOpenInventory().getTopInventory())) return;
            if (!who.hasPermission(Permissions.ADMIN)) {
                who.closeInventory();
                who.sendMessage(plugin.lang().get("gui.feedback.permission-lost"));
            } else if (slot >= 0 && slot < top.getSize()) {
                screen.click(who, slot, click);
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Screen) e.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        prompt.clear(e.getPlayer());
    }
}
