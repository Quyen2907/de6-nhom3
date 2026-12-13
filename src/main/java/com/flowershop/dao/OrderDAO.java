package com.flowershop.dao;

import com.flowershop.database.DBConnection;
import com.flowershop.model.Order;
import com.flowershop.model.OrderDetail;
import com.flowershop.model.OrderDraft;
import com.flowershop.model.OrderStatus;
import com.flowershop.model.OrderType;
import com.flowershop.model.Stats;
import com.flowershop.utils.AppException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn bảng orders và order_details. Tạo đơn / đổi trạng thái chạy trong transaction. */
public class OrderDAO {

    private static final String BASE =
            "SELECT o.order_id, o.customer_id, c.full_name AS customer_name, o.employee_id, e.full_name AS employee_name, "
                    + "o.order_date, o.order_type, o.receiver_name, o.receiver_phone, o.delivery_address, o.delivery_time, "
                    + "o.greeting_message, o.delivery_note, o.custom_note, o.delivery_fee, o.discount, o.total_amount, "
                    + "o.status, ISNULL((SELECT SUM(p.amount) FROM payments p WHERE p.order_id = o.order_id), 0) AS paid "
                    + "FROM orders o "
                    + "JOIN customers c ON c.customer_id = o.customer_id "
                    + "JOIN employees e ON e.employee_id = o.employee_id ";

    private Order map(ResultSet rs) throws SQLException {
        return new Order(rs.getInt("order_id"), rs.getInt("customer_id"), rs.getString("customer_name"),
                rs.getInt("employee_id"), rs.getString("employee_name"), DAOUtil.dateTime(rs, "order_date"),
                OrderType.valueOf(rs.getString("order_type")), rs.getString("receiver_name"),
                rs.getString("receiver_phone"), rs.getString("delivery_address"),
                DAOUtil.dateTime(rs, "delivery_time"), rs.getString("greeting_message"),
                rs.getString("delivery_note"), rs.getString("custom_note"), rs.getBigDecimal("delivery_fee"),
                rs.getBigDecimal("discount"), rs.getBigDecimal("total_amount"),
                OrderStatus.valueOf(rs.getString("status")), rs.getBigDecimal("paid"));
    }

    /**
     * Tìm đơn hàng. Mọi tham số lọc đều có thể null:
     * keyword khớp tên khách / SĐT khách / tên người nhận (và khớp mã đơn nếu idMatch != null),
     * employeeId giới hạn theo nhân viên phụ trách (dùng cho vai trò STAFF), customerId giới hạn theo khách.
     */
    public List<Order> search(String keyword, Integer idMatch, LocalDate date, OrderStatus status,
                              Integer employeeId, Integer customerId) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (c.full_name LIKE ? OR c.phone LIKE ? OR o.receiver_name LIKE ?");
            String like = DAOUtil.like(keyword);
            params.add(like);
            params.add(like);
            params.add(like);
            if (idMatch != null) {
                sql.append(" OR o.order_id = ?");
                params.add(idMatch);
            }
            sql.append(") ");
        }
        if (date != null) {
            sql.append("AND CAST(o.order_date AS DATE) = ? ");
            params.add(java.sql.Date.valueOf(date));
        }
        if (status != null) {
            sql.append("AND o.status = ? ");
            params.add(status.name());
        }
        if (employeeId != null) {
            sql.append("AND o.employee_id = ? ");
            params.add(employeeId);
        }
        if (customerId != null) {
            sql.append("AND o.customer_id = ? ");
            params.add(customerId);
        }
        sql.append("ORDER BY o.order_date DESC, o.order_id DESC");

        List<Order> result = new ArrayList<>();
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

    public Order findById(int orderId) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE + "WHERE o.order_id = ?")) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<OrderDetail> details(int orderId) throws SQLException {
        String sql = "SELECT d.product_id, p.product_code, p.product_name, d.quantity, d.unit_price "
                + "FROM order_details d JOIN products p ON p.product_id = d.product_id "
                + "WHERE d.order_id = ? ORDER BY d.order_detail_id";
        List<OrderDetail> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new OrderDetail(rs.getInt(1), rs.getString(2), rs.getString(3),
                            rs.getInt(4), rs.getBigDecimal(5)));
                }
            }
        }
        return result;
    }

    /**
     * Tạo đơn hàng trong MỘT transaction:
     * 1) thêm đơn; 2) với mỗi sản phẩm: khóa dòng, kiểm tra còn bán/đủ tồn kho, lấy ĐƠN GIÁ HIỆN TẠI từ DB,
     * ghi chi tiết (lưu đơn giá tại thời điểm đặt) và trừ tồn kho; 3) tính tổng tiền = tiền hàng + phí giao - giảm giá.
     * Lỗi bất kỳ sẽ rollback toàn bộ.
     */
    public int create(OrderDraft d, int employeeId) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int orderId;
                String insertOrder = "INSERT INTO orders (customer_id, employee_id, order_type, receiver_name, "
                        + "receiver_phone, delivery_address, delivery_time, greeting_message, delivery_note, custom_note, "
                        + "delivery_fee, discount, total_amount, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 'PENDING')";
                try (PreparedStatement ps = c.prepareStatement(insertOrder, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, d.customerId());
                    ps.setInt(2, employeeId);
                    ps.setString(3, d.type().name());
                    ps.setString(4, d.receiverName());
                    ps.setString(5, d.receiverPhone());
                    ps.setString(6, d.address());
                    DAOUtil.setTimestamp(ps, 7, d.deliveryTime());
                    ps.setString(8, d.greeting());
                    ps.setString(9, d.deliveryNote());
                    ps.setString(10, d.customNote());
                    ps.setBigDecimal(11, d.deliveryFee());
                    ps.setBigDecimal(12, d.discount());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        orderId = keys.getInt(1);
                    }
                }

                BigDecimal subtotal = BigDecimal.ZERO;
                for (OrderDraft.Item item : d.items()) {
                    String name;
                    BigDecimal price;
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT product_name, price, stock, is_active FROM products WITH (UPDLOCK, ROWLOCK) "
                                    + "WHERE product_id = ?")) {
                        ps.setInt(1, item.productId());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new AppException("Sản phẩm không còn tồn tại trong hệ thống");
                            }
                            name = rs.getString("product_name");
                            price = rs.getBigDecimal("price");
                            if (!rs.getBoolean("is_active")) {
                                throw new AppException("Sản phẩm \"" + name + "\" đã ngừng bán");
                            }
                            if (rs.getInt("stock") < item.quantity()) {
                                throw new AppException("Sản phẩm \"" + name + "\" chỉ còn " + rs.getInt("stock")
                                        + " trong kho, không đủ " + item.quantity());
                            }
                        }
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO order_details (order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)")) {
                        ps.setInt(1, orderId);
                        ps.setInt(2, item.productId());
                        ps.setInt(3, item.quantity());
                        ps.setBigDecimal(4, price);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE products SET stock = stock - ? WHERE product_id = ?")) {
                        ps.setInt(1, item.quantity());
                        ps.setInt(2, item.productId());
                        ps.executeUpdate();
                    }
                    subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(item.quantity())));
                }

                BigDecimal total = subtotal.add(d.deliveryFee()).subtract(d.discount());
                if (total.signum() < 0) {
                    throw new AppException("Giảm giá không được lớn hơn tiền hàng cộng phí giao hàng");
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE orders SET total_amount = ? WHERE order_id = ?")) {
                    ps.setBigDecimal(1, total);
                    ps.setInt(2, orderId);
                    ps.executeUpdate();
                }
                c.commit();
                return orderId;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    /** Đổi trạng thái đơn. Đơn đã Hoàn thành / Đã hủy thì khóa. Khi hủy đơn, hoàn lại tồn kho. */
    public void updateStatus(int orderId, OrderStatus newStatus) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                OrderStatus current;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT status FROM orders WITH (UPDLOCK, ROWLOCK) WHERE order_id = ?")) {
                    ps.setInt(1, orderId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new AppException("Không tìm thấy đơn hàng");
                        }
                        current = OrderStatus.valueOf(rs.getString(1));
                    }
                }
                if (current.isFinal()) {
                    throw new AppException("Đơn hàng đã ở trạng thái \"" + current.label() + "\", không thể thay đổi nữa");
                }
                if (newStatus == OrderStatus.CANCELLED) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE p SET p.stock = p.stock + d.quantity FROM products p "
                                    + "JOIN order_details d ON d.product_id = p.product_id WHERE d.order_id = ?")) {
                        ps.setInt(1, orderId);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE orders SET status = ? WHERE order_id = ?")) {
                    ps.setString(1, newStatus.name());
                    ps.setInt(2, orderId);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    /** Số liệu trang chủ. employeeId != null: chỉ tính các đơn của nhân viên đó. */
    public Stats.Dashboard dashboard(Integer employeeId) throws SQLException {
        String emp = employeeId == null ? "" : " AND employee_id = ?";
        try (Connection c = DBConnection.getConnection()) {
            long today = count(c, "SELECT COUNT(*) FROM orders WHERE CAST(order_date AS DATE) = CAST(GETDATE() AS DATE)"
                    + emp, employeeId);
            long processing = count(c, "SELECT COUNT(*) FROM orders WHERE status IN "
                    + "('PENDING', 'CONFIRMED', 'PREPARING', 'DELIVERING')" + emp, employeeId);
            long completed = 0;
            BigDecimal revenue = BigDecimal.ZERO;
            String monthSql = "SELECT COUNT(*), ISNULL(SUM(total_amount), 0) FROM orders WHERE status = 'COMPLETED' "
                    + "AND YEAR(order_date) = YEAR(GETDATE()) AND MONTH(order_date) = MONTH(GETDATE())" + emp;
            try (PreparedStatement ps = c.prepareStatement(monthSql)) {
                if (employeeId != null) {
                    ps.setInt(1, employeeId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        completed = rs.getLong(1);
                        revenue = rs.getBigDecimal(2);
                    }
                }
            }
            long lowStock = count(c, "SELECT COUNT(*) FROM products WHERE is_active = 1 AND stock <= 5", null);
            return new Stats.Dashboard(today, processing, completed, revenue, lowStock);
        }
    }

    private long count(Connection c, String sql, Integer employeeId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (employeeId != null && sql.contains("employee_id = ?")) {
                ps.setInt(1, employeeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }
}
