package com.flowershop.view;

import com.flowershop.model.Customer;
import com.flowershop.model.Order;
import com.flowershop.model.Perm;
import com.flowershop.service.CustomerService;
import com.flowershop.service.OrderService;
import com.flowershop.utils.Fmt;
import com.flowershop.utils.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

/** Quản lý khách hàng: thêm, sửa, tìm kiếm, xem lịch sử đặt hàng. Nhân viên chỉ được xem và thêm mới. */
public class CustomerPanel extends BasePanel {
    private final CustomerService service = new CustomerService();
    private final OrderService orderService = new OrderService();
    private final boolean canAdd = Session.can(Perm.CUSTOMER_ADD);
    private final boolean canEdit = Session.can(Perm.CUSTOMER_EDIT);

    private final DefaultTableModel model = UI.model("Mã", "Họ tên", "Số điện thoại", "Email", "Địa chỉ");
    private final JTable table = UI.table(model);
    private final JTextField txtSearch = UI.field(18);
    private final JTextField txtName = UI.field(18);
    private final JTextField txtPhone = UI.field(18);
    private final JTextField txtEmail = UI.field(18);
    private final JTextField txtAddress = UI.field(18);
    private List<Customer> shown = List.of();

    public CustomerPanel() {
        super(Perm.CUSTOMER_VIEW, "Quản lý khách hàng");

        JButton btnSearch = UI.primary("Tìm kiếm");
        JButton btnRefresh = UI.neutral("Làm mới");
        JButton btnHistory = UI.success("Lịch sử đặt hàng");
        btnSearch.addActionListener(e -> reload());
        txtSearch.addActionListener(e -> reload());
        btnRefresh.addActionListener(e -> {
            txtSearch.setText("");
            clearForm();
            reload();
        });
        btnHistory.addActionListener(e -> showHistory());

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.add(UI.toolbar(UI.label("Từ khóa:"), txtSearch, btnSearch, btnRefresh, btnHistory), BorderLayout.NORTH);
        left.add(UI.scroll(table), BorderLayout.CENTER);
        UI.setWidths(table, 50, 170, 110, 170, 260);

        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setBackground(Color.WHITE);
        center.add(left, BorderLayout.CENTER);

        if (canAdd) {
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            buttons.setOpaque(false);
            JButton btnAdd = UI.success("Thêm");
            btnAdd.addActionListener(e -> add());
            buttons.add(btnAdd);
            if (canEdit) {
                JButton btnEdit = UI.primary("Sửa");
                btnEdit.addActionListener(e -> update());
                buttons.add(btnEdit);
            }
            JButton btnClear = UI.neutral("Nhập mới");
            btnClear.addActionListener(e -> clearForm());
            buttons.add(btnClear);

            JPanel form = new FormBuilder()
                    .add("Họ tên *", txtName)
                    .add("Số điện thoại *", txtPhone)
                    .add("Email", txtEmail)
                    .add("Địa chỉ", txtAddress)
                    .addWide(buttons)
                    .build();
            JPanel right = new JPanel(new BorderLayout());
            right.setBackground(Theme.PINK_LIGHT);
            right.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                    new EmptyBorder(10, 10, 10, 10)));
            right.setPreferredSize(new Dimension(340, 0));
            right.add(UI.bold("Thông tin khách hàng"), BorderLayout.NORTH);
            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setOpaque(false);
            wrap.add(form, BorderLayout.NORTH);
            if (!canEdit) {
                wrap.add(UI.hint("Nhân viên chỉ được thêm khách mới."), BorderLayout.SOUTH);
            }
            right.add(wrap, BorderLayout.CENTER);
            center.add(right, BorderLayout.EAST);
        }
        add(center, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillForm();
            }
        });
        reload();
    }

    @Override
    public void reload() {
        String kw = txtSearch.getText();
        run(() -> service.search(kw), list -> {
            shown = list;
            model.setRowCount(0);
            for (Customer c : list) {
                model.addRow(new Object[]{c.id(), c.fullName(), c.phone(),
                        c.email() == null ? "" : c.email(), c.address() == null ? "" : c.address()});
            }
        });
    }

    private Customer selected() {
        int row = table.getSelectedRow();
        return row < 0 || row >= shown.size() ? null : shown.get(row);
    }

    private void fillForm() {
        Customer c = selected();
        if (c == null || !canEdit) {
            return;
        }
        txtName.setText(c.fullName());
        txtPhone.setText(c.phone());
        txtEmail.setText(c.email() == null ? "" : c.email());
        txtAddress.setText(c.address() == null ? "" : c.address());
    }

    private void clearForm() {
        table.clearSelection();
        txtName.setText("");
        txtPhone.setText("");
        txtEmail.setText("");
        txtAddress.setText("");
    }

    private Customer readForm(int id) {
        return new Customer(id, txtName.getText(), txtPhone.getText(), txtEmail.getText(), txtAddress.getText());
    }

    private void add() {
        Customer c = readForm(0);
        exec(() -> service.add(c), "Đã thêm khách hàng", () -> {
            clearForm();
            reload();
        });
    }

    private void update() {
        Customer old = selected();
        if (old == null) {
            UI.warn(this, "Vui lòng chọn một khách hàng trong bảng để sửa");
            return;
        }
        Customer c = readForm(old.id());
        exec(() -> service.update(c), "Đã cập nhật khách hàng", this::reload);
    }

    /** Hộp thoại lịch sử đặt hàng của khách đang chọn. */
    private void showHistory() {
        Customer c = selected();
        if (c == null) {
            UI.warn(this, "Vui lòng chọn một khách hàng trong bảng");
            return;
        }
        run(() -> orderService.historyOfCustomer(c.id()), orders -> {
            DefaultTableModel m = UI.model("Mã đơn", "Ngày đặt", "Người nhận", "Giao lúc", "Tổng tiền", "Trạng thái");
            for (Order o : orders) {
                m.addRow(new Object[]{Fmt.orderCode(o.id()), Fmt.dateTime(o.orderDate()), o.receiverName(),
                        Fmt.dateTime(o.deliveryTime()), Fmt.money(o.total()), o.status().label()});
            }
            JTable t = UI.table(m);
            UI.setWidths(t, 80, 130, 150, 130, 110, 110);
            UI.alignRight(t, 4);
            JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                    "Lịch sử đặt hàng - " + c.fullName(), java.awt.Dialog.ModalityType.APPLICATION_MODAL);
            JPanel content = new JPanel(new BorderLayout(0, 8));
            content.setBorder(new EmptyBorder(12, 12, 12, 12));
            content.setBackground(Color.WHITE);
            content.add(UI.bold(orders.isEmpty() ? "Khách hàng chưa có đơn hàng nào"
                    : "Tổng cộng " + orders.size() + " đơn hàng"), BorderLayout.NORTH);
            content.add(UI.scroll(t), BorderLayout.CENTER);
            dialog.setContentPane(content);
            dialog.setSize(760, 380);
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        });
    }
}
