package org.callv2.daynightpvp.gui;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Function;

/** What a typed message means for a pending chat request; no Bukkit, so it is tested directly. */
public final class PromptFlow {

    public sealed interface Outcome permits Cancel, Invalid, Accept {
    }

    public record Cancel() implements Outcome {
    }

    /** The text was refused; the request stays open and {@code message} tells why. */
    public record Invalid(String message) implements Outcome {
    }

    /** The text, without edge spaces, passed validation. */
    public record Accept(String text) implements Outcome {
    }

    private PromptFlow() {
    }

    public static Outcome decide(String text, Collection<String> cancelWords, Function<String, Optional<String>> validate) {
        String typed = text.strip();
        if (cancelWords.stream().anyMatch(typed::equalsIgnoreCase)) return new Cancel();
        return validate.apply(typed).<Outcome>map(Invalid::new).orElseGet(() -> new Accept(typed));
    }
}
