package org.callv2.daynightpvp.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.util.List;

/** The text of profiles/default.yml, generated from {@link Settings} so the file can never drift from the schema. */
public final class ProfileTemplate {

    private ProfileTemplate() {
    }

    public static String render() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of(
                "Default profile. Worlds use it unless their file says otherwise.",
                "A world file only needs the settings that differ from its profile."));
        for (Setting s : Settings.ALL) {
            y.set(s.key(), s.def());
            y.setComments(s.key(), List.of(describe(s)));
        }
        return y.saveToString();
    }

    /** The description plus what the setting accepts: the options of an enum, or the range of a number. */
    static String describe(Setting s) {
        String accepts = "";
        if (!s.options().isEmpty()) {
            accepts = String.join(" | ", s.options());
        } else if (s.min() != null && s.max() != null) {
            accepts = s.min() + " to " + s.max();
        } else if (s.min() != null) {
            accepts = s.min() + " or more";
        }
        return accepts.isEmpty() ? s.description() : s.description() + " (" + accepts + ")";
    }
}
