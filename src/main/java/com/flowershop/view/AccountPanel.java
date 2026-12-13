package com.flowershop.view;

import com.flowershop.model.Employee;
import com.flowershop.model.Perm;
import com.flowershop.model.Role;
import com.flowershop.model.User;
import com.flowershop.service.AuthService;
import com.flowershop.service.EmployeeService;
import com.flowershop.utils.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Quản lý tài khoản và phân quyền.
 * Quản trị viên: toàn quyền (kể cả đổi vai trò). Quản lý: chỉ tạo / khóa / đặt lại mật khẩu tài khoản nhân viên.
 */
public class AccountPanel extends BasePanel {
    private final AuthService auth = new AuthService();
    private final EmployeeService employees = new EmployeeService();
    private final boolean canManage = Session.can(Perm.ACCOUNT_MANAGE);
    private final boolean canChangeRole = Session.can(Perm.ACCOUNT_CHANGE_ROLE);

    private final DefaultTableModel model = UI.model("Tên đăng nhập", "Nhân viên", "Mã NV", "Vai trò", "Trạng thái");
    private final JTable table = UI.table(model);
    private final JComboBox<Employee> cbEmployee = new JComboBox<>();
    private final JTextField txtUsername = UI.field(16);
    private final JPasswordField txtPassword = UI.passwordField(16);
    private final JComboBox<Role> cbRole = new JComboBox<>();
    private List<User> shown = List.of();

    public AccountPanel() {
        super(Perm.ACCOUNT_VIEW, "Quản lý tài khoản và phân quyền");
        UI.styleCombo(cbEmployee);
        UI.styleCombo(cbRole);
        UI.setLabels(cbEmployee, e -> e.code() + " - " + e.fullName());

        // Quản trị viên chọn được mọi vai trò; quản lý chỉ được tạo tài khoản nhân viên
        if (canChangeRole) {
            for (Role r : Role.values()) {
                cbRole.addItem(r);
            }
            cbRole.setSelectedItem(Role.STAFF);
        } else {
            cbRole.addItem(Role.STAFF);
        }

        JButton btnRefresh = UI.neutral("Làm mới");
        btnRefresh.addActionListener(e -> reload());

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.add(UI.toolbar(btnRefresh), BorderLayout.NORTH);
        left.add(UI.scroll(table), BorderLayout.CENTER);
        UI.setWidths(table, 120, 170, 70, 110, 100);

        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setBackground(Color.WHITE);
        center.add(left, BorderLayout.CENTER);

        if (canManage) {
            JButton btnCreate = UI.success("Tạo tài khoản");
            btnCreate.addActionListener(e -> create());
            JPanel createButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            createButtons.setOpaque(false);
            createButtons.add(btnCreate);

            JButton btnLock = UI.danger("Khóa / Mở khóa");
            JButton btnReset = UI.primary("Đặt lại mật khẩu");
            btnLock.addActionListener(e -> toggleLock());
            btnReset.addActionListener(e -> resetPassword());
            JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            actionButtons.setOpaque(false);
            actionButtons.add(btnLock);
            actionButtons.add(btnReset);
            if (canChangeRole) {
                JButton btnRole = UI.primary("Đổi vai trò");
                btnRole.addActionListener(e -> changeRole());
                actionButtons.add(btnRole);
            }

            JPanel form = new FormBuilder()
                    .add("Nhân viên *", cbEmployee)
                    .add("Tên đăng nhập *", txtUsername)
                    .add("Mật khẩu *", txtPassword)
                    .add("Vai trò *", cbRole)
                    .addWide(createButtons)
                    .build();
            JPanel right = new JPanel(new BorderLayout(0, 10));
            right.setBackground(Theme.PINK_LIGHT);
            right.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                    new EmptyBorder(10, 10, 10, 10)));
            right.setPreferredSize(new Dimension(380, 0));
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            top.add(UI.bold("Tạo tài khoản mới"), BorderLayout.NORTH);
            top.add(form, BorderLayout.CENTER);
            JPanel bottom = new JPanel(new BorderLayout());
            bottom.setOpaque(false);
            bottom.add(UI.bold("Thao tác với tài khoản đang chọn"), BorderLayout.NORTH);
            bottom.add(actionButtons, BorderLayout.CENTER);
            if (!canChangeRole) {
                bottom.add(UI.hint("Quản lý không được thay đổi quyền quản trị."), BorderLayout.SOUTH);
            }
            right.add(top, BorderLayout.NORTH);
            right.add(bottom, BorderLayout.CENTER);
            center.add(right, BorderLayout.EAST);
        }
        add(center, BorderLayout.CENTER);
        reload();
    }

    @Override
    public void reload() {
        run(auth::listAccounts, list -> {
            shown = list;
            model.setRowCount(0);
            for (User u : list) {
                model.addRow(new Object[]{u.username(), u.fullName(), u.employeeCode() == null ? "" : u.employeeCode(),
                        u.role().label(), u.active() ? "Hoạt động" : "Đã khóa"});
            }
        });
        if (canManage) {
            run(employees::listWithoutAccount, list -> {
                cbEmployee.removeAllItems();
                list.forEach(cbEmployee::addItem);
            });
        }
    }

    private User selected() {
        int row = table.getSelectedRow();
        return row < 0 || row >= shown.size() ? null : shown.get(row);
    }

    private void create() {
        Employee emp = (Employee) cbEmployee.getSelectedItem();
        String username = txtUsername.getText();
        String password = new String(txtPassword.getPassword());
        Role role = (Role) cbRole.getSelectedItem();
        Integer empId = emp == null ? null : emp.id();
        exec(() -> auth.createAccount(username, password, role, empId), "Đã tạo tài khoản", () -> {
            txtUsername.setText("");
            txtPassword.setText("");
            reload();
        });
    }

    private void toggleLock() {
        User u = selected();
        if (u == null) {
            UI.warn(this, "Vui lòng chọn một tài khoản trong bảng");
            return;
        }
        boolean newActive = !u.active();
        String verb = newActive ? "mở khóa" : "khóa";
        if (!UI.confirm(this, "Bạn có chắc muốn " + verb + " tài khoản \"" + u.username() + "\"?")) {
            return;
        }
        exec(() -> auth.setActive(u.id(), newActive), "Đã " + verb + " tài khoản", this::reload);
    }

    private void resetPassword() {
        User u = selected();
        if (u == null) {
            UI.warn(this, "Vui lòng chọn một tài khoản trong bảng");
            return;
        }
        JPasswordField pw = UI.passwordField(18);
        int ok = JOptionPane.showConfirmDialog(this, new Object[]{"Nhập mật khẩu mới cho \"" + u.username()
                + "\" (ít nhất 6 ký tự):", pw}, "Đặt lại mật khẩu", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        String newPw = new String(pw.getPassword());
        exec(() -> auth.resetPassword(u.id(), newPw), "Đã đặt lại mật khẩu", null);
    }

    private void changeRole() {
        User u = selected();
        if (u == null) {
            UI.warn(this, "Vui lòng chọn một tài khoản trong bảng");
            return;
        }
        JComboBox<Role> cb = new JComboBox<>(Role.values());
        cb.setSelectedItem(u.role());
        int ok = JOptionPane.showConfirmDialog(this, new Object[]{"Chọn vai trò mới cho \"" + u.username() + "\":", cb},
                "Đổi vai trò", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        Role newRole = (Role) cb.getSelectedItem();
        exec(() -> auth.changeRole(u.id(), newRole), "Đã đổi vai trò", this::reload);
    }
}
