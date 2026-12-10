package org.callv2.daynightpvp.config;

import java.util.Collection;
import java.util.regex.Pattern;

/** Validates the name of a new profile or rank: it becomes a file name and a permission suffix. */
public final class NameRules {

    public enum Result { OK, INVALID, TAKEN }

    private static final Pattern SLUG = Pattern.compile("[a-z0-9_-]{1,32}");

    private NameRules() {
    }

    public static Result check(String name, Collection<String> existing) {
        if (name == null || !SLUG.matcher(name).matches()) return Result.INVALID;
        return existing.stream().anyMatch(name::equalsIgnoreCase) ? Result.TAKEN : Result.OK;
    }
}
