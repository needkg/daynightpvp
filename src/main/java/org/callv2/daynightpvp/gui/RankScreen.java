package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigFiles;
import org.callv2.daynightpvp.config.ConfigFiles.Folder;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;
import java.util.Optional;

/** One rank: its priority and permission, the values it sets, and duplicating and deleting it. */
public final class RankScreen extends TargetScreen {

    private static final int SIZE = 27;
    private static final int PRIORITY = 11;
    private static final int PERMISSION = 13;
    private static final int SETTINGS = 15;
    private static final int BACK = 18;
    private static final int DUPLICATE = 25;
    private static final int DELETE = 26;

    public RankScreen(DayNightPvP plugin, String rank) {
        super(plugin, new TargetRef(EditTarget.Kind.RANK, rank), new RankList(plugin, 0));
    }

    @Override
    Inventory render(EditTarget target) {
        Lang lang = plugin.lang();
        Inventory inv = Bukkit.createInventory(this, SIZE, lang.get("gui.titles.rank", ref.name()));
        inv.setItem(PRIORITY, Items.button(Material.NETHER_STAR, "§e" + lang.get("gui.buttons.priority"),
                RankLore.priorityItem(lang, ((RankTarget) target).priority())));
        inv.setItem(PERMISSION, Items.button(Material.TRIPWIRE_HOOK, "§e" + lang.get("gui.buttons.permission"),
                RankLore.permissionItem(lang, ref.name())));
        inv.setItem(SETTINGS, Items.button(Material.COMPARATOR, lang.get("gui.buttons.rank-settings"), RankLore.settingsButton(lang)));
        inv.setItem(BACK, Items.button(Material.ARROW, lang.get("gui.buttons.back"), List.of()));
        inv.setItem(DUPLICATE, Items.button(Material.WRITABLE_BOOK, lang.get("gui.buttons.duplicate-rank"), RankLore.duplicateButton(lang)));
        inv.setItem(DELETE, Items.button(Material.TNT, lang.get("gui.buttons.delete-rank"), RankLore.deleteButton(lang)));
        Items.fillEmpty(inv);
        return inv;
    }

    @Override
    void click(Player who, EditTarget target, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        if (slot == BACK) {
            plugin.gui().open(who, back);
        } else if (slot == PRIORITY) {
            plugin.gui().open(who, new NumberScreen(plugin, prioritySpec(who, ((RankTarget) target).priority()), this));
        } else if (slot == SETTINGS) {
            plugin.gui().open(who, new SettingList(plugin, ref, null, 0, this));
        } else if (slot == DUPLICATE) {
            NamePrompt.ask(plugin, who, plugin.lang().get("gui.input.rank-duplicate-name", ref.name()),
                    () -> plugin.config().ranks().keySet(), name -> copy(who, name), this);
        } else if (slot == DELETE) {
            askDelete(who);
        }
    }

    private NumberScreen.Spec prioritySpec(Player who, int current) {
        return new NumberScreen.Spec("gui.titles.number", plugin.lang().get("gui.buttons.priority"), false, RankPriority.MIN,
                RankPriority.MAX, current, null, n -> {
            RankTarget rank = current();
            // a typed or stepped priority is always in range, so this only guards against a screen that offers a wrong one
            Optional<String> refused = RankPriority.refusal(plugin.lang(), n);
            if (refused.isPresent()) {
                // chat stays hidden behind an open chest, so the chest closes to let the message be read
                who.closeInventory();
                who.sendMessage(refused.get());
                throw new Edit.Refused();
            }
            rank.setPriority(n.intValue());
            who.sendMessage(plugin.lang().get("gui.feedback.saved", plugin.lang().get("gui.buttons.priority"), "§e" + n.intValue()));
        });
    }

    private void copy(Player who, String name) {
        Edit.apply(plugin, who, () -> {
            current();
            ConfigFiles.duplicate(plugin.getDataFolder(), Folder.RANKS, ref.name(), name);
            who.sendMessage(plugin.lang().get("gui.feedback.rank-duplicated", ref.name(), name));
        }, new RankScreen(plugin, name), this);
    }

    private void askDelete(Player who) {
        Lang lang = plugin.lang();
        plugin.gui().open(who, new ConfirmScreen(plugin, lang.get("gui.lore.confirm-delete-rank", ref.name()),
                Lore.of(List.of(RankLore.deleteQuestion(lang))), lang.get("gui.buttons.confirm-delete"), () -> confirmDelete(who), this));
    }

    private void confirmDelete(Player who) {
        Edit.apply(plugin, who, () -> {
            current();
            ConfigFiles.remove(plugin.getDataFolder(), Folder.RANKS, ref.name());
            who.sendMessage(plugin.lang().get("gui.feedback.rank-deleted", ref.name()));
        }, new RankList(plugin, 0), this);
    }

    /**
     * The rank as it is now, for writes that happen after a delay. When its file was removed by hand the rank is reloaded
     * away and counts as gone, so the screen shown next says so instead of a write creating the file again.
     */
    private RankTarget current() throws Edit.TargetGone {
        RankTarget rank = (RankTarget) Edit.target(plugin, ref);
        if (!ConfigFiles.file(plugin.getDataFolder(), Folder.RANKS, ref.name()).isFile()) {
            plugin.reloadAll();
            throw new Edit.TargetGone();
        }
        return rank;
    }
}
