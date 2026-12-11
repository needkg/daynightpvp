package org.callv2.daynightpvp.config;

import java.util.Collection;
import java.util.regex.Pattern;

/** Validates the name of a new profile or tier: it becomes a file name and a permission suffix. */
public final class NameRules {

    public enum Result { OK, INVALID, TAKEN }

    /** The characters a profile or tier name may hold; a tier file found on disk is checked against this without the length limit. */
    static final String SLUG_CHARS = "[a-z0-9_-]";
    private static final Pattern SLUG = Pattern.compile(SLUG_CHARS + "{1,32}");

    private NameRules() {
    }

    public static Result check(String name, Collection<String> existing) {
        if (name == null || !SLUG.matcher(name).matches()) return Result.INVALID;
        return existing.stream().anyMatch(name::equalsIgnoreCase) ? Result.TAKEN : Result.OK;
    }
}
