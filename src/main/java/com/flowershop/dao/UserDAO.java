package com.flowershop.dao;

import com.flowershop.database.DBConnection;
import com.flowershop.model.Role;
import com.flowershop.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn bảng users (kết hợp roles và employees). */
public class UserDAO {

    /** Kết quả tìm tài khoản để đăng nhập: tài khoản + hash mật khẩu + nhân viên liên kết còn làm việc không. */
    public record LoginInfo(User user, String passwordHash, boolean employeeActive) {
    }

    private static final String BASE =
            "SELECT u.user_id, u.username, u.password_hash, u.is_active, r.role_name, u.employee_id, "
                    + "e.employee_code, e.full_name, e.status AS emp_status "
                    + "FROM users u "
                    + "JOIN roles r ON r.role_id = u.role_id "
                    + "LEFT JOIN employees e ON e.employee_id = u.employee_id ";

    private User map(ResultSet rs) throws SQLException {
        String fullName = rs.getString("full_name");
        return new User(rs.getInt("user_id"), rs.getString("username"),
                Role.fromCode(rs.getString("role_name")), DAOUtil.intOrNull(rs, "employee_id"),
                rs.getString("employee_code"), fullName != null ? fullName : rs.getString("username"),
                rs.getBoolean("is_active"));
    }

    public LoginInfo findLogin(String username) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE + "WHERE u.username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String empStatus = rs.getString("emp_status");
                boolean empActive = empStatus == null || "ACTIVE".equals(empStatus);
                return new LoginInfo(map(rs), rs.getString("password_hash"), empActive);
            }
        }
    }

    public User findById(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE + "WHERE u.user_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public User findByEmployeeId(int employeeId) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE + "WHERE u.employee_id = ?")) {
            ps.setInt(1, employeeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public String findHash(int userId) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM users WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** onlyRole = null: lấy tất cả tài khoản; ngược lại chỉ lấy tài khoản của vai trò đó. */
    public List<User> list(Role onlyRole) throws SQLException {
        String sql = BASE + (onlyRole != null ? "WHERE r.role_name = ? " : "") + "ORDER BY u.username";
        List<User> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (onlyRole != null) {
                ps.setString(1, onlyRole.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        }
        return result;
    }

    public boolean usernameExists(String username) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(String username, String hash, Role role, Integer employeeId) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, role_id, employee_id) "
                + "VALUES (?, ?, (SELECT role_id FROM roles WHERE role_name = ?), ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, hash);
            ps.setString(3, role.name());
            if (employeeId == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, employeeId);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void updateRole(int userId, Role role) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE users SET role_id = (SELECT role_id FROM roles WHERE role_name = ?) WHERE user_id = ?")) {
            ps.setString(1, role.name());
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void setActive(int userId, boolean active) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET is_active = ? WHERE user_id = ?")) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void updateHash(int userId, String hash) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash = ? WHERE user_id = ?")) {
            ps.setString(1, hash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /** Số quản trị viên đang hoạt động (để không khóa / hạ quyền người cuối cùng). */
    public int countActiveAdmins() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users u JOIN roles r ON r.role_id = u.role_id "
                + "WHERE r.role_name = 'ADMIN' AND u.is_active = 1";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
