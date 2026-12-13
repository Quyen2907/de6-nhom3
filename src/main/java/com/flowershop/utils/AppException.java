package com.flowershop.utils;

/** Lỗi nghiệp vụ (dữ liệu không hợp lệ, vi phạm quy tắc...). Thông điệp là tiếng Việt, hiển thị trực tiếp cho người dùng. */
public class AppException extends RuntimeException {
    public AppException(String message) {
        super(message);
    }
}
