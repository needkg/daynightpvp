package org.callv2.daynightpvp.command;

import org.callv2.daynightpvp.time.PvpOverrides.Mode;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;

/** Reads /dnp pvp &lt;world&gt; always|never|auto [duration]. */
final class PvpArgs {

    sealed interface Parsed permits Set, Clear, BadDuration, Usage {
    }

    /** @param forOrNull how long it lasts, or null for until it is removed */
    record Set(String world, Mode mode, Duration forOrNull) implements Parsed {
    }

    record Clear(String world) implements Parsed {
    }

    record BadDuration() implements Parsed {
    }

    /** What the message should explain: the whole command, or only the part that was missing or wrong. */
    enum Reason { OVERVIEW, NEEDS_STATE, AUTO_HAS_NO_TIME }

    /** @param worldOrNull the world that was typed, for the reasons that name it */
    record Usage(Reason reason, String worldOrNull) implements Parsed {
    }

    private PvpArgs() {
    }

    /** @param args the whole command line, starting with "pvp" */
    static Parsed parse(String[] args) {
        if (args.length < 2 || args.length > 4) return new Usage(Reason.OVERVIEW, null);
        String world = args[1];
        if (args.length == 2) return new Usage(Reason.NEEDS_STATE, world);
        String state = args[2].toLowerCase(Locale.ROOT);
        if (state.equals("auto")) return args.length == 3 ? new Clear(world) : new Usage(Reason.AUTO_HAS_NO_TIME, world);
        Mode mode = switch (state) {
            case "always" -> Mode.ALWAYS;
            case "never" -> Mode.NEVER;
            default -> null;
        };
        if (mode == null) return new Usage(Reason.NEEDS_STATE, world);
        if (args.length == 3) return new Set(world, mode, null);
        Optional<Duration> d = DurationParser.parse(args[3]);
        return d.isPresent() ? new Set(world, mode, d.get()) : new BadDuration();
    }
}
