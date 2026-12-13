package com.flowershop.view;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Window;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Chạy thao tác database ở luồng nền (SwingWorker) để giao diện không bị treo;
 * kết quả được trả về luồng giao diện (EDT) để cập nhật.
 */
public final class Async {
    private Async() {
    }

    /** Công việc chạy nền, có thể ném lỗi. */
    @FunctionalInterface
    public interface Task<T> {
        T call() throws Exception;
    }

    public static <T> void run(Component parent, Task<T> task, Consumer<T> onSuccess) {
        run(parent, task, onSuccess, null);
    }

    /**
     * @param parent    thành phần dùng để hiện con trỏ chờ và làm cha của hộp thoại lỗi
     * @param onSuccess chạy trên EDT khi thành công
     * @param onError   chạy trên EDT khi lỗi; null thì hiện hộp thoại lỗi mặc định
     */
    public static <T> void run(Component parent, Task<T> task, Consumer<T> onSuccess, Consumer<Exception> onError) {
        Window window = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        if (window != null) {
            window.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                if (window != null) {
                    window.setCursor(Cursor.getDefaultCursor());
                }
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    Exception ex = cause instanceof Exception x ? x : new RuntimeException(cause);
                    if (onError != null) {
                        onError.accept(ex);
                    } else {
                        UI.showError(parent, ex);
                    }
                }
            }
        }.execute();
    }
}
