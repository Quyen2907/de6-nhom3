package com.flowershop.model;

import java.util.EnumSet;
import java.util.Set;

/** Vai trò người dùng và tập quyền tương ứng. */
public enum Role {
    /** Quản trị viên: toàn quyền. */
    ADMIN("Quản trị viên", EnumSet.allOf(Perm.class)),

    /** Quản lý: mọi quyền, trừ việc đổi vai trò (không được thay đổi quyền quản trị). */
    MANAGER("Quản lý", EnumSet.complementOf(EnumSet.of(Perm.ACCOUNT_CHANGE_ROLE))),

    /** Nhân viên: xem sản phẩm/khách hàng, tạo đơn, ghi nhận thanh toán, xử lý đơn của mình. */
    STAFF("Nhân viên", EnumSet.of(
            Perm.DASHBOARD, Perm.PRODUCT_VIEW, Perm.CUSTOMER_VIEW, Perm.CUSTOMER_ADD,
            Perm.ORDER_CREATE, Perm.ORDER_VIEW_OWN, Perm.ORDER_UPDATE,
            Perm.PAYMENT_VIEW, Perm.PAYMENT_ADD));

    private final String label;
    private final Set<Perm> perms;

    Role(String label, Set<Perm> perms) {
        this.label = label;
        this.perms = perms;
    }

    public boolean has(Perm perm) {
        return perms.contains(perm);
    }

    public String label() {
        return label;
    }

    public static Role fromCode(String code) {
        return Role.valueOf(code.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
