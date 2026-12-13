package com.flowershop.utils;

import com.flowershop.model.Perm;
import com.flowershop.model.User;

/** Lưu người dùng đang đăng nhập và cung cấp hàm kiểm tra quyền dùng chung cho giao diện và service. */
public final class Session {
    private static User current;

    private Session() {
    }

    public static void login(User user) {
        current = user;
    }

    public static void logout() {
        current = null;
    }

    public static User user() {
        return current;
    }

    /** Lấy người dùng hiện tại; chưa đăng nhập thì báo lỗi. */
    public static User requireUser() {
        if (current == null) {
            throw new AppException("Bạn chưa đăng nhập");
        }
        return current;
    }

    public static boolean can(Perm perm) {
        return current != null && current.role().has(perm);
    }

    /** Kiểm tra quyền; không đủ quyền thì ném PermissionException. Dùng ở service và constructor của màn hình quản trị. */
    public static void require(Perm perm) {
        if (!can(perm)) {
            throw new PermissionException("Bạn không có quyền thực hiện chức năng này");
        }
    }
}
