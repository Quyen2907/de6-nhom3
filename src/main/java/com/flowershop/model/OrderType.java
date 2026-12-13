package com.flowershop.model;

/** Loại đơn: đặt theo mẫu có sẵn hoặc thiết kế riêng theo yêu cầu. */
public enum OrderType {
    TEMPLATE("Theo mẫu"),
    CUSTOM("Thiết kế riêng");

    private final String label;

    OrderType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
