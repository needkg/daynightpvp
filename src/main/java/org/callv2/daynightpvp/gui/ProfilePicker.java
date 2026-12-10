package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.config.Usage;
import org.callv2.daynightpvp.config.WorldFiles;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

/** The profiles a world can use, each with the worlds that use it; choosing one switches the world to it. */
public final class ProfilePicker extends TargetScreen {

    private final int page;
    // the names as drawn, so a click acts on what the player saw even if a reload changed the list since
    private List<String> shown = List.of();

    public ProfilePicker(DayNightPvP plugin, String world, int page) {
        super(plugin, new TargetRef(EditTarget.Kind.WORLD, world), new WorldScreen(plugin, world));
        this.page = page;
    }

    @Override
    Inventory render(EditTarget target) {
        Lang lang = plugin.lang();
        ConfigStore.Loaded cfg = plugin.config();
        shown = Usage.ordered(cfg.profiles().keySet());
        String current = cfg.worlds().get(ref.name()).profile();
        Pager pager = Pager.of(shown.size(), page);
        Inventory inv = Bukkit.createInventory(this, pager.size(), lang.get("gui.titles.pick-profile"));
        for (int i = pager.from(); i < pager.to(); i++) {
            String name = shown.get(i);
            boolean isCurrent = name.equals(current);
            List<String> users = Usage.worldsUsing(cfg.worlds().values(), name);
            inv.setItem(i - pager.from(), Items.button(isCurrent ? Material.ENCHANTED_BOOK : Material.BOOK,
                    (isCurrent ? "§a" : "§e") + name, WorldLore.profileItem(lang, users, isCurrent)));
        }
        Items.navigation(inv, lang, pager);
        return inv;
    }

    @Override
    void click(Player who, EditTarget target, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        Pager pager = Pager.of(shown.size(), page);
        int control = pager.controlAt(slot);
        if (control >= 0) {
            if (control == Pager.BACK) plugin.gui().open(who, back);
            else if (control == Pager.PREVIOUS && pager.page() > 0) plugin.gui().open(who, new ProfilePicker(plugin, ref.name(), pager.page() - 1));
            else if (control == Pager.NEXT && pager.page() < pager.pages() - 1) plugin.gui().open(who, new ProfilePicker(plugin, ref.name(), pager.page() + 1));
            return;
        }
        int index = pager.itemAt(slot);
        if (index >= 0) pick(who, shown.get(index));
    }

    private void pick(Player who, String profile) {
        // WorldFiles does not check that the profile exists, so it is checked here against what is loaded now
        if (!plugin.config().profiles().containsKey(profile)) {
            plugin.gui().open(who, this);
        } else if (profile.equals(WorldFiles.ownProfile(plugin.getDataFolder(), ref.name()))) {
            // compares the file's own value: a misspelled profile only falls back to default, so picking default must still rewrite it
            plugin.gui().open(who, back);
        } else {
            Edit.apply(plugin, who, () -> {
                WorldFiles.setProfile(plugin.getDataFolder(), ref.name(), profile);
                who.sendMessage(plugin.lang().get("gui.feedback.profile-changed", ref.name(), profile));
            }, back);
        }
    }
}
