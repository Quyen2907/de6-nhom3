package com.flowershop.service;

import com.flowershop.dao.ReportDAO;
import com.flowershop.model.Granularity;
import com.flowershop.model.OrderStatus;
import com.flowershop.model.Perm;
import com.flowershop.model.Stats;
import com.flowershop.utils.AppException;
import com.flowershop.utils.Session;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/** Thống kê và báo cáo: chỉ quản lý và quản trị viên (quyền REPORT_VIEW). */
public class ReportService {
    private final ReportDAO reports = new ReportDAO();

    public List<Stats.RevenueRow> revenue(Granularity g, LocalDate from, LocalDate to) throws SQLException {
        Session.require(Perm.REPORT_VIEW);
        if (g == null || from == null || to == null) {
            throw new AppException("Vui lòng chọn mức thống kê và khoảng ngày");
        }
        if (from.isAfter(to)) {
            throw new AppException("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc");
        }
        if (ChronoUnit.DAYS.between(from, to) > 3660) {
            throw new AppException("Khoảng thời gian thống kê tối đa 10 năm");
        }
        return reports.revenue(g, from, to);
    }

    public Map<OrderStatus, Long> statusCounts() throws SQLException {
        Session.require(Perm.REPORT_VIEW);
        return reports.statusCounts();
    }

    public List<Stats.TopProduct> topProducts() throws SQLException {
        Session.require(Perm.REPORT_VIEW);
        return reports.topProducts();
    }

    public List<Stats.EmployeeStat> employeeStats() throws SQLException {
        Session.require(Perm.REPORT_VIEW);
        return reports.employeeStats();
    }
}
