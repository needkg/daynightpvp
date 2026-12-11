package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

/** Asks before something is removed: a red Confirm, a green Cancel, and anything else leaves things as they are. */
public final class ConfirmScreen extends Screen {

    private static final int CONFIRM = 11;
    private static final int QUESTION = 13;
    private static final int CANCEL = 15;

    private final String title;
    private final List<String> lines;
    private final String confirmLabel;
    private final Runnable onConfirm;
    private final Screen back;

    /** Asks about a removal: the Confirm button reads "Confirm the removal". */
    public ConfirmScreen(DayNightPvP plugin, String title, List<String> lines, Runnable onConfirm, Screen back) {
        this(plugin, title, lines, plugin.lang().get("gui.buttons.confirm-remove"), onConfirm, back);
    }

    /**
     * @param title        name of the question item
     * @param lines        what will happen, shown under the title
     * @param confirmLabel name of the Confirm button, already colored
     * @param onConfirm    does the work and opens the next screen itself
     * @param back         shown when the player cancels
     */
    public ConfirmScreen(DayNightPvP plugin, String title, List<String> lines, String confirmLabel, Runnable onConfirm, Screen back) {
        super(plugin);
        this.title = title;
        this.lines = lines;
        this.confirmLabel = confirmLabel;
        this.onConfirm = onConfirm;
        this.back = back;
    }

    @Override
    public Inventory build() {
        Lang lang = plugin.lang();
        Inventory inv = Bukkit.createInventory(this, 27, lang.get("gui.titles.confirm"));
        inv.setItem(CONFIRM, Items.button(Material.REDSTONE_BLOCK, confirmLabel, List.of()));
        inv.setItem(QUESTION, Items.button(Material.PAPER, title, lines));
        inv.setItem(CANCEL, Items.button(Material.EMERALD_BLOCK, lang.get("gui.buttons.cancel-remove"), List.of()));
        Items.fillEmpty(inv);
        return inv;
    }

    @Override
    public void click(Player who, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        if (slot == CONFIRM) onConfirm.run();
        else if (slot == CANCEL) plugin.gui().open(who, back);
    }
}
