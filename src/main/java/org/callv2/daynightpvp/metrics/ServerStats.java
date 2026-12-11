package org.callv2.daynightpvp.metrics;

import org.callv2.daynightpvp.config.WorldSettings;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/** What is reported to bStats, as aggregates only: nothing here carries a name chosen by the administrator. */
public final class ServerStats {

    private ServerStats() {
    }

    public static String worldsBucket(int count) {
        if (count <= 1) return String.valueOf(Math.max(count, 0));
        if (count <= 3) return "2-3";
        return count <= 10 ? "4-10" : "11+";
    }

    public static String tiersBucket(int count) {
        if (count <= 1) return String.valueOf(Math.max(count, 0));
        return count <= 5 ? "2-5" : "6+";
    }

    /** A language file the administrator wrote is reported as custom, never by its code. */
    public static String language(String code, Predicate<String> bundled) {
        return bundled.test(code) ? code : "custom";
    }

    public static Map<String, Integer> pvpModes(Collection<WorldSettings> worlds) {
        Map<String, Integer> modes = new LinkedHashMap<>();
        for (WorldSettings w : worlds) modes.merge(w.string("pvp.mode"), 1, Integer::sum);
        return modes;
    }

    /** A feature is listed once when at least one world uses it. */
    public static Map<String, Integer> features(Collection<WorldSettings> worlds) {
        Map<String, Integer> features = new LinkedHashMap<>();
        for (WorldSettings w : worlds) {
            use(features, "Custom day length", w.bool("time.custom-cycle.enabled"));
            use(features, "Sleep control", !w.bool("sleep.allowed") || w.integer("sleep.players-needed-percent") < 100);
            use(features, "Sleep animation", w.bool("sleep.animation.enabled"));
            use(features, "New-player protection", w.integer("protection.newbie-seconds") > 0);
            use(features, "Respawn protection", w.integer("protection.respawn-seconds") > 0);
            use(features, "Partial keep", keepsAnything(w));
            use(features, "Money loss", w.bool("death-penalty.enabled"));
            use(features, "Countdown", w.bool("notify.countdown.enabled"));
            use(features, "Boss bar", w.bool("notify.boss-bar.enabled"));
            use(features, "Title", w.bool("notify.title.enabled"));
            use(features, "Sound", w.bool("notify.sound.enabled"));
            use(features, "Automatic difficulty", w.bool("difficulty.enabled"));
        }
        return features;
    }

    public static Map<String, Integer> integrations(boolean worldGuard, boolean griefPrevention, boolean vault, boolean placeholderApi) {
        Map<String, Integer> running = new LinkedHashMap<>();
        use(running, "WorldGuard", worldGuard);
        use(running, "GriefPrevention", griefPrevention);
        use(running, "Vault", vault);
        use(running, "PlaceholderAPI", placeholderApi);
        return running;
    }

    private static boolean keepsAnything(WorldSettings w) {
        return w.integer("pvp.keep.hotbar") > 0 || w.integer("pvp.keep.inventory") > 0
                || w.integer("pvp.keep.armor") > 0 || w.integer("pvp.keep.offhand") > 0;
    }

    private static void use(Map<String, Integer> map, String name, boolean on) {
        if (on) map.put(name, 1);
    }
}
