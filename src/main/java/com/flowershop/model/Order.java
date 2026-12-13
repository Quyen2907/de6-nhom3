package com.flowershop.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Đơn hàng kèm thông tin người nhận/giao hàng và số tiền đã thanh toán. */
public record Order(int id, int customerId, String customerName, int employeeId, String employeeName,
                    LocalDateTime orderDate, OrderType type,
                    String receiverName, String receiverPhone, String address, LocalDateTime deliveryTime,
                    String greeting, String deliveryNote, String customNote,
                    BigDecimal deliveryFee, BigDecimal discount, BigDecimal total,
                    OrderStatus status, BigDecimal paid) {

    /** Số tiền còn phải thu. */
    public BigDecimal remaining() {
        BigDecimal r = total.subtract(paid);
        return r.signum() < 0 ? BigDecimal.ZERO : r;
    }

    /** Trạng thái thanh toán hiển thị trên giao diện. */
    public String paymentLabel() {
        if (paid.signum() == 0) {
            return "Chưa thanh toán";
        }
        return paid.compareTo(total) >= 0 ? "Đã thanh toán" : "Thanh toán một phần";
    }
}
