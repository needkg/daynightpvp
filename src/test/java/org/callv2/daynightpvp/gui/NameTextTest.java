package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.lang.Lang;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NameTextTest {

    private static final Lang EN = lang("en-US");
    private static final Lang PT = lang("pt-BR");

    private static Lang lang(String code) {
        return Lang.load(new File("missing"), code, c -> NameTextTest.class.getResourceAsStream("/lang/" + c + ".yml"));
    }

    private static String plain(String text) {
        return text.replaceAll("§.", "");
    }

    @Test
    void aFreeLowercaseNameIsAccepted() {
        assertEquals(Optional.empty(), NameText.check(EN, "vip-players", List.of("default")));
        assertEquals(Optional.empty(), NameText.check(EN, "a".repeat(32), List.of()));
    }

    @Test
    void namesThatCouldNotBeAFileNameAreRefusedWithTheRules() {
        for (String bad : List.of("VIP", "a b", "../x", "", "a".repeat(33), "&cvip", "vip.yml")) {
            String message = NameText.check(EN, bad, List.of("default")).orElseThrow(() -> new AssertionError("accepted: " + bad));
            String text = plain(message);
            assertTrue(text.contains("lowercase letters, digits, hyphens and underscores"), text);
            assertTrue(text.contains("32 characters"), text);
            assertTrue(message.contains("§e"), "the example is yellow: " + message);
            assertFalse(text.contains(bad) && !bad.isEmpty(), "the typed text is not echoed: " + text);
        }
    }

    @Test
    void anExistingNameIsTakenWhateverTheCase() {
        String message = plain(NameText.check(EN, "vip", List.of("default", "VIP")).orElseThrow());
        assertTrue(message.contains("vip") && message.contains("already in use"), message);
        assertTrue(NameText.check(EN, "default", List.of("default")).isPresent());
    }

    @Test
    void theTakenNameIsYellow() {
        assertTrue(NameText.check(EN, "vip", List.of("vip")).orElseThrow().contains("§evip"));
    }

    @Test
    void portugueseMessagesAreUsedWhenThatLanguageIsActive() {
        assertTrue(plain(NameText.check(PT, "VIP", List.of()).orElseThrow()).contains("letras minúsculas"));
        assertTrue(plain(NameText.check(PT, "vip", List.of("vip")).orElseThrow()).contains("já está em uso"));
    }
}
