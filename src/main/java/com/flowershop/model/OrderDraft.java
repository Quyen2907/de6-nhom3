package com.flowershop.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dữ liệu một đơn hàng do giao diện gửi lên để tạo mới.
 * Đơn giá KHÔNG nằm trong draft: tầng dữ liệu tự lấy giá hiện tại từ database để tránh bị sửa giá.
 */
public record OrderDraft(int customerId, OrderType type,
                         String receiverName, String receiverPhone, String address,
                         LocalDateTime deliveryTime, String greeting, String deliveryNote, String customNote,
                         BigDecimal deliveryFee, BigDecimal discount, List<Item> items) {

    /** Một dòng sản phẩm trong đơn: mã sản phẩm + số lượng. */
    public record Item(int productId, int quantity) {
    }
}
