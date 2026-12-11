package org.callv2.daynightpvp;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.callv2.daynightpvp.api.ApiImpl;
import org.callv2.daynightpvp.api.DayNightPvPApi;
import org.callv2.daynightpvp.config.Bootstrap;
import org.callv2.daynightpvp.config.RankingConfig;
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
import org.callv2.daynightpvp.pvp.ExternalBlockListener;
import org.callv2.daynightpvp.pvp.Protection;
import org.callv2.daynightpvp.pvp.PvpGate;
import org.callv2.daynightpvp.pvp.WhyMonitor;
import org.callv2.daynightpvp.ranking.JdbcRankingStore;
import org.callv2.daynightpvp.ranking.RankingListener;
import org.callv2.daynightpvp.ranking.RankingService;
import org.callv2.daynightpvp.sleep.SleepWatcher;
import org.callv2.daynightpvp.time.PhaseService;
import org.callv2.daynightpvp.update.UpdateChecker;

import java.io.File;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class DayNightPvP extends JavaPlugin {

    private volatile ConfigStore.Loaded config;
    private Lang lang;
    private Integrations integrations;
    private Protection protection;
    private PhaseService phases;
    private Notifier notifier;
    private SleepWatcher sleep;
    private UpdateChecker updates;
    private Gui gui;
    private WhyMonitor why;
    private ExecutorService rankingThread;
    private RankingService ranking;
    private BukkitTask flushTask, refreshTask;
    private volatile List<UUID> onlineUuids = List.of();

    @Override
    public void onLoad() {
        integrations = new Integrations(this);
        integrations.onLoad();
    }

    @Override
    public void onEnable() {
        printBanner();
        Bootstrap.prepare(this);
        integrations.onEnable();
        phases = new PhaseService(this);
        getServer().getPluginManager().registerEvents(phases, this);
        notifier = new Notifier(this);
        getServer().getPluginManager().registerEvents(notifier, this);
        notifier.start();
        sleep = new SleepWatcher(this);
        getServer().getPluginManager().registerEvents(sleep, this);
        sleep.start();
        protection = new Protection(this);
        getServer().getPluginManager().registerEvents(protection, this);
        protection.start();
        why = new WhyMonitor(this);
        PvpGate gate = new PvpGate(this);
        getServer().getPluginManager().registerEvents(new DamageListener(this, gate), this);
        getServer().getPluginManager().registerEvents(new ExternalBlockListener(this), this);
        getServer().getServicesManager().register(DayNightPvPApi.class, new ApiImpl(this, gate), this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(new DeathListener(this), this);
        getServer().getPluginManager().registerEvents(new RankingListener(this), this);
        // one thread for every database call, so a slow database can never stall the server
        rankingThread = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "DayNightPvP-ranking");
            t.setDaemon(true);
            return t;
        });
        gui = new Gui(this);
        gui.register();
        getCommand("dnp").setExecutor(new DnpCommand(this));
        reloadAll();
        updates = new UpdateChecker(this);
        getServer().getPluginManager().registerEvents(updates, this);
        updates.start();
        getLogger().info("DayNightPvP " + getDescription().getVersion() + " enabled: " + config.worlds().size() + " managed world(s)");
    }

    private void printBanner() {
        // getBukkitVersion() is 26.1.2-R0.1-SNAPSHOT on Spigot but 26.1.2.build.74-alpha on Paper; keep the numbers
        String platform = getServer().getName() + " " + getServer().getBukkitVersion().replaceFirst("^(\\d+(\\.\\d+)*).*$", "$1");
        Banner.lines(getDescription().getVersion(), getDescription().getAuthors(), platform, System.getProperty("java.specification.version"))
                .forEach(getServer().getConsoleSender()::sendMessage);
    }

    /** Recreates deleted default files; only /dnp reload needs it, startup already ran Bootstrap.prepare. */
    public List<String> restoreDefaults() {
        List<String> restored = Bootstrap.restoreMissing(this);
        restored.forEach(f -> getLogger().warning("Recreated missing file: " + f));
        return restored;
    }

    /** Re-reads config.yml, profiles/, worlds/ and the language file; invalid values warn and fall back. */
    public void reloadAll() {
        reload(true);
    }

    /**
     * Like {@link #reloadAll()}, for a change made in the menu: the language files are only read again when the
     * language itself changed, since nothing in the menu edits them.
     */
    public void reloadConfig() {
        reload(false);
    }

    private void reload(boolean readLang) {
        File dir = getDataFolder();
        String previousLanguage = config == null ? null : config.language();
        config = ConfigStore.load(dir, config);
        config.warnings().forEach(w -> getLogger().warning(w));
        if (readLang || lang == null || !config.language().equals(previousLanguage)) {
            lang = Lang.load(new File(dir, "lang"), config.language(), code -> getResource("lang/" + code + ".yml"));
        }
        phases.reload(config.worlds());
        notifier.applyAllDifficulties();
        applyRanking();
    }

    /** Starts the ranking, or restarts it when its part of config.yml changed; an unchanged one keeps running. */
    private void applyRanking() {
        RankingConfig wanted = config.ranking();
        if (ranking != null && ranking.config().equals(wanted)) return;
        stopRanking();
        RankingService.Env env = new RankingService.Env(() -> config.worlds().keySet(), () -> onlineUuids,
                System::currentTimeMillis, msg -> getLogger().warning(msg), rankingThread);
        RankingService service = new RankingService(wanted, () -> JdbcRankingStore.open(wanted.db(), getDataFolder()), env);
        ranking = service;
        if (!wanted.enabled()) return;
        onlineUuids = getServer().getOnlinePlayers().stream().map(Player::getUniqueId).toList();
        rankingThread.execute(() -> {
            service.start();
            service.refreshCache();
        });
        // timers run on the main thread only to hand the work to the ranking thread
        flushTask = getServer().getScheduler().runTaskTimer(this, () -> rankingThread.execute(service::flush), 600L, 600L);
        AtomicBoolean refreshing = new AtomicBoolean();
        refreshTask = getServer().getScheduler().runTaskTimer(this, () -> {
            // a slow database must not let refreshes pile up in front of the commands that wait for the same thread
            if (!refreshing.compareAndSet(false, true)) return;
            onlineUuids = getServer().getOnlinePlayers().stream().map(Player::getUniqueId).toList();
            rankingThread.execute(() -> {
                try {
                    service.refreshCache();
                } finally {
                    refreshing.set(false);
                }
            });
        }, 1200L, 1200L);
    }

    private void stopRanking() {
        if (flushTask != null) flushTask.cancel();
        if (refreshTask != null) refreshTask.cancel();
        flushTask = null;
        refreshTask = null;
        if (ranking != null) ranking.stop();
        ranking = null;
    }

    @Override
    public void onDisable() {
        if (gui != null) gui.closeAll();
        if (updates != null) updates.stop();
        if (notifier != null) notifier.stop();
        if (protection != null) protection.stop();
        if (sleep != null) sleep.stop();
        if (phases != null) phases.stop();
        stopRanking();
        if (rankingThread != null) rankingThread.shutdown();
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

    public Notifier notifier() {
        return notifier;
    }

    /** The ranking, or null before the plugin finished starting. */
    public RankingService ranking() {
        return ranking;
    }

    public WhyMonitor why() {
        return why;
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
