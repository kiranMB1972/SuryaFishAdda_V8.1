package com.webnine.suryafishadda.v9.db;

import com.webnine.suryafishadda.tools.AivenUrlRules;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * V9.0 - picks the database at every start, in this order:
 *   1. Aiven MySQL (cloud)     - when its address and login are set AND it really answers;
 *   2. MySQL on this PC        - schema suryafishadda, when MYSQL_LOCAL_PASSWORD (or MYSQL_LOCAL_USER) is set and it answers;
 *   3. the built-in H2 file    - always works, needs nothing.
 * So a new Aiven login only has to be entered: the next Run_All.bat uses the cloud, and goes back to this PC when the cloud is gone.
 * On Render the choice never falls back: a database inside the container is wiped at every restart, orders would be lost silently.
 */
public final class DbChooser {
    public static final String LOCAL_URL = "jdbc:mysql://localhost:3306/suryafishadda?createDatabaseIfNotExist=true&sslMode=PREFERRED&allowPublicKeyRetrieval=true";

    /** Everything the choice depends on (tests give their own). */
    public record Settings(String aivenUrl, String aivenUser, String aivenPassword, String aivenPort, String aivenDb, boolean forceOffline,
                           String localMode, String localUrl, String localUser, String localPassword, String offlineUrl, boolean hosted) { }

    /** Tries a login: null = fine, otherwise a short reason. */
    public interface Probe { String problem(String url, String user, String password); }

    public static DbTarget choose(Settings s, Probe probe) {
        String why = "Aiven is not configured";
        if (s.forceOffline()) why = "offline was chosen at the start";
        else if (notBlank(s.aivenUrl())) {
            AivenUrlRules.Result r = AivenUrlRules.normalize(s.aivenUrl(), s.aivenPort(), s.aivenDb());
            if (r.ok()) {
                if (s.hosted()) return new DbTarget(DbTarget.AIVEN, r.url(), s.aivenUser(), s.aivenPassword(), "cloud database");
                String p = probe.problem(r.url(), s.aivenUser(), s.aivenPassword());
                if (p == null) return new DbTarget(DbTarget.AIVEN, r.url(), s.aivenUser(), s.aivenPassword(), "cloud database answers");
                why = "Aiven does not answer: " + p;
            } else why = "Aiven address cannot be used: " + r.problem();
        }
        if (localWanted(s)) {
            String url = notBlank(s.localUrl()) ? s.localUrl().trim() : LOCAL_URL;
            String user = notBlank(s.localUser()) ? s.localUser().trim() : "root";
            String p = probe.problem(url, user, s.localPassword());
            if (p == null) return new DbTarget(DbTarget.LOCAL_MYSQL, url, user, s.localPassword(), why);
            why += "; MySQL on this PC does not answer: " + p;
        }
        return new DbTarget(DbTarget.OFFLINE, s.offlineUrl(), "sa", "", why);
    }

    /** The local MySQL is used only when its login was given (Run_All.bat asks once); "off" switches it off. */
    public static boolean localWanted(Settings s) {
        return !"off".equalsIgnoreCase(String.valueOf(s.localMode()).trim()) && !s.hosted() && (notBlank(s.localPassword()) || notBlank(s.localUser()));
    }

    /** A real login, at most about 8 seconds. */
    public static String login(String url, String user, String password) {
        Properties p = new Properties();
        p.setProperty("user", user == null ? "" : user);
        p.setProperty("password", password == null ? "" : password);
        p.setProperty("connectTimeout", "6000");
        p.setProperty("socketTimeout", "8000");
        try (Connection c = DriverManager.getConnection(url, p)) { return c.isValid(5) ? null : "no answer"; }
        catch (SQLException e) { return shortReason(e); }
    }

    static String shortReason(SQLException e) {
        String m = String.valueOf(e.getMessage()).replaceAll("\\s+", " ");
        String st = String.valueOf(e.getSQLState());
        if (st.startsWith("28") || m.contains("Access denied")) return "wrong user name or password";
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) t = t.getCause();
        if (t instanceof java.net.UnknownHostException) return "host name not found (service deleted / expired, or no internet)";
        if (t instanceof java.net.ConnectException) return "not running or not reachable";
        return m.length() > 90 ? m.substring(0, 90) + "..." : m;
    }

    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }
    private DbChooser() { }
}
