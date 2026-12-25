package com.webnine.suryafishadda.v9.db;

import com.webnine.suryafishadda.config.FishAddaProperties;
import com.webnine.suryafishadda.v2.processlog.ProcessLog;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * V9.0 - first start on a NEW, EMPTY Aiven database: the orders, menu, logins and settings of the MySQL on this PC are copied up, once.
 * Nothing is copied when the cloud already holds a booking, a menu or a login (so token numbers never clash and nobody's data is overwritten).
 * All or nothing: one transaction. The data on this PC is only read. Runs before the DataSeeder.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CloudCopy implements ApplicationRunner {
    /** Parents before children (booking before booking_item). */
    static final List<String> TABLES = List.of("app_user", "menu_item", "daily_counter", "booking", "booking_item", "expense", "welcome_line",
            "app_setting", "booking_retest", "booking_contact", "whatsapp_contact", "whatsapp_usage");
    private final DbTarget target;
    private final DataSource ds;
    private final FishAddaProperties props;

    public CloudCopy(DbTarget target, DataSource ds, FishAddaProperties props) { this.target = target; this.ds = ds; this.props = props; }

    @Override
    public void run(ApplicationArguments args) {
        DbChooser.Settings s = DataSourceSettings.of(props);
        if (!target.cloud() || !DbChooser.localWanted(s)) return;
        String url = s.localUrl() == null || s.localUrl().isBlank() ? DbChooser.LOCAL_URL : s.localUrl();
        String user = s.localUser() == null || s.localUser().isBlank() ? "root" : s.localUser();
        try (Connection cloud = ds.getConnection()) {
            if (!isEmpty(cloud)) return;
            try (Connection local = DriverManager.getConnection(url, user, s.localPassword())) {
                int rows = copy(local, cloud);
                if (rows > 0) ProcessLog.info(ProcessLog.JAVA, "update.cloud-copy", rows + " row(s) copied from the MySQL on this PC to the new cloud database");
            }
        } catch (SQLException e) {
            ProcessLog.error(ProcessLog.JAVA, "db.cloud-copy", "not copied, the cloud stays empty and this PC's data is untouched: " + e.getMessage());
        }
    }

    static boolean isEmpty(Connection c) throws SQLException {
        for (String t : List.of("booking", "menu_item", "app_user")) if (count(c, t) > 0) return false;
        return true;
    }

    static int copy(Connection from, Connection to) throws SQLException {
        boolean auto = to.getAutoCommit();
        to.setAutoCommit(false);
        try {
            int n = 0;
            for (String t : TABLES) n += copyTable(from, to, t);
            to.commit();
            return n;
        } catch (SQLException e) { to.rollback(); throw e; }
        finally { to.setAutoCommit(auto); }
    }

    private static int copyTable(Connection from, Connection to, String t) throws SQLException {
        if (!exists(from, t) || !exists(to, t)) return 0;
        int n = 0;
        try (Statement st = from.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM " + t)) {
            ResultSetMetaData md = rs.getMetaData();
            List<String> cols = new ArrayList<>();
            for (int i = 1; i <= md.getColumnCount(); i++) cols.add(md.getColumnName(i));
            String sql = "INSERT INTO " + t + " (" + String.join(", ", cols) + ") VALUES (" + IntStream.range(0, cols.size()).mapToObj(i -> "?").collect(Collectors.joining(", ")) + ")";
            try (PreparedStatement ps = to.prepareStatement(sql)) {
                while (rs.next()) {
                    for (int i = 1; i <= cols.size(); i++) ps.setObject(i, md.getColumnType(i) == Types.TIMESTAMP ? rs.getObject(i, java.time.LocalDateTime.class) : rs.getObject(i));
                    ps.addBatch();
                    if (++n % 500 == 0) ps.executeBatch();
                }
                ps.executeBatch();
            }
        }
        return n;
    }

    private static boolean exists(Connection c, String t) throws SQLException {
        try (ResultSet rs = c.getMetaData().getTables(c.getCatalog(), null, t, new String[]{"TABLE"})) { return rs.next(); }
    }
    private static long count(Connection c, String t) throws SQLException {
        if (!exists(c, t)) return 0;
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + t)) { rs.next(); return rs.getLong(1); }
    }
}
