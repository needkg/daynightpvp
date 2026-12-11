package org.callv2.daynightpvp.ranking;

import org.callv2.daynightpvp.config.RankingConfig;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** SQLite, MySQL or MariaDB behind {@link RankingStore}: one connection, every call serialized. */
public final class JdbcRankingStore implements RankingStore {

    private static final int TIMEOUT_SECONDS = 5;
    private static final String SCHEMA_VERSION = "2";
    private static final int MYSQL_DUPLICATE_KEY_NAME = 1061;

    private enum Dialect { SQLITE, MYSQL }

    private final Connection connection;
    private final Dialect dialect;
    private final String stats, players, meta;

    private JdbcRankingStore(Connection connection, Dialect dialect, String prefix) {
        this.connection = connection;
        this.dialect = dialect;
        // the prefix was validated when the config was read: letters, digits and '_' only
        this.stats = prefix + "stats";
        this.players = prefix + "players";
        this.meta = prefix + "meta";
    }

    /** Fixed on purpose: it keeps the file inside the plugin folder, so no setting can point it elsewhere. */
    static final String SQLITE_FILE = "data/dnp.db";

    public static JdbcRankingStore open(RankingConfig.Db db, File dataFolder) throws SQLException {
        Dialect dialect = db.type().equals("sqlite") ? Dialect.SQLITE : Dialect.MYSQL;
        Connection c;
        if (dialect == Dialect.SQLITE) {
            File file = new File(dataFolder, SQLITE_FILE);
            File parent = file.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new SQLException("cannot create the folder " + parent);
            }
            c = connect("org.sqlite.JDBC", "jdbc:sqlite:" + file.getPath().replace('\\', '/'), null, null);
        } else {
            String url = "jdbc:mysql://" + db.host() + ":" + db.port() + "/" + db.name() + "?connectTimeout=5000&socketTimeout=15000";
            c = connect("com.mysql.cj.jdbc.Driver", url, db.user(), db.password());
        }
        JdbcRankingStore store = new JdbcRankingStore(c, dialect, db.tablePrefix());
        try {
            store.createSchema();
        } catch (SQLException e) {
            c.close();
            throw e;
        }
        return store;
    }

    private static Connection connect(String driver, String url, String user, String password) throws SQLException {
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new SQLException("the database driver " + driver + " is not available on this server", e);
        }
        return user == null ? DriverManager.getConnection(url) : DriverManager.getConnection(url, user, password);
    }

    private void createSchema() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.setQueryTimeout(TIMEOUT_SECONDS);
            st.executeUpdate("CREATE TABLE IF NOT EXISTS " + meta + " (k VARCHAR(64) NOT NULL PRIMARY KEY, v VARCHAR(255) NOT NULL)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS " + players + " (uuid VARCHAR(36) NOT NULL PRIMARY KEY, "
                    + "name VARCHAR(64) NOT NULL, last_seen BIGINT NOT NULL, excluded INT NOT NULL DEFAULT 0)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS " + stats + " (uuid VARCHAR(36) NOT NULL, world VARCHAR(128) NOT NULL, "
                    + "period VARCHAR(16) NOT NULL, kills INT NOT NULL DEFAULT 0, deaths INT NOT NULL DEFAULT 0, "
                    + "PRIMARY KEY (uuid, world, period))");
        }
        String found = schemaVersion();
        if (SCHEMA_VERSION.equals(found)) return;
        // version 2 added the period index; a new database and a version 1 database both need it
        addPeriodIndex();
        try (PreparedStatement ps = prepare(found == null
                ? "INSERT INTO " + meta + " (v, k) VALUES (?, 'schema_version')"
                : "UPDATE " + meta + " SET v = ? WHERE k = 'schema_version'")) {
            ps.setString(1, SCHEMA_VERSION);
            ps.executeUpdate();
        }
    }

    private String schemaVersion() throws SQLException {
        try (PreparedStatement ps = prepare("SELECT v FROM " + meta + " WHERE k = 'schema_version'");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    /** The leaderboard queries filter by period (and world), which the primary key cannot serve. */
    private void addPeriodIndex() throws SQLException {
        String name = stats + "_period_world";
        try (Statement st = connection.createStatement()) {
            st.setQueryTimeout(TIMEOUT_SECONDS);
            if (dialect == Dialect.SQLITE) {
                st.executeUpdate("CREATE INDEX IF NOT EXISTS " + name + " ON " + stats + " (period, world)");
                return;
            }
            try {
                // MySQL has no IF NOT EXISTS for indexes; another server sharing the database may have added it already
                st.executeUpdate("CREATE INDEX " + name + " ON " + stats + " (period, world)");
            } catch (SQLException e) {
                if (e.getErrorCode() != MYSQL_DUPLICATE_KEY_NAME) throw e;
            }
        }
    }

    @Override
    public synchronized void apply(List<Delta> deltas) throws SQLException {
        if (deltas.isEmpty()) return;
        String addStats = dialect == Dialect.SQLITE
                ? "INSERT INTO " + stats + " (uuid, world, period, kills, deaths) VALUES (?, ?, ?, ?, ?) "
                + "ON CONFLICT(uuid, world, period) DO UPDATE SET kills = kills + excluded.kills, deaths = deaths + excluded.deaths"
                : "INSERT INTO " + stats + " (uuid, world, period, kills, deaths) VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE kills = kills + VALUES(kills), deaths = deaths + VALUES(deaths)";
        String setName = dialect == Dialect.SQLITE
                ? "INSERT INTO " + players + " (uuid, name, last_seen) VALUES (?, ?, ?) "
                + "ON CONFLICT(uuid) DO UPDATE SET name = excluded.name, last_seen = excluded.last_seen"
                : "INSERT INTO " + players + " (uuid, name, last_seen) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE name = VALUES(name), last_seen = VALUES(last_seen)";
        Map<UUID, String> names = new LinkedHashMap<>();
        boolean auto = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (PreparedStatement ps = prepare(addStats)) {
            for (Delta d : deltas) {
                ps.setString(1, d.uuid().toString());
                ps.setString(2, d.world());
                ps.setString(3, d.period());
                ps.setInt(4, d.kills());
                ps.setInt(5, d.deaths());
                ps.addBatch();
                names.put(d.uuid(), d.name());
            }
            ps.executeBatch();
            try (PreparedStatement np = prepare(setName)) {
                long now = System.currentTimeMillis();
                for (Map.Entry<UUID, String> e : names.entrySet()) {
                    np.setString(1, e.getKey().toString());
                    np.setString(2, e.getValue());
                    np.setLong(3, now);
                    np.addBatch();
                }
                np.executeBatch();
            }
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(auto);
        }
    }

    @Override
    public synchronized List<Row> top(String period, String worldOrNull, int limit) throws SQLException {
        String sql = "SELECT p.uuid, p.name, SUM(s.kills) AS k, SUM(s.deaths) AS d FROM " + stats + " s JOIN " + players
                + " p ON p.uuid = s.uuid WHERE s.period = ?" + (worldOrNull == null ? "" : " AND s.world = ?")
                + " AND p.excluded = 0 GROUP BY p.uuid, p.name ORDER BY k DESC, d ASC, p.name ASC LIMIT ?";
        try (PreparedStatement ps = prepare(sql)) {
            int i = 1;
            ps.setString(i++, period);
            if (worldOrNull != null) ps.setString(i++, worldOrNull);
            ps.setInt(i, limit);
            List<Row> rows = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) rows.add(new Row(UUID.fromString(rs.getString(1)), rs.getString(2), rs.getInt(3), rs.getInt(4)));
            }
            return rows;
        }
    }

    @Override
    public synchronized Map<UUID, int[]> totals(String period, String worldOrNull, Collection<UUID> uuids) throws SQLException {
        Map<UUID, int[]> out = new HashMap<>();
        if (uuids.isEmpty()) return out;
        String marks = String.join(",", Collections.nCopies(uuids.size(), "?"));
        String sql = "SELECT uuid, SUM(kills), SUM(deaths) FROM " + stats + " WHERE period = ?" + (worldOrNull == null ? "" : " AND world = ?")
                + " AND uuid IN (" + marks + ") GROUP BY uuid";
        try (PreparedStatement ps = prepare(sql)) {
            int i = 1;
            ps.setString(i++, period);
            if (worldOrNull != null) ps.setString(i++, worldOrNull);
            for (UUID id : uuids) ps.setString(i++, id.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.put(UUID.fromString(rs.getString(1)), new int[]{rs.getInt(2), rs.getInt(3)});
            }
        }
        return out;
    }

    @Override
    public synchronized List<WorldStats> statsByWorld(UUID uuid) throws SQLException {
        try (PreparedStatement ps = prepare(
                "SELECT world, kills, deaths FROM " + stats + " WHERE uuid = ? AND period = 'ALL' ORDER BY world")) {
            ps.setString(1, uuid.toString());
            List<WorldStats> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new WorldStats(rs.getString(1), rs.getInt(2), rs.getInt(3)));
            }
            return out;
        }
    }

    @Override
    public synchronized Set<UUID> excluded() throws SQLException {
        Set<UUID> out = new HashSet<>();
        try (Statement st = connection.createStatement()) {
            st.setQueryTimeout(TIMEOUT_SECONDS);
            try (ResultSet rs = st.executeQuery("SELECT uuid FROM " + players + " WHERE excluded = 1")) {
                while (rs.next()) out.add(UUID.fromString(rs.getString(1)));
            }
        }
        return out;
    }

    @Override
    public synchronized void setExcluded(UUID uuid, boolean excluded) throws SQLException {
        try (PreparedStatement ps = prepare("UPDATE " + players + " SET excluded = ? WHERE uuid = ?")) {
            ps.setInt(1, excluded ? 1 : 0);
            ps.setString(2, uuid.toString());
            ps.executeUpdate();
        }
    }

    @Override
    public synchronized void removeStats(UUID uuid) throws SQLException {
        try (PreparedStatement ps = prepare("DELETE FROM " + stats + " WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            ps.executeUpdate();
        }
    }

    @Override
    public synchronized int reset(String period, String worldOrNull) throws SQLException {
        boolean onePeriod = !period.equals(WeekKey.ALL);
        String sql = "DELETE FROM " + stats + " WHERE 1 = 1" + (onePeriod ? " AND period = ?" : "")
                + (worldOrNull == null ? "" : " AND world = ?");
        try (PreparedStatement ps = prepare(sql)) {
            int i = 1;
            if (onePeriod) ps.setString(i++, period);
            if (worldOrNull != null) ps.setString(i, worldOrNull);
            return ps.executeUpdate();
        }
    }

    @Override
    public synchronized void pruneWeeksBefore(String oldestKeptWeek) throws SQLException {
        // week keys sort as text because the week number is zero-padded
        try (PreparedStatement ps = prepare("DELETE FROM " + stats + " WHERE period <> 'ALL' AND period < ?")) {
            ps.setString(1, oldestKeptWeek);
            ps.executeUpdate();
        }
    }

    @Override
    public synchronized Optional<UUID> findByName(String name) throws SQLException {
        try (PreparedStatement ps = prepare(
                "SELECT uuid FROM " + players + " WHERE LOWER(name) = LOWER(?) ORDER BY last_seen DESC LIMIT 1")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(UUID.fromString(rs.getString(1))) : Optional.empty();
            }
        }
    }

    @Override
    public synchronized void close() throws SQLException {
        connection.close();
    }

    private PreparedStatement prepare(String sql) throws SQLException {
        PreparedStatement ps = connection.prepareStatement(sql);
        try {
            ps.setQueryTimeout(TIMEOUT_SECONDS);
        } catch (SQLException e) {
            ps.close();
            throw e;
        }
        return ps;
    }
}
