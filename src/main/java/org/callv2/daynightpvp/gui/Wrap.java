package org.callv2.daynightpvp.gui;

import java.util.ArrayList;
import java.util.List;

/** Word wrap for colored lore text; continuation lines repeat the codes active where the previous line ended. */
public final class Wrap {

    private static final char SECTION = '§';
    private static final int HEX_CODE_LENGTH = 14;

    private Wrap() {
    }

    public static List<String> lines(String text, int width) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        String active = "";
        int used = 0;
        boolean empty = true;
        for (String word : text.split(" ")) {
            if (word.isEmpty()) continue;
            int w = visibleWidth(word);
            if (!empty && used + 1 + w > width) {
                out.add(line.toString());
                line = new StringBuilder(active);
                used = 0;
                empty = true;
            }
            if (!empty) {
                line.append(' ');
                used++;
            }
            line.append(word);
            used += w;
            empty = false;
            active = activeAfter(active, word);
        }
        if (!empty) out.add(line.toString());
        return out;
    }

    private static int visibleWidth(String s) {
        int width = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == SECTION) i++;
            else width++;
        }
        return width;
    }

    private static String activeAfter(String active, String s) {
        StringBuilder a = new StringBuilder(active);
        int i = 0;
        while (i + 1 < s.length()) {
            if (s.charAt(i) != SECTION) {
                i++;
                continue;
            }
            char c = Character.toLowerCase(s.charAt(i + 1));
            if (c == 'r') {
                a.setLength(0);
                i += 2;
            } else if (c == 'x') {
                // Hex color: §x plus six §d pairs; like any color it resets the formats.
                int end = Math.min(s.length(), i + HEX_CODE_LENGTH);
                a.setLength(0);
                a.append(s, i, end);
                i = end;
            } else {
                boolean format = c >= 'k' && c <= 'o';
                boolean color = Character.digit(c, 16) >= 0;
                if (color) a.setLength(0);
                if (format || color) a.append(SECTION).append(c);
                i += 2;
            }
        }
        return a.toString();
    }
}
