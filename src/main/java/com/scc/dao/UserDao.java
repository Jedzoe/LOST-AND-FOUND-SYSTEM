package com.scc.dao;

import com.scc.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDao {

    private static final String COLS =
            "SELECT user_id, username, password, full_name, contact_number, roles, status FROM users ";

    public UserDao() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            defaultAdmin(conn);
        } catch (SQLException e) {
            System.err.println("Error seeding default admin: " + e.getMessage());
        }
    }

    public void defaultAdmin(Connection conn) {
        String checkSql = "SELECT COUNT(*) FROM users WHERE username = 'admin'";
        String insertsql = "INSERT INTO users (username, password, full_name, contact_number, roles, status) "
                + "VALUES ('admin', 'admin123', 'System Administrator', 'N/A', 'ADMIN', 'APPROVED')";

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(checkSql)) {

            if (rs.next() && rs.getInt(1) == 0) {
                stmt.executeUpdate(insertsql);
                System.out.println("Default admin created successfully.");
            }
        } catch (SQLException e) {
            System.err.println("Error occurred while checking/creating default admin: " + e.getMessage());
        }
    }

    // Public sign-up always creates a USER with PENDING status. Returns the new user ID, or -1.
    public int registerUser(String username, String password, String fullName, String contactNumber) {
        String sql = "INSERT INTO users (username, password, full_name, contact_number, roles, status) "
                + "VALUES (?, ?, ?, ?, 'USER', 'PENDING')";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.setString(3, fullName);
            pstmt.setString(4, contactNumber);
            pstmt.executeUpdate();

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }

        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                System.out.println("That username is already taken.");
            } else {
                System.err.println("Error occurred while registering user: " + e.getMessage());
            }
        }
        return -1;
    }

    // Returns the user only if the account is APPROVED. Otherwise prints why and returns null.
    public User login(String username, String password) {
        String sql = COLS + "WHERE username = ? AND password = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            pstmt.setString(2, password);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String status = rs.getString("status");
                    if ("PENDING".equalsIgnoreCase(status)) {
                        System.out.println("Your account is pending approval. Please wait for admin approval.");
                        return null;
                    }
                    if (!"APPROVED".equalsIgnoreCase(status)) {
                        System.out.println("Your account is " + status.toLowerCase()
                                + ". Please contact the administrator.");
                        return null;
                    }
                    return mapUser(rs);
                } else {
                    System.out.println("Invalid username or password.");
                    return null;
                }
            }

        } catch (SQLException e) {
            System.err.println("Error occurred while logging in: " + e.getMessage());
        }
        return null;
    }

    // Used to attach a failed login to an existing account. Null if the username doesn't exist.
    public Integer findIdByUsername(String username) {
        String sql = "SELECT user_id FROM users WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.err.println("Error occurred while finding user: " + e.getMessage());
        }
        return null;
    }

    public List<User> getAllUsers() {
        return queryUsers(COLS + "ORDER BY user_id", null);
    }

    public List<User> getPendingUsers() {
        return queryUsers(COLS + "WHERE status = ? ORDER BY user_id", "PENDING");
    }

    public boolean approveUser(int userId) {
        return execute("UPDATE users SET status = 'APPROVED' WHERE user_id = ?", userId);
    }

    // Soft delete: the row stays (items/claims/logs still point to it) but the user can't log in.
    public boolean deactivateUser(int userId) {
        return execute("UPDATE users SET status = 'INACTIVE' WHERE user_id = ?", userId);
    }

    public boolean updateUserRoleAndStatus(int userId, String role, String status) {
        String sql = "UPDATE users SET roles = ?, status = ? WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, role.toUpperCase());
            pstmt.setString(2, status.toUpperCase());
            pstmt.setInt(3, userId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error occurred while updating user role and status: " + e.getMessage());
        }
        return false;
    }

    public boolean updateUserDetails(int userId, String fullName, String contactNumber) {
        String sql = "UPDATE users SET full_name = ?, contact_number = ? WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, fullName);
            pstmt.setString(2, contactNumber);
            pstmt.setInt(3, userId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error occurred while updating user details: " + e.getMessage());
        }
        return false;
    }

    private boolean execute(String sql, int userId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error occurred while updating user: " + e.getMessage());
        }
        return false;
    }

    private List<User> queryUsers(String sql, String param) {
        List<User> users = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (param != null) {
                pstmt.setString(1, param);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    users.add(mapUser(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("Error occurred while getting users: " + e.getMessage());
        }
        return users;
    }

    private User mapUser(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("roles"),
                rs.getString("status"),
                rs.getString("full_name"),
                rs.getString("contact_number"));
    }
}