package com.flowershop.model;

/**
 * Danh sách các quyền (permission) trong phần mềm.
 * Mỗi vai trò (Role) được gán một tập quyền; service sẽ kiểm tra quyền trước khi xử lý.
 */
public enum Perm {
    DASHBOARD,
    EMPLOYEE_VIEW, EMPLOYEE_EDIT,
    ACCOUNT_VIEW, ACCOUNT_MANAGE, ACCOUNT_CHANGE_ROLE,
    CATEGORY_EDIT,
    PRODUCT_VIEW, PRODUCT_EDIT,
    CUSTOMER_VIEW, CUSTOMER_ADD, CUSTOMER_EDIT,
    ORDER_CREATE, ORDER_VIEW_ALL, ORDER_VIEW_OWN, ORDER_UPDATE, ORDER_CANCEL,
    PAYMENT_VIEW, PAYMENT_ADD, PAYMENT_DELETE,
    REPORT_VIEW
}
