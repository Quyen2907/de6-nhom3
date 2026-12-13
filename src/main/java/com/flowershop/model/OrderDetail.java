package com.flowershop.model;

import java.math.BigDecimal;

/** Một dòng chi tiết đơn hàng; unitPrice là đơn giá tại thời điểm đặt hàng. */
public record OrderDetail(int productId, String productCode, String productName,
                          int quantity, BigDecimal unitPrice) {

    /** Thành tiền = số lượng x đơn giá. */
    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
