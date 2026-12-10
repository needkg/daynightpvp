package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.lang.Lang;

import java.util.ArrayList;
import java.util.List;

/** The numbers of an integer-list setting, one item each: click to remove, plus a button to add one. */
public final class IntListScreen extends TargetScreen {

    private static final int RESTORE = Pager.ACTION - 1;

    private final Setting list;
    private final int page;

    public IntListScreen(DayNightPvP plugin, TargetRef ref, Setting list, int page, Screen back) {
        super(plugin, ref, back);
        this.list = list;
        this.page = page;
    }

    private List<Integer> entries(EditTarget target) {
        return IntLists.parse(target.value(list.key()));
    }

    @Override
    Inventory render(EditTarget target) {
        Lang lang = plugin.lang();
        List<Integer> entries = entries(target);
        Pager pager = Pager.of(entries.size(), page);
        Inventory inv = Bukkit.createInventory(this, pager.size(), lang.get("gui.titles.int-list"));
        for (int i = pager.from(); i < pager.to(); i++) {
            inv.setItem(i - pager.from(), Items.button(Material.CLOCK, lang.get("gui.lore.list-entry", entries.get(i)),
                    List.of(lang.get("gui.lore.click-remove"))));
        }
        int row = inv.getSize() - 9;
        inv.setItem(row + Pager.ACTION, Items.button(Material.LIME_DYE, lang.get("gui.buttons.add"), List.of()));
        inv.setItem(row + RESTORE, Items.button(Material.REDSTONE_TORCH, lang.get("gui.buttons.restore-default"), List.of()));
        Items.navigation(inv, lang, pager);
        return inv;
    }

    @Override
    void click(Player who, EditTarget target, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        List<Integer> entries = entries(target);
        Pager pager = Pager.of(entries.size(), page);
        int control = pager.controlAt(slot);
        switch (control) {
            case Pager.BACK -> plugin.gui().open(who, back);
            case Pager.PREVIOUS -> {
                if (pager.page() > 0) plugin.gui().open(who, new IntListScreen(plugin, ref, list, pager.page() - 1, back));
            }
            case Pager.NEXT -> {
                if (pager.page() < pager.pages() - 1) plugin.gui().open(who, new IntListScreen(plugin, ref, list, pager.page() + 1, back));
            }
            case Pager.ACTION -> ask(who);
            case RESTORE -> restore(who, target);
            default -> {
                int index = pager.itemAt(slot);
                if (index >= 0) remove(who, target, entries, entries.get(index));
            }
        }
    }

    private void remove(Player who, EditTarget target, List<Integer> entries, int number) {
        Edit.apply(plugin, who, () -> target.set(list.key(), IntLists.without(entries, number)), this);
    }

    private void restore(Player who, EditTarget target) {
        if (target.origin(list.key()).type() != EditTarget.Origin.Type.OWN) return;
        Edit.apply(plugin, who, () -> {
            target.restore(list.key());
            Edit.restored(plugin, who, list, target.kind());
        }, this);
    }

    private void ask(Player who) {
        Lang lang = plugin.lang();
        List<String> messages = new ArrayList<>();
        messages.add(lang.get("gui.input.list-item", SettingLore.label(lang, list)));
        messages.add(lang.get("gui.input.minimum", NumberStep.format(false, list.min())));
        if (list.max() != null) messages.add(lang.get("gui.input.maximum", NumberStep.format(false, list.max())));
        plugin.gui().prompt().ask(who, new ChatPrompt.Request(messages,
                text -> RejectText.text(plugin.lang(), check(text), list.min(), list.max(), false),
                text -> add(who, text),
                () -> plugin.gui().open(who, this)));
    }

    /** Checked against the list as it is when the text arrives, since the list may have changed while the player typed. */
    private Checks.Outcome check(String text) {
        List<Integer> current = ref.resolve(plugin).map(this::entries).orElse(List.of());
        return IntLists.check(list, text, current);
    }

    private void add(Player who, String text) {
        Checks.Outcome outcome = check(text);
        if (!outcome.ok()) {
            plugin.gui().open(who, this);
            return;
        }
        int number = ((Number) outcome.value()).intValue();
        Edit.apply(plugin, who, () -> {
            EditTarget target = Edit.target(plugin, ref);
            target.set(list.key(), IntLists.with(entries(target), number));
        }, this);
    }
}
