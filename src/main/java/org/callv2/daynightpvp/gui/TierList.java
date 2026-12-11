package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigFiles;
import org.callv2.daynightpvp.config.Tier;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

/** The tiers, best first, one item each with its priority and permission; a new tier is made from here. */
public final class TierList extends Screen {

    private final int page;
    // the names as drawn, so a click acts on what the player saw even if a reload changed the list since
    private List<String> shown = List.of();

    public TierList(DayNightPvP plugin, int page) {
        super(plugin);
        this.page = page;
    }

    @Override
    public Inventory build() {
        Lang lang = plugin.lang();
        List<Tier> tiers = Tier.ordered(plugin.config().tiers().values());
        shown = tiers.stream().map(Tier::name).toList();
        Pager pager = Pager.of(tiers.size(), page);
        Inventory inv = Bukkit.createInventory(this, pager.size(), lang.get("gui.titles.tiers"));
        for (int i = pager.from(); i < pager.to(); i++) {
            Tier tier = tiers.get(i);
            inv.setItem(i - pager.from(), Items.button(Material.NAME_TAG, "§e" + tier.name(), TierLore.listing(lang, tier)));
        }
        if (tiers.isEmpty()) inv.setItem(0, Items.button(Material.PAPER, lang.get("gui.lore.no-tiers"), List.of()));
        Items.navigation(inv, lang, pager);
        Items.actionButton(inv, lang.get("gui.buttons.new-tier"));
        return inv;
    }

    @Override
    public void click(Player who, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        Pager pager = Pager.of(shown.size(), page);
        int control = pager.controlAt(slot);
        if (control >= 0) {
            if (!Nav.handle(plugin, who, pager, control, () -> new MainMenu(plugin), p -> new TierList(plugin, p)) && control == Pager.ACTION) create(who);
            return;
        }
        int index = pager.itemAt(slot);
        // a tier removed since the list was drawn is reported by its own screen
        if (index >= 0) plugin.gui().open(who, new TierScreen(plugin, shown.get(index)));
    }

    private void create(Player who) {
        NamePrompt.ask(plugin, who, plugin.lang().get("gui.input.tier-name"), () -> plugin.config().tiers().keySet(),
                name -> Edit.apply(plugin, who, () -> {
                    ConfigFiles.createTier(plugin.getDataFolder(), name);
                    who.sendMessage(plugin.lang().get("gui.feedback.tier-created", name));
                }, new TierScreen(plugin, name), this), this);
    }
}
