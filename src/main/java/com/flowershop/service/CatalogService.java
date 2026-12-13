package com.flowershop.service;

import com.flowershop.dao.CategoryDAO;
import com.flowershop.dao.DAOUtil;
import com.flowershop.dao.ProductDAO;
import com.flowershop.model.Category;
import com.flowershop.model.Perm;
import com.flowershop.model.Product;
import com.flowershop.model.ProductType;
import com.flowershop.utils.AppException;
import com.flowershop.utils.Session;
import com.flowershop.utils.Validator;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/** Quản lý danh mục và sản phẩm (hoa, phụ kiện, giỏ quà mẫu). */
public class CatalogService {
    private final CategoryDAO categories = new CategoryDAO();
    private final ProductDAO products = new ProductDAO();

    // ---------- Danh mục ----------

    public List<Category> listCategories() throws SQLException {
        Session.require(Perm.PRODUCT_VIEW);
        return categories.list();
    }

    public void addCategory(String name, String description) throws SQLException {
        Session.require(Perm.CATEGORY_EDIT);
        String n = Validator.maxLen(Validator.required(name, "Tên danh mục"), 100, "Tên danh mục");
        String d = Validator.maxLen(Validator.optional(description), 300, "Mô tả");
        try {
            categories.insert(n, d);
        } catch (SQLException e) {
            throw translate(e, "Tên danh mục đã tồn tại", null);
        }
    }

    public void updateCategory(int id, String name, String description) throws SQLException {
        Session.require(Perm.CATEGORY_EDIT);
        String n = Validator.maxLen(Validator.required(name, "Tên danh mục"), 100, "Tên danh mục");
        String d = Validator.maxLen(Validator.optional(description), 300, "Mô tả");
        try {
            categories.update(id, n, d);
        } catch (SQLException e) {
            throw translate(e, "Tên danh mục đã tồn tại", null);
        }
    }

    public void deleteCategory(int id) throws SQLException {
        Session.require(Perm.CATEGORY_EDIT);
        try {
            categories.delete(id);
        } catch (SQLException e) {
            throw translate(e, null, "Danh mục đang có sản phẩm, không thể xóa. Hãy chuyển sản phẩm sang danh mục khác trước");
        }
    }

    // ---------- Sản phẩm ----------

    /** Tìm sản phẩm; onlyActive = true chỉ lấy sản phẩm đang bán (dùng khi tạo đơn). */
    public List<Product> searchProducts(String keyword, ProductType type, Integer categoryId, boolean onlyActive)
            throws SQLException {
        Session.require(Perm.PRODUCT_VIEW);
        return products.search(keyword, type, categoryId, onlyActive);
    }

    public void addProduct(Product input) throws SQLException {
        Session.require(Perm.PRODUCT_EDIT);
        try {
            products.insert(validate(input));
        } catch (SQLException e) {
            throw translate(e, "Mã sản phẩm đã tồn tại", null);
        }
    }

    public void updateProduct(Product input) throws SQLException {
        Session.require(Perm.PRODUCT_EDIT);
        try {
            products.update(validate(input));
        } catch (SQLException e) {
            throw translate(e, "Mã sản phẩm đã tồn tại", null);
        }
    }

    public void deleteProduct(int id) throws SQLException {
        Session.require(Perm.PRODUCT_EDIT);
        try {
            products.delete(id);
        } catch (SQLException e) {
            throw translate(e, null,
                    "Sản phẩm đã có trong đơn hàng nên không thể xóa. Hãy bỏ chọn \"Đang bán\" để ngừng bán sản phẩm");
        }
    }

    private Product validate(Product p) {
        String code = Validator.maxLen(Validator.required(p.code(), "Mã sản phẩm"), 20, "Mã sản phẩm");
        String name = Validator.maxLen(Validator.required(p.name(), "Tên sản phẩm"), 150, "Tên sản phẩm");
        if (p.categoryId() <= 0) {
            throw new AppException("Vui lòng chọn danh mục");
        }
        if (p.type() == null) {
            throw new AppException("Vui lòng chọn loại sản phẩm");
        }
        BigDecimal price = p.price();
        Validator.notNegative(price, "Đơn giá");
        if (p.stock() < 0) {
            throw new AppException("Số lượng tồn kho không được âm");
        }
        String desc = Validator.maxLen(Validator.optional(p.description()), 500, "Mô tả");
        return new Product(p.id(), code, name, p.categoryId(), p.categoryName(), p.type(), price, p.stock(), desc,
                p.active());
    }

    /** Đổi lỗi SQL Server thành thông báo dễ hiểu; lỗi khác thì ném lại nguyên bản. */
    private SQLException translate(SQLException e, String duplicateMsg, String foreignKeyMsg) {
        if (duplicateMsg != null && DAOUtil.isDuplicate(e)) {
            throw new AppException(duplicateMsg);
        }
        if (foreignKeyMsg != null && DAOUtil.isForeignKeyViolation(e)) {
            throw new AppException(foreignKeyMsg);
        }
        return e;
    }
}
