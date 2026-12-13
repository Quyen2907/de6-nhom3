package com.flowershop.dao;

import com.flowershop.database.DBConnection;
import com.flowershop.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn bảng categories. */
public class CategoryDAO {

    public List<Category> list() throws SQLException {
        List<Category> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT category_id, category_name, description FROM categories ORDER BY category_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Category(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        }
        return result;
    }

    public void insert(String name, String description) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO categories (category_name, description) VALUES (?, ?)")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.executeUpdate();
        }
    }

    public void update(int id, String name, String description) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE categories SET category_name = ?, description = ? WHERE category_id = ?")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM categories WHERE category_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
