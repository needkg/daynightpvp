package org.callv2.daynightpvp.time;

import org.callv2.daynightpvp.api.PvpPhase;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Day/night arithmetic and follow-world resolution, with no Bukkit state. */
public final class PhaseMath {

    public static final int DAY_TICKS = 24000;

    private PhaseMath() {
    }

    public static PvpPhase phase(long time, int dayEnd) {
        return Math.floorMod(time, (long) DAY_TICKS) < dayEnd ? PvpPhase.DAY : PvpPhase.NIGHT;
    }

    /** World ticks until the phase flips; the night ends at tick 24000, i.e. the next 0. */
    public static long ticksToBoundary(long time, int dayEnd) {
        long t = Math.floorMod(time, (long) DAY_TICKS);
        return t < dayEnd ? dayEnd - t : DAY_TICKS - t;
    }

    /** World ticks until the next sunrise; the world day starts at 0, so the night ends at the next multiple of 24000. */
    public static long ticksToDawn(long time) {
        return DAY_TICKS - Math.floorMod(time, (long) DAY_TICKS);
    }

    /** World ticks gained per server tick to cover {@code ticksLeft} in {@code seconds} real seconds. */
    public static double animationRate(long ticksLeft, int seconds) {
        return ticksLeft / (seconds * 20.0);
    }

    /** What the clock does in one server tick: whole ticks to add now, and the fraction to carry over. */
    public record Step(long advance, double carry) {
    }

    /**
     * Never advances more than {@code cap}, so a fast-forward lands exactly on the sunrise; what the cap cut off is
     * dropped rather than carried into the normal clock. Use {@code Long.MAX_VALUE} for no cap.
     */
    public static Step clockStep(double carry, double rate, long cap) {
        double total = carry + rate;
        long whole = (long) total;
        long advance = Math.min(whole, cap);
        return new Step(advance, advance < whole ? 0.0 : total - whole);
    }

    /** How far into its phase the clock is, 0.0 to 1.0. */
    public static double progress(long time, int dayEnd) {
        long t = Math.floorMod(time, (long) DAY_TICKS);
        return t < dayEnd ? (double) t / dayEnd : (double) (t - dayEnd) / (DAY_TICKS - dayEnd);
    }

    /** World ticks the clock advances per server tick; 0 means paused. */
    public static double rate(PvpPhase phase, int dayEnd, boolean custom, int daySeconds, int nightSeconds, boolean advancing) {
        if (custom) {
            return phase == PvpPhase.DAY ? dayEnd / (daySeconds * 20.0) : (DAY_TICKS - dayEnd) / (nightSeconds * 20.0);
        }
        return advancing ? 1 : 0;
    }

    /**
     * Whether a clock moved {@code delta} ticks (mod 24000) over {@code elapsed} server ticks by itself, given the
     * slowest and fastest rate it can run at. Anything outside that window is a jump (/time, sleeping).
     */
    public static boolean isNatural(long delta, long elapsed, double minRate, double maxRate) {
        // shortcut: when the clock can wrap the whole day within one check we cannot tell, so assume natural
        if (elapsed * maxRate >= DAY_TICKS) return true;
        return delta >= elapsed * minRate - 2 && delta <= elapsed * maxRate + 2;
    }

    /** Whether PvP is allowed for a world in {@code phase}. */
    public static boolean allowed(PvpMode mode, PvpPhase phase) {
        return switch (mode) {
            case ALWAYS -> true;
            case NEVER -> false;
            case CYCLE -> phase == PvpPhase.NIGHT;
        };
    }

    /**
     * Maps each loaded managed world to the world whose clock it uses (itself, or the end of its follow-world
     * chain). A world missing from the result is "static": no clock to read, so its mode alone decides PvP.
     *
     * @param follow every managed world to its {@code pvp.follow-world} ("" = none)
     * @param clock  every loaded world to whether it has a clock; worlds absent here are not loaded
     */
    public static Map<String, String> resolveLeaders(Map<String, String> follow, Map<String, Boolean> clock, List<String> warnings) {
        Map<String, String> leaders = new HashMap<>();
        for (String world : follow.keySet()) {
            if (!clock.containsKey(world)) continue;
            Set<String> seen = new HashSet<>();
            String cur = world;
            String problem = null;
            boolean waiting = false;
            while (true) {
                seen.add(cur);
                String next = follow.get(cur);
                if (next.isEmpty()) {
                    if (clock.get(cur)) leaders.put(world, cur);
                    else problem = "'" + cur + "' has no clock (set pvp.follow-world to a world that does)";
                    break;
                }
                if (!follow.containsKey(next)) problem = "'" + next + "' is not a managed world";
                else if (!clock.containsKey(next)) waiting = true; // loads later, resolved on its WorldLoadEvent
                else if (seen.contains(next)) problem = "follow-world forms a loop through '" + next + "'";
                if (problem != null || waiting) break;
                cur = next;
            }
            if (problem != null) {
                warnings.add("World '" + world + "': " + problem + "; its PvP mode applies without a day/night cycle.");
            }
        }
        return leaders;
    }
}
