package com.flowershop.service;

import com.flowershop.dao.OrderDAO;
import com.flowershop.model.Order;
import com.flowershop.model.OrderDetail;
import com.flowershop.model.OrderDraft;
import com.flowershop.model.OrderStatus;
import com.flowershop.model.Perm;
import com.flowershop.model.Stats;
import com.flowershop.model.User;
import com.flowershop.utils.AppException;
import com.flowershop.utils.Fmt;
import com.flowershop.utils.PermissionException;
import com.flowershop.utils.Session;
import com.flowershop.utils.Validator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tạo và theo dõi đơn hàng.
 * Quản lý / quản trị viên xem được mọi đơn; nhân viên (STAFF) chỉ xem và xử lý đơn do chính mình phụ trách.
 */
public class OrderService {
    private final OrderDAO orders = new OrderDAO();

    /** Phạm vi xem đơn: null = tất cả đơn; ngược lại chỉ đơn của nhân viên có mã này. */
    private Integer scope() {
        User me = Session.requireUser();
        if (me.role().has(Perm.ORDER_VIEW_ALL)) {
            return null;
        }
        Session.require(Perm.ORDER_VIEW_OWN);
        if (me.employeeId() == null) {
            throw new AppException("Tài khoản chưa liên kết với nhân viên nên chưa có đơn hàng nào");
        }
        return me.employeeId();
    }

    /** Tìm đơn theo mã đơn, tên/SĐT khách, tên người nhận, ngày đặt, trạng thái. */
    public List<Order> search(String keyword, LocalDate date, OrderStatus status) throws SQLException {
        return orders.search(keyword, Fmt.orderIdFromCode(keyword), date, status, scope(), null);
    }

    /** Lịch sử đặt hàng của một khách hàng (nhân viên chỉ thấy các đơn của mình). */
    public List<Order> historyOfCustomer(int customerId) throws SQLException {
        Session.require(Perm.CUSTOMER_VIEW);
        return orders.search(null, null, null, null, scope(), customerId);
    }

    /** Lấy một đơn và kiểm tra người dùng có quyền xem đơn đó. */
    public Order get(int orderId) throws SQLException {
        Integer scope = scope();
        Order o = orders.findById(orderId);
        if (o == null) {
            throw new AppException("Không tìm thấy đơn hàng " + Fmt.orderCode(orderId));
        }
        if (scope != null && scope.intValue() != o.employeeId()) {
            throw new PermissionException("Bạn không có quyền xem đơn hàng này");
        }
        return o;
    }

    public List<OrderDetail> details(int orderId) throws SQLException {
        get(orderId);
        return orders.details(orderId);
    }

    /**
     * Tạo đơn hàng mới. Nhân viên phụ trách là người đang đăng nhập.
     * Tổng tiền do database tính lại từ giá hiện tại, không lấy từ giao diện.
     */
    public int create(OrderDraft d) throws SQLException {
        Session.require(Perm.ORDER_CREATE);
        User me = Session.requireUser();
        if (me.employeeId() == null) {
            throw new AppException("Tài khoản chưa liên kết với nhân viên nên không thể tạo đơn hàng");
        }
        if (d == null || d.items() == null || d.items().isEmpty()) {
            throw new AppException("Đơn hàng chưa có sản phẩm nào");
        }
        if (d.customerId() <= 0) {
            throw new AppException("Vui lòng chọn khách hàng");
        }
        if (d.type() == null) {
            throw new AppException("Loại đơn hàng không hợp lệ");
        }
        String receiver = Validator.maxLen(Validator.required(d.receiverName(), "Tên người nhận"), 100, "Tên người nhận");
        String phone = Validator.phone(d.receiverPhone(), "Số điện thoại người nhận");
        String address = Validator.maxLen(Validator.required(d.address(), "Địa chỉ giao hàng"), 300, "Địa chỉ giao hàng");
        if (d.deliveryTime() == null) {
            throw new AppException("Thời gian giao hàng không được để trống");
        }
        if (d.deliveryTime().isBefore(LocalDateTime.now())) {
            throw new AppException("Thời gian giao hàng phải sau thời điểm hiện tại");
        }
        Validator.notNegative(d.deliveryFee(), "Phí giao hàng");
        Validator.notNegative(d.discount(), "Giảm giá");
        String greeting = Validator.maxLen(Validator.optional(d.greeting()), 500, "Lời chúc");
        String deliveryNote = Validator.maxLen(Validator.optional(d.deliveryNote()), 300, "Ghi chú giao hàng");
        String customNote = Validator.maxLen(Validator.optional(d.customNote()), 500, "Ghi chú yêu cầu riêng");

        // Gộp các dòng trùng sản phẩm và kiểm tra số lượng
        Map<Integer, Integer> merged = new LinkedHashMap<>();
        for (OrderDraft.Item item : d.items()) {
            if (item.quantity() <= 0 || item.quantity() > 9999) {
                throw new AppException("Số lượng mỗi sản phẩm phải từ 1 đến 9999");
            }
            merged.merge(item.productId(), item.quantity(), Integer::sum);
        }
        List<OrderDraft.Item> items = new ArrayList<>();
        merged.forEach((id, qty) -> items.add(new OrderDraft.Item(id, qty)));

        OrderDraft clean = new OrderDraft(d.customerId(), d.type(), receiver, phone, address, d.deliveryTime(),
                greeting, deliveryNote, customNote, d.deliveryFee(), d.discount(), items);
        return orders.create(clean, me.employeeId());
    }

    /** Cập nhật trạng thái. Hủy đơn chỉ dành cho quản lý / quản trị viên. */
    public void updateStatus(int orderId, OrderStatus newStatus) throws SQLException {
        Session.require(Perm.ORDER_UPDATE);
        if (newStatus == null) {
            throw new AppException("Vui lòng chọn trạng thái mới");
        }
        if (newStatus == OrderStatus.CANCELLED && !Session.can(Perm.ORDER_CANCEL)) {
            throw new PermissionException("Chỉ quản lý hoặc quản trị viên mới được hủy đơn hàng");
        }
        get(orderId); // kiểm tra người dùng có được phép xử lý đơn này
        orders.updateStatus(orderId, newStatus);
    }

    /** Số liệu trang chủ (nhân viên chỉ thấy số liệu đơn của mình). */
    public Stats.Dashboard dashboard() throws SQLException {
        Session.require(Perm.DASHBOARD);
        return orders.dashboard(scope());
    }
}
