package com.scc.dao;

import com.scc.model.ClaimRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ClaimDao {

    // Records the release and marks BOTH the found item and the owner's lost report as CLAIMED.
    // Runs as one transaction: either everything is saved or nothing is. Returns claim ID or -1.
    public int releaseItem(int foundItemId, int lostReportId, int claimantId,
                           String idPresented, int staffId) {
        String insert = "INSERT INTO claims (item_id, claimant_id, id_presented, released_by) VALUES (?, ?, ?, ?)";
        String update = "UPDATE items SET status = 'CLAIMED' WHERE item_id = ? OR item_id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int claimId = -1;

                try (PreparedStatement p = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
                    p.setInt(1, foundItemId);
                    p.setInt(2, claimantId);
                    p.setString(3, idPresented);
                    p.setInt(4, staffId);
                    p.executeUpdate();
                    try (ResultSet keys = p.getGeneratedKeys()) {
                        if (keys.next()) {
                            claimId = keys.getInt(1);
                        }
                    }
                }

                try (PreparedStatement p = conn.prepareStatement(update)) {
                    p.setInt(1, foundItemId);
                    p.setInt(2, lostReportId);
                    p.executeUpdate();
                }

                conn.commit();
                return claimId;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("Error occurred while releasing item: " + e.getMessage());
        }
        return -1;
    }

    public List<ClaimRecord> getAllClaims() {
        String sql = "SELECT c.claim_id, c.item_id, i.item_name, c.claimant_id, cu.full_name AS claimant, "
                + "c.id_presented, c.released_by, su.full_name AS staff, c.date_released "
                + "FROM claims c "
                + "JOIN items i ON c.item_id = i.item_id "
                + "JOIN users cu ON c.claimant_id = cu.user_id "
                + "JOIN users su ON c.released_by = su.user_id "
                + "ORDER BY c.claim_id DESC";
        List<ClaimRecord> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                list.add(new ClaimRecord(
                        rs.getInt("claim_id"),
                        rs.getInt("item_id"),
                        rs.getString("item_name"),
                        rs.getInt("claimant_id"),
                        rs.getString("claimant"),
                        rs.getString("id_presented"),
                        rs.getInt("released_by"),
                        rs.getString("staff"),
                        rs.getString("date_released")));
            }

        } catch (SQLException e) {
            System.err.println("Error occurred while getting claim records: " + e.getMessage());
        }
        return list;
    }
}