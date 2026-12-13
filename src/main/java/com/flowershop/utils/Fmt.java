package com.flowershop.utils;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/** Định dạng và đọc ngày giờ, tiền tệ, mã đơn hàng theo kiểu Việt Nam. */
public final class Fmt {
    private Fmt() {
    }

    /** dd/MM/yyyy (STRICT: không chấp nhận ngày không tồn tại như 31/02). */
    public static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    /** dd/MM/yyyy HH:mm */
    public static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    /** 1500000 -> "1.500.000 đ" */
    public static String money(BigDecimal v) {
        DecimalFormat df = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN")));
        return df.format(v == null ? BigDecimal.ZERO : v) + " đ";
    }

    /** Rút gọn số tiền để ghi trên biểu đồ: 1.250.000 -> "1,3 tr". */
    public static String compact(BigDecimal v) {
        double d = v == null ? 0 : v.doubleValue();
        if (d >= 1e9) {
            return one(d / 1e9) + " tỷ";
        }
        if (d >= 1e6) {
            return one(d / 1e6) + " tr";
        }
        if (d >= 1e3) {
            return one(d / 1e3) + "k";
        }
        return String.valueOf((long) d);
    }

    private static String one(double x) {
        String s = String.format(Locale.ROOT, "%.1f", x);
        if (s.endsWith(".0")) {
            s = s.substring(0, s.length() - 2);
        }
        return s.replace('.', ',');
    }

    public static String date(LocalDate d) {
        return d == null ? "" : DATE.format(d);
    }

    public static String dateTime(LocalDateTime d) {
        return d == null ? "" : DATE_TIME.format(d);
    }

    /** Mã đơn hàng hiển thị: 3 -> "DH0003". */
    public static String orderCode(int id) {
        return String.format("DH%04d", id);
    }

    /** Đọc mã đơn người dùng gõ ("DH0003", "dh3", "3") thành số; trả null nếu không có chữ số. */
    public static Integer orderIdFromCode(String text) {
        if (text == null) {
            return null;
        }
        String digits = text.replaceAll("\\D", "");
        if (digits.isEmpty() || digits.length() > 9) {
            return null;
        }
        return Integer.valueOf(digits);
    }

    /** Đọc số tiền người dùng nhập ("1.500.000", "1500000 đ"). Để trống = 0. */
    public static BigDecimal parseMoney(String text, String label) {
        if (text == null || text.isBlank()) {
            return BigDecimal.ZERO;
        }
        String digits = text.replaceAll("[\\s.,đĐ]", "");
        if (!digits.matches("\\d{1,12}")) {
            throw new AppException(label + " không hợp lệ (chỉ nhập số nguyên không âm)");
        }
        return new BigDecimal(digits);
    }

    public static LocalDate parseDate(String text, String label) {
        try {
            return LocalDate.parse(text == null ? "" : text.trim(), DATE);
        } catch (DateTimeParseException e) {
            throw new AppException(label + " không hợp lệ (định dạng dd/MM/yyyy)");
        }
    }

    /** Như parseDate nhưng để trống thì trả null. */
    public static LocalDate parseDateOrNull(String text, String label) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return parseDate(text, label);
    }

    public static LocalDateTime parseDateTime(String text, String label) {
        try {
            return LocalDateTime.parse(text == null ? "" : text.trim(), DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new AppException(label + " không hợp lệ (định dạng dd/MM/yyyy HH:mm)");
        }
    }
}
