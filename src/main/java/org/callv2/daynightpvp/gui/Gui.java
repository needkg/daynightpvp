package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.callv2.daynightpvp.DayNightPvP;

/** Entry point of the chest menus: opening screens, typed answers and cleanup. */
public final class Gui {

    private final DayNightPvP plugin;
    private final ChatPrompt prompt;

    public Gui(DayNightPvP plugin) {
        this.plugin = plugin;
        this.prompt = new ChatPrompt(plugin);
    }

    public void register() {
        PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(new GuiListener(plugin, prompt), plugin);
        events.registerEvents(prompt, plugin);
    }

    public void openMain(Player p) {
        open(p, new MainMenu(plugin));
    }

    /** Opening a screen also ends a typed-answer request the player left open. */
    public void open(Player p, Screen s) {
        prompt.clear(p);
        s.open(p);
    }

    public ChatPrompt prompt() {
        return prompt;
    }

    public void closeAll() {
        prompt.clearAll();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Screen) p.closeInventory();
        }
    }
}
