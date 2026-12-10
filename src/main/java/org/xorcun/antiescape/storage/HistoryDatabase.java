package org.xorcun.antiescape.storage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite / MySQL storage for control history. Uses a single connection guarded by synchronization;
 * control-history writes are infrequent so a connection pool is unnecessary.
 * ponytail: single synchronized connection — swap for a pool only if write throughput ever matters.
 *
 * The DDL uses only column types common to SQLite and MySQL (no AUTO_INCREMENT dialect), so the same
 * schema runs on both backends.
 */
public class HistoryDatabase {

    private final Connection connection;

    public HistoryDatabase(String jdbcUrl, String user, String pass, String driverClass) throws SQLException {
        if (driverClass != null && !driverClass.isEmpty()) {
            try {
                Class.forName(driverClass);
            } catch (ClassNotFoundException ignored) {
                // Modern JDBC drivers self-register via ServiceLoader; forName is only a fallback.
            }
        }
        this.connection = (user == null || user.isEmpty())
                ? DriverManager.getConnection(jdbcUrl)
                : DriverManager.getConnection(jdbcUrl, user, pass);
        init();
    }

    private void init() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS control_history (" +
                "target VARCHAR(64), " +
                "controller VARCHAR(64), " +
                "start_time VARCHAR(32), " +
                "end_time VARCHAR(32), " +
                "duration BIGINT, " +
                "banned INTEGER, " +
                "created BIGINT)");
        }
    }

    public synchronized void addRecord(HistoryEntry entry) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO control_history (target, controller, start_time, end_time, duration, banned, created) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, entry.target);
            ps.setString(2, entry.controller);
            ps.setString(3, entry.startTime);
            ps.setString(4, entry.endTime);
            ps.setLong(5, entry.duration);
            ps.setInt(6, entry.banned ? 1 : 0);
            ps.setLong(7, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    public synchronized List<HistoryEntry> getRecords(String target) throws SQLException {
        List<HistoryEntry> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT target, controller, start_time, end_time, duration, banned " +
                "FROM control_history WHERE target = ? ORDER BY created ASC")) {
            ps.setString(1, target);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(read(rs));
                }
            }
        }
        return result;
    }

    public synchronized Map<String, List<HistoryEntry>> getAll() throws SQLException {
        Map<String, List<HistoryEntry>> result = new LinkedHashMap<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(
                "SELECT target, controller, start_time, end_time, duration, banned " +
                "FROM control_history ORDER BY created ASC")) {
            while (rs.next()) {
                HistoryEntry entry = read(rs);
                result.computeIfAbsent(entry.target, k -> new ArrayList<>()).add(entry);
            }
        }
        return result;
    }

    private HistoryEntry read(ResultSet rs) throws SQLException {
        return new HistoryEntry(
                rs.getString("controller"),
                rs.getString("target"),
                rs.getString("start_time"),
                rs.getString("end_time"),
                rs.getLong("duration"),
                rs.getInt("banned") != 0);
    }

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {
        }
    }
}
