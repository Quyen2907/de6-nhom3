package com.flowershop.service;

import com.flowershop.dao.PaymentDAO;
import com.flowershop.model.Order;
import com.flowershop.model.Payment;
import com.flowershop.model.PaymentMethod;
import com.flowershop.model.Perm;
import com.flowershop.utils.AppException;
import com.flowershop.utils.Session;
import com.flowershop.utils.Validator;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Ghi nhận thanh toán. Nhân viên chỉ được GHI NHẬN thanh toán cho đơn của mình;
 * việc xóa khoản thanh toán chỉ dành cho quản lý / quản trị viên.
 */
public class PaymentService {
    private final PaymentDAO payments = new PaymentDAO();
    private final OrderService orders = new OrderService();

    /** Danh sách đơn để thanh toán; onlyUnpaid = true chỉ giữ các đơn còn phải thu và chưa hủy. */
    public List<Order> searchOrders(String keyword, boolean onlyUnpaid) throws SQLException {
        Session.require(Perm.PAYMENT_VIEW);
        List<Order> list = orders.search(keyword, null, null);
        if (onlyUnpaid) {
            list = list.stream()
                    .filter(o -> o.remaining().signum() > 0
                            && o.status() != com.flowershop.model.OrderStatus.CANCELLED)
                    .toList();
        }
        return list;
    }

    public List<Payment> listByOrder(int orderId) throws SQLException {
        Session.require(Perm.PAYMENT_VIEW);
        orders.get(orderId); // kiểm tra quyền xem đơn
        return payments.listByOrder(orderId);
    }

    public void add(int orderId, BigDecimal amount, PaymentMethod method, String note) throws SQLException {
        Session.require(Perm.PAYMENT_ADD);
        orders.get(orderId);
        Validator.positive(amount, "Số tiền thanh toán");
        if (method == null) {
            throw new AppException("Vui lòng chọn phương thức thanh toán");
        }
        String n = Validator.maxLen(Validator.optional(note), 200, "Ghi chú");
        Integer employeeId = Session.requireUser().employeeId();
        if (employeeId == null) {
            throw new AppException("Tài khoản chưa liên kết với nhân viên nên không thể ghi nhận thanh toán");
        }
        payments.add(orderId, amount, method, n, employeeId);
    }

    public void delete(int paymentId) throws SQLException {
        Session.require(Perm.PAYMENT_DELETE);
        payments.delete(paymentId);
    }
}
