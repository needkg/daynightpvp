package org.callv2.daynightpvp.gui;

import java.util.List;

public final class Options {

    private Options() {
    }

    /** Next option, wrapping around; an unknown current value starts at the first option. */
    public static String next(List<String> options, String current) {
        return options.get((options.indexOf(current) + 1) % options.size());
    }
}
