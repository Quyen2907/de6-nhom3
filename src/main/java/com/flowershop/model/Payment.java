package com.flowershop.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một lần thanh toán của đơn hàng. */
public record Payment(int id, int orderId, BigDecimal amount, LocalDateTime paymentDate,
                      PaymentMethod method, String employeeName, String note) {
}
