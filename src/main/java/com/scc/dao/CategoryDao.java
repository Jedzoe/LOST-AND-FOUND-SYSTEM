package com.scc.dao;

import com.scc.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CategoryDao {

    public List<Category> getAll() {
        String sql = "SELECT category_id, category_name FROM categories ORDER BY category_id";
        List<Category> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                list.add(new Category(rs.getInt(1), rs.getString(2)));
            }

        } catch (SQLException e) {
            System.err.println("Error occurred while getting categories: " + e.getMessage());
        }
        return list;
    }
}