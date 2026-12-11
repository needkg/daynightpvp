package org.callv2.daynightpvp.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** The database and ranking blocks of config.yml. Reading never throws: a bad value warns and uses its default. */
public record RankingConfig(boolean enabled, ZoneId timezone, int retentionWeeks, Db db) {

    /** The password is left out of toString so it can never reach a log by accident. */
    public record Db(String type, String host, int port, String name, String user, String password,
                     String tablePrefix) {
        @Override
        public String toString() {
            return "Db[type=" + type + ", host=" + host + ", port=" + port + ", name=" + name + "]";
        }
    }

    private static final List<String> TYPES = List.of("sqlite", "mysql", "mariadb");
    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9._-]{1,255}");
    private static final Pattern DB_NAME = Pattern.compile("[A-Za-z0-9_$-]{1,64}");
    // the prefix goes into SQL text, so it can only hold characters that are harmless there
    private static final Pattern PREFIX = Pattern.compile("[A-Za-z0-9_]{0,32}");

    public static RankingConfig defaults() {
        return new RankingConfig(true, ZoneId.of("UTC"), 12,
                new Db("sqlite", "localhost", 3306, "daynightpvp", "root", "", "dnp_"));
    }

    public static RankingConfig read(YamlConfiguration y, List<String> warnings) {
        RankingConfig d = defaults();
        Db dd = d.db();
        boolean enabled = d.enabled();
        if (y.isBoolean("ranking.enabled")) enabled = y.getBoolean("ranking.enabled");
        else if (y.contains("ranking.enabled")) warn(warnings, "ranking.enabled", "must be true or false", "false");

        ZoneId zone = d.timezone();
        if (y.contains("ranking.timezone")) {
            try {
                zone = ZoneId.of(y.getString("ranking.timezone", "UTC"));
            } catch (DateTimeException e) {
                warn(warnings, "ranking.timezone", "must be a time zone name such as UTC or America/Sao_Paulo", "UTC");
            }
        }
        int weeks = whole(y, "ranking.retention-weeks", 1, 520, d.retentionWeeks(), warnings);

        String type = dd.type();
        if (y.contains("database.type")) {
            String t = y.getString("database.type", "").toLowerCase(Locale.ROOT);
            if (TYPES.contains(t)) type = t;
            else warn(warnings, "database.type", "must be sqlite, mysql or mariadb", "sqlite");
        }
        String host = text(y, "database.host", dd.host(), warnings, "must be a host name or address", s -> HOST.matcher(s).matches());
        int port = whole(y, "database.port", 1, 65535, dd.port(), warnings);
        String name = text(y, "database.name", dd.name(), warnings, "must use only letters, digits, '_', '$' and '-'", s -> DB_NAME.matcher(s).matches());
        String user = text(y, "database.user", dd.user(), warnings, "must not be empty", s -> !s.isBlank());
        // any text is a valid password, and it is never repeated in a warning
        String password = y.contains("database.password") ? String.valueOf(y.get("database.password")) : dd.password();
        String prefix = text(y, "database.table-prefix", dd.tablePrefix(), warnings, "must use only letters, digits and '_', up to 32 characters",
                s -> PREFIX.matcher(s).matches());
        return new RankingConfig(enabled, zone, weeks, new Db(type, host, port, name, user, password, prefix));
    }

    private static int whole(YamlConfiguration y, String key, int min, int max, int def, List<String> warnings) {
        if (!y.contains(key)) return def;
        if (y.isInt(key) && y.getInt(key) >= min && y.getInt(key) <= max) return y.getInt(key);
        warn(warnings, key, "must be a whole number from " + min + " to " + max, String.valueOf(def));
        return def;
    }

    private static String text(YamlConfiguration y, String key, String def, List<String> warnings, String rule,
                               java.util.function.Predicate<String> valid) {
        if (!y.contains(key)) return def;
        Object raw = y.get(key);
        String s = raw instanceof String str ? str : null;
        if (s != null && valid.test(s)) return s;
        warn(warnings, key, rule, def);
        return def;
    }

    private static void warn(List<String> warnings, String key, String rule, String def) {
        warnings.add("config.yml: " + key + " " + rule + " (using " + def + ")");
    }
}
