package org.callv2.daynightpvp.config;

import org.callv2.daynightpvp.config.Setting.Format;
import org.callv2.daynightpvp.config.Setting.Scope;
import org.callv2.daynightpvp.config.Setting.Type;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Every per-world setting (profiles/*.yml and worlds/*.yml share this schema). */
public final class Settings {

    public static final List<Setting> ALL;
    /** The only keys a tier file may set: the ones that depend on who the player is, not on the world. */
    public static final Set<String> PER_PLAYER;
    /** Keys that belong in a world file only: in a shared profile, every world would follow the same world, itself included. */
    public static final Set<String> WORLD_ONLY;
    private static final Map<String, Setting> BY_KEY = new LinkedHashMap<>();
    /** Every dotted prefix of a setting key ("notify", "notify.chat"...), used to tell sections from unknown keys. */
    private static final Set<String> SECTIONS = new TreeSet<>();

    static {
        List<Setting> l = new ArrayList<>();
        List<String> difficulties = List.of("PEACEFUL", "EASY", "NORMAL", "HARD");
        List<String> barColors = List.of("PINK", "BLUE", "RED", "GREEN", "YELLOW", "PURPLE", "WHITE");
        List<String> barStyles = List.of("SOLID", "SEGMENTED_6", "SEGMENTED_10", "SEGMENTED_12", "SEGMENTED_20");

        l.add(str("time.follow-world", "", "Makes this world use the same day and night as another managed world. This is required for worlds without a clock of their own, such as the Nether.")
                .withFormat(Format.WORLD_REF).withScope(Scope.WORLD_ONLY));
        l.add(num("time.night-starts-at", Type.INT, 12000, 1, 23999, "Sets the time of day when night starts. The value 0 is sunrise, 6000 is noon, 12000 is sunset and 18000 is midnight."));
        l.add(bool("time.custom-cycle.enabled", false, "When true, day and night last the number of real seconds set below instead of the normal Minecraft duration."));
        l.add(num("time.custom-cycle.day-seconds", Type.INT, 600, 1, 86400, "How many real seconds the day lasts when the custom cycle is enabled."));
        l.add(num("time.custom-cycle.night-seconds", Type.INT, 600, 1, 86400, "How many real seconds the night lasts when the custom cycle is enabled."));

        l.add(bool("sleep.allowed", true, "When true, sleeping makes the night pass in this world when enough players are asleep. When false, players can still lie in a bed and set their respawn point, but the night does not pass. This only applies to worlds that have a clock of their own, so the Nether and worlds that follow another world are not affected."));
        l.add(num("sleep.players-needed-percent", Type.INT, 100, 1, 100, "The percentage of the players in the world who must be asleep for the night to pass. For example, 50 means that half of the players must be asleep. Spectators are not counted."));
        l.add(bool("sleep.animation.enabled", false, "When true, the night passes quickly in front of the players, with a title on the screen that shows the time of day, instead of jumping to the morning at once."));
        l.add(num("sleep.animation.seconds", Type.INT, 10, 1, 120, "How many real seconds the night takes to pass when the animation is enabled."));
        l.add(opt("sleep.animation.clock-format", "24h", List.of("24h", "12h"), "How the time of day is written in the animation title. The value 24h shows 18:30 and the value 12h shows 6:30 PM."));
        l.add(bool("sleep.progress.chat", true, "When true, players in the world receive a chat message telling how many players are asleep and how many are needed for the night to pass."));
        l.add(bool("sleep.progress.action-bar", false, "When true, the same information is shown above the hotbar of the players in the world."));

        l.add(opt("pvp.mode", "cycle", List.of("cycle", "always", "never"), "Sets when players can fight each other. The value cycle allows combat only at night, the value always allows it at any time and the value never forbids it."));
        l.add(bool("pvp.block-traps", true, "When true, a potion, an arrow or a fire charge fired by a dispenser does not hurt players while combat is off in this world, and never hurts a player who is protected or immune. When false, dispensers always hurt players. Players who fire at each other are not affected by this setting."));
        l.add(num("pvp.keep.hotbar", Type.INT, 0, 0, 100, "The percentage of hotbar stacks a player keeps when killed by another player. The other stacks drop where the player died.").withScope(Scope.TIERED));
        l.add(num("pvp.keep.inventory", Type.INT, 0, 0, 100, "The percentage of main inventory stacks a player keeps when killed by another player. The other stacks drop where the player died.").withScope(Scope.TIERED));
        l.add(num("pvp.keep.armor", Type.INT, 0, 0, 100, "The percentage of armor pieces a player keeps when killed by another player. The other pieces drop where the player died.").withScope(Scope.TIERED));
        l.add(num("pvp.keep.offhand", Type.INT, 0, 0, 100, "The percentage of the offhand item a player keeps when killed by another player. The offhand holds a single stack, so the item is usually kept whole or dropped whole.").withScope(Scope.TIERED));
        l.add(bool("pvp.keep.split-stacks", false, "When true, the percentage applies to the items inside each stack, so a player can keep part of a stack. When false, each stack is kept whole or dropped whole.").withScope(Scope.TIERED));

        l.add(num("protection.newbie-seconds", Type.INT, 0, 0, 604800, "How many seconds of protection from combat a player gets after joining the server for the first time. The time only counts while the player is online. Use 0 to turn it off."));
        l.add(num("protection.respawn-seconds", Type.INT, 0, 0, 3600, "How many seconds of protection from combat a player gets after respawning. Use 0 to turn it off.").withScope(Scope.TIERED));
        l.add(bool("protection.allow-pvp-in-claims", false, "When true, players can fight inside GriefPrevention claims whenever combat is allowed in the world. When false, those claims are protected from combat."));

        l.add(bool("difficulty.enabled", false, "When true, the world uses the day difficulty from sunrise and the night difficulty from sunset."));
        l.add(opt("difficulty.day", "NORMAL", difficulties, "The difficulty the world uses during the day. It only applies when the difficulty change is enabled."));
        l.add(opt("difficulty.night", "HARD", difficulties, "The difficulty the world uses during the night. It only applies when the difficulty change is enabled."));

        l.add(bool("notify.chat.phase-change", true, "When true, players in the world receive a chat message when day or night starts."));
        l.add(bool("notify.chat.pvp-blocked", true, "When true, a player is told in the chat that combat is not allowed when their hit on another player is blocked."));
        l.add(bool("notify.title.enabled", true, "When true, players in the world see a large title on the screen when day or night starts."));
        l.add(num("notify.title.fade-in", Type.DOUBLE, 1.0, 0.0, 30.0, "How many seconds the title takes to appear."));
        l.add(num("notify.title.stay", Type.DOUBLE, 1.0, 0.0, 30.0, "How many seconds the title stays fully visible."));
        l.add(num("notify.title.fade-out", Type.DOUBLE, 1.0, 0.0, 30.0, "How many seconds the title takes to disappear."));
        l.add(bool("notify.sound.enabled", true, "When true, players in the world hear a sound when day or night starts."));
        l.add(str("notify.sound.day.name", "minecraft:entity.chicken.ambient", "The sound played when the day starts.").withFormat(Format.SOUND_NAME));
        l.add(num("notify.sound.day.volume", Type.DOUBLE, 1.0, 0.0, 1.0, "How loud the daybreak sound is."));
        l.add(num("notify.sound.day.pitch", Type.DOUBLE, 1.0, 0.5, 2.0, "How low or high the daybreak sound is. The value 1 is the normal pitch."));
        l.add(str("notify.sound.night.name", "minecraft:entity.ghast.ambient", "The sound played when the night starts.").withFormat(Format.SOUND_NAME));
        l.add(num("notify.sound.night.volume", Type.DOUBLE, 1.0, 0.0, 1.0, "How loud the nightfall sound is."));
        l.add(num("notify.sound.night.pitch", Type.DOUBLE, 1.0, 0.5, 2.0, "How low or high the nightfall sound is. The value 1 is the normal pitch."));
        l.add(bool("notify.countdown.enabled", false, "When true, countdown messages are sent in the chat before day or night starts, at the moments listed in notify.countdown.seconds."));
        l.add(new Setting("notify.countdown.seconds", Type.INT_LIST, List.of(60, 30, 10, 5, 4, 3, 2, 1), 1, 86400, List.of(), "The numbers of seconds before the change at which a countdown message is sent. For example, 60 and 10 send one message one minute before the change and another ten seconds before it."));
        l.add(bool("notify.boss-bar.enabled", false, "When true, a bar at the top of the screen shows the time left until day or night starts."));
        l.add(opt("notify.boss-bar.style", "SOLID", barStyles, "Whether the boss bar is solid or divided into segments."));
        l.add(opt("notify.boss-bar.color.day", "YELLOW", barColors, "The color of the boss bar during the day."));
        l.add(opt("notify.boss-bar.color.night", "PURPLE", barColors, "The color of the boss bar during the night."));

        l.add(bool("death-penalty.enabled", false, "When true, a player killed by another player loses a percentage of their money. This needs a money plugin that works with Vault. The percentage comes from the permission dnp.losemoney.<percentage>, for example dnp.losemoney.10 for ten percent."));
        l.add(bool("death-penalty.only-at-night", true, "When true, money is only lost if the death happens at night. When false, it is lost at any time of the day."));
        l.add(bool("death-penalty.killer-gets-money", true, "When true, the money lost by the player who died is given to the player who killed them. When false, that money simply disappears."));
        l.add(num("death-penalty.max-amount", Type.DOUBLE, 0.0, 0.0, null, "The most money a player can lose in a single death, however high the percentage is. Use 0 for no limit."));

        l.add(bool("tiers.enabled", true, "When true, players who have the permission of a tier (dnp.tier.<name>) receive its benefits in this world. When false, tiers are ignored here and every player uses the values of the world itself."));

        l.add(num("ranking.repeat-kill-minutes", Type.INT, 10, 0, 1440, "How many minutes must pass before the same player killing the same player again counts for the leaderboard. This stops two players from taking turns killing each other to climb the leaderboard. Use 0 to count every kill."));

        ALL = List.copyOf(l);
        PER_PLAYER = keysWith(Scope.TIERED);
        WORLD_ONLY = keysWith(Scope.WORLD_ONLY);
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

    private static Set<String> keysWith(Scope scope) {
        return ALL.stream().filter(s -> s.scope() == scope).map(Setting::key).collect(Collectors.toUnmodifiableSet());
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
