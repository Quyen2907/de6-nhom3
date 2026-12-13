package com.flowershop.model;

import java.time.LocalDate;

/** Nhân viên. active = true: đang làm việc, false: đã nghỉ (ngừng hoạt động). */
public record Employee(int id, String code, String fullName, LocalDate birthDate, String gender,
                       String phone, String address, String email, String jobTitle,
                       LocalDate hireDate, boolean active) {
}
