package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigFiles;
import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.config.Usage;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

/** The profiles, one item each with the worlds that use it; a new profile is made from here. */
public final class ProfileList extends Screen {

    private final int page;
    // the names as drawn, so a click acts on what the player saw even if a reload changed the list since
    private List<String> shown = List.of();

    public ProfileList(DayNightPvP plugin, int page) {
        super(plugin);
        this.page = page;
    }

    @Override
    public Inventory build() {
        Lang lang = plugin.lang();
        ConfigStore.Loaded cfg = plugin.config();
        shown = Usage.ordered(cfg.profiles().keySet());
        Pager pager = Pager.of(shown.size(), page);
        Inventory inv = Bukkit.createInventory(this, pager.size(), lang.get("gui.titles.profiles"));
        for (int i = pager.from(); i < pager.to(); i++) {
            String name = shown.get(i);
            List<String> users = Usage.worldsUsing(cfg.worlds().values(), name);
            inv.setItem(i - pager.from(), Items.button(Material.BOOK, "§e" + name, ProfileLore.listing(lang, users)));
        }
        Items.navigation(inv, lang, pager);
        inv.setItem(inv.getSize() - 9 + Pager.ACTION, Items.button(Material.LIME_DYE, lang.get("gui.buttons.new-profile"), List.of()));
        return inv;
    }

    @Override
    public void click(Player who, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        Pager pager = Pager.of(shown.size(), page);
        int control = pager.controlAt(slot);
        if (control >= 0) {
            if (control == Pager.BACK) plugin.gui().open(who, new MainMenu(plugin));
            else if (control == Pager.PREVIOUS && pager.page() > 0) plugin.gui().open(who, new ProfileList(plugin, pager.page() - 1));
            else if (control == Pager.NEXT && pager.page() < pager.pages() - 1) plugin.gui().open(who, new ProfileList(plugin, pager.page() + 1));
            else if (control == Pager.ACTION) create(who);
            return;
        }
        int index = pager.itemAt(slot);
        // a profile removed since the list was drawn is reported by its own screen
        if (index >= 0) plugin.gui().open(who, new ProfileScreen(plugin, shown.get(index)));
    }

    private void create(Player who) {
        NamePrompt.ask(plugin, who, plugin.lang().get("gui.input.profile-name"), () -> plugin.config().profiles().keySet(),
                name -> Edit.apply(plugin, who, () -> {
                    ConfigFiles.createProfile(plugin.getDataFolder(), name);
                    who.sendMessage(plugin.lang().get("gui.feedback.profile-created", name));
                }, new ProfileScreen(plugin, name), this), this);
    }
}
