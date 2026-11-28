package com.scc.dao;

import com.scc.model.Item;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ItemDao {

    private static final String BASE =
            "SELECT i.item_id, i.item_name, i.description, i.category_id, c.category_name, i.location, "
                    + "i.date_reported, i.status, i.reported_by, u.full_name, u.contact_number "
                    + "FROM items i "
                    + "JOIN categories c ON i.category_id = c.category_id "
                    + "JOIN users u ON i.reported_by = u.user_id ";

    // CREATE: used for found items (status FOUND, by staff) and lost reports (status LOST, by user).
    // Returns the new item ID, or -1 if it failed.
    public int addItem(int reporterId, String name, String description, int categoryId,
                       String location, String status) {
        String sql = "INSERT INTO items (item_name, description, category_id, location, status, reported_by) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement p = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            p.setString(1, name);
            p.setString(2, description);
            p.setInt(3, categoryId);
            p.setString(4, location);
            p.setString(5, status.toUpperCase());
            p.setInt(6, reporterId);
            p.executeUpdate();

            try (ResultSet keys = p.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.err.println("Error occurred while adding item: " + e.getMessage());
        }
        return -1;
    }

    // READ: one item, or null if it doesn't exist.
    public Item getItemById(int itemId) {
        List<Item> list = query(BASE + "WHERE i.item_id = ?", itemId);
        return list.isEmpty() ? null : list.get(0);
    }

    // Returns the current status, or null if the item doesn't exist.
    public String getItemStatus(int itemId) {
        Item item = getItemById(itemId);
        return item == null ? null : item.status();
    }

    // READ: search by keyword (blank = any), category (0 = any), status (null = any).
    public List<Item> search(String keyword, int categoryId, String status) {
        StringBuilder sql = new StringBuilder(BASE + "WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (i.item_name LIKE ? OR i.description LIKE ? OR i.location LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (categoryId > 0) {
            sql.append(" AND i.category_id = ?");
            params.add(categoryId);
        }
        if (status != null) {
            sql.append(" AND i.status = ?");
            params.add(status.toUpperCase());
        }
        sql.append(" ORDER BY i.item_id DESC");
        return query(sql.toString(), params.toArray());
    }

    public List<Item> getByStatus(String status) {
        return query(BASE + "WHERE i.status = ? ORDER BY i.item_id", status.toUpperCase());
    }

    public List<Item> getByReporter(int userId) {
        return query(BASE + "WHERE i.reported_by = ? ORDER BY i.item_id DESC", userId);
    }

    // UPDATE: item details (status is changed separately).
    public boolean updateItem(int itemId, String name, String description, int categoryId, String location) {
        String sql = "UPDATE items SET item_name = ?, description = ?, category_id = ?, location = ? WHERE item_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, name);
            pstmt.setString(2, description);
            pstmt.setInt(3, categoryId);
            pstmt.setString(4, location);
            pstmt.setInt(5, itemId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error occurred while updating item: " + e.getMessage());
        }
        return false;
    }

    public boolean updateItemStatus(int itemId, String newStatus) {
        String sql = "UPDATE items SET status = ? WHERE item_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, newStatus.toUpperCase());
            pstmt.setInt(2, itemId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error occurred while updating item status: " + e.getMessage());
        }
        return false;
    }

    // DELETE (Admin): fails if the item already has a claim record (foreign key).
    public boolean deleteItem(int itemId) {
        String sql = "DELETE FROM items WHERE item_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, itemId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error occurred while deleting item: " + e.getMessage());
        }
        return false;
    }

    // DELETE (User): only the user's own report, and only while it is still LOST.
    public boolean deleteOwnLostReport(int itemId, int userId) {
        String sql = "DELETE FROM items WHERE item_id = ? AND reported_by = ? AND status = 'LOST'";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, itemId);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error occurred while cancelling report: " + e.getMessage());
        }
        return false;
    }

    private List<Item> query(String sql, Object... params) {
        List<Item> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new Item(
                            rs.getInt("item_id"),
                            rs.getString("item_name"),
                            rs.getString("description"),
                            rs.getInt("category_id"),
                            rs.getString("category_name"),
                            rs.getString("location"),
                            rs.getString("date_reported"),
                            rs.getString("status"),
                            rs.getInt("reported_by"),
                            rs.getString("full_name"),
                            rs.getString("contact_number")));
                }
            }

        } catch (SQLException e) {
            System.err.println("Error occurred while getting items: " + e.getMessage());
        }
        return list;
    }
}