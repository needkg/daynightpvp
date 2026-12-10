package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.lang.Lang;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Turns a rejected typed value into the chat message that explains it. */
final class RejectText {

    /** A lang key and the arguments to fill into it. */
    record Message(String key, List<String> args) {
    }

    private RejectText() {
    }

    /**
     * The message for a rejection; {@code min} and {@code max} are the range of the value that was typed, either may be null.
     * A range with no maximum asks for "{min} or more", because "from {min} to {max}" would show a missing number.
     */
    static Message of(Checks.Rejection rejection, Number min, Number max, boolean decimal) {
        if (rejection == Checks.Rejection.OUT_OF_RANGE && max == null) {
            return new Message("gui.reject.out-of-range-minimum", List.of(NumberStep.format(decimal, min)));
        }
        if (rejection == Checks.Rejection.OUT_OF_RANGE) {
            return new Message("gui.reject.out-of-range", List.of(NumberStep.format(decimal, min), NumberStep.format(decimal, max)));
        }
        return new Message("gui.reject." + rejection.name().toLowerCase(Locale.ROOT).replace('_', '-'), List.of());
    }

    /** Empty when the outcome was accepted, otherwise the colored message, ready to send. */
    static Optional<String> text(Lang lang, Checks.Outcome outcome, Number min, Number max, boolean decimal) {
        if (outcome.ok()) return Optional.empty();
        Message m = of(outcome.rejection(), min, max, decimal);
        return Optional.of(lang.get(m.key(), m.args().toArray()));
    }
}
