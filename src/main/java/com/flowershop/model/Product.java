package com.flowershop.model;

import java.math.BigDecimal;

/** Sản phẩm: hoa, phụ kiện hoặc giỏ quà/mẫu có sẵn. */
public record Product(int id, String code, String name, int categoryId, String categoryName,
                      ProductType type, BigDecimal price, int stock, String description,
                      boolean active) {
}
