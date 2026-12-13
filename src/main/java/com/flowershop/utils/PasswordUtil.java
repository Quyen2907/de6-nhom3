package com.flowershop.utils;

import org.mindrot.jbcrypt.BCrypt;

/** Mã hóa và kiểm tra mật khẩu bằng BCrypt. Không bao giờ lưu mật khẩu dạng văn bản thuần. */
public final class PasswordUtil {
    private PasswordUtil() {
    }

    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(10));
    }

    public static boolean verify(String plain, String hash) {
        if (plain == null || hash == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(plain, hash);
        } catch (IllegalArgumentException e) {
            // Hash trong DB không đúng định dạng BCrypt
            return false;
        }
    }
}
