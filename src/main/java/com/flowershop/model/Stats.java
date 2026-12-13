package com.flowershop.model;

import java.math.BigDecimal;

/** Các bản ghi kết quả thống kê / báo cáo. */
public final class Stats {
    private Stats() {
    }

    /** Doanh thu theo kỳ (ngày / tháng / năm). revenue chỉ tính đơn Hoàn thành; paid là số tiền đã thu. */
    public record RevenueRow(String period, int totalOrders, int completedOrders,
                             BigDecimal revenue, BigDecimal paid) {
    }

    /** Sản phẩm bán chạy. */
    public record TopProduct(String code, String name, long quantity, BigDecimal amount) {
    }

    /** Thống kê theo nhân viên. */
    public record EmployeeStat(String code, String name, String jobTitle, boolean active,
                               int orderCount, BigDecimal revenue) {
    }

    /** Số liệu cho trang chủ. */
    public record Dashboard(long todayOrders, long processingOrders, long completedThisMonth,
                            BigDecimal revenueThisMonth, long lowStock) {
    }
}
