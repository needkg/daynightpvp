package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.config.WorldFiles;
import org.callv2.daynightpvp.config.WorldSetup;
import org.callv2.daynightpvp.lang.Lang;
import org.callv2.daynightpvp.time.PhaseService;

import java.io.File;
import java.util.List;
import java.util.Map;

/** The loaded worlds that no file manages yet; choosing one starts managing it with the default profile. */
public final class AddWorldList extends Screen {

    private final int page;
    // the names as drawn, so a click acts on what the player saw even if the list changed since
    private List<String> shown = List.of();

    public AddWorldList(DayNightPvP plugin, int page) {
        super(plugin);
        this.page = page;
    }

    private List<String> addable() {
        ConfigStore.Loaded cfg = plugin.config();
        return WorldRows.addable(Bukkit.getWorlds().stream().map(World::getName).toList(), cfg.worlds().keySet(), cfg.brokenWorlds());
    }

    @Override
    public Inventory build() {
        Lang lang = plugin.lang();
        shown = addable();
        Pager pager = Pager.of(shown.size(), page);
        Inventory inv = Bukkit.createInventory(this, pager.size(), lang.get("gui.titles.add-world"));
        for (int i = pager.from(); i < pager.to(); i++) {
            World w = Bukkit.getWorld(shown.get(i));
            if (w == null) continue;
            inv.setItem(i - pager.from(), Items.button(WorldList.icon(w), "§e" + w.getName(), List.of(lang.get("gui.lore.click-add"))));
        }
        if (shown.isEmpty()) inv.setItem(0, Items.button(Material.PAPER, lang.get("gui.lore.no-worlds-to-add"), List.of()));
        Items.navigation(inv, lang, pager);
        return inv;
    }

    @Override
    public void click(Player who, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        Pager pager = Pager.of(shown.size(), page);
        int control = pager.controlAt(slot);
        if (control >= 0) {
            if (control == Pager.BACK) plugin.gui().open(who, new WorldList(plugin, 0));
            else if (control == Pager.PREVIOUS && pager.page() > 0) plugin.gui().open(who, new AddWorldList(plugin, pager.page() - 1));
            else if (control == Pager.NEXT && pager.page() < pager.pages() - 1) plugin.gui().open(who, new AddWorldList(plugin, pager.page() + 1));
            return;
        }
        int index = pager.itemAt(slot);
        if (index >= 0) add(who, shown.get(index));
    }

    private void add(Player who, String name) {
        World world = Bukkit.getWorld(name);
        File dataDir = plugin.getDataFolder();
        // the world may have been unloaded or added by someone else since the list was drawn
        if (world == null || !addable().contains(name) || WorldFiles.find(dataDir, name) != null) {
            plugin.gui().open(who, this);
            return;
        }
        Map<String, Object> overrides = WorldSetup.overrides(PhaseService.hasClock(world), leader());
        Edit.apply(plugin, who, () -> {
            WorldFiles.create(dataDir, name, ConfigStore.DEFAULT_PROFILE, overrides);
            who.sendMessage(plugin.lang().get("gui.feedback.world-added", name, ConfigStore.DEFAULT_PROFILE));
        }, new WorldScreen(plugin, name), this);
    }

    /** The world a world without a clock should follow, or null when there is none. */
    private String leader() {
        List<String> withClock = Bukkit.getWorlds().stream().filter(PhaseService::hasClock).map(World::getName).toList();
        return WorldRows.leader(withClock, plugin.config().worlds().keySet());
    }
}
