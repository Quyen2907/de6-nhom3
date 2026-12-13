package com.flowershop.service;

import com.flowershop.dao.DAOUtil;
import com.flowershop.dao.EmployeeDAO;
import com.flowershop.dao.UserDAO;
import com.flowershop.model.Employee;
import com.flowershop.model.Perm;
import com.flowershop.model.Role;
import com.flowershop.model.User;
import com.flowershop.utils.AppException;
import com.flowershop.utils.PermissionException;
import com.flowershop.utils.Session;
import com.flowershop.utils.Validator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** Quản lý nhân sự. Ưu tiên "ngừng hoạt động" thay vì xóa để bảo toàn dữ liệu đơn hàng. */
public class EmployeeService {
    private static final Set<String> GENDERS = Set.of("Nam", "Nữ", "Khác");

    private final EmployeeDAO employees = new EmployeeDAO();
    private final UserDAO users = new UserDAO();

    public List<Employee> search(String keyword, boolean onlyActive) throws SQLException {
        Session.require(Perm.EMPLOYEE_VIEW);
        return employees.search(keyword, onlyActive);
    }

    /** Nhân viên đang làm việc chưa có tài khoản (cho màn hình tạo tài khoản). */
    public List<Employee> listWithoutAccount() throws SQLException {
        Session.require(Perm.ACCOUNT_VIEW);
        return employees.listActiveWithoutAccount();
    }

    /** Thêm nhân viên mới; mã nhân viên tự sinh (NV001, NV002...). */
    public void add(Employee input) throws SQLException {
        Session.require(Perm.EMPLOYEE_EDIT);
        Employee e = validate(input, employees.nextCode(), true);
        try {
            employees.insert(e);
        } catch (SQLException ex) {
            if (DAOUtil.isDuplicate(ex)) {
                throw new AppException("Mã nhân viên bị trùng, vui lòng thử lại");
            }
            throw ex;
        }
    }

    public void update(Employee input) throws SQLException {
        Session.require(Perm.EMPLOYEE_EDIT);
        Employee old = employees.findById(input.id());
        if (old == null) {
            throw new AppException("Không tìm thấy nhân viên");
        }
        employees.update(validate(input, old.code(), old.active()));
    }

    /**
     * Ngừng hoạt động nhân viên và khóa tài khoản liên kết.
     * Quản lý không được ngừng hoạt động nhân viên đang giữ tài khoản quản trị viên / quản lý.
     */
    public void deactivate(int employeeId) throws SQLException {
        Session.require(Perm.EMPLOYEE_EDIT);
        User me = Session.requireUser();
        if (Integer.valueOf(employeeId).equals(me.employeeId())) {
            throw new AppException("Không thể ngừng hoạt động chính nhân viên của tài khoản đang đăng nhập");
        }
        Employee emp = employees.findById(employeeId);
        if (emp == null) {
            throw new AppException("Không tìm thấy nhân viên");
        }
        User account = users.findByEmployeeId(employeeId);
        if (account != null) {
            if (me.role() != Role.ADMIN && account.role() != Role.STAFF) {
                throw new PermissionException(
                        "Chỉ quản trị viên mới được ngừng hoạt động nhân viên có tài khoản quản trị hoặc quản lý");
            }
            if (account.role() == Role.ADMIN && account.active() && users.countActiveAdmins() <= 1) {
                throw new AppException("Không thể ngừng hoạt động quản trị viên cuối cùng");
            }
        }
        employees.setActive(employeeId, false);
    }

    /** Kích hoạt lại nhân viên. Tài khoản (nếu có) vẫn bị khóa cho đến khi được mở khóa ở màn hình Tài khoản. */
    public void activate(int employeeId) throws SQLException {
        Session.require(Perm.EMPLOYEE_EDIT);
        if (employees.findById(employeeId) == null) {
            throw new AppException("Không tìm thấy nhân viên");
        }
        employees.setActive(employeeId, true);
    }

    /** Kiểm tra và chuẩn hóa dữ liệu nhân viên; trả về bản ghi mới đã làm sạch. */
    private Employee validate(Employee e, String code, boolean active) {
        String name = Validator.maxLen(Validator.required(e.fullName(), "Họ và tên"), 100, "Họ và tên");
        String gender = Validator.required(e.gender(), "Giới tính");
        if (!GENDERS.contains(gender)) {
            throw new AppException("Giới tính không hợp lệ");
        }
        LocalDate birth = e.birthDate();
        if (birth == null) {
            throw new AppException("Ngày sinh không được để trống");
        }
        if (birth.plusYears(16).isAfter(LocalDate.now())) {
            throw new AppException("Nhân viên phải đủ 16 tuổi");
        }
        if (birth.isBefore(LocalDate.of(1930, 1, 1))) {
            throw new AppException("Ngày sinh không hợp lệ");
        }
        String phone = Validator.phone(e.phone(), "Số điện thoại");
        String email = Validator.maxLen(Validator.email(e.email()), 100, "Email");
        String address = Validator.maxLen(Validator.optional(e.address()), 200, "Địa chỉ");
        String job = Validator.maxLen(Validator.required(e.jobTitle(), "Chức vụ"), 100, "Chức vụ");
        if (e.hireDate() == null) {
            throw new AppException("Ngày vào làm không được để trống");
        }
        return new Employee(e.id(), code, name, birth, gender, phone, address, email, job, e.hireDate(), active);
    }
}
