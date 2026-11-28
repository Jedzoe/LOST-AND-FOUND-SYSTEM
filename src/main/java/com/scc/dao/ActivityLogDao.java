package com.scc.dao;

import com.scc.model.ActivityLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ActivityLogDao {

    private static final String COLS = "SELECT log_id, user_id, action_type, description, timestamp FROM activity_logs ";
    private static final String ORDER = " ORDER BY timestamp DESC, log_id DESC";
    // Item and Claim Audit Log = action types that start with ITEM or REPORT.
    private static final String ITEM_FILTER = "(action_type LIKE 'ITEM%' OR action_type LIKE 'REPORT%')";

    // userId can be null (failed login with an unknown username).
    public boolean logAction(Integer userId, String actionType, String description) {
        String sql = "INSERT INTO activity_logs (user_id, action_type, description) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (userId == null) {
                pstmt.setNull(1, Types.INTEGER);
            } else {
                pstmt.setInt(1, userId);
            }
            pstmt.setString(2, actionType);
            pstmt.setString(3, description);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error occurred while logging action: " + e.getMessage());
        }
        return false;
    }

    public List<ActivityLog> getAllLogs() {
        return query(COLS + ORDER, null);
    }

    // true = Item and Claim Audit Log, false = User Activity Log.
    public List<ActivityLog> getLogsByType(boolean itemLogs) {
        String where = itemLogs ? "WHERE " + ITEM_FILTER : "WHERE NOT " + ITEM_FILTER;
        return query(COLS + where + ORDER, null);
    }

    public List<ActivityLog> getLogsByUserId(int userId) {
        return query(COLS + "WHERE user_id = ?" + ORDER, userId);
    }

    private List<ActivityLog> query(String sql, Integer param) {
        List<ActivityLog> logs = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (param != null) {
                pstmt.setInt(1, param);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("Error occurred while getting logs: " + e.getMessage());
        }
        return logs;
    }

    private ActivityLog mapRow(ResultSet rs) throws SQLException {
        int uid = rs.getInt("user_id");
        Integer userId = rs.wasNull() ? null : uid;
        return new ActivityLog(
                rs.getInt("log_id"),
                userId,
                rs.getString("action_type"),
                rs.getString("description"),
                rs.getString("timestamp"));
    }
}