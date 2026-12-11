package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.lang.Lang;

import java.io.File;
import java.util.List;

/** Which languages the menu lists and the text of their items; no Bukkit, so it is tested directly. */
final class Languages {

    private Languages() {
    }

    /** The language codes of the files in the order given; a file whose name is not a valid code cannot be chosen, so it is left out. */
    static List<String> codes(List<File> files) {
        return files.stream().map(f -> ConfigStore.stripExt(f.getName())).filter(ConfigStore::isLangCode).toList();
    }

    static String name(String code, boolean current) {
        return (current ? "§a" : "§e") + code;
    }

    /** The language in use only says so; any other one offers the click. */
    static List<String> lore(Lang lang, boolean current) {
        return List.of(lang.get(current ? "gui.lore.language-current" : "gui.lore.click-select"));
    }
}
