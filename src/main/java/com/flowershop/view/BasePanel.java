package com.flowershop.view;

import com.flowershop.model.Perm;
import com.flowershop.utils.Session;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.util.function.Consumer;

/**
 * Lớp cha của các màn hình chức năng.
 * Constructor kiểm tra quyền: nếu người dùng không đủ quyền thì KHÔNG thể tạo màn hình
 * (chặn việc gọi trực tiếp màn hình quản trị dù nút menu có bị ẩn hay không).
 */
public abstract class BasePanel extends JPanel {

    protected BasePanel(Perm required, String title) {
        Session.require(required);
        setLayout(new BorderLayout(0, 10));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(14, 16, 14, 16));
        add(UI.title(title), BorderLayout.NORTH);
    }

    /** Nạp lại dữ liệu từ SQL Server (gọi mỗi khi chuyển sang màn hình này). */
    public abstract void reload();

    /** Chạy công việc nền; lỗi tự hiện hộp thoại. */
    protected <T> void run(Async.Task<T> task, Consumer<T> onSuccess) {
        Async.run(this, task, onSuccess);
    }

    /** Thao tác không trả kết quả (thêm / sửa / xóa...). */
    @FunctionalInterface
    protected interface Action {
        void run() throws Exception;
    }

    /**
     * Chạy thao tác ở luồng nền; thành công thì hiện thông báo okMessage (nếu có) rồi chạy "after".
     * Thất bại thì hiện hộp thoại lỗi và KHÔNG chạy "after".
     */
    protected void exec(Action action, String okMessage, Runnable after) {
        Async.run(this, () -> {
            action.run();
            return Boolean.TRUE;
        }, ok -> {
            if (okMessage != null) {
                UI.info(this, okMessage);
            }
            if (after != null) {
                after.run();
            }
        });
    }
}
