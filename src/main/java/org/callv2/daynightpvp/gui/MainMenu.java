package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.command.ReloadAction;
import org.callv2.daynightpvp.lang.Lang;

public final class MainMenu extends Screen {

    private static final int WORLDS = 11;
    private static final int PROFILES = 12;
    private static final int RANKS = 13;
    private static final int LANGUAGE = 14;
    private static final int RELOAD = 15;

    public MainMenu(DayNightPvP plugin) {
        super(plugin);
    }

    @Override
    public Inventory build() {
        Lang lang = plugin.lang();
        Inventory inv = Bukkit.createInventory(this, 27, lang.get("gui.titles.main"));
        inv.setItem(WORLDS, Items.button(Material.GRASS_BLOCK, lang.get("gui.buttons.worlds.name"),
                Lore.described(lang, "gui.buttons.worlds.description", "gui.lore.click-open")));
        inv.setItem(PROFILES, Items.button(Material.BOOKSHELF, lang.get("gui.buttons.profiles.name"),
                Lore.described(lang, "gui.buttons.profiles.description", "gui.lore.click-open")));
        inv.setItem(RANKS, Items.button(Material.NAME_TAG, lang.get("gui.buttons.ranks.name"),
                Lore.described(lang, "gui.buttons.ranks.description", "gui.lore.click-open")));
        inv.setItem(LANGUAGE, Items.button(Material.OAK_SIGN, lang.get("gui.buttons.language.name"),
                Lore.described(lang, "gui.buttons.language.description", "gui.lore.click-open")));
        inv.setItem(RELOAD, Items.button(Material.REDSTONE, lang.get("gui.buttons.reload.name"),
                Lore.described(lang, "gui.buttons.reload.description", "gui.buttons.reload.action")));
        Items.fillEmpty(inv);
        return inv;
    }

    @Override
    public void click(Player who, int slot, ClickType type) {
        // isLeftClick() also matches double and shift clicks, so one gesture would reload twice
        if (type != ClickType.LEFT) return;
        if (slot == RELOAD) ReloadAction.run(plugin, who);
        else if (slot == WORLDS) plugin.gui().open(who, new WorldList(plugin, 0));
        else if (slot == PROFILES) plugin.gui().open(who, new ProfileList(plugin, 0));
        else if (slot == RANKS) plugin.gui().open(who, new RankList(plugin, 0));
        else if (slot == LANGUAGE) plugin.gui().open(who, new LanguageList(plugin, 0));
    }
}
