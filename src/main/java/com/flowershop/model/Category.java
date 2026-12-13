package com.flowershop.model;

/** Danh mục sản phẩm. toString() dùng để hiển thị trong JComboBox. */
public record Category(int id, String name, String description) {
    @Override
    public String toString() {
        return name;
    }
}
