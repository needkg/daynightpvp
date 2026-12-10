package org.callv2.daynightpvp.lang;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converts the config color syntax ('&' codes and '&#rrggbb') to Minecraft's section-sign codes. */
public final class Colors {

    private static final Pattern HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern CODE = Pattern.compile("&([0-9a-fk-orA-FK-OR])");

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
}
