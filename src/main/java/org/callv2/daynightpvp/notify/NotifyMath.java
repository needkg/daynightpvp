package org.callv2.daynightpvp.notify;

import java.time.Duration;
import java.util.List;
import java.util.OptionalInt;

/** Countdown and boss bar arithmetic, kept free of Bukkit. */
public final class NotifyMath {

    private NotifyMath() {
    }

    /**
     * The countdown mark to announce now: the one equal to the remaining whole seconds (rounded up) that is below
     * {@code lastAnnounced}, so each mark fires once per phase. Marks skipped by lag are not announced late.
     */
    public static OptionalInt countdownDue(Duration remaining, List<Integer> marks, int lastAnnounced) {
        long secs = ceilSeconds(remaining);
        for (int mark : marks) {
            if (mark == secs && mark < lastAnnounced) return OptionalInt.of(mark);
        }
        return OptionalInt.empty();
    }

    private static long ceilSeconds(Duration d) {
        return (d.toMillis() + 999) / 1000;
    }

    /** Phase notices say whether combat turns on or off, which is only true while combat follows the clock. */
    public static boolean announcesPhase(String effectiveMode) {
        return effectiveMode.equals("cycle");
    }

    public static int ticks(double seconds) {
        return (int) Math.round(seconds * 20);
    }

    /** {@code mm:ss}, or {@code h:mm:ss} from one hour up; rounds up so it never shows 00:00 before the change. */
    public static String clock(Duration remaining) {
        long secs = ceilSeconds(remaining);
        long h = secs / 3600;
        long m = secs / 60 % 60;
        long s = secs % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%02d:%02d", m, s);
    }
}
