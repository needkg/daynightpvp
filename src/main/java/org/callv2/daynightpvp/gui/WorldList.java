package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.lang.Lang;
import org.callv2.daynightpvp.notify.StatusText;

import java.util.List;

/** The managed worlds, one item each; doubles as a status board for the administrator. */
public final class WorldList extends Screen {

    private final int page;
    // the rows as drawn, so a click acts on what the player saw even if a reload changed the list since
    private List<WorldRows.Row> shown = List.of();

    public WorldList(DayNightPvP plugin, int page) {
        super(plugin);
        this.page = page;
    }

    /** The icon follows the kind of world, so the list is easy to scan. */
    static Material icon(World w) {
        return switch (w.getEnvironment()) {
            case NORMAL -> Material.GRASS_BLOCK;
            case NETHER -> Material.NETHERRACK;
            case THE_END -> Material.END_STONE;
            default -> Material.STONE;
        };
    }

    @Override
    public Inventory build() {
        Lang lang = plugin.lang();
        ConfigStore.Loaded cfg = plugin.config();
        shown = WorldRows.rows(cfg.worlds().keySet(), cfg.brokenWorlds());
        Pager pager = Pager.of(shown.size(), page);
        Inventory inv = Bukkit.createInventory(this, pager.size(), lang.get("gui.titles.worlds"));
        for (int i = pager.from(); i < pager.to(); i++) inv.setItem(i - pager.from(), item(shown.get(i)));
        if (shown.isEmpty()) inv.setItem(0, Items.button(Material.PAPER, lang.get("gui.lore.no-worlds"), List.of()));
        Items.navigation(inv, lang, pager);
        inv.setItem(inv.getSize() - 9 + Pager.ACTION, Items.button(Material.LIME_DYE, lang.get("gui.buttons.add-world"), List.of()));
        return inv;
    }

    private ItemStack item(WorldRows.Row row) {
        Lang lang = plugin.lang();
        if (row.broken()) return Items.button(Material.BARRIER, "§c" + row.name(), WorldLore.broken(lang));
        String profile = plugin.config().worlds().get(row.name()).profile();
        World w = Bukkit.getWorld(row.name());
        if (w == null) return Items.button(Material.GRAY_CONCRETE, "§e" + row.name(), WorldLore.listing(lang, profile, null, null, null));
        // a world with no source clock (a Nether that is always on) has no phase or time to show
        boolean hasTimeSource = plugin.phases().progress(w).isPresent();
        List<String> lore = WorldLore.listing(lang, profile,
                hasTimeSource ? StatusText.phase(plugin, w) : WorldLore.noClock(lang),
                StatusText.pvp(plugin, w),
                hasTimeSource ? StatusText.timeLeft(plugin, w) : null);
        return Items.button(icon(w), "§e" + row.name(), lore);
    }

    @Override
    public void click(Player who, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        Pager pager = Pager.of(shown.size(), page);
        int control = pager.controlAt(slot);
        if (control >= 0) {
            if (control == Pager.BACK) plugin.gui().open(who, new MainMenu(plugin));
            else if (control == Pager.PREVIOUS && pager.page() > 0) plugin.gui().open(who, new WorldList(plugin, pager.page() - 1));
            else if (control == Pager.NEXT && pager.page() < pager.pages() - 1) plugin.gui().open(who, new WorldList(plugin, pager.page() + 1));
            else if (control == Pager.ACTION) plugin.gui().open(who, new AddWorldList(plugin, 0));
            return;
        }
        int index = pager.itemAt(slot);
        if (index < 0) return;
        WorldRows.Row row = shown.get(index);
        if (row.broken() != plugin.config().brokenWorlds().contains(row.name())) {
            plugin.gui().open(who, this);
        } else if (row.broken()) {
            WorldScreen.askRemoval(plugin, who, row.name(), this);
        } else {
            plugin.gui().open(who, new WorldScreen(plugin, row.name()));
        }
    }
}
