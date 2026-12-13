package com.flowershop.model;

/** Mức thống kê doanh thu: theo ngày, tháng hoặc năm. */
public enum Granularity {
    DAY("Theo ngày"),
    MONTH("Theo tháng"),
    YEAR("Theo năm");

    private final String label;

    Granularity(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
