package com.flowershop.dao;

import com.flowershop.database.DBConnection;
import com.flowershop.model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn bảng employees. */
public class EmployeeDAO {

    private static final String COLS =
            "employee_id, employee_code, full_name, birth_date, gender, phone, address, email, job_title, hire_date, status";

    private Employee map(ResultSet rs) throws SQLException {
        return new Employee(rs.getInt("employee_id"), rs.getString("employee_code"), rs.getString("full_name"),
                DAOUtil.date(rs, "birth_date"), rs.getString("gender"), rs.getString("phone"),
                rs.getString("address"), rs.getString("email"), rs.getString("job_title"),
                DAOUtil.date(rs, "hire_date"), "ACTIVE".equals(rs.getString("status")));
    }

    /** Tìm theo tên, mã nhân viên hoặc số điện thoại. */
    public List<Employee> search(String keyword, boolean onlyActive) throws SQLException {
        String sql = "SELECT " + COLS + " FROM employees "
                + "WHERE (full_name LIKE ? OR employee_code LIKE ? OR phone LIKE ?) "
                + (onlyActive ? "AND status = 'ACTIVE' " : "")
                + "ORDER BY employee_code";
        List<Employee> result = new ArrayList<>();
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

    public Employee findById(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM employees WHERE employee_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Nhân viên đang làm việc nhưng chưa có tài khoản (để tạo tài khoản mới). */
    public List<Employee> listActiveWithoutAccount() throws SQLException {
        String sql = "SELECT " + COLS + " FROM employees e WHERE e.status = 'ACTIVE' "
                + "AND NOT EXISTS (SELECT 1 FROM users u WHERE u.employee_id = e.employee_id) "
                + "ORDER BY e.employee_code";
        List<Employee> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    /** Sinh mã nhân viên tiếp theo dạng NV001, NV002... */
    public String nextCode() throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT ISNULL(MAX(employee_id), 0) + 1 FROM employees");
             ResultSet rs = ps.executeQuery()) {
            int next = rs.next() ? rs.getInt(1) : 1;
            return String.format("NV%03d", next);
        }
    }

    public int insert(Employee e) throws SQLException {
        String sql = "INSERT INTO employees (employee_code, full_name, birth_date, gender, phone, address, email, "
                + "job_title, hire_date, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, e.code());
            ps.setString(2, e.fullName());
            DAOUtil.setDate(ps, 3, e.birthDate());
            ps.setString(4, e.gender());
            ps.setString(5, e.phone());
            ps.setString(6, e.address());
            ps.setString(7, e.email());
            ps.setString(8, e.jobTitle());
            DAOUtil.setDate(ps, 9, e.hireDate());
            ps.setString(10, e.active() ? "ACTIVE" : "INACTIVE");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    /** Cập nhật thông tin (không đổi mã và trạng thái; trạng thái đổi bằng setActive). */
    public void update(Employee e) throws SQLException {
        String sql = "UPDATE employees SET full_name = ?, birth_date = ?, gender = ?, phone = ?, address = ?, "
                + "email = ?, job_title = ?, hire_date = ? WHERE employee_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, e.fullName());
            DAOUtil.setDate(ps, 2, e.birthDate());
            ps.setString(3, e.gender());
            ps.setString(4, e.phone());
            ps.setString(5, e.address());
            ps.setString(6, e.email());
            ps.setString(7, e.jobTitle());
            DAOUtil.setDate(ps, 8, e.hireDate());
            ps.setInt(9, e.id());
            ps.executeUpdate();
        }
    }

    /**
     * Đổi trạng thái làm việc. Khi cho nghỉ việc, đồng thời KHÓA tài khoản đăng nhập của nhân viên đó
     * (cùng một transaction để hai thay đổi luôn đi cùng nhau).
     */
    public void setActive(int employeeId, boolean active) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("UPDATE employees SET status = ? WHERE employee_id = ?")) {
                    ps.setString(1, active ? "ACTIVE" : "INACTIVE");
                    ps.setInt(2, employeeId);
                    ps.executeUpdate();
                }
                if (!active) {
                    try (PreparedStatement ps = c.prepareStatement("UPDATE users SET is_active = 0 WHERE employee_id = ?")) {
                        ps.setInt(1, employeeId);
                        ps.executeUpdate();
                    }
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }
}
