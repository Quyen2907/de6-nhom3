package com.flowershop.model;

/** Tài khoản đăng nhập (không chứa mật khẩu). employeeId có thể null nếu chưa liên kết nhân viên. */
public record User(int id, String username, Role role, Integer employeeId, String employeeCode,
                   String fullName, boolean active) {
}
