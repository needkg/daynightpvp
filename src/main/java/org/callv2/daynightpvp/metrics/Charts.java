package org.callv2.daynightpvp.metrics;

import org.bstats.bukkit.Metrics;
import org.bstats.charts.AdvancedPie;
import org.bstats.charts.SimpleBarChart;
import org.bstats.charts.SimplePie;
import org.callv2.daynightpvp.DayNightPvP;

/** Registers the custom charts; each one is also created on bstats.org with the same id and type. */
public final class Charts {

    private Charts() {
    }

    /** The values are read at each submission, so a reload shows up at the next one. */
    public static void register(Metrics metrics, DayNightPvP plugin) {
        metrics.addCustomChart(new AdvancedPie("pvp_modes", () -> ServerStats.pvpModes(plugin.config().worlds().values())));
        metrics.addCustomChart(new SimpleBarChart("features", () -> ServerStats.features(plugin.config().worlds().values())));
        metrics.addCustomChart(new SimpleBarChart("integrations", () -> {
            var in = plugin.integrations();
            return ServerStats.integrations(in.hasWorldGuard(), in.hasClaims(), in.hasVault(), in.hasPlaceholderApi());
        }));
        metrics.addCustomChart(new SimplePie("language", () ->
                ServerStats.language(plugin.config().language(), code -> plugin.getResource("lang/" + code + ".yml") != null)));
        metrics.addCustomChart(new SimplePie("tier_count", () -> ServerStats.tiersBucket(plugin.config().tiers().size())));
        metrics.addCustomChart(new SimplePie("managed_worlds", () -> ServerStats.worldsBucket(plugin.config().worlds().size())));
    }
}
