package com.flowershop;

import com.flowershop.view.LoginFrame;
import com.flowershop.view.Theme;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Điểm khởi động chương trình: đặt giao diện rồi mở màn hình đăng nhập. */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // dùng giao diện mặc định của Swing
        }
        Theme.apply();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
