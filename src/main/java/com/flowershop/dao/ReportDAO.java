package com.flowershop.dao;

import com.flowershop.database.DBConnection;
import com.flowershop.model.Granularity;
import com.flowershop.model.OrderStatus;
import com.flowershop.model.Stats;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Các truy vấn thống kê và báo cáo. */
public class ReportDAO {

    /**
     * Doanh thu theo ngày / tháng / năm trong khoảng [from, to] (tính theo ngày đặt hàng).
     * Doanh thu chỉ tính đơn Hoàn thành; cột "paid" là tổng tiền đã thu của các đơn trong kỳ.
     * Biểu thức nhóm lấy từ enum (không phải dữ liệu người dùng) nên ghép chuỗi an toàn.
     */
    public List<Stats.RevenueRow> revenue(Granularity g, LocalDate from, LocalDate to) throws SQLException {
        String period = switch (g) {
            case DAY -> "CONVERT(VARCHAR(10), o.order_date, 23)";
            case MONTH -> "LEFT(CONVERT(VARCHAR(10), o.order_date, 23), 7)";
            case YEAR -> "LEFT(CONVERT(VARCHAR(10), o.order_date, 23), 4)";
        };
        String sql = "SELECT x.period, COUNT(*) AS total_orders, "
                + "SUM(CASE WHEN x.status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_orders, "
                + "SUM(CASE WHEN x.status = 'COMPLETED' THEN x.total_amount ELSE 0 END) AS revenue, "
                + "SUM(x.paid) AS paid "
                + "FROM (SELECT " + period + " AS period, o.status, o.total_amount, "
                + "ISNULL((SELECT SUM(p.amount) FROM payments p WHERE p.order_id = o.order_id), 0) AS paid "
                + "FROM orders o WHERE o.order_date >= ? AND o.order_date < ?) x "
                + "GROUP BY x.period ORDER BY x.period";
        List<Stats.RevenueRow> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DAOUtil.setDate(ps, 1, from);
            DAOUtil.setDate(ps, 2, to.plusDays(1));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Stats.RevenueRow(rs.getString("period"), rs.getInt("total_orders"),
                            rs.getInt("completed_orders"), rs.getBigDecimal("revenue"), rs.getBigDecimal("paid")));
                }
            }
        }
        return result;
    }

    /** Số đơn theo từng trạng thái (đủ cả 6 trạng thái, thiếu thì là 0). */
    public Map<OrderStatus, Long> statusCounts() throws SQLException {
        Map<OrderStatus, Long> map = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) {
            map.put(s, 0L);
        }
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT status, COUNT(*) FROM orders GROUP BY status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(OrderStatus.valueOf(rs.getString(1)), rs.getLong(2));
            }
        }
        return map;
    }

    /** 10 sản phẩm bán chạy nhất (không tính đơn đã hủy). */
    public List<Stats.TopProduct> topProducts() throws SQLException {
        String sql = "SELECT TOP 10 p.product_code, p.product_name, SUM(d.quantity) AS qty, "
                + "SUM(d.quantity * d.unit_price) AS amount "
                + "FROM order_details d "
                + "JOIN orders o ON o.order_id = d.order_id "
                + "JOIN products p ON p.product_id = d.product_id "
                + "WHERE o.status <> 'CANCELLED' "
                + "GROUP BY p.product_id, p.product_code, p.product_name "
                + "ORDER BY qty DESC, p.product_code";
        List<Stats.TopProduct> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Stats.TopProduct(rs.getString(1), rs.getString(2), rs.getLong(3), rs.getBigDecimal(4)));
            }
        }
        return result;
    }

    /** Thống kê từng nhân viên: số đơn phụ trách và doanh thu đơn hoàn thành. */
    public List<Stats.EmployeeStat> employeeStats() throws SQLException {
        String sql = "SELECT e.employee_code, e.full_name, e.job_title, e.status, COUNT(o.order_id) AS order_count, "
                + "ISNULL(SUM(CASE WHEN o.status = 'COMPLETED' THEN o.total_amount END), 0) AS revenue "
                + "FROM employees e LEFT JOIN orders o ON o.employee_id = e.employee_id "
                + "GROUP BY e.employee_id, e.employee_code, e.full_name, e.job_title, e.status "
                + "ORDER BY e.employee_code";
        List<Stats.EmployeeStat> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Stats.EmployeeStat(rs.getString(1), rs.getString(2), rs.getString(3),
                        "ACTIVE".equals(rs.getString(4)), rs.getInt(5), rs.getBigDecimal(6)));
            }
        }
        return result;
    }
}
