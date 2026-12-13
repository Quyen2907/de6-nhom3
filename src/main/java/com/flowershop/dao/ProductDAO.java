package com.flowershop.dao;

import com.flowershop.database.DBConnection;
import com.flowershop.model.Product;
import com.flowershop.model.ProductType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn bảng products (kết hợp categories). */
public class ProductDAO {

    private static final String BASE =
            "SELECT p.product_id, p.product_code, p.product_name, p.category_id, c.category_name, p.product_type, "
                    + "p.price, p.stock, p.description, p.is_active "
                    + "FROM products p JOIN categories c ON c.category_id = p.category_id ";

    private Product map(ResultSet rs) throws SQLException {
        return new Product(rs.getInt("product_id"), rs.getString("product_code"), rs.getString("product_name"),
                rs.getInt("category_id"), rs.getString("category_name"),
                ProductType.valueOf(rs.getString("product_type")), rs.getBigDecimal("price"),
                rs.getInt("stock"), rs.getString("description"), rs.getBoolean("is_active"));
    }

    /**
     * Tìm sản phẩm theo từ khóa (mã hoặc tên), loại và danh mục (null = không lọc).
     * onlyActive = true chỉ lấy sản phẩm đang bán.
     */
    public List<Product> search(String keyword, ProductType type, Integer categoryId, boolean onlyActive)
            throws SQLException {
        StringBuilder sql = new StringBuilder(BASE).append("WHERE (p.product_name LIKE ? OR p.product_code LIKE ?) ");
        List<Object> params = new ArrayList<>();
        String like = DAOUtil.like(keyword);
        params.add(like);
        params.add(like);
        if (type != null) {
            sql.append("AND p.product_type = ? ");
            params.add(type.name());
        }
        if (categoryId != null) {
            sql.append("AND p.category_id = ? ");
            params.add(categoryId);
        }
        if (onlyActive) {
            sql.append("AND p.is_active = 1 ");
        }
        sql.append("ORDER BY p.product_type, p.product_code");

        List<Product> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        }
        return result;
    }

    public void insert(Product p) throws SQLException {
        String sql = "INSERT INTO products (product_code, product_name, category_id, product_type, price, stock, "
                + "description, is_active) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.code());
            ps.setString(2, p.name());
            ps.setInt(3, p.categoryId());
            ps.setString(4, p.type().name());
            ps.setBigDecimal(5, p.price());
            ps.setInt(6, p.stock());
            ps.setString(7, p.description());
            ps.setBoolean(8, p.active());
            ps.executeUpdate();
        }
    }

    public void update(Product p) throws SQLException {
        String sql = "UPDATE products SET product_code = ?, product_name = ?, category_id = ?, product_type = ?, "
                + "price = ?, stock = ?, description = ?, is_active = ? WHERE product_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.code());
            ps.setString(2, p.name());
            ps.setInt(3, p.categoryId());
            ps.setString(4, p.type().name());
            ps.setBigDecimal(5, p.price());
            ps.setInt(6, p.stock());
            ps.setString(7, p.description());
            ps.setBoolean(8, p.active());
            ps.setInt(9, p.id());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM products WHERE product_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
