package org.callv2.daynightpvp.command;

import java.util.Locale;

/** Reads the arguments of /dnp top, /dnp stats and /dnp ranking (everything after the subcommand). */
final class RankingArgs {

    sealed interface Parsed permits Top, Stats, Reset, Remove, Restore, Usage {
    }

    /** @param period week or all; @param worldOrNull null for every world */
    record Top(String period, String worldOrNull) implements Parsed {
    }

    record Stats(String player) implements Parsed {
    }

    record Reset(String period, String worldOrNull, boolean confirmed) implements Parsed {
    }

    record Remove(String player, boolean confirmed) implements Parsed {
    }

    record Restore(String player) implements Parsed {
    }

    record Usage() implements Parsed {
    }

    private static final String CONFIRM = "confirm";

    private RankingArgs() {
    }

    private static boolean isPeriod(String s) {
        return s.equalsIgnoreCase("week") || s.equalsIgnoreCase("all");
    }

    /** The period and the world, in either order; week is the default. */
    static Parsed top(String[] args) {
        String period = null, world = null;
        for (String a : args) {
            if (a.equalsIgnoreCase(CONFIRM)) return new Usage();
            if (isPeriod(a) && period == null) period = a.toLowerCase(Locale.ROOT);
            else if (world == null && !isPeriod(a)) world = a;
            else return new Usage();
        }
        return new Top(period == null ? "week" : period, world);
    }

    static Parsed stats(String[] args) {
        return args.length == 1 ? new Stats(args[0]) : new Usage();
    }

    static Parsed ranking(String[] args) {
        if (args.length == 0) return new Usage();
        String[] rest = java.util.Arrays.copyOfRange(args, 1, args.length);
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reset" -> reset(rest);
            case "remove" -> remove(rest);
            case "restore" -> rest.length == 1 && !rest[0].equalsIgnoreCase(CONFIRM) ? new Restore(rest[0]) : new Usage();
            default -> new Usage();
        };
    }

    private static Parsed reset(String[] rest) {
        if (rest.length == 0 || !isPeriod(rest[0])) return new Usage();
        String world = null;
        boolean confirmed = false;
        for (int i = 1; i < rest.length; i++) {
            boolean last = i == rest.length - 1;
            if (rest[i].equalsIgnoreCase(CONFIRM)) {
                if (!last) return new Usage();
                confirmed = true;
            } else if (world == null) {
                world = rest[i];
            } else {
                return new Usage();
            }
        }
        return new Reset(rest[0].toLowerCase(Locale.ROOT), world, confirmed);
    }

    private static Parsed remove(String[] rest) {
        if (rest.length == 0 || rest.length > 2 || rest[0].equalsIgnoreCase(CONFIRM)) return new Usage();
        if (rest.length == 1) return new Remove(rest[0], false);
        return rest[1].equalsIgnoreCase(CONFIRM) ? new Remove(rest[0], true) : new Usage();
    }
}
