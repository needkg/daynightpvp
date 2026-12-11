package org.callv2.daynightpvp.sleep;

/** Who has to be asleep for the night to pass, with no Bukkit state. */
public final class SleepMath {

    private SleepMath() {
    }

    /** How many players must be asleep: the percentage of the eligible ones, rounded up. */
    public static int needed(int eligible, int percent) {
        return eligible <= 0 ? 0 : (eligible * percent + 99) / 100;
    }

    /** Someone has to be eligible and asleep, so a world with only spectators never passes the night. */
    public static boolean enough(int sleeping, int eligible, int percent) {
        return eligible > 0 && sleeping >= needed(eligible, percent);
    }
}
