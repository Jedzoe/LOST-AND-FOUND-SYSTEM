package com.scc.dao;

import com.scc.model.SummaryReport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ReportDao {

    // month format: yyyy-MM. Counts items reported in that month by their current status.
    // Unclaimed = LOST + FOUND. Recovery rate = claimed / total * 100.
    public SummaryReport getMonthlySummary(String month) {
        String statusSql = "SELECT status, COUNT(*) FROM items "
                + "WHERE strftime('%Y-%m', date_reported) = ? GROUP BY status";
        String catSql = "SELECT c.category_name, COUNT(i.item_id) FROM categories c "
                + "LEFT JOIN items i ON i.category_id = c.category_id "
                + "AND strftime('%Y-%m', i.date_reported) = ? "
                + "GROUP BY c.category_id ORDER BY c.category_name";

        try (Connection conn = DatabaseConnection.getConnection()) {
            int lost = 0, found = 0, claimed = 0;

            try (PreparedStatement p = conn.prepareStatement(statusSql)) {
                p.setString(1, month);
                try (ResultSet rs = p.executeQuery()) {
                    while (rs.next()) {
                        switch (rs.getString(1)) {
                            case "LOST" -> lost = rs.getInt(2);
                            case "FOUND" -> found = rs.getInt(2);
                            case "CLAIMED" -> claimed = rs.getInt(2);
                            default -> { }
                        }
                    }
                }
            }

            Map<String, Integer> perCategory = new LinkedHashMap<>();
            try (PreparedStatement p = conn.prepareStatement(catSql)) {
                p.setString(1, month);
                try (ResultSet rs = p.executeQuery()) {
                    while (rs.next()) {
                        perCategory.put(rs.getString(1), rs.getInt(2));
                    }
                }
            }

            int total = lost + found + claimed;
            double rate = total == 0 ? 0.0 : (claimed * 100.0) / total;
            return new SummaryReport(month, total, lost, found, claimed, lost + found, rate, perCategory);

        } catch (SQLException e) {
            System.err.println("Error occurred while building report: " + e.getMessage());
        }
        return null;
    }
}