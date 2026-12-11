package org.callv2.daynightpvp.update;

/** Just enough semantic versioning to tell whether a Modrinth version is newer than ours. */
public final class Semver {

    private Semver() {
    }

    /** True only when {@code remote} parses and is strictly greater than {@code local}; anything unparseable is not newer. */
    public static boolean isNewer(String remote, String local) {
        try {
            return compare(remote, local) > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    static int compare(String a, String b) {
        String[] x = split(a), y = split(b);
        String[] cx = x[0].split("\\."), cy = y[0].split("\\.");
        for (int i = 0; i < Math.max(cx.length, cy.length); i++) {
            int c = Integer.compare(i < cx.length ? Integer.parseInt(cx[i]) : 0, i < cy.length ? Integer.parseInt(cy[i]) : 0);
            if (c != 0) return c;
        }
        if (x[1].isEmpty() || y[1].isEmpty()) return Boolean.compare(x[1].isEmpty(), y[1].isEmpty()); // a release beats its pre-releases
        String[] px = x[1].split("\\."), py = y[1].split("\\.");
        for (int i = 0; i < Math.min(px.length, py.length); i++) {
            boolean nx = px[i].chars().allMatch(Character::isDigit), ny = py[i].chars().allMatch(Character::isDigit);
            int c = nx && ny ? Long.compare(Long.parseLong(px[i]), Long.parseLong(py[i]))
                    : nx != ny ? (nx ? -1 : 1) : px[i].compareTo(py[i]);
            if (c != 0) return c;
        }
        return Integer.compare(px.length, py.length);
    }

    /** {core, prerelease}; a leading "v" and build metadata ("+...") are dropped. */
    private static String[] split(String v) {
        String s = v.strip();
        if (s.startsWith("v")) s = s.substring(1);
        int plus = s.indexOf('+');
        if (plus >= 0) s = s.substring(0, plus);
        int dash = s.indexOf('-');
        return dash < 0 ? new String[]{s, ""} : new String[]{s.substring(0, dash), s.substring(dash + 1)};
    }
}
