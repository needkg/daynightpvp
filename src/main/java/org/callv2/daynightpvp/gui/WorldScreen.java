package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.WorldFiles;
import org.callv2.daynightpvp.lang.Lang;

import java.util.ArrayList;
import java.util.List;

/** One managed world: its profile, a button for each group of its settings, and removal. */
public final class WorldScreen extends TargetScreen {

    private static final int SIZE = 27;
    private static final int PROFILE = 4;
    private static final int BACK = 18;
    private static final int REMOVE = 26;

    public WorldScreen(DayNightPvP plugin, String world) {
        super(plugin, new TargetRef(EditTarget.Kind.WORLD, world), new WorldList(plugin, 0));
    }

    @Override
    Inventory render(EditTarget target) {
        Lang lang = plugin.lang();
        Inventory inv = Bukkit.createInventory(this, SIZE, lang.get("gui.titles.world", ref.name()));
        String profile = plugin.config().worlds().get(ref.name()).profile();
        inv.setItem(PROFILE, Items.button(Material.ENCHANTED_BOOK, lang.get("gui.buttons.profile"), WorldLore.profileButton(lang, profile)));
        SectionList.place(inv, lang, SectionList.sections(target.settings()));
        inv.setItem(BACK, Items.button(Material.ARROW, lang.get("gui.buttons.back"), List.of()));
        inv.setItem(REMOVE, Items.button(Material.TNT, lang.get("gui.buttons.remove-world"), Lore.of(List.of(
                Wrap.lines(lang.get("gui.lore.remove-world"), Items.LORE_WIDTH), List.of(lang.get("gui.lore.click-remove-world"))))));
        Items.fillEmpty(inv);
        return inv;
    }

    @Override
    void click(Player who, EditTarget target, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        if (slot == BACK) {
            plugin.gui().open(who, back);
        } else if (slot == PROFILE) {
            plugin.gui().open(who, new ProfilePicker(plugin, ref.name(), 0));
        } else if (slot == REMOVE) {
            askRemoval(plugin, who, ref.name(), this);
        } else {
            String section = SectionList.sectionAt(SectionList.sections(target.settings()), slot);
            if (section != null) plugin.gui().open(who, new SettingList(plugin, ref, section, 0, this));
        }
    }

    /** Asks before removing a world; {@code back} is shown when the player cancels or when the removal cannot be done. */
    static void askRemoval(DayNightPvP plugin, Player who, String world, Screen back) {
        Lang lang = plugin.lang();
        List<List<String>> blocks = new ArrayList<>();
        if (plugin.config().brokenWorlds().contains(world)) blocks.add(Wrap.lines(lang.get("gui.lore.unreadable-file"), Items.LORE_WIDTH));
        blocks.add(Wrap.lines(lang.get("gui.lore.remove-world"), Items.LORE_WIDTH));
        plugin.gui().open(who, new ConfirmScreen(plugin, lang.get("gui.lore.confirm-remove-world", world), Lore.of(blocks),
                () -> remove(plugin, who, world, back), back));
    }

    private static void remove(DayNightPvP plugin, Player who, String world, Screen back) {
        if (WorldFiles.find(plugin.getDataFolder(), world) == null) {
            // the file went away by hand: the loaded configuration still lists the world until it is read again
            plugin.reloadAll();
            who.sendMessage(plugin.lang().get("gui.feedback.world-already-removed", world));
            plugin.gui().open(who, new WorldList(plugin, 0));
            return;
        }
        Edit.apply(plugin, who, () -> {
            WorldFiles.remove(plugin.getDataFolder(), world);
            who.sendMessage(plugin.lang().get("gui.feedback.world-removed", world));
        }, new WorldList(plugin, 0), back);
    }
}
