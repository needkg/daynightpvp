package org.callv2.daynightpvp.integration;

import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.callv2.daynightpvp.DayNightPvP;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Optional third-party plugins. Each one lives in its own class so nothing from it is loaded when it is absent;
 * a failure to load only turns that feature off, with one warning.
 */
public final class Integrations {

    private final DayNightPvP plugin;
    private final Set<String> warned = new HashSet<>();
    private Predicate<Location> claims = l -> false;
    private Predicate<Location> dayFlag = l -> false;
    private boolean vault;
    private boolean worldGuard;

    public Integrations(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    /** WorldGuard flags can only be registered while the server is still loading plugins. */
    public void onLoad() {
        if (plugin.getServer().getPluginManager().getPlugin("WorldGuard") == null) return;
        try {
            WorldGuardHook.registerFlag();
            dayFlag = new WorldGuardHook();
            worldGuard = true;
        } catch (Throwable t) {
            warn("WorldGuard", "the allow-pvp-on-day flag is unavailable", t);
        }
    }

    public void onEnable() {
        if (present("GriefPrevention")) {
            try {
                claims = new GriefPreventionHook();
            } catch (Throwable t) {
                warn("GriefPrevention", "claim protection is unavailable", t);
            }
        }
        vault = present("Vault");
        registerExtras();
    }

    private boolean present(String name) {
        Plugin p = plugin.getServer().getPluginManager().getPlugin(name);
        return p != null && p.isEnabled();
    }

    /** PlaceholderAPI and bStats: purely additive, so a failure only costs that feature. */
    private void registerExtras() {
        if (present("PlaceholderAPI")) {
            try {
                new DnpExpansion(plugin).register();
            } catch (Throwable t) {
                warn("PlaceholderAPI", "placeholders are unavailable", t);
            }
        }
        try {
            new org.bstats.bukkit.Metrics(plugin, 19067);
        } catch (Throwable t) {
            warn("bStats", "metrics are unavailable", t);
        }
    }

    public boolean inClaim(Location location) {
        return guarded("GriefPrevention", "claim protection is unavailable", claims, location);
    }

    public boolean dayFlagAllows(Location location) {
        return guarded("WorldGuard", "the allow-pvp-on-day flag is unavailable", dayFlag, location);
    }

    /** Whether a WorldGuard region forbids combat here; false when WorldGuard is missing or fails. */
    public boolean pvpFlagDenies(Location location) {
        if (!worldGuard) return false;
        try {
            return WorldGuardHook.pvpDenied(location);
        } catch (Throwable t) {
            worldGuard = false;
            warn("WorldGuard", "the pvp flag lookup is unavailable", t);
            return false;
        }
    }

    private boolean guarded(String name, String effect, Predicate<Location> hook, Location location) {
        try {
            return hook.test(location);
        } catch (Throwable t) {
            warn(name, effect, t);
            if (hook == claims) claims = l -> false;
            else dayFlag = l -> false;
            return false;
        }
    }

    /** The economy right now, or null when Vault or its provider is missing. */
    public Bank bank() {
        if (!vault) return null;
        try {
            Bank bank = VaultHook.find(plugin.getServer().getServicesManager());
            if (bank == null) warn("Vault", "no economy provider is registered, money features are unavailable", null);
            return bank;
        } catch (Throwable t) {
            vault = false;
            warn("Vault", "money features are unavailable", t);
            return null;
        }
    }

    private void warn(String name, String effect, Throwable cause) {
        if (!warned.add(name + effect)) return;
        plugin.getLogger().warning(name + ": " + effect + (cause == null ? "" : " (" + cause + ")"));
    }
}
