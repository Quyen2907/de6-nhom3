package com.flowershop.utils;

import java.math.BigDecimal;

/** Các hàm kiểm tra dữ liệu đầu vào. Dữ liệu sai sẽ ném AppException với thông báo tiếng Việt. */
public final class Validator {
    private Validator() {
    }

    /** Bắt buộc nhập; trả về chuỗi đã cắt khoảng trắng. */
    public static String required(String v, String label) {
        if (v == null || v.isBlank()) {
            throw new AppException(label + " không được để trống");
        }
        return v.trim();
    }

    /** Không bắt buộc: chuỗi rỗng -> null. */
    public static String optional(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    /** Số điện thoại Việt Nam: 10-11 chữ số, bắt đầu bằng 0. Trả về dạng đã bỏ khoảng trắng, dấu chấm, gạch ngang. */
    public static String phone(String v, String label) {
        String p = required(v, label).replaceAll("[\\s.\\-]", "");
        if (!p.matches("0\\d{9,10}")) {
            throw new AppException(label + " không hợp lệ (10-11 chữ số, bắt đầu bằng 0)");
        }
        return p;
    }

    /** Email không bắt buộc, nhưng nếu nhập phải đúng định dạng. */
    public static String email(String v) {
        String e = optional(v);
        if (e != null && !e.matches("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+")) {
            throw new AppException("Email không hợp lệ");
        }
        return e;
    }

    public static String maxLen(String v, int max, String label) {
        if (v != null && v.length() > max) {
            throw new AppException(label + " quá dài (tối đa " + max + " ký tự)");
        }
        return v;
    }

    /** Đọc số nguyên trong khoảng [min, max]. */
    public static int integer(String v, String label, int min, int max) {
        String t = v == null ? "" : v.trim();
        if (!t.matches("-?\\d{1,9}")) {
            throw new AppException(label + " phải là số nguyên");
        }
        int n = Integer.parseInt(t);
        if (n < min || n > max) {
            throw new AppException(label + " phải từ " + min + " đến " + max);
        }
        return n;
    }

    public static void positive(BigDecimal v, String label) {
        if (v == null || v.signum() <= 0) {
            throw new AppException(label + " phải lớn hơn 0");
        }
    }

    public static void notNegative(BigDecimal v, String label) {
        if (v == null || v.signum() < 0) {
            throw new AppException(label + " không được âm");
        }
    }
}
