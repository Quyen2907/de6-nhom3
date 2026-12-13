package com.flowershop.database;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Lớp kết nối SQL Server DUY NHẤT của chương trình.
 * Thông tin kết nối (server, instance, port, database, user, password) đọc từ file config/db.properties,
 * không viết cứng ở nơi khác.
 */
public final class DBConnection {
    /** File cấu hình, tính từ thư mục chạy chương trình (thư mục gốc dự án). */
    private static final Path CONFIG_FILE = Paths.get("config", "db.properties");

    private static Properties config = load();

    private DBConnection() {
    }

    /** Giá trị mặc định khi chưa có file cấu hình. */
    private static Properties defaults() {
        Properties p = new Properties();
        p.setProperty("server", "localhost");
        p.setProperty("instance", "");
        p.setProperty("port", "1433");
        p.setProperty("database", "FlowerShopDB");
        p.setProperty("user", "sa");
        p.setProperty("password", "");
        p.setProperty("encrypt", "true");
        p.setProperty("trustServerCertificate", "true");
        return p;
    }

    private static Properties load() {
        Properties p = defaults();
        if (Files.exists(CONFIG_FILE)) {
            try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
                // Đọc bằng UTF-8 để hỗ trợ mật khẩu có ký tự đặc biệt
                p.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            } catch (IOException e) {
                System.err.println("Không đọc được " + CONFIG_FILE + ": " + e.getMessage());
            }
        }
        return p;
    }

    /** Bản sao cấu hình hiện tại (để hiển thị trong hộp thoại cấu hình). */
    public static Properties getConfig() {
        Properties copy = new Properties();
        copy.putAll(config);
        return copy;
    }

    /** Lưu cấu hình mới ra file config/db.properties và dùng ngay cho các lần kết nối sau. */
    public static void saveConfig(Properties newConfig) throws IOException {
        Properties merged = defaults();
        merged.putAll(newConfig);
        Files.createDirectories(CONFIG_FILE.getParent());
        try (OutputStream out = Files.newOutputStream(CONFIG_FILE)) {
            merged.store(new java.io.OutputStreamWriter(out, java.nio.charset.StandardCharsets.UTF_8),
                    "Cau hinh ket noi SQL Server - Flower Shop Management System");
        }
        config = merged;
    }

    /** Tạo chuỗi JDBC từ cấu hình. Có instance thì dùng server\instance, ngược lại dùng server:port. */
    public static String buildUrl(Properties p) {
        StringBuilder url = new StringBuilder("jdbc:sqlserver://").append(p.getProperty("server", "localhost").trim());
        String instance = p.getProperty("instance", "").trim();
        if (!instance.isEmpty()) {
            url.append('\\').append(instance);
        } else {
            url.append(':').append(p.getProperty("port", "1433").trim());
        }
        url.append(";databaseName=").append(p.getProperty("database", "FlowerShopDB").trim());
        url.append(";encrypt=").append(p.getProperty("encrypt", "true").trim());
        url.append(";trustServerCertificate=").append(p.getProperty("trustServerCertificate", "true").trim());
        url.append(";loginTimeout=10");
        return url.toString();
    }

    public static String buildUrl() {
        return buildUrl(config);
    }

    /** Mở kết nối mới. Người gọi phải đóng bằng try-with-resources. */
    public static Connection getConnection() throws SQLException {
        return open(config);
    }

    private static Connection open(Properties p) throws SQLException {
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Thiếu Microsoft JDBC Driver for SQL Server (kiểm tra pom.xml / Maven)", e);
        }
        return DriverManager.getConnection(buildUrl(p), p.getProperty("user", "").trim(), p.getProperty("password", ""));
    }

    /** Kiểm tra kết nối bằng cấu hình hiện tại. Trả null nếu thành công, ngược lại trả thông báo lỗi. */
    public static String testConnection() {
        return testConnection(config);
    }

    /** Kiểm tra kết nối bằng một cấu hình bất kỳ (dùng khi người dùng đang sửa trong hộp thoại, chưa lưu). */
    public static String testConnection(Properties p) {
        try (Connection c = open(p)) {
            return c.isValid(5) ? null : "Kết nối không hợp lệ";
        } catch (SQLException e) {
            return e.getMessage();
        }
    }
}
