package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigFiles;
import org.callv2.daynightpvp.config.ConfigFiles.Folder;
import org.callv2.daynightpvp.config.Usage;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;

/** One profile: the worlds that use it, a button for each group of its settings, and duplicating and deleting it. */
public final class ProfileScreen extends TargetScreen {

    private static final int SIZE = 27;
    private static final int USED_BY = 4;
    private static final int BACK = 18;
    private static final int DUPLICATE = 25;
    private static final int DELETE = 26;

    public ProfileScreen(DayNightPvP plugin, String profile) {
        super(plugin, new TargetRef(EditTarget.Kind.PROFILE, profile), new ProfileList(plugin, 0));
    }

    private List<String> users() {
        return Usage.worldsUsing(plugin.config().worlds().values(), ref.name());
    }

    private boolean fileExists() {
        try {
            return ConfigFiles.file(plugin.getDataFolder(), Folder.PROFILES, ref.name()).isFile();
        } catch (IllegalArgumentException e) {
            // a hand-made file name that cannot be addressed safely counts as unusable instead of failing the click
            plugin.getLogger().fine("Profile '" + ref.name() + "' has a file name that cannot be used by the menu: " + e.getMessage());
            return false;
        }
    }

    @Override
    Inventory render(EditTarget target) {
        Lang lang = plugin.lang();
        Inventory inv = Bukkit.createInventory(this, SIZE, lang.get("gui.titles.profile", ref.name()));
        inv.setItem(USED_BY, Items.button(Material.GRASS_BLOCK, lang.get("gui.buttons.used-by"), WorldLore.usedBy(lang, users())));
        SectionList.place(inv, lang, SectionList.sections(target.settings()));
        inv.setItem(BACK, Items.button(Material.ARROW, lang.get("gui.buttons.back"), List.of()));
        inv.setItem(DUPLICATE, Items.button(Material.WRITABLE_BOOK, lang.get("gui.buttons.duplicate"), ProfileLore.duplicateButton(lang)));
        inv.setItem(DELETE, Items.button(Material.TNT, lang.get("gui.buttons.delete"), ProfileLore.deleteButton(lang)));
        Items.fillEmpty(inv);
        return inv;
    }

    @Override
    void click(Player who, EditTarget target, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        if (slot == BACK) {
            plugin.gui().open(who, back);
        } else if (slot == DUPLICATE) {
            NamePrompt.ask(plugin, who, plugin.lang().get("gui.input.duplicate-name", ref.name()),
                    () -> plugin.config().profiles().keySet(), name -> copy(who, name), this);
        } else if (slot == DELETE) {
            askDelete(who);
        } else {
            String section = SectionList.sectionAt(SectionList.sections(target.settings()), slot);
            if (section != null) plugin.gui().open(who, new SettingList(plugin, ref, section, 0, this));
        }
    }

    private void copy(Player who, String name) {
        // the profile may have been deleted, or its file lost, while the name was typed
        if (ref.resolve(plugin).isEmpty()) {
            plugin.gui().open(who, this);
        } else if (!fileExists()) {
            fileGone(who);
        } else {
            Edit.apply(plugin, who, () -> {
                ConfigFiles.duplicate(plugin.getDataFolder(), Folder.PROFILES, ref.name(), name);
                who.sendMessage(plugin.lang().get("gui.feedback.duplicated", ref.name(), name));
            }, new ProfileScreen(plugin, name), this);
        }
    }

    private void askDelete(Player who) {
        if (!deletable(who)) return;
        Lang lang = plugin.lang();
        plugin.gui().open(who, new ConfirmScreen(plugin, lang.get("gui.lore.confirm-delete-profile", ref.name()),
                Lore.of(List.of(ProfileLore.deleteQuestion(lang))), lang.get("gui.buttons.confirm-delete"), () -> confirmDelete(who), this));
    }

    private void confirmDelete(Player who) {
        // a world may have been pointed at the profile, or its file removed, while the question was open
        plugin.reloadAll();
        if (!deletable(who)) return;
        Edit.apply(plugin, who, () -> {
            ConfigFiles.remove(plugin.getDataFolder(), Folder.PROFILES, ref.name());
            who.sendMessage(plugin.lang().get("gui.feedback.deleted", ref.name()));
        }, new ProfileList(plugin, 0), this);
    }

    /** True when the profile may be deleted now; otherwise the administrator has been told why. */
    private boolean deletable(Player who) {
        Lang lang = plugin.lang();
        List<String> users = users();
        switch (ProfileDelete.check(ref.name(), users, fileExists())) {
            case OK -> {
                return true;
            }
            case DEFAULT -> refuse(who, lang.get("gui.feedback.delete-blocked-default"));
            case IN_USE -> refuse(who, lang.get("gui.feedback.delete-blocked-in-use", ref.name(), ProfileLore.blockingWorlds(lang, users)));
            case FILE_GONE -> fileGone(who);
        }
        return false;
    }

    private void refuse(Player who, String message) {
        // chat stays hidden behind an open chest, so the chest closes to let the message be read
        who.closeInventory();
        who.sendMessage(message);
    }

    private void fileGone(Player who) {
        // the loaded configuration still lists the profile until it is read again
        plugin.reloadAll();
        who.sendMessage(plugin.lang().get("gui.feedback.profile-file-gone", ref.name()));
        plugin.gui().open(who, new ProfileList(plugin, 0));
    }
}
