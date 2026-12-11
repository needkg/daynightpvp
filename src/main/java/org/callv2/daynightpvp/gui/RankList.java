package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigFiles;
import org.callv2.daynightpvp.config.Rank;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

/** The ranks, best first, one item each with its priority and permission; a new rank is made from here. */
public final class RankList extends Screen {

    private final int page;
    // the names as drawn, so a click acts on what the player saw even if a reload changed the list since
    private List<String> shown = List.of();

    public RankList(DayNightPvP plugin, int page) {
        super(plugin);
        this.page = page;
    }

    @Override
    public Inventory build() {
        Lang lang = plugin.lang();
        List<Rank> ranks = Rank.ordered(plugin.config().ranks().values());
        shown = ranks.stream().map(Rank::name).toList();
        Pager pager = Pager.of(ranks.size(), page);
        Inventory inv = Bukkit.createInventory(this, pager.size(), lang.get("gui.titles.ranks"));
        for (int i = pager.from(); i < pager.to(); i++) {
            Rank rank = ranks.get(i);
            inv.setItem(i - pager.from(), Items.button(Material.NAME_TAG, "§e" + rank.name(), RankLore.listing(lang, rank)));
        }
        if (ranks.isEmpty()) inv.setItem(0, Items.button(Material.PAPER, lang.get("gui.lore.no-ranks"), List.of()));
        Items.navigation(inv, lang, pager);
        inv.setItem(inv.getSize() - 9 + Pager.ACTION, Items.button(Material.LIME_DYE, lang.get("gui.buttons.new-rank"), List.of()));
        return inv;
    }

    @Override
    public void click(Player who, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        Pager pager = Pager.of(shown.size(), page);
        int control = pager.controlAt(slot);
        if (control >= 0) {
            if (control == Pager.BACK) plugin.gui().open(who, new MainMenu(plugin));
            else if (control == Pager.PREVIOUS && pager.page() > 0) plugin.gui().open(who, new RankList(plugin, pager.page() - 1));
            else if (control == Pager.NEXT && pager.page() < pager.pages() - 1) plugin.gui().open(who, new RankList(plugin, pager.page() + 1));
            else if (control == Pager.ACTION) create(who);
            return;
        }
        int index = pager.itemAt(slot);
        // a rank removed since the list was drawn is reported by its own screen
        if (index >= 0) plugin.gui().open(who, new RankScreen(plugin, shown.get(index)));
    }

    private void create(Player who) {
        NamePrompt.ask(plugin, who, plugin.lang().get("gui.input.rank-name"), () -> plugin.config().ranks().keySet(),
                name -> Edit.apply(plugin, who, () -> {
                    ConfigFiles.createRank(plugin.getDataFolder(), name);
                    who.sendMessage(plugin.lang().get("gui.feedback.rank-created", name));
                }, new RankScreen(plugin, name), this), this);
    }
}
