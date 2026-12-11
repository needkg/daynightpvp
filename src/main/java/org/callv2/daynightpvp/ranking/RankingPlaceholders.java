package org.callv2.daynightpvp.ranking;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the leaderboard placeholders: top_week_1_name, stats_kills_week, and the same with _world:name at the end. */
public final class RankingPlaceholders {

    public enum Kind { TOP_NAME, TOP_KILLS, STATS_KILLS, STATS_DEATHS }

    /** @param position 1 to 10 for a top entry, 0 for a player's stats */
    public record Request(Kind kind, Period period, int position, String worldOrNull) {
    }

    private static final String WORLD_MARKER = "_world:";
    private static final Pattern TOP = Pattern.compile("top_(week|all)_(\\d{1,2})_(name|kills)");

    private RankingPlaceholders() {
    }

    /** Empty when the text is not a leaderboard placeholder, so other expansions can try it. */
    public static Optional<Request> parse(String params) {
        // PlaceholderAPI asks for every placeholder here first; answer the common non-ranking ones without a regex
        if (!params.startsWith("top_") && !params.startsWith("stats_")) return Optional.empty();
        String base = params;
        String world = null;
        // the world name comes last and may hold '_' or ':' itself, so everything after the first marker is the name
        int at = params.indexOf(WORLD_MARKER);
        if (at >= 0) {
            world = params.substring(at + WORLD_MARKER.length());
            base = params.substring(0, at);
            if (world.isEmpty()) return Optional.empty();
        }
        switch (base) {
            case "stats_kills":
                return Optional.of(new Request(Kind.STATS_KILLS, Period.ALL, 0, world));
            case "stats_deaths":
                return Optional.of(new Request(Kind.STATS_DEATHS, Period.ALL, 0, world));
            case "stats_kills_week":
                return Optional.of(new Request(Kind.STATS_KILLS, Period.WEEK, 0, world));
            default:
                break;
        }
        Matcher m = TOP.matcher(base);
        if (!m.matches()) return Optional.empty();
        int n = Integer.parseInt(m.group(2));
        if (n < 1 || n > RankingService.TOP_SIZE) return Optional.empty();
        return Optional.of(new Request(m.group(3).equals("name") ? Kind.TOP_NAME : Kind.TOP_KILLS, Period.parse(m.group(1)).orElseThrow(), n, world));
    }
}
