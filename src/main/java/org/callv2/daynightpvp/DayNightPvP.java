package org.callv2.daynightpvp;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.callv2.daynightpvp.api.ApiImpl;
import org.callv2.daynightpvp.api.DayNightPvPApi;
import org.callv2.daynightpvp.config.Bootstrap;
import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.command.DnpCommand;
import org.callv2.daynightpvp.config.Rank;
import org.callv2.daynightpvp.config.WorldSettings;
import org.callv2.daynightpvp.gui.Gui;
import org.callv2.daynightpvp.integration.Integrations;
import org.callv2.daynightpvp.lang.Lang;
import org.callv2.daynightpvp.notify.Notifier;
import org.callv2.daynightpvp.pvp.DamageListener;
import org.callv2.daynightpvp.pvp.DeathListener;
import org.callv2.daynightpvp.pvp.Protection;
import org.callv2.daynightpvp.pvp.PvpGate;
import org.callv2.daynightpvp.time.PhaseService;
import org.callv2.daynightpvp.update.UpdateChecker;

import java.io.File;
import java.util.List;

public final class DayNightPvP extends JavaPlugin {

    private ConfigStore.Loaded config;
    private Lang lang;
    private Integrations integrations;
    private Protection protection;
    private PhaseService phases;
    private Notifier notifier;
    private UpdateChecker updates;
    private Gui gui;

    @Override
    public void onLoad() {
        integrations = new Integrations(this);
        integrations.onLoad();
    }

    @Override
    public void onEnable() {
        Bootstrap.prepare(this);
        integrations.onEnable();
        phases = new PhaseService(this);
        getServer().getPluginManager().registerEvents(phases, this);
        notifier = new Notifier(this);
        getServer().getPluginManager().registerEvents(notifier, this);
        notifier.start();
        protection = new Protection(this);
        getServer().getPluginManager().registerEvents(protection, this);
        protection.start();
        PvpGate gate = new PvpGate(this);
        getServer().getPluginManager().registerEvents(new DamageListener(this, gate), this);
        getServer().getServicesManager().register(DayNightPvPApi.class, new ApiImpl(this, gate), this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(new DeathListener(this), this);
        gui = new Gui(this);
        gui.register();
        getCommand("dnp").setExecutor(new DnpCommand(this));
        reloadAll();
        updates = new UpdateChecker(this);
        getServer().getPluginManager().registerEvents(updates, this);
        updates.start();
        getLogger().info("DayNightPvP " + getDescription().getVersion() + " enabled: " + config.worlds().size() + " managed world(s)");
    }

    /** Recreates deleted default files; only /dnp reload needs it, startup already ran Bootstrap.prepare. */
    public List<String> restoreDefaults() {
        List<String> restored = Bootstrap.restoreMissing(this);
        restored.forEach(f -> getLogger().warning("Recreated missing file: " + f));
        return restored;
    }

    /** Re-reads config.yml, profiles/, worlds/ and the language file; invalid values warn and fall back. */
    public void reloadAll() {
        File dir = getDataFolder();
        config = ConfigStore.load(dir, config);
        config.warnings().forEach(w -> getLogger().warning(w));
        lang = Lang.load(new File(dir, "lang"), config.language(), code -> getResource("lang/" + code + ".yml"));
        phases.reload(config.worlds());
        notifier.applyAllDifficulties();
    }

    @Override
    public void onDisable() {
        if (gui != null) gui.closeAll();
        if (updates != null) updates.stop();
        if (notifier != null) notifier.stop();
        if (protection != null) protection.stop();
        if (phases != null) phases.stop();
    }

    public Protection protection() {
        return protection;
    }

    public Integrations integrations() {
        return integrations;
    }

    public PhaseService phases() {
        return phases;
    }

    public Gui gui() {
        return gui;
    }

    /** Settings of a managed world, or null when the world is not managed. */
    public WorldSettings settings(World world) {
        return config.worlds().get(world.getName());
    }

    /** The player's winning rank, or null when they hold none or ranks are off in this world. */
    public Rank rank(Player p, WorldSettings s) {
        if (config.ranks().isEmpty() || !s.bool("ranks.enabled")) return null;
        return Rank.pick(p::hasPermission, config.ranks());
    }

    public ConfigStore.Loaded config() {
        return config;
    }

    public Lang lang() {
        return lang;
    }
}
