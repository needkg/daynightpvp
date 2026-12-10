package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.lang.Lang;

import java.util.ArrayList;
import java.util.List;

/** Edits a number with plus and minus buttons; nothing is written until Confirm. */
public final class NumberScreen extends Screen {

    /**
     * @param titleKey lang key of the screen title
     * @param label    the name of what is being edited
     * @param min      lowest accepted value, or null
     * @param max      highest accepted value, or null
     * @param zeroText what a value of 0 means, or null when it is just a number
     * @param save     writes the confirmed value
     */
    public record Spec(String titleKey, String label, boolean decimal, Number min, Number max, Number current,
                       String zeroText, Edit.ThrowingConsumer<Number> save) {
    }

    private static final int SIZE = 27;
    private static final int MINUS_LARGE = 10;
    private static final int MINUS_SMALL = 11;
    private static final int CENTER = 13;
    private static final int PLUS_SMALL = 15;
    private static final int PLUS_LARGE = 16;
    private static final int CANCEL = 20;
    private static final int TYPE_VALUE = 22;
    private static final int CONFIRM = 24;

    private final Spec spec;
    private final Screen back;
    private final double[] steps;
    // lives in this screen only; the setting is written on Confirm
    private Number pending;

    public NumberScreen(DayNightPvP plugin, Spec spec, Screen back) {
        super(plugin);
        this.spec = spec;
        this.back = back;
        this.steps = NumberStep.steps(spec.decimal(), spec.min(), spec.max());
        // cast to Number so the ternary does not unbox and widen a whole number to a double
        this.pending = spec.decimal() ? (Number) spec.current().doubleValue() : (Number) spec.current().longValue();
    }

    @Override
    public Inventory build() {
        Lang lang = plugin.lang();
        Inventory inv = Bukkit.createInventory(this, SIZE, lang.get(spec.titleKey()));
        inv.setItem(CENTER, center());
        inv.setItem(MINUS_LARGE, Items.button(Material.RED_CONCRETE, "§c-" + NumberStep.format(spec.decimal(), steps[1]), List.of()));
        inv.setItem(MINUS_SMALL, Items.button(Material.RED_CONCRETE, "§c-" + NumberStep.format(spec.decimal(), steps[0]), List.of()));
        inv.setItem(PLUS_SMALL, Items.button(Material.LIME_CONCRETE, "§a+" + NumberStep.format(spec.decimal(), steps[0]), List.of()));
        inv.setItem(PLUS_LARGE, Items.button(Material.LIME_CONCRETE, "§a+" + NumberStep.format(spec.decimal(), steps[1]), List.of()));
        inv.setItem(CANCEL, Items.button(Material.REDSTONE_BLOCK, lang.get("gui.buttons.cancel"), List.of()));
        inv.setItem(TYPE_VALUE, Items.button(Material.WRITABLE_BOOK, lang.get("gui.buttons.type-value"), List.of()));
        inv.setItem(CONFIRM, Items.button(Material.EMERALD_BLOCK, lang.get("gui.buttons.confirm"), List.of()));
        Items.fillEmpty(inv);
        return inv;
    }

    private ItemStack center() {
        return Items.button(Material.REPEATER, "§f" + spec.label(), SettingLore.numberLines(plugin.lang(), spec.decimal(),
                spec.current(), pending, spec.min(), spec.max(), spec.zeroText()));
    }

    @Override
    public void click(Player who, int slot, ClickType type) {
        // a quick second click arrives as DOUBLE_CLICK and must still add its step; only the step buttons accept it
        if (type == ClickType.DOUBLE_CLICK) {
            stepButton(slot);
            return;
        }
        if (type != ClickType.LEFT) return;
        switch (slot) {
            case CANCEL -> plugin.gui().open(who, back);
            case TYPE_VALUE -> ask(who);
            case CONFIRM -> {
                Number value = pending;
                // an unchanged value is not saved: it would freeze an inherited value, or write the plugin default into a rank
                if (NumberStep.unchanged(spec.decimal(), value, spec.current())) plugin.gui().open(who, back);
                else Edit.apply(plugin, who, () -> spec.save().accept(value), back);
            }
            default -> stepButton(slot);
        }
    }

    private void stepButton(int slot) {
        switch (slot) {
            case MINUS_LARGE -> step(-steps[1]);
            case MINUS_SMALL -> step(-steps[0]);
            case PLUS_SMALL -> step(steps[0]);
            case PLUS_LARGE -> step(steps[1]);
            default -> { }
        }
    }

    /** Redraws only the center item, so the cursor stays on the button being clicked. */
    private void step(double delta) {
        pending = NumberStep.add(spec.decimal(), spec.min(), spec.max(), pending, delta);
        getInventory().setItem(CENTER, center());
    }

    private void ask(Player who) {
        Lang lang = plugin.lang();
        List<String> messages = new ArrayList<>();
        messages.add(lang.get("gui.input.number", spec.label()));
        if (spec.min() != null) messages.add(lang.get("gui.input.minimum", NumberStep.format(spec.decimal(), spec.min())));
        if (spec.max() != null) messages.add(lang.get("gui.input.maximum", NumberStep.format(spec.decimal(), spec.max())));
        if (spec.decimal()) messages.add(lang.get("gui.input.decimal"));
        plugin.gui().prompt().ask(who, new ChatPrompt.Request(messages,
                text -> RejectText.text(plugin.lang(), check(text), spec.min(), spec.max(), spec.decimal()),
                text -> {
                    pending = (Number) check(text).value();
                    plugin.gui().open(who, this);
                },
                () -> plugin.gui().open(who, this)));
    }

    private Checks.Outcome check(String text) {
        return Checks.validateNumber(spec.decimal(), spec.min(), spec.max(), text);
    }
}
