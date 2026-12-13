package com.flowershop.model;

/** Trạng thái đơn hàng (lưu mã tiếng Anh trong DB, hiển thị nhãn tiếng Việt). */
public enum OrderStatus {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    PREPARING("Đang chuẩn bị"),
    DELIVERING("Đang giao"),
    COMPLETED("Hoàn thành"),
    CANCELLED("Đã hủy");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Đơn đã kết thúc (hoàn thành / hủy) thì không đổi trạng thái nữa. */
    public boolean isFinal() {
        return this == COMPLETED || this == CANCELLED;
    }

    @Override
    public String toString() {
        return label;
    }
}
