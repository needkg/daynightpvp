package org.callv2.daynightpvp;

import org.callv2.daynightpvp.lang.Colors;

import java.util.ArrayList;
import java.util.List;

/** The logo printed on the console when the plugin starts. Plain ASCII, so no console code page can garble it. */
public final class Banner {

    // one string per row; the letters share a width so a color change always lands between them
    private static final String[] D = {" ____  ", "|  _ \\ ", "| | | |", "| |_| |", "|____/ "};
    private static final String[] N = {" _   _ ", "| \\ | |", "|  \\| |", "| |\\  |", "|_| \\_|"};
    private static final String[] P = {" ____  ", "|  _ \\ ", "| |_) |", "|  __/ ", "|_|    "};
    private static final String INDENT = "   ";

    private Banner() {
    }

    /**
     * @param authors the plugin authors, in the order plugin.yml lists them
     * @param platform what the plugin runs on, for example {@code Paper 26.1.2}
     * @return the lines to print, with '&' color codes already converted
     */
    public static List<String> lines(String version, List<String> authors, String platform, String java) {
        List<String> out = new ArrayList<>();
        out.add("");
        // sun yellow, then dusk blue, then night teal: the name reads from day to night
        for (int row = 0; row < D.length; row++) {
            out.add(color(INDENT + "&e" + D[row] + "&9" + N[row] + "&3" + P[row]));
        }
        out.add("");
        out.add(color(INDENT + "&3DayNightPvP &8v" + version));
        if (!authors.isEmpty()) out.add(color(INDENT + "&8by &3" + String.join("&8, &3", authors)));
        out.add(color(INDENT + "&8Running on &7" + platform + " &8with &7Java " + java));
        out.add("");
        return out;
    }

    private static String color(String text) {
        return Colors.colorize(text);
    }
}
