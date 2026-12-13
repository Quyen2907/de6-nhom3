package com.flowershop.dao;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Hàm tiện ích dùng chung cho các DAO. */
public final class DAOUtil {
    private DAOUtil() {
    }

    static LocalDateTime dateTime(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime();
    }

    static LocalDate date(ResultSet rs, String col) throws SQLException {
        Date d = rs.getDate(col);
        return d == null ? null : d.toLocalDate();
    }

    static Integer intOrNull(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    static void setDate(PreparedStatement ps, int index, LocalDate d) throws SQLException {
        if (d == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, Date.valueOf(d));
        }
    }

    static void setTimestamp(PreparedStatement ps, int index, LocalDateTime d) throws SQLException {
        if (d == null) {
            ps.setNull(index, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(index, Timestamp.valueOf(d));
        }
    }

    /** Chuỗi dùng cho LIKE: "%từ khóa%". */
    static String like(String keyword) {
        return "%" + (keyword == null ? "" : keyword.trim()) + "%";
    }

    /** Lỗi khóa ngoại (dữ liệu đang được tham chiếu) - mã lỗi SQL Server 547. */
    public static boolean isForeignKeyViolation(SQLException e) {
        return e.getErrorCode() == 547;
    }

    /** Lỗi trùng giá trị UNIQUE - mã lỗi 2627 hoặc 2601. */
    public static boolean isDuplicate(SQLException e) {
        return e.getErrorCode() == 2627 || e.getErrorCode() == 2601;
    }
}
