package org.callv2.daynightpvp.ranking;

import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Where the ranking lives. Every call blocks on the database, so none of them belongs on the main thread. */
public interface RankingStore extends AutoCloseable {

    /** Adds the amounts to each row, creating missing ones, and refreshes the player names. All or nothing. */
    void apply(List<Delta> deltas) throws SQLException;

    /** @param worldOrNull a world, or null to add up every world; excluded players never appear */
    List<Row> top(String period, String worldOrNull, int limit) throws SQLException;

    /** Kills (index 0) and deaths (index 1) of the players that have any, in one world or added up over all of them. */
    Map<UUID, int[]> totals(String period, String worldOrNull, Collection<UUID> uuids) throws SQLException;

    /** All-time kills and deaths per world. */
    List<WorldStats> statsByWorld(UUID uuid) throws SQLException;

    Set<UUID> excluded() throws SQLException;

    void setExcluded(UUID uuid, boolean excluded) throws SQLException;

    void removeStats(UUID uuid) throws SQLException;

    /**
     * @param period {@link WeekKey#ALL} for every period, otherwise one week
     * @param worldOrNull limits the deletion to one world
     * @return rows deleted
     */
    int reset(String period, String worldOrNull) throws SQLException;

    /** Deletes the weekly rows older than the given week; the all-time rows stay. */
    void pruneWeeksBefore(String oldestKeptWeek) throws SQLException;

    /** The most recently seen player with that name, ignoring case. */
    Optional<UUID> findByName(String name) throws SQLException;

    @Override
    void close() throws SQLException;
}
