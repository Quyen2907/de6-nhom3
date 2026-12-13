package com.flowershop.dao;

import com.flowershop.database.DBConnection;
import com.flowershop.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn bảng customers. */
public class CustomerDAO {

    private Customer map(ResultSet rs) throws SQLException {
        return new Customer(rs.getInt("customer_id"), rs.getString("full_name"), rs.getString("phone"),
                rs.getString("email"), rs.getString("address"));
    }

    /** Tìm theo tên, số điện thoại hoặc email. */
    public List<Customer> search(String keyword) throws SQLException {
        String sql = "SELECT customer_id, full_name, phone, email, address FROM customers "
                + "WHERE full_name LIKE ? OR phone LIKE ? OR email LIKE ? ORDER BY full_name";
        List<Customer> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            String like = DAOUtil.like(keyword);
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        }
        return result;
    }

    public int insert(Customer cu) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO customers (full_name, phone, email, address) VALUES (?, ?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cu.fullName());
            ps.setString(2, cu.phone());
            ps.setString(3, cu.email());
            ps.setString(4, cu.address());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void update(Customer cu) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE customers SET full_name = ?, phone = ?, email = ?, address = ? WHERE customer_id = ?")) {
            ps.setString(1, cu.fullName());
            ps.setString(2, cu.phone());
            ps.setString(3, cu.email());
            ps.setString(4, cu.address());
            ps.setInt(5, cu.id());
            ps.executeUpdate();
        }
    }
}
