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

/** One tier: its priority and permission, the values it sets, and duplicating and deleting it. */
public final class TierScreen extends TargetScreen {

    private static final int SIZE = 27;
    private static final int PRIORITY = 11;
    private static final int PERMISSION = 13;
    private static final int SETTINGS = 15;
    private static final int BACK = 18;
    private static final int DUPLICATE = 25;
    private static final int DELETE = 26;

    public TierScreen(DayNightPvP plugin, String tier) {
        super(plugin, new TargetRef(EditTarget.Kind.TIER, tier), new TierList(plugin, 0));
    }

    @Override
    Inventory render(EditTarget target) {
        Lang lang = plugin.lang();
        Inventory inv = Bukkit.createInventory(this, SIZE, lang.get("gui.titles.tier", ref.name()));
        inv.setItem(PRIORITY, Items.button(Material.NETHER_STAR, "§e" + lang.get("gui.buttons.priority"),
                TierLore.priorityItem(lang, ((TierTarget) target).priority())));
        inv.setItem(PERMISSION, Items.button(Material.TRIPWIRE_HOOK, "§e" + lang.get("gui.buttons.permission"),
                TierLore.permissionItem(lang, ref.name())));
        inv.setItem(SETTINGS, Items.button(Material.COMPARATOR, lang.get("gui.buttons.tier-settings"), TierLore.settingsButton(lang)));
        inv.setItem(BACK, Items.button(Material.ARROW, lang.get("gui.buttons.back"), List.of()));
        inv.setItem(DUPLICATE, Items.button(Material.WRITABLE_BOOK, lang.get("gui.buttons.duplicate-tier"), TierLore.duplicateButton(lang)));
        inv.setItem(DELETE, Items.button(Material.TNT, lang.get("gui.buttons.delete-tier"), TierLore.deleteButton(lang)));
        Items.fillEmpty(inv);
        return inv;
    }

    @Override
    void click(Player who, EditTarget target, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        if (slot == BACK) {
            plugin.gui().open(who, back);
        } else if (slot == PRIORITY) {
            plugin.gui().open(who, new NumberScreen(plugin, prioritySpec(who, ((TierTarget) target).priority()), this));
        } else if (slot == SETTINGS) {
            plugin.gui().open(who, new SettingList(plugin, ref, null, 0, this));
        } else if (slot == DUPLICATE) {
            NamePrompt.ask(plugin, who, plugin.lang().get("gui.input.tier-duplicate-name", ref.name()),
                    () -> plugin.config().tiers().keySet(), name -> copy(who, name), this);
        } else if (slot == DELETE) {
            askDelete(who);
        }
    }

    private NumberScreen.Spec prioritySpec(Player who, int current) {
        return new NumberScreen.Spec("gui.titles.number", plugin.lang().get("gui.buttons.priority"), false, TierPriority.MIN,
                TierPriority.MAX, current, null, n -> {
            TierTarget tier = current();
            // a typed or stepped priority is always in range, so this only guards against a screen that offers a wrong one
            Optional<String> refused = TierPriority.refusal(plugin.lang(), n);
            if (refused.isPresent()) {
                Edit.tell(who, refused.get());
                throw new Edit.Refused();
            }
            tier.setPriority(n.intValue());
            who.sendMessage(plugin.lang().get("gui.feedback.saved", plugin.lang().get("gui.buttons.priority"), "§e" + n.intValue()));
        });
    }

    private void copy(Player who, String name) {
        Edit.apply(plugin, who, () -> {
            current();
            ConfigFiles.duplicate(plugin.getDataFolder(), Folder.TIERS, ref.name(), name);
            who.sendMessage(plugin.lang().get("gui.feedback.tier-duplicated", ref.name(), name));
        }, new TierScreen(plugin, name), this);
    }

    private void askDelete(Player who) {
        Lang lang = plugin.lang();
        plugin.gui().open(who, new ConfirmScreen(plugin, lang.get("gui.lore.confirm-delete-tier", ref.name()),
                Lore.of(List.of(TierLore.deleteQuestion(lang))), lang.get("gui.buttons.confirm-delete"), () -> confirmDelete(who), this));
    }

    private void confirmDelete(Player who) {
        Edit.apply(plugin, who, () -> {
            current();
            ConfigFiles.remove(plugin.getDataFolder(), Folder.TIERS, ref.name());
            who.sendMessage(plugin.lang().get("gui.feedback.tier-deleted", ref.name()));
        }, new TierList(plugin, 0), this);
    }

    /**
     * The tier as it is now, for writes that happen after a delay. When its file was removed by hand the tier is reloaded
     * away and counts as gone, so the screen shown next says so instead of a write creating the file again.
     */
    private TierTarget current() throws Edit.TargetGone {
        TierTarget tier = (TierTarget) Edit.target(plugin, ref);
        if (!ConfigFiles.file(plugin.getDataFolder(), Folder.TIERS, ref.name()).isFile()) {
            plugin.reloadAll();
            throw new Edit.TargetGone();
        }
        return tier;
    }
}
