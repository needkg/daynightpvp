package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.DayNightPvP;

import java.util.Optional;

/** What a menu screen remembers about its target: resolved again from the current config on every redraw. */
public record TargetRef(EditTarget.Kind kind, String name) {

    public Optional<EditTarget> resolve(DayNightPvP plugin) {
        return EditTarget.find(plugin.getDataFolder(), plugin.config(), kind, name);
    }
}
