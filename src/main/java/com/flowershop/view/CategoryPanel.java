package com.flowershop.view;

import com.flowershop.model.Category;
import com.flowershop.model.Perm;
import com.flowershop.service.CatalogService;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

/** Quản lý danh mục: thêm, sửa, xóa, tìm kiếm, làm mới. */
public class CategoryPanel extends BasePanel {
    private final CatalogService service = new CatalogService();
    private final DefaultTableModel model = UI.model("Mã", "Tên danh mục", "Mô tả");
    private final JTable table = UI.table(model);
    private final JTextField txtSearch = UI.field(18);
    private final JTextField txtName = UI.field(20);
    private final JTextArea txtDesc = UI.area(4, 20);
    private List<Category> all = List.of();
    private List<Category> shown = List.of();

    public CategoryPanel() {
        super(Perm.CATEGORY_EDIT, "Quản lý danh mục");

        JButton btnSearch = UI.primary("Tìm kiếm");
        JButton btnRefresh = UI.neutral("Làm mới");
        btnSearch.addActionListener(e -> applyFilter());
        btnRefresh.addActionListener(e -> {
            txtSearch.setText("");
            clearForm();
            reload();
        });
        txtSearch.addActionListener(e -> applyFilter());

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.add(UI.toolbar(UI.label("Từ khóa:"), txtSearch, btnSearch, btnRefresh), BorderLayout.NORTH);
        left.add(UI.scroll(table), BorderLayout.CENTER);
        UI.setWidths(table, 50, 220, 380);

        JButton btnAdd = UI.success("Thêm");
        JButton btnEdit = UI.primary("Sửa");
        JButton btnDelete = UI.danger("Xóa");
        JButton btnClear = UI.neutral("Nhập mới");
        btnAdd.addActionListener(e -> add());
        btnEdit.addActionListener(e -> update());
        btnDelete.addActionListener(e -> delete());
        btnClear.addActionListener(e -> clearForm());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.setOpaque(false);
        buttons.add(btnAdd);
        buttons.add(btnEdit);
        buttons.add(btnDelete);
        buttons.add(btnClear);

        JPanel form = new FormBuilder()
                .add("Tên danh mục *", txtName)
                .add("Mô tả", UI.scroll(txtDesc))
                .addWide(buttons)
                .build();
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.PINK_LIGHT);
        right.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(Theme.BORDER),
                new javax.swing.border.EmptyBorder(10, 10, 10, 10)));
        right.setPreferredSize(new Dimension(360, 0));
        JPanel formWrap = new JPanel(new BorderLayout());
        formWrap.setOpaque(false);
        formWrap.add(UI.bold("Thông tin danh mục"), BorderLayout.NORTH);
        formWrap.add(form, BorderLayout.CENTER);
        right.add(formWrap, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setBackground(Color.WHITE);
        center.add(left, BorderLayout.CENTER);
        center.add(right, BorderLayout.EAST);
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
        run(service::listCategories, list -> {
            all = list;
            applyFilter();
        });
    }

    private void applyFilter() {
        String kw = txtSearch.getText().trim().toLowerCase();
        shown = all.stream().filter(c -> kw.isEmpty() || c.name().toLowerCase().contains(kw)
                || (c.description() != null && c.description().toLowerCase().contains(kw))).toList();
        model.setRowCount(0);
        for (Category c : shown) {
            model.addRow(new Object[]{c.id(), c.name(), c.description() == null ? "" : c.description()});
        }
    }

    private Category selected() {
        int row = table.getSelectedRow();
        return row < 0 || row >= shown.size() ? null : shown.get(row);
    }

    private void fillForm() {
        Category c = selected();
        if (c != null) {
            txtName.setText(c.name());
            txtDesc.setText(c.description() == null ? "" : c.description());
        }
    }

    private void clearForm() {
        table.clearSelection();
        txtName.setText("");
        txtDesc.setText("");
        txtName.requestFocusInWindow();
    }

    private void add() {
        String name = txtName.getText();
        String desc = txtDesc.getText();
        exec(() -> service.addCategory(name, desc), "Đã thêm danh mục", () -> {
            clearForm();
            reload();
        });
    }

    private void update() {
        Category c = selected();
        if (c == null) {
            UI.warn(this, "Vui lòng chọn một danh mục trong bảng để sửa");
            return;
        }
        String name = txtName.getText();
        String desc = txtDesc.getText();
        exec(() -> service.updateCategory(c.id(), name, desc), "Đã cập nhật danh mục", this::reload);
    }

    private void delete() {
        Category c = selected();
        if (c == null) {
            UI.warn(this, "Vui lòng chọn một danh mục trong bảng để xóa");
            return;
        }
        if (!UI.confirm(this, "Bạn có chắc muốn xóa danh mục \"" + c.name() + "\"?")) {
            return;
        }
        exec(() -> service.deleteCategory(c.id()), "Đã xóa danh mục", () -> {
            clearForm();
            reload();
        });
    }
}
