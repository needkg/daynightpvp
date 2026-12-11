package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigFiles;
import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.lang.Lang;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;

/** The language files, one item each with the one in use marked; a click makes it the plugin's language. */
public final class LanguageList extends Screen {

    private final int page;
    // the codes as drawn, so a click acts on what the player saw even if a file was added or removed since
    private List<String> shown = List.of();

    public LanguageList(DayNightPvP plugin, int page) {
        super(plugin);
        this.page = page;
    }

    @Override
    public Inventory build() {
        Lang lang = plugin.lang();
        String current = plugin.config().language();
        shown = Languages.codes(ConfigStore.yamlFiles(new File(plugin.getDataFolder(), "lang")));
        Pager pager = Pager.of(shown.size(), page);
        Inventory inv = Bukkit.createInventory(this, pager.size(), lang.get("gui.titles.languages"));
        for (int i = pager.from(); i < pager.to(); i++) {
            String code = shown.get(i);
            boolean isCurrent = code.equals(current);
            inv.setItem(i - pager.from(), Items.button(isCurrent ? Material.ENCHANTED_BOOK : Material.BOOK,
                    Languages.name(code, isCurrent), Languages.lore(lang, isCurrent)));
        }
        Items.navigation(inv, lang, pager);
        return inv;
    }

    @Override
    public void click(Player who, int slot, ClickType type) {
        if (type != ClickType.LEFT) return;
        Pager pager = Pager.of(shown.size(), page);
        int control = pager.controlAt(slot);
        if (control >= 0) {
            if (control == Pager.BACK) plugin.gui().open(who, new MainMenu(plugin));
            else if (control == Pager.PREVIOUS && pager.page() > 0) plugin.gui().open(who, new LanguageList(plugin, pager.page() - 1));
            else if (control == Pager.NEXT && pager.page() < pager.pages() - 1) plugin.gui().open(who, new LanguageList(plugin, pager.page() + 1));
            return;
        }
        int index = pager.itemAt(slot);
        if (index >= 0) select(who, shown.get(index));
    }

    private void select(Player who, String code) {
        File dir = plugin.getDataFolder();
        // compares the file's own value: an invalid one only falls back to en-US, so picking en-US must still rewrite it
        if (code.equals(YamlConfiguration.loadConfiguration(new File(dir, "config.yml")).getString("language"))) return;
        // never write a language whose file was removed since the list was drawn: the plugin would fall back to the bundled text
        if (!new File(dir, "lang/" + code + ".yml").isFile()) {
            plugin.reloadAll();
            who.sendMessage(plugin.lang().get("gui.feedback.language-file-gone", code));
            plugin.gui().open(who, this);
            return;
        }
        try {
            ConfigFiles.setIn(new File(dir, "config.yml"), "language", code);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not save a change made in the menu", e);
            who.sendMessage(plugin.lang().get("gui.feedback.save-failed"));
            plugin.gui().open(who, this);
            return;
        }
        // the message comes after the reload so that it is already in the new language
        plugin.reloadAll();
        who.sendMessage(plugin.lang().get("gui.feedback.language-changed", code));
        plugin.gui().open(who, this);
    }
}
