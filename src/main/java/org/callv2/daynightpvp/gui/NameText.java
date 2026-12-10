package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.NameRules;
import org.callv2.daynightpvp.lang.Lang;

import java.util.Collection;
import java.util.Optional;

/** The chat message for a refused profile or rank name; no Bukkit, so it is tested directly. */
final class NameText {

    private NameText() {
    }

    /** Empty when the name can be used, otherwise the colored message that explains why not. */
    static Optional<String> check(Lang lang, String name, Collection<String> existing) {
        return switch (NameRules.check(name, existing)) {
            case OK -> Optional.empty();
            case INVALID -> Optional.of(lang.get("gui.feedback.name-invalid"));
            case TAKEN -> Optional.of(lang.get("gui.feedback.name-taken", name));
        };
    }
}
