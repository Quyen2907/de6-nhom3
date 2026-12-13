package com.flowershop.model;

/** Phân loại sản phẩm: hoa, phụ kiện, giỏ quà/mẫu có sẵn. */
public enum ProductType {
    FLOWER("Hoa"),
    ACCESSORY("Phụ kiện"),
    GIFT("Giỏ quà / mẫu");

    private final String label;

    ProductType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
