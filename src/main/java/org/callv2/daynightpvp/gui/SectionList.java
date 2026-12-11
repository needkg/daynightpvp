package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.lang.Lang;

import java.util.ArrayList;
import java.util.List;

/** One button per group of settings the target can edit; a world, a profile or a tier each get their own groups. */
public final class SectionList extends TargetScreen {

    private static final int SIZE = 27;
    private static final int MIDDLE_ROW = 9;
    private static final int BACK = 18;

    public SectionList(DayNightPvP plugin, TargetRef ref, Screen back) {
        super(plugin, ref, back);
    }

    /** The first part of each key ("notify" for "notify.sound.day.name"), in the order the settings appear. */
    static List<String> sections(List<Setting> settings) {
        List<String> out = new ArrayList<>();
        for (Setting s : settings) {
            String section = s.key().substring(0, s.key().indexOf('.'));
            if (!out.contains(section)) out.add(section);
        }
        return out;
    }

    /** Slots of {@code count} buttons centered in the middle row. */
    static int[] slots(int count) {
        if (count > 9) throw new IllegalArgumentException("a row holds at most 9 sections, got " + count);
        int first = MIDDLE_ROW + (9 - count) / 2;
        int[] slots = new int[count];
        for (int i = 0; i < count; i++) slots[i] = first + i;
        return slots;
    }

    /** The section whose button is in the slot, or null; the slots are those of {@link #slots(int)}. */
    static String sectionAt(List<String> sections, int slot) {
        int[] slots = slots(sections.size());
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) return sections.get(i);
        }
        return null;
    }

    /** Puts one button per section in the middle row; the world, profile and tier screens share it. */
    static void place(Inventory inv, Lang lang, List<String> sections) {
        int[] slots = slots(sections.size());
        for (int i = 0; i < slots.length; i++) {
            String section = sections.get(i);
            inv.setItem(slots[i], Items.button(icon(section), "§e" + lang.get("gui.sections." + section + ".label"), Lore.of(List.of(
                    Lore.wrapped(lang, "gui.sections." + section + ".description"),
                    List.of(lang.get("gui.lore.click-open"))))));
        }
    }

    private static Material icon(String section) {
        return switch (section) {
            case "time" -> Material.CLOCK;
            case "sleep" -> Material.RED_BED;
            case "pvp" -> Material.BOW;
            case "protection" -> Material.SHIELD;
            case "difficulty" -> Material.ZOMBIE_HEAD;
            case "notify" -> Material.BELL;
            case "death-penalty" -> Material.GOLD_INGOT;
            case "tiers" -> Material.NAME_TAG;
            case "ranking" -> Material.PLAYER_HEAD;
            default -> Material.BOOK;
        };
    }

    @Override
    Inventory render(EditTarget target) {
        Lang lang = plugin.lang();
        Inventory inv = Bukkit.createInventory(this, SIZE, lang.get("gui.titles.sections"));
        place(inv, lang, sections(target.settings()));
        inv.setItem(BACK, Items.button(Material.ARROW, lang.get("gui.buttons.back"), List.of()));
        Items.fillEmpty(inv);
        return inv;
    }

    @Override
    void click(Player who, EditTarget target, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        if (slot == BACK) {
            plugin.gui().open(who, back);
            return;
        }
        String section = sectionAt(sections(target.settings()), slot);
        if (section != null) plugin.gui().open(who, new SettingList(plugin, ref, section, 0, this));
    }
}
