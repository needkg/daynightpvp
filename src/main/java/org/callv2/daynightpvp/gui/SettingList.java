package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Usage;
import org.callv2.daynightpvp.lang.Lang;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The settings of one group (or all of them when {@code section} is null) as items: click to change, right-click to restore. */
public final class SettingList extends TargetScreen {

    private final String section;
    private final int page;

    public SettingList(DayNightPvP plugin, TargetRef ref, String section, int page, Screen back) {
        super(plugin, ref, back);
        this.section = section;
        this.page = page;
    }

    private List<Setting> visible(EditTarget target) {
        return target.settings().stream().filter(s -> section == null || s.key().startsWith(section + ".")).toList();
    }

    private static Material icon(Setting s, Object value) {
        return switch (s.type()) {
            case BOOL -> value instanceof Boolean on ? (on ? Material.LIME_DYE : Material.RED_DYE) : Material.GRAY_DYE;
            case ENUM -> Material.COMPARATOR;
            case INT, DOUBLE -> Material.REPEATER;
            case INT_LIST -> Material.WRITABLE_BOOK;
            case STRING, STRING_LIST -> SettingLore.isSoundName(s.key()) ? Material.NOTE_BLOCK : Material.NAME_TAG;
        };
    }

    @Override
    Inventory render(EditTarget target) {
        Lang lang = plugin.lang();
        List<Setting> settings = visible(target);
        Pager pager = Pager.of(settings.size(), page);
        Inventory inv = Bukkit.createInventory(this, pager.size(), lang.get("gui.titles.settings"));
        for (int i = pager.from(); i < pager.to(); i++) {
            Setting s = settings.get(i);
            Object value = target.value(s.key());
            // a profile is shared, so its items say how many worlds a change reaches
            Integer affected = target.kind() == EditTarget.Kind.PROFILE
                    ? Usage.affected(plugin.config().worlds().values(), target.name(), s.key()) : null;
            inv.setItem(i - pager.from(), Items.button(icon(s, value), SettingLore.name(lang, s, value), SettingLore.lore(lang, s, target, affected)));
        }
        Items.navigation(inv, lang, pager);
        return inv;
    }

    @Override
    void click(Player who, EditTarget target, int slot, ClickType type) {
        List<Setting> settings = visible(target);
        Pager pager = Pager.of(settings.size(), page);
        int control = pager.controlAt(slot);
        if (control >= 0) {
            if (type != ClickType.LEFT) return;
            if (control == Pager.BACK) plugin.gui().open(who, back);
            else if (control == Pager.PREVIOUS && pager.page() > 0) plugin.gui().open(who, new SettingList(plugin, ref, section, pager.page() - 1, back));
            else if (control == Pager.NEXT && pager.page() < pager.pages() - 1) plugin.gui().open(who, new SettingList(plugin, ref, section, pager.page() + 1, back));
            return;
        }
        int index = pager.itemAt(slot);
        if (index < 0) return;
        Setting s = settings.get(index);
        if (type == ClickType.LEFT) change(who, target, s);
        else if (type == ClickType.RIGHT) restore(who, target, s);
    }

    private void change(Player who, EditTarget target, Setting s) {
        Object value = target.value(s.key());
        // a rank that does not set the key starts from the plugin default
        Object current = value == null ? s.def() : value;
        switch (s.type()) {
            case BOOL -> write(who, target, s, !(Boolean) current);
            case ENUM -> write(who, target, s, Options.next(s.options(), (String) current));
            case INT, DOUBLE -> plugin.gui().open(who, new NumberScreen(plugin, numberSpec(who, s, (Number) current), this));
            case STRING -> askText(who, target, s);
            case INT_LIST -> plugin.gui().open(who, new IntListScreen(plugin, ref, s, 0, this));
            case STRING_LIST -> { }
        }
    }

    private void write(Player who, EditTarget target, Setting s, Object value) {
        Edit.apply(plugin, who, () -> {
            target.set(s.key(), value);
            Edit.saved(plugin, who, s, value);
        }, this);
    }

    private void restore(Player who, EditTarget target, Setting s) {
        if (target.origin(s.key()).type() != EditTarget.Origin.Type.OWN) return;
        Edit.apply(plugin, who, () -> {
            target.restore(s.key());
            Edit.restored(plugin, who, s, target.kind());
        }, this);
    }

    private NumberScreen.Spec numberSpec(Player who, Setting s, Number current) {
        boolean decimal = s.type() == Setting.Type.DOUBLE;
        return new NumberScreen.Spec("gui.titles.number", SettingLore.label(plugin.lang(), s), decimal, s.min(), s.max(), current,
                SettingLore.zeroText(plugin.lang(), s), n -> {
            Object value = decimal ? (Object) n.doubleValue() : (Object) n.longValue();
            Edit.target(plugin, ref).set(s.key(), value);
            Edit.saved(plugin, who, s, value);
        });
    }

    private void askText(Player who, EditTarget target, Setting s) {
        Lang lang = plugin.lang();
        String self = target.kind() == EditTarget.Kind.WORLD ? target.name() : "";
        List<String> messages = new ArrayList<>();
        if (s.key().equals("time.follow-world")) {
            Set<String> worlds = Edit.context(plugin, self).followable();
            if (worlds.isEmpty()) {
                // chat is not shown over an open chest, so the chest closes to let the message be read
                who.closeInventory();
                who.sendMessage(lang.get("gui.input.follow-world.none"));
                return;
            }
            messages.add(lang.get("gui.input.follow-world.what", self));
            worlds.forEach(w -> messages.add(lang.get("gui.input.follow-world.world", w)));
        } else if (SettingLore.isSoundName(s.key())) {
            messages.add(lang.get("gui.input.sound.what", SettingLore.label(lang, s)));
            messages.add(lang.get("gui.input.sound.example"));
            messages.add(lang.get("gui.input.sound.list"));
        } else {
            messages.add(lang.get("gui.input.number", SettingLore.label(lang, s)));
        }
        plugin.gui().prompt().ask(who, new ChatPrompt.Request(messages,
                text -> RejectText.text(plugin.lang(), Checks.validate(s, text, Edit.context(plugin, self)), s.min(), s.max(), false),
                text -> acceptText(who, s, text, self),
                () -> plugin.gui().open(who, this)));
    }

    private void acceptText(Player who, Setting s, String text, String self) {
        Checks.Outcome outcome = Checks.validate(s, text, Edit.context(plugin, self));
        if (!outcome.ok()) {
            plugin.gui().open(who, this);
            return;
        }
        Edit.apply(plugin, who, () -> {
            Edit.target(plugin, ref).set(s.key(), outcome.value());
            Edit.saved(plugin, who, s, outcome.value());
        }, this);
    }
}
