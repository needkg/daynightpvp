package org.callv2.daynightpvp.gui;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class PromptFlowTest {

    private static final List<String> WORDS = List.of("cancelar", "cancel");
    private static final Function<String, Optional<String>> WHOLE_NUMBERS =
            text -> text.matches("\\d+") ? Optional.empty() : Optional.of("not a number");

    @Test
    void cancelWordEndsTheRequestWithoutValidating() {
        AtomicReference<String> seen = new AtomicReference<>();
        Function<String, Optional<String>> spy = text -> {
            seen.set(text);
            return Optional.empty();
        };
        assertInstanceOf(PromptFlow.Cancel.class, PromptFlow.decide("  CANCELAR ", WORDS, spy));
        assertEquals(null, seen.get());
    }

    @Test
    void invalidTextCarriesTheMessageSoTheRequestStaysOpen() {
        PromptFlow.Outcome outcome = PromptFlow.decide("abc", WORDS, WHOLE_NUMBERS);
        assertEquals(new PromptFlow.Invalid("not a number"), outcome);
    }

    @Test
    void validTextIsAcceptedWithoutEdgeSpaces() {
        assertEquals(new PromptFlow.Accept("12"), PromptFlow.decide(" 12 ", WORDS, WHOLE_NUMBERS));
    }

    @Test
    void blankTextReachesTheValidatorAsEmpty() {
        assertEquals(new PromptFlow.Invalid("not a number"), PromptFlow.decide("   ", WORDS, WHOLE_NUMBERS));
    }

    @Test
    void cancelWordMatchesTheWholeMessageIgnoringCaseAndEdgeSpaces() {
        assertEquals(new PromptFlow.Cancel(), PromptFlow.decide("  Cancel ", WORDS, WHOLE_NUMBERS));
        assertEquals(new PromptFlow.Cancel(), PromptFlow.decide("cancelar", WORDS, WHOLE_NUMBERS));
    }

    @Test
    void aCancelWordInsideALongerTextIsJustText() {
        assertEquals(new PromptFlow.Accept("cancelar tudo"), PromptFlow.decide("cancelar tudo", WORDS, text -> Optional.empty()));
    }
}
