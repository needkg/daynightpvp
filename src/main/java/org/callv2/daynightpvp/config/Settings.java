package org.callv2.daynightpvp.config;

import org.callv2.daynightpvp.config.Setting.Type;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Every per-world setting (profiles/*.yml and worlds/*.yml share this schema). Defaults = 1.x shipped values. */
public final class Settings {

    public static final List<Setting> ALL;
    private static final Map<String, Setting> BY_KEY = new LinkedHashMap<>();
    /** Every dotted prefix of a setting key ("notify", "notify.chat"...), used to tell sections from unknown keys. */
    private static final Set<String> SECTIONS = new TreeSet<>();

    static {
        List<Setting> l = new ArrayList<>();
        List<String> difficulties = List.of("PEACEFUL", "EASY", "NORMAL", "HARD");
        List<String> barColors = List.of("PINK", "BLUE", "RED", "GREEN", "YELLOW", "PURPLE", "WHITE");
        List<String> barStyles = List.of("SOLID", "SEGMENTED_6", "SEGMENTED_10", "SEGMENTED_12", "SEGMENTED_20");

        l.add(opt("pvp.mode", "cycle", List.of("cycle", "always", "never"), "PvP rule: follow the day/night cycle, always on, or always off"));
        l.add(num("pvp.day-end", Type.INT, 12000, 1, 23999, "World tick at which the day ends and PvP starts"));
        l.add(str("pvp.follow-world", "", "Copy the day/night phase of another managed world (required for worlds without a clock, e.g. the Nether)"));
        l.add(bool("pvp.keep-inventory-when-killed-by-player", false, "Keep items when killed by a player"));
        l.add(num("pvp.newbie-protection-seconds", Type.INT, 0, 0, 604800, "Seconds of online protection after the first join (0 = off)"));
        l.add(num("pvp.respawn-protection-seconds", Type.INT, 0, 0, 3600, "Seconds of protection after respawning (0 = off)"));
        l.add(num("pvp.safe-zone.spawn-radius", Type.INT, 0, 0, 30000000, "Blocks around the world spawn where PvP is never allowed (0 = off)"));
        l.add(new Setting("pvp.safe-zone.areas", Type.STRING_LIST, List.of(), null, null, List.of(), "Safe cuboids as \"x1,y1,z1,x2,y2,z2\""));

        l.add(bool("clock.custom-duration", false, "Use custom real-time durations for day and night"));
        l.add(num("clock.day-seconds", Type.INT, 600, 1, 86400, "Real seconds the day lasts"));
        l.add(num("clock.night-seconds", Type.INT, 600, 1, 86400, "Real seconds the night lasts"));

        l.add(bool("difficulty.enabled", false, "Change the world difficulty at day/night"));
        l.add(opt("difficulty.day", "NORMAL", difficulties, "Difficulty during the day"));
        l.add(opt("difficulty.night", "HARD", difficulties, "Difficulty during the night"));

        l.add(bool("notify.chat.phase-change", true, "Chat message when day or night starts"));
        l.add(bool("notify.chat.blocked-hit", true, "Tell players that combat is disabled when they hit during the day"));
        l.add(bool("notify.title.enabled", true, "Title when day or night starts"));
        l.add(num("notify.title.fade-in", Type.INT, 20, 0, 600, "Title fade-in (ticks)"));
        l.add(num("notify.title.stay", Type.INT, 20, 0, 600, "Title stay (ticks)"));
        l.add(num("notify.title.fade-out", Type.INT, 20, 0, 600, "Title fade-out (ticks)"));
        l.add(bool("notify.sound.enabled", true, "Play a sound when day or night starts"));
        l.add(str("notify.sound.day.sound", "minecraft:entity.chicken.ambient", "Sound key played at daybreak"));
        l.add(num("notify.sound.day.volume", Type.DOUBLE, 1.0, 0.0, 1.0, "Daybreak sound volume"));
        l.add(str("notify.sound.night.sound", "minecraft:entity.ghast.ambient", "Sound key played at nightfall"));
        l.add(num("notify.sound.night.volume", Type.DOUBLE, 1.0, 0.0, 1.0, "Nightfall sound volume"));
        l.add(bool("notify.countdown.enabled", false, "Chat countdown before day/night changes"));
        l.add(new Setting("notify.countdown.seconds", Type.INT_LIST, List.of(60, 30, 10, 5, 4, 3, 2, 1), 1, 86400, List.of(), "Seconds before the change at which to announce"));
        l.add(bool("notify.boss-bar.enabled", false, "Show a boss bar with the time remaining"));
        l.add(opt("notify.boss-bar.style", "SOLID", barStyles, "Boss bar style"));
        l.add(opt("notify.boss-bar.color-day", "YELLOW", barColors, "Boss bar color during the day"));
        l.add(opt("notify.boss-bar.color-night", "PURPLE", barColors, "Boss bar color during the night"));

        l.add(bool("economy.lose-money-on-death.enabled", false, "Players with dnp.losemoney.<1-100> lose that percent of their money when killed by a player"));
        l.add(bool("economy.lose-money-on-death.only-at-night", true, "Only lose money at night"));
        l.add(bool("economy.lose-money-on-death.killer-reward-money", true, "The killer receives the lost money"));
        l.add(num("economy.lose-money-on-death.max-amount", Type.DOUBLE, 0.0, 0.0, null, "Maximum amount lost per death (0 = no limit)"));

        l.add(bool("grief-prevention.allow-pvp-in-claims", false, "Allow PvP inside GriefPrevention claims at night"));

        l.add(bool("rewards.kill.enabled", false, "Reward players for killing other players"));
        l.add(bool("rewards.kill.only-at-night", true, "Only reward kills made at night"));
        l.add(num("rewards.kill.money", Type.DOUBLE, 0.0, 0.0, null, "Money given to the killer"));
        l.add(new Setting("rewards.kill.commands", Type.STRING_LIST, List.of(), null, null, List.of(), "Console commands run on a rewarded kill"));
        l.add(num("rewards.kill.pair-cooldown-seconds", Type.INT, 600, 0, 604800, "Seconds before the same killer is rewarded again for the same victim"));

        ALL = List.copyOf(l);
        for (Setting s : ALL) {
            BY_KEY.put(s.key(), s);
            String[] parts = s.key().split("\\.");
            StringBuilder p = new StringBuilder();
            for (int i = 0; i < parts.length - 1; i++) {
                p.append(i == 0 ? "" : ".").append(parts[i]);
                SECTIONS.add(p.toString());
            }
        }
    }

    private Settings() {
    }

    public static Setting get(String key) {
        return BY_KEY.get(key);
    }

    public static boolean isSection(String path) {
        return SECTIONS.contains(path);
    }

    private static Setting bool(String key, boolean def, String desc) {
        return new Setting(key, Type.BOOL, def, null, null, List.of(), desc);
    }

    private static Setting num(String key, Type type, Object def, Number min, Number max, String desc) {
        return new Setting(key, type, def, min, max, List.of(), desc);
    }

    private static Setting str(String key, String def, String desc) {
        return new Setting(key, Type.STRING, def, null, null, List.of(), desc);
    }

    private static Setting opt(String key, String def, List<String> options, String desc) {
        return new Setting(key, Type.ENUM, def, null, null, options, desc);
    }
}
