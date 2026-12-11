package org.callv2.daynightpvp.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;

import java.util.Optional;

/** A screen about one world, profile or tier: every draw and every click looks the target up again. */
abstract class TargetScreen extends Screen {

    protected final TargetRef ref;
    protected final Screen back;

    TargetScreen(DayNightPvP plugin, TargetRef ref, Screen back) {
        super(plugin);
        this.ref = ref;
        this.back = back;
    }

    abstract Inventory render(EditTarget target);

    abstract void click(Player who, EditTarget target, int slot, ClickType type);

    @Override
    public final Inventory build() {
        return render(ref.resolve(plugin).orElseThrow());
    }

    @Override
    public final void click(Player who, int slot, ClickType type) {
        Optional<EditTarget> target = ref.resolve(plugin);
        if (target.isEmpty()) gone(who);
        else click(who, target.get(), slot, type);
    }

    @Override
    protected final boolean redirected(Player who) {
        if (ref.resolve(plugin).isPresent()) return false;
        gone(who);
        return true;
    }

    /** One warning, then the nearest screen before this one that is not about the same vanished target. */
    private void gone(Player who) {
        boolean unreadable = ref.kind() == EditTarget.Kind.WORLD && plugin.config().brokenWorlds().contains(ref.name());
        who.sendMessage(unreadable
                ? plugin.lang().get("gui.feedback.world-unreadable", ref.name())
                : plugin.lang().get("gui.feedback.target-gone"));
        Screen next = back;
        while (next instanceof TargetScreen same && same.ref.equals(ref)) next = same.back;
        plugin.gui().open(who, next == null ? new MainMenu(plugin) : next);
    }
}
