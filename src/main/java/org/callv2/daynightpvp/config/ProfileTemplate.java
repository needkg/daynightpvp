package org.callv2.daynightpvp.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** The text of profiles/default.yml, generated from {@link Settings} so the file can never drift from the schema. */
public final class ProfileTemplate {

    private ProfileTemplate() {
    }

    private static final Map<String, String> TITLES = Map.of(
            "time", "TIME: when day and night happen",
            "sleep", "SLEEP: whether sleeping makes the night pass, and how many players it takes",
            "pvp", "PVP: the basic rules",
            "protection", "PROTECTION: who cannot be hit, and where",
            "difficulty", "DIFFICULTY: changes with day and night",
            "notify", "NOTIFICATIONS: what players see when day or night starts",
            "death-penalty", "DEATH PENALTY: money lost when killed by a player",
            "ranks", "RANKS: perks from ranks/<name>.yml, given by the permission dnp.rank.<name>",
            "ranking", "LEADERBOARD: how kills and deaths between players are counted");

    public static String render() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of(
                "Default profile. Worlds use it unless their file says otherwise.",
                "A world file only needs the settings that differ from its profile."));
        // Bukkit renders a null comment line as a blank line
        String prevTop = null, prevGroup = null;
        for (Setting s : Settings.ALL) {
            if (Settings.WORLD_ONLY.contains(s.key())) continue;
            y.set(s.key(), s.def());
            y.setComments(s.key(), describe(s));
            String[] parts = s.key().split("\\.");
            String top = parts[0];
            String group = parts.length > 2 ? top + "." + parts[1] : null;
            if (!top.equals(prevTop)) {
                y.setComments(top, prevTop == null ? List.of(TITLES.get(top)) : Arrays.asList(null, TITLES.get(top)));
            } else if (group != null && !group.equals(prevGroup)) {
                y.setComments(group, Arrays.asList((String) null));
            }
            prevTop = top;
            prevGroup = group;
        }
        return y.saveToString();
    }

    /** The description, then on its own line what the setting accepts: the options of an enum, or the range of a number. */
    static List<String> describe(Setting s) {
        String accepts = "";
        if (!s.options().isEmpty()) {
            accepts = String.join(", ", s.options());
        } else if (s.min() != null && s.max() != null) {
            accepts = s.min() + " to " + s.max();
        } else if (s.min() != null) {
            accepts = s.min() + " or more";
        }
        return accepts.isEmpty() ? List.of(s.description()) : List.of(s.description(), "Accepted values: " + accepts);
    }
}
