package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.lang.Lang;

import java.util.Optional;

/** The range a tier's priority may be saved in; no Bukkit, so it is tested directly. */
final class TierPriority {

    static final int MIN = 0;
    static final int MAX = 1000;

    private TierPriority() {
    }

    /** Empty when the value may be saved, otherwise the colored chat message that gives the allowed range. */
    static Optional<String> refusal(Lang lang, Number value) {
        return RejectText.text(lang, Checks.validateNumber(false, MIN, MAX, Long.toString(value.longValue())), MIN, MAX, false);
    }
}
