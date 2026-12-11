package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.ConfigStore;

import java.util.List;

/** Whether a profile may be deleted right now; no Bukkit, so the rules are tested directly. */
final class ProfileDelete {

    enum Verdict { OK, DEFAULT, IN_USE, FILE_GONE }

    private ProfileDelete() {
    }

    /** {@code usedBy} are the worlds using the profile now; {@code fileExists} says whether its file is still on disk. */
    static Verdict check(String profile, List<String> usedBy, boolean fileExists) {
        if (profile.equals(ConfigStore.DEFAULT_PROFILE)) return Verdict.DEFAULT;
        if (!usedBy.isEmpty()) return Verdict.IN_USE;
        return fileExists ? Verdict.OK : Verdict.FILE_GONE;
    }
}
