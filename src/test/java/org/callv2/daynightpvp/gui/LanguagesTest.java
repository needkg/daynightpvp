package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.lang.Lang;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguagesTest {

    private static final Lang EN = lang("en-US");
    private static final Lang PT = lang("pt-BR");

    private static Lang lang(String code) {
        return Lang.load(new File("missing"), code, c -> LanguagesTest.class.getResourceAsStream("/lang/" + c + ".yml"));
    }

    private static List<String> plain(List<String> lines) {
        return lines.stream().map(l -> l.replaceAll("§.", "")).toList();
    }

    private static List<File> files(String... names) {
        return java.util.Arrays.stream(names).map(n -> new File("lang", n)).toList();
    }

    @Test
    void codesAreTheFileNamesWithoutTheExtensionInTheOrderGiven() {
        assertEquals(List.of("en-US", "pt-BR", "es_ES"), Languages.codes(files("en-US.yml", "pt-BR.yml", "es_ES.yml")));
    }

    @Test
    void filesWhoseNameIsNotAValidLanguageCodeAreLeftOut() {
        List<File> files = files("en-US.yml", "my language.yml", ".yml", "pt.BR.yml", "x".repeat(33) + ".yml", "x".repeat(32) + ".yml");
        assertEquals(List.of("en-US", "x".repeat(32)), Languages.codes(files));
    }

    @Test
    void noFilesMeansNoLanguages() {
        assertTrue(Languages.codes(List.of()).isEmpty());
    }

    @Test
    void theCurrentLanguageSaysSoInGreenAndOffersNoClick() {
        List<String> lore = Languages.lore(EN, true);
        assertEquals(List.of("Current: Yes"), plain(lore));
        assertEquals("§7Current: §aYes", lore.getFirst());
        assertEquals(List.of("Atual: Sim"), plain(Languages.lore(PT, true)));
    }

    @Test
    void anotherLanguageOnlyOffersTheClick() {
        assertEquals(List.of("Click to use this language."), plain(Languages.lore(EN, false)));
        assertEquals(List.of("Clique para usar este idioma."), plain(Languages.lore(PT, false)));
    }

    @Test
    void theItemNameIsGreenForTheCurrentLanguageAndYellowForTheOthers() {
        assertEquals("§apt-BR", Languages.name("pt-BR", true));
        assertEquals("§ept-BR", Languages.name("pt-BR", false));
    }
}
