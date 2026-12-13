package com.flowershop.dao;

import com.flowershop.database.DBConnection;
import com.flowershop.model.Payment;
import com.flowershop.model.PaymentMethod;
import com.flowershop.utils.AppException;
import com.flowershop.utils.Fmt;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn bảng payments. */
public class PaymentDAO {

    public List<Payment> listByOrder(int orderId) throws SQLException {
        String sql = "SELECT p.payment_id, p.order_id, p.amount, p.payment_date, p.method, e.full_name, p.note "
                + "FROM payments p JOIN employees e ON e.employee_id = p.employee_id "
                + "WHERE p.order_id = ? ORDER BY p.payment_date, p.payment_id";
        List<Payment> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Payment(rs.getInt(1), rs.getInt(2), rs.getBigDecimal(3),
                            DAOUtil.dateTime(rs, "payment_date"), PaymentMethod.valueOf(rs.getString(5)),
                            rs.getString(6), rs.getString(7)));
                }
            }
        }
        return result;
    }

    /**
     * Ghi nhận thanh toán trong một transaction: khóa dòng đơn hàng, kiểm tra đơn chưa hủy
     * và số tiền không vượt quá phần còn phải thu, rồi mới thêm khoản thanh toán.
     */
    public void add(int orderId, BigDecimal amount, PaymentMethod method, String note, int employeeId)
            throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                BigDecimal total;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT total_amount, status FROM orders WITH (UPDLOCK, ROWLOCK) WHERE order_id = ?")) {
                    ps.setInt(1, orderId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new AppException("Không tìm thấy đơn hàng");
                        }
                        if ("CANCELLED".equals(rs.getString("status"))) {
                            throw new AppException("Không thể thanh toán cho đơn hàng đã hủy");
                        }
                        total = rs.getBigDecimal("total_amount");
                    }
                }
                BigDecimal paid;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT ISNULL(SUM(amount), 0) FROM payments WHERE order_id = ?")) {
                    ps.setInt(1, orderId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        paid = rs.getBigDecimal(1);
                    }
                }
                BigDecimal remaining = total.subtract(paid);
                if (amount.compareTo(remaining) > 0) {
                    throw new AppException("Số tiền vượt quá phần còn phải thanh toán (" + Fmt.money(remaining) + ")");
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO payments (order_id, amount, method, employee_id, note) VALUES (?, ?, ?, ?, ?)")) {
                    ps.setInt(1, orderId);
                    ps.setBigDecimal(2, amount);
                    ps.setString(3, method.name());
                    ps.setInt(4, employeeId);
                    ps.setString(5, note);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void delete(int paymentId) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM payments WHERE payment_id = ?")) {
            ps.setInt(1, paymentId);
            ps.executeUpdate();
        }
    }
}
