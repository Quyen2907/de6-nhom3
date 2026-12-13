package com.flowershop.service;

import com.flowershop.dao.DAOUtil;
import com.flowershop.dao.EmployeeDAO;
import com.flowershop.dao.UserDAO;
import com.flowershop.model.Employee;
import com.flowershop.model.Perm;
import com.flowershop.model.Role;
import com.flowershop.model.User;
import com.flowershop.utils.AppException;
import com.flowershop.utils.PasswordUtil;
import com.flowershop.utils.PermissionException;
import com.flowershop.utils.Session;
import com.flowershop.utils.Validator;

import java.sql.SQLException;
import java.util.List;

/**
 * Đăng nhập, quản lý tài khoản và phân quyền.
 * Mọi quy tắc phân quyền được kiểm tra Ở ĐÂY (tầng nghiệp vụ), không chỉ ẩn nút trên giao diện.
 */
public class AuthService {
    private final UserDAO users = new UserDAO();
    private final EmployeeDAO employees = new EmployeeDAO();

    /** Đăng nhập: kiểm tra mật khẩu BCrypt, tài khoản chưa bị khóa, nhân viên còn làm việc. */
    public User login(String username, String password) throws SQLException {
        String name = Validator.required(username, "Tên đăng nhập");
        if (password == null || password.isEmpty()) {
            throw new AppException("Mật khẩu không được để trống");
        }
        UserDAO.LoginInfo info = users.findLogin(name);
        // Cùng một thông báo cho "sai tên" và "sai mật khẩu" để không lộ tài khoản nào tồn tại
        if (info == null || !PasswordUtil.verify(password, info.passwordHash())) {
            throw new AppException("Sai tên đăng nhập hoặc mật khẩu");
        }
        if (!info.user().active()) {
            throw new AppException("Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên");
        }
        if (!info.employeeActive()) {
            throw new AppException("Nhân viên đã ngừng hoạt động nên không thể đăng nhập");
        }
        Session.login(info.user());
        return info.user();
    }

    public void logout() {
        Session.logout();
    }

    /** Quản trị viên thấy mọi tài khoản; quản lý chỉ thấy tài khoản nhân viên. */
    public List<User> listAccounts() throws SQLException {
        Session.require(Perm.ACCOUNT_VIEW);
        Role only = Session.requireUser().role() == Role.ADMIN ? null : Role.STAFF;
        return users.list(only);
    }

    /** Tạo tài khoản cho nhân viên. Quản lý chỉ được tạo tài khoản vai trò STAFF. */
    public void createAccount(String username, String password, Role role, Integer employeeId) throws SQLException {
        Session.require(Perm.ACCOUNT_MANAGE);
        if (Session.requireUser().role() != Role.ADMIN && role != Role.STAFF) {
            throw new PermissionException("Quản lý chỉ được tạo tài khoản vai trò Nhân viên");
        }
        String name = Validator.required(username, "Tên đăng nhập");
        if (!name.matches("[A-Za-z0-9_.]{4,30}")) {
            throw new AppException("Tên đăng nhập gồm 4-30 ký tự: chữ không dấu, số, dấu chấm hoặc gạch dưới");
        }
        checkPassword(password);
        if (role == null) {
            throw new AppException("Vui lòng chọn vai trò");
        }
        if (employeeId == null) {
            throw new AppException("Vui lòng chọn nhân viên để liên kết với tài khoản");
        }
        Employee emp = employees.findById(employeeId);
        if (emp == null) {
            throw new AppException("Không tìm thấy nhân viên");
        }
        if (!emp.active()) {
            throw new AppException("Nhân viên đã nghỉ việc, không thể tạo tài khoản");
        }
        if (users.findByEmployeeId(employeeId) != null) {
            throw new AppException("Nhân viên này đã có tài khoản");
        }
        if (users.usernameExists(name)) {
            throw new AppException("Tên đăng nhập đã tồn tại");
        }
        try {
            users.insert(name, PasswordUtil.hash(password), role, employeeId);
        } catch (SQLException e) {
            if (DAOUtil.isDuplicate(e)) {
                throw new AppException("Tên đăng nhập hoặc nhân viên này đã có tài khoản");
            }
            throw e;
        }
    }

    /** Đổi vai trò: CHỈ quản trị viên (quyền ACCOUNT_CHANGE_ROLE). Không tự đổi vai trò của mình. */
    public void changeRole(int userId, Role newRole) throws SQLException {
        Session.require(Perm.ACCOUNT_CHANGE_ROLE);
        if (newRole == null) {
            throw new AppException("Vui lòng chọn vai trò mới");
        }
        User target = users.findById(userId);
        if (target == null) {
            throw new AppException("Không tìm thấy tài khoản");
        }
        if (target.id() == Session.requireUser().id()) {
            throw new AppException("Không thể tự đổi vai trò của chính mình");
        }
        if (target.role() == newRole) {
            return;
        }
        if (target.role() == Role.ADMIN && target.active() && users.countActiveAdmins() <= 1) {
            throw new AppException("Không thể hạ quyền quản trị viên cuối cùng");
        }
        users.updateRole(userId, newRole);
    }

    /** Khóa / mở khóa tài khoản. Quản lý chỉ thao tác được trên tài khoản nhân viên. */
    public void setActive(int userId, boolean active) throws SQLException {
        User target = loadManageableTarget(userId);
        if (target.id() == Session.requireUser().id()) {
            throw new AppException("Không thể khóa hoặc mở khóa chính tài khoản đang đăng nhập");
        }
        if (active) {
            if (target.employeeId() != null) {
                Employee emp = employees.findById(target.employeeId());
                if (emp != null && !emp.active()) {
                    throw new AppException("Nhân viên đã nghỉ việc. Hãy kích hoạt lại nhân viên trước khi mở khóa tài khoản");
                }
            }
        } else if (target.role() == Role.ADMIN && target.active() && users.countActiveAdmins() <= 1) {
            throw new AppException("Không thể khóa quản trị viên cuối cùng");
        }
        users.setActive(userId, active);
    }

    /** Đặt lại mật khẩu cho tài khoản (quản trị viên: bất kỳ; quản lý: chỉ tài khoản nhân viên). */
    public void resetPassword(int userId, String newPassword) throws SQLException {
        loadManageableTarget(userId);
        checkPassword(newPassword);
        users.updateHash(userId, PasswordUtil.hash(newPassword));
    }

    /** Người dùng tự đổi mật khẩu của mình (phải nhập đúng mật khẩu cũ). */
    public void changeOwnPassword(String oldPassword, String newPassword) throws SQLException {
        User me = Session.requireUser();
        if (!PasswordUtil.verify(oldPassword, users.findHash(me.id()))) {
            throw new AppException("Mật khẩu hiện tại không đúng");
        }
        checkPassword(newPassword);
        if (newPassword.equals(oldPassword)) {
            throw new AppException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        users.updateHash(me.id(), PasswordUtil.hash(newPassword));
    }

    /** Lấy tài khoản đích từ DB (không tin dữ liệu giao diện) và kiểm tra người dùng hiện tại được phép quản lý nó. */
    private User loadManageableTarget(int userId) throws SQLException {
        Session.require(Perm.ACCOUNT_MANAGE);
        User target = users.findById(userId);
        if (target == null) {
            throw new AppException("Không tìm thấy tài khoản");
        }
        if (Session.requireUser().role() != Role.ADMIN && target.role() != Role.STAFF) {
            throw new PermissionException("Bạn chỉ được quản lý tài khoản của nhân viên");
        }
        return target;
    }

    private void checkPassword(String password) {
        if (password == null || password.length() < 6) {
            throw new AppException("Mật khẩu phải có ít nhất 6 ký tự");
        }
        if (password.length() > 72) {
            throw new AppException("Mật khẩu tối đa 72 ký tự");
        }
    }
}
