package org.callv2.daynightpvp.command;

import org.callv2.daynightpvp.ranking.Period;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

/** Reads the arguments of /dnp top and /dnp ranking (everything after the subcommand). */
final class RankingArgs {

    sealed interface Parsed permits Top, Stats, Reset, Remove, Restore, Usage {
    }

    /** @param worldOrNull null for every world */
    record Top(Period period, String worldOrNull) implements Parsed {
    }

    record Stats(String player) implements Parsed {
    }

    record Reset(Period period, String worldOrNull, boolean confirmed) implements Parsed {
    }

    record Remove(String player, boolean confirmed) implements Parsed {
    }

    record Restore(String player) implements Parsed {
    }

    /** Which command the usage message explains: all of ranking, one of its subcommands, or top. */
    enum Topic { OVERVIEW, RESET, REMOVE, RESTORE, TOP }

    record Usage(Topic topic) implements Parsed {
    }

    private static final String CONFIRM = "confirm";

    private RankingArgs() {
    }

    /**
     * The period and the world, in either order (week is the default), or a single player.
     * A lone word that is neither a period nor a world is read as a player name.
     */
    static Parsed top(String[] args, Predicate<String> isWorld) {
        if (args.length == 1 && Period.parse(args[0]).isEmpty() && !isWorld.test(args[0])
                && !args[0].equalsIgnoreCase(CONFIRM)) {
            return new Stats(args[0]);
        }
        Period period = null;
        String world = null;
        for (String a : args) {
            if (a.equalsIgnoreCase(CONFIRM)) return new Usage(Topic.TOP);
            Optional<Period> p = Period.parse(a);
            if (p.isPresent() && period == null) period = p.get();
            else if (world == null && p.isEmpty()) world = a;
            else return new Usage(Topic.TOP);
        }
        return new Top(period == null ? Period.WEEK : period, world);
    }

    static Parsed ranking(String[] args) {
        if (args.length == 0) return new Usage(Topic.OVERVIEW);
        String[] rest = Arrays.copyOfRange(args, 1, args.length);
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reset" -> reset(rest);
            case "remove" -> remove(rest);
            case "restore" -> rest.length == 1 && !rest[0].equalsIgnoreCase(CONFIRM) ? new Restore(rest[0]) : new Usage(Topic.RESTORE);
            default -> new Usage(Topic.OVERVIEW);
        };
    }

    /** The command that runs the reset for real, as a player would type it. */
    static String confirmCommand(Reset reset) {
        String world = reset.worldOrNull() == null ? "" : " " + reset.worldOrNull();
        return "/dnp ranking reset " + reset.period().word() + world + " " + CONFIRM;
    }

    static String confirmCommand(Remove remove) {
        return "/dnp ranking remove " + remove.player() + " " + CONFIRM;
    }

    private static Parsed reset(String[] rest) {
        Optional<Period> period = rest.length == 0 ? Optional.empty() : Period.parse(rest[0]);
        if (period.isEmpty()) return new Usage(Topic.RESET);
        String world = null;
        boolean confirmed = false;
        for (int i = 1; i < rest.length; i++) {
            boolean last = i == rest.length - 1;
            if (rest[i].equalsIgnoreCase(CONFIRM)) {
                if (!last) return new Usage(Topic.RESET);
                confirmed = true;
            } else if (world == null) {
                world = rest[i];
            } else {
                return new Usage(Topic.RESET);
            }
        }
        return new Reset(period.get(), world, confirmed);
    }

    private static Parsed remove(String[] rest) {
        if (rest.length == 0 || rest.length > 2 || rest[0].equalsIgnoreCase(CONFIRM)) return new Usage(Topic.REMOVE);
        if (rest.length == 1) return new Remove(rest[0], false);
        return rest[1].equalsIgnoreCase(CONFIRM) ? new Remove(rest[0], true) : new Usage(Topic.REMOVE);
    }
}
