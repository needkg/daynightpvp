package org.callv2.daynightpvp.gui;

import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;

import java.util.function.IntFunction;
import java.util.function.Supplier;

/** The Back, previous and next buttons that every list screen shares. */
final class Nav {

    private Nav() {
    }

    /**
     * Acts on a click in the control row when it is one of the three navigation buttons.
     *
     * @param control the control-row offset from {@link Pager#controlAt}
     * @param pageAt  the same screen on another page
     * @return false when the offset is another button (such as {@link Pager#ACTION}), which the screen handles itself
     */
    static boolean handle(DayNightPvP plugin, Player who, Pager pager, int control, Supplier<Screen> back, IntFunction<Screen> pageAt) {
        switch (control) {
            case Pager.BACK -> plugin.gui().open(who, back.get());
            case Pager.PREVIOUS -> {
                if (pager.page() > 0) plugin.gui().open(who, pageAt.apply(pager.page() - 1));
            }
            case Pager.NEXT -> {
                if (pager.page() < pager.pages() - 1) plugin.gui().open(who, pageAt.apply(pager.page() + 1));
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
