package org.callv2.daynightpvp.lang;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converts between the config color syntax ('&' codes and '&#rrggbb') and Minecraft's section-sign codes. */
public final class Colors {

    private static final Pattern HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern CODE = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Pattern LEGACY_HEX = Pattern.compile("§x(§[0-9a-fA-F]){6}");

    private Colors() {
    }

    public static String colorize(String text) {
        Matcher m = HEX.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            StringBuilder rep = new StringBuilder("§x");
            for (char c : m.group(1).toCharArray()) rep.append('§').append(c);
            m.appendReplacement(sb, Matcher.quoteReplacement(rep.toString()));
        }
        m.appendTail(sb);
        return CODE.matcher(sb).replaceAll("§$1");
    }

    /** 1.x lang files used '§'; 2.0 files use '&' and '&#rrggbb'. */
    public static String fromLegacy(String text) {
        Matcher m = LEGACY_HEX.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement("&#" + m.group().replace("§x", "").replace("§", "")));
        }
        m.appendTail(sb);
        return sb.toString().replace('§', '&');
    }
}
