package com.flowershop.service;

import com.flowershop.dao.CustomerDAO;
import com.flowershop.dao.DAOUtil;
import com.flowershop.model.Customer;
import com.flowershop.model.Perm;
import com.flowershop.utils.AppException;
import com.flowershop.utils.Session;
import com.flowershop.utils.Validator;

import java.sql.SQLException;
import java.util.List;

/** Quản lý khách hàng. Nhân viên được xem và thêm khách mới (cần để tạo đơn), không được sửa. */
public class CustomerService {
    private final CustomerDAO customers = new CustomerDAO();

    public List<Customer> search(String keyword) throws SQLException {
        Session.require(Perm.CUSTOMER_VIEW);
        return customers.search(keyword);
    }

    /** Thêm khách hàng, trả về mã khách hàng mới. */
    public int add(Customer input) throws SQLException {
        Session.require(Perm.CUSTOMER_ADD);
        try {
            return customers.insert(validate(input));
        } catch (SQLException e) {
            if (DAOUtil.isDuplicate(e)) {
                throw new AppException("Số điện thoại này đã thuộc về một khách hàng khác");
            }
            throw e;
        }
    }

    public void update(Customer input) throws SQLException {
        Session.require(Perm.CUSTOMER_EDIT);
        try {
            customers.update(validate(input));
        } catch (SQLException e) {
            if (DAOUtil.isDuplicate(e)) {
                throw new AppException("Số điện thoại này đã thuộc về một khách hàng khác");
            }
            throw e;
        }
    }

    private Customer validate(Customer c) {
        String name = Validator.maxLen(Validator.required(c.fullName(), "Họ tên khách hàng"), 100, "Họ tên");
        String phone = Validator.phone(c.phone(), "Số điện thoại");
        String email = Validator.maxLen(Validator.email(c.email()), 100, "Email");
        String address = Validator.maxLen(Validator.optional(c.address()), 200, "Địa chỉ");
        return new Customer(c.id(), name, phone, email, address);
    }
}
