package com.flowershop.utils;

/** Người dùng không đủ quyền thực hiện thao tác. */
public class PermissionException extends AppException {
    public PermissionException(String message) {
        super(message);
    }
}
