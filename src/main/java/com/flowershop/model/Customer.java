package com.flowershop.model;

/** Khách hàng. */
public record Customer(int id, String fullName, String phone, String email, String address) {
    @Override
    public String toString() {
        return fullName + " - " + phone;
    }
}
