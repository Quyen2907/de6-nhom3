package com.flowershop.model;

/** Phương thức thanh toán. */
public enum PaymentMethod {
    CASH("Tiền mặt"),
    TRANSFER("Chuyển khoản");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
