/* =====================================================================
   FLOWER SHOP MANAGEMENT SYSTEM - FlowerShopDB.sql
   Phần mềm quản lý cửa hàng hoa và thiết kế giỏ quà theo yêu cầu
   Hệ quản trị: Microsoft SQL Server (T-SQL) - chạy được trên SSMS 22

   CÁCH CHẠY:
     1. Mở file này trong SSMS (File > Open > File...).
     2. Nhấn Execute (F5) để chạy TOÀN BỘ script.
     3. Script có thể chạy lại nhiều lần: không xóa database hay dữ liệu cũ,
        chỉ tạo những gì còn thiếu và chỉ thêm dữ liệu mẫu khi bảng còn trống.

   TÀI KHOẢN MẪU (mật khẩu được lưu dạng BCrypt hash):
     admin    / admin123     (Quản trị viên)
     manager  / manager123   (Quản lý)
     staff1   / staff123     (Nhân viên)
     staff2   / staff123     (Nhân viên)

   MÃ TRẠNG THÁI LƯU TRONG DATABASE (giao diện hiển thị tiếng Việt):
     orders.status : PENDING = Chờ xác nhận, CONFIRMED = Đã xác nhận,
                     PREPARING = Đang chuẩn bị, DELIVERING = Đang giao,
                     COMPLETED = Hoàn thành, CANCELLED = Đã hủy
   ===================================================================== */

SET NOCOUNT ON;
GO

/* ---------------------------------------------------------------------
   1. TẠO DATABASE (nếu chưa tồn tại)
   --------------------------------------------------------------------- */
IF DB_ID(N'FlowerShopDB') IS NULL
BEGIN
    CREATE DATABASE FlowerShopDB;
END
GO

/* ---------------------------------------------------------------------
   2. CHỌN DATABASE
   --------------------------------------------------------------------- */
USE FlowerShopDB;
GO

SET QUOTED_IDENTIFIER ON;
GO

/* ---------------------------------------------------------------------
   3. TẠO BẢNG + KHÓA CHÍNH + KHÓA NGOẠI + RÀNG BUỘC
   --------------------------------------------------------------------- */

-- 3.1 roles: vai trò người dùng (ADMIN, MANAGER, STAFF)
IF OBJECT_ID(N'dbo.roles', N'U') IS NULL
CREATE TABLE dbo.roles (
    role_id     INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_roles PRIMARY KEY,
    role_name   VARCHAR(20)       NOT NULL CONSTRAINT UQ_roles_name UNIQUE,
    description NVARCHAR(200)     NULL
);
GO

-- 3.2 employees: thông tin nhân viên
IF OBJECT_ID(N'dbo.employees', N'U') IS NULL
CREATE TABLE dbo.employees (
    employee_id   INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_employees PRIMARY KEY,
    employee_code VARCHAR(20)       NOT NULL CONSTRAINT UQ_employees_code UNIQUE,
    full_name     NVARCHAR(100)     NOT NULL,
    birth_date    DATE              NULL,
    gender        NVARCHAR(10)      NULL
                  CONSTRAINT CK_employees_gender CHECK (gender IN (N'Nam', N'Nữ', N'Khác')),
    phone         VARCHAR(15)       NULL,
    address       NVARCHAR(200)     NULL,
    email         VARCHAR(100)      NULL,
    job_title     NVARCHAR(100)     NULL,
    hire_date     DATE              NOT NULL CONSTRAINT DF_employees_hire DEFAULT (CAST(GETDATE() AS DATE)),
    status        VARCHAR(10)       NOT NULL CONSTRAINT DF_employees_status DEFAULT ('ACTIVE')
                  CONSTRAINT CK_employees_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);
GO

-- 3.3 users: tài khoản đăng nhập (mật khẩu đã băm BCrypt), liên kết nhân viên + vai trò
IF OBJECT_ID(N'dbo.users', N'U') IS NULL
CREATE TABLE dbo.users (
    user_id       INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_users PRIMARY KEY,
    username      VARCHAR(50)       NOT NULL CONSTRAINT UQ_users_username UNIQUE,
    password_hash VARCHAR(100)      NOT NULL,
    role_id       INT               NOT NULL
                  CONSTRAINT FK_users_roles FOREIGN KEY REFERENCES dbo.roles(role_id),
    employee_id   INT               NULL
                  CONSTRAINT FK_users_employees FOREIGN KEY REFERENCES dbo.employees(employee_id),
    is_active     BIT               NOT NULL CONSTRAINT DF_users_active DEFAULT (1),
    created_at    DATETIME2(0)      NOT NULL CONSTRAINT DF_users_created DEFAULT (SYSDATETIME())
);
GO

-- Mỗi nhân viên chỉ có tối đa một tài khoản
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'UX_users_employee' AND object_id = OBJECT_ID(N'dbo.users'))
    CREATE UNIQUE INDEX UX_users_employee ON dbo.users(employee_id) WHERE employee_id IS NOT NULL;
GO

-- 3.4 categories: danh mục hoa và phụ kiện
IF OBJECT_ID(N'dbo.categories', N'U') IS NULL
CREATE TABLE dbo.categories (
    category_id   INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_categories PRIMARY KEY,
    category_name NVARCHAR(100)     NOT NULL CONSTRAINT UQ_categories_name UNIQUE,
    description   NVARCHAR(300)     NULL
);
GO

-- 3.5 products: hoa (FLOWER), phụ kiện (ACCESSORY), giỏ quà / mẫu có sẵn (GIFT)
IF OBJECT_ID(N'dbo.products', N'U') IS NULL
CREATE TABLE dbo.products (
    product_id   INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_products PRIMARY KEY,
    product_code VARCHAR(20)       NOT NULL CONSTRAINT UQ_products_code UNIQUE,
    product_name NVARCHAR(150)     NOT NULL,
    category_id  INT               NOT NULL
                 CONSTRAINT FK_products_categories FOREIGN KEY REFERENCES dbo.categories(category_id),
    product_type VARCHAR(10)       NOT NULL
                 CONSTRAINT CK_products_type CHECK (product_type IN ('FLOWER', 'ACCESSORY', 'GIFT')),
    price        DECIMAL(18,0)     NOT NULL CONSTRAINT CK_products_price CHECK (price >= 0),
    stock        INT               NOT NULL CONSTRAINT DF_products_stock DEFAULT (0)
                 CONSTRAINT CK_products_stock CHECK (stock >= 0),
    description  NVARCHAR(500)     NULL,
    is_active    BIT               NOT NULL CONSTRAINT DF_products_active DEFAULT (1)
);
GO

-- 3.6 customers: khách hàng
IF OBJECT_ID(N'dbo.customers', N'U') IS NULL
CREATE TABLE dbo.customers (
    customer_id INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_customers PRIMARY KEY,
    full_name   NVARCHAR(100)     NOT NULL,
    phone       VARCHAR(15)       NOT NULL CONSTRAINT UQ_customers_phone UNIQUE,
    email       VARCHAR(100)      NULL,
    address     NVARCHAR(200)     NULL,
    created_at  DATETIME2(0)      NOT NULL CONSTRAINT DF_customers_created DEFAULT (SYSDATETIME())
);
GO

-- 3.7 orders: đơn hàng + thông tin người nhận / giao hàng + nhân viên phụ trách
IF OBJECT_ID(N'dbo.orders', N'U') IS NULL
CREATE TABLE dbo.orders (
    order_id         INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_orders PRIMARY KEY,
    customer_id      INT               NOT NULL
                     CONSTRAINT FK_orders_customers FOREIGN KEY REFERENCES dbo.customers(customer_id),
    employee_id      INT               NOT NULL
                     CONSTRAINT FK_orders_employees FOREIGN KEY REFERENCES dbo.employees(employee_id),
    order_date       DATETIME2(0)      NOT NULL CONSTRAINT DF_orders_date DEFAULT (SYSDATETIME()),
    order_type       VARCHAR(10)       NOT NULL
                     CONSTRAINT CK_orders_type CHECK (order_type IN ('TEMPLATE', 'CUSTOM')),
    receiver_name    NVARCHAR(100)     NOT NULL,
    receiver_phone   VARCHAR(15)       NOT NULL,
    delivery_address NVARCHAR(300)     NOT NULL,
    delivery_time    DATETIME2(0)      NOT NULL,
    greeting_message NVARCHAR(500)     NULL,
    delivery_note    NVARCHAR(300)     NULL,
    custom_note      NVARCHAR(500)     NULL,
    delivery_fee     DECIMAL(18,0)     NOT NULL CONSTRAINT DF_orders_fee DEFAULT (0)
                     CONSTRAINT CK_orders_fee CHECK (delivery_fee >= 0),
    discount         DECIMAL(18,0)     NOT NULL CONSTRAINT DF_orders_discount DEFAULT (0)
                     CONSTRAINT CK_orders_discount CHECK (discount >= 0),
    total_amount     DECIMAL(18,0)     NOT NULL CONSTRAINT DF_orders_total DEFAULT (0)
                     CONSTRAINT CK_orders_total CHECK (total_amount >= 0),
    status           VARCHAR(15)       NOT NULL CONSTRAINT DF_orders_status DEFAULT ('PENDING')
                     CONSTRAINT CK_orders_status CHECK (status IN
                         ('PENDING', 'CONFIRMED', 'PREPARING', 'DELIVERING', 'COMPLETED', 'CANCELLED'))
);
GO

-- 3.8 order_details: chi tiết đơn hàng, lưu ĐƠN GIÁ TẠI THỜI ĐIỂM ĐẶT HÀNG
IF OBJECT_ID(N'dbo.order_details', N'U') IS NULL
CREATE TABLE dbo.order_details (
    order_detail_id INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_order_details PRIMARY KEY,
    order_id        INT               NOT NULL
                    CONSTRAINT FK_details_orders FOREIGN KEY REFERENCES dbo.orders(order_id),
    product_id      INT               NOT NULL
                    CONSTRAINT FK_details_products FOREIGN KEY REFERENCES dbo.products(product_id),
    quantity        INT               NOT NULL CONSTRAINT CK_details_qty CHECK (quantity > 0),
    unit_price      DECIMAL(18,0)     NOT NULL CONSTRAINT CK_details_price CHECK (unit_price >= 0),
    CONSTRAINT UQ_details_order_product UNIQUE (order_id, product_id)
);
GO

-- 3.9 payments: thanh toán (tiền mặt / chuyển khoản), ghi nhận nhân viên thu tiền
IF OBJECT_ID(N'dbo.payments', N'U') IS NULL
CREATE TABLE dbo.payments (
    payment_id   INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_payments PRIMARY KEY,
    order_id     INT               NOT NULL
                 CONSTRAINT FK_payments_orders FOREIGN KEY REFERENCES dbo.orders(order_id),
    amount       DECIMAL(18,0)     NOT NULL CONSTRAINT CK_payments_amount CHECK (amount > 0),
    payment_date DATETIME2(0)      NOT NULL CONSTRAINT DF_payments_date DEFAULT (SYSDATETIME()),
    method       VARCHAR(10)       NOT NULL
                 CONSTRAINT CK_payments_method CHECK (method IN ('CASH', 'TRANSFER')),
    employee_id  INT               NOT NULL
                 CONSTRAINT FK_payments_employees FOREIGN KEY REFERENCES dbo.employees(employee_id),
    note         NVARCHAR(200)     NULL
);
GO

-- Chỉ mục giúp tìm kiếm và thống kê nhanh hơn
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_orders_date' AND object_id = OBJECT_ID(N'dbo.orders'))
    CREATE INDEX IX_orders_date ON dbo.orders(order_date);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_orders_employee' AND object_id = OBJECT_ID(N'dbo.orders'))
    CREATE INDEX IX_orders_employee ON dbo.orders(employee_id);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_payments_order' AND object_id = OBJECT_ID(N'dbo.payments'))
    CREATE INDEX IX_payments_order ON dbo.payments(order_id);
GO

/* ---------------------------------------------------------------------
   4. DỮ LIỆU MẪU (chỉ thêm khi bảng còn trống -> chạy lại không bị trùng)
   --------------------------------------------------------------------- */

-- 4.1 Vai trò
IF NOT EXISTS (SELECT 1 FROM dbo.roles)
INSERT INTO dbo.roles (role_name, description) VALUES
    ('ADMIN',   N'Quản trị viên - toàn quyền sử dụng phần mềm'),
    ('MANAGER', N'Quản lý - quản lý nhân viên, sản phẩm, đơn hàng, báo cáo'),
    ('STAFF',   N'Nhân viên - tạo đơn, ghi nhận thanh toán, xem đơn của mình');
GO

-- 4.2 Nhân viên (NV005 đã nghỉ việc, không có tài khoản)
IF NOT EXISTS (SELECT 1 FROM dbo.employees)
INSERT INTO dbo.employees (employee_code, full_name, birth_date, gender, phone, address, email, job_title, hire_date, status) VALUES
    ('NV001', N'Nguyễn Quốc Quản', '1985-03-12', N'Nam', '0901234567', N'12 Tràng Tiền, Hoàn Kiếm, Hà Nội', 'admin@flowershop.vn',   N'Quản trị hệ thống',   '2020-01-02', 'ACTIVE'),
    ('NV002', N'Trần Thị Mai',      '1990-07-25', N'Nữ',  '0902345678', N'45 Kim Mã, Ba Đình, Hà Nội',       'mai.tran@flowershop.vn', N'Quản lý cửa hàng',   '2021-03-15', 'ACTIVE'),
    ('NV003', N'Lê Văn Hùng',       '1998-11-05', N'Nam', '0903456789', N'8 Đội Cấn, Ba Đình, Hà Nội',       'hung.le@flowershop.vn',  N'Nhân viên bán hàng', '2023-06-01', 'ACTIVE'),
    ('NV004', N'Phạm Thu Hà',       '2000-02-18', N'Nữ',  '0904567890', N'102 Cầu Giấy, Hà Nội',             'ha.pham@flowershop.vn',  N'Nhân viên bán hàng', '2024-02-20', 'ACTIVE'),
    ('NV005', N'Võ Minh Tuấn',      '1996-09-30', N'Nam', '0905678901', N'27 Nguyễn Trãi, Thanh Xuân, Hà Nội', NULL,                      N'Nhân viên giao hàng','2022-08-08', 'INACTIVE');
GO

-- 4.3 Tài khoản (mật khẩu BCrypt: admin123 / manager123 / staff123)
IF NOT EXISTS (SELECT 1 FROM dbo.users)
INSERT INTO dbo.users (username, password_hash, role_id, employee_id)
SELECT v.username, v.pw_hash, r.role_id, e.employee_id
FROM (VALUES
    ('admin',   '$2a$10$l783n4Mc5dgHEvmoFQ.mc./ytX9pUMaoPCi5nyD2cADWr7K2srrj2', 'ADMIN',   'NV001'),
    ('manager', '$2a$10$pLjdNM0Za8vY0AcEJRVCaOf7n0rjZHLJqB.JX.ZRcS39b6k8AygFS', 'MANAGER', 'NV002'),
    ('staff1',  '$2a$10$6zBUBL9.zdbYlxcZSRxeyOF7Fg5cmgERaTW413uVAk0IKTqCRlPf2', 'STAFF',   'NV003'),
    ('staff2',  '$2a$10$6zBUBL9.zdbYlxcZSRxeyOF7Fg5cmgERaTW413uVAk0IKTqCRlPf2', 'STAFF',   'NV004')
) AS v(username, pw_hash, role_name, emp_code)
JOIN dbo.roles     r ON r.role_name     = v.role_name
JOIN dbo.employees e ON e.employee_code = v.emp_code;
GO

-- 4.4 Danh mục
IF NOT EXISTS (SELECT 1 FROM dbo.categories)
INSERT INTO dbo.categories (category_name, description) VALUES
    (N'Hoa hồng',                 N'Các loại hoa hồng tươi'),
    (N'Hoa ly và hoa lan',        N'Hoa ly, hoa lan hồ điệp'),
    (N'Hoa hướng dương và hoa khác', N'Hướng dương, cẩm chướng, baby...'),
    (N'Phụ kiện trang trí',       N'Giấy gói, nơ, thiệp, giỏ, hộp quà, gấu bông'),
    (N'Giỏ quà và bó hoa mẫu',    N'Các mẫu hoa thiết kế sẵn để đặt nhanh');
GO

-- 4.5 Sản phẩm: hoa, phụ kiện, mẫu giỏ quà
IF NOT EXISTS (SELECT 1 FROM dbo.products)
INSERT INTO dbo.products (product_code, product_name, category_id, product_type, price, stock, description)
SELECT v.code, v.pname, c.category_id, v.ptype, v.price, v.stock, v.descr
FROM (VALUES
    ('HR001', N'Hoa hồng đỏ',            N'Hoa hồng',                    'FLOWER',    15000, 300, N'Hồng đỏ Đà Lạt, giá mỗi cành'),
    ('HR002', N'Hoa hồng phấn',          N'Hoa hồng',                    'FLOWER',    14000, 250, N'Hồng phấn, giá mỗi cành'),
    ('HR003', N'Hoa hồng trắng',         N'Hoa hồng',                    'FLOWER',    14000, 200, N'Hồng trắng, giá mỗi cành'),
    ('LY001', N'Hoa ly trắng',           N'Hoa ly và hoa lan',           'FLOWER',    35000,  80, N'Ly trắng thơm, giá mỗi cành'),
    ('LA001', N'Lan hồ điệp',            N'Hoa ly và hoa lan',           'FLOWER',    90000,  40, N'Lan hồ điệp, giá mỗi cành'),
    ('HD001', N'Hoa hướng dương',        N'Hoa hướng dương và hoa khác', 'FLOWER',    20000, 120, N'Hướng dương, giá mỗi cành'),
    ('HK001', N'Hoa cẩm chướng',         N'Hoa hướng dương và hoa khác', 'FLOWER',     8000, 150, N'Cẩm chướng, giá mỗi cành'),
    ('HK002', N'Baby trắng',             N'Hoa hướng dương và hoa khác', 'FLOWER',    12000, 100, N'Hoa baby trắng, giá mỗi cành'),
    ('PK001', N'Giấy gói hoa',           N'Phụ kiện trang trí',          'ACCESSORY',  5000, 500, N'Giấy gói nhiều màu, giá mỗi tờ'),
    ('PK002', N'Nơ ruy băng',            N'Phụ kiện trang trí',          'ACCESSORY',  8000, 400, N'Nơ ruy băng trang trí'),
    ('PK003', N'Giỏ mây nhỏ',            N'Phụ kiện trang trí',          'ACCESSORY', 60000,  40, N'Giỏ mây cắm hoa'),
    ('PK004', N'Thiệp chúc mừng',        N'Phụ kiện trang trí',          'ACCESSORY', 10000, 300, N'Thiệp viết lời chúc'),
    ('PK005', N'Hộp quà',                N'Phụ kiện trang trí',          'ACCESSORY', 45000,  60, N'Hộp quà cứng'),
    ('PK006', N'Gấu bông nhỏ',           N'Phụ kiện trang trí',          'ACCESSORY', 70000,  25, N'Gấu bông tặng kèm'),
    ('GQ001', N'Bó hồng đỏ 20 bông',     N'Giỏ quà và bó hoa mẫu',       'GIFT',     450000,  15, N'Mẫu bó 20 bông hồng đỏ, gói giấy Hàn Quốc'),
    ('GQ002', N'Giỏ hoa sinh nhật',      N'Giỏ quà và bó hoa mẫu',       'GIFT',     520000,  10, N'Giỏ hoa tổng hợp tặng sinh nhật'),
    ('GQ003', N'Bó hướng dương rạng rỡ', N'Giỏ quà và bó hoa mẫu',       'GIFT',     380000,  12, N'Bó hướng dương kết hợp baby'),
    ('GQ004', N'Giỏ quà trái cây và hoa',N'Giỏ quà và bó hoa mẫu',       'GIFT',     680000,   8, N'Giỏ quà trái cây kèm hoa tươi')
) AS v(code, pname, cat, ptype, price, stock, descr)
JOIN dbo.categories c ON c.category_name = v.cat;
GO

-- 4.6 Khách hàng
IF NOT EXISTS (SELECT 1 FROM dbo.customers)
INSERT INTO dbo.customers (full_name, phone, email, address) VALUES
    (N'Nguyễn Thị Lan',  '0912345678', 'lan.nguyen@example.com', N'15 Liễu Giai, Ba Đình, Hà Nội'),
    (N'Trần Văn Nam',    '0987654321', NULL,                     N'33 Xuân Thủy, Cầu Giấy, Hà Nội'),
    (N'Lê Thị Thu',      '0933221144', 'thu.le@example.com',     N'7 Láng Hạ, Đống Đa, Hà Nội'),
    (N'Phạm Quốc Bảo',   '0977123456', NULL,                     N'90 Giảng Võ, Ba Đình, Hà Nội');
GO

-- 4.7 Đơn hàng mẫu + chi tiết + thanh toán (một batch để dùng biến)
IF NOT EXISTS (SELECT 1 FROM dbo.orders)
BEGIN
    DECLARE @emp2 INT = (SELECT employee_id FROM dbo.employees WHERE employee_code = 'NV002');
    DECLARE @emp3 INT = (SELECT employee_id FROM dbo.employees WHERE employee_code = 'NV003');
    DECLARE @emp4 INT = (SELECT employee_id FROM dbo.employees WHERE employee_code = 'NV004');
    DECLARE @c1 INT = (SELECT customer_id FROM dbo.customers WHERE phone = '0912345678');
    DECLARE @c2 INT = (SELECT customer_id FROM dbo.customers WHERE phone = '0987654321');
    DECLARE @c3 INT = (SELECT customer_id FROM dbo.customers WHERE phone = '0933221144');
    DECLARE @c4 INT = (SELECT customer_id FROM dbo.customers WHERE phone = '0977123456');
    DECLARE @o1 INT, @o2 INT, @o3 INT, @o4 INT, @o5 INT, @o6 INT;

    -- Đơn 1: theo mẫu, đã hoàn thành (khoảng 40 ngày trước)
    INSERT INTO dbo.orders (customer_id, employee_id, order_date, order_type, receiver_name, receiver_phone, delivery_address, delivery_time, greeting_message, delivery_note, custom_note, delivery_fee, discount, status)
    VALUES (@c1, @emp3, DATEADD(DAY, -40, SYSDATETIME()), 'TEMPLATE', N'Nguyễn Thu Hà', '0911000111', N'25 Lê Thánh Tông, Hoàn Kiếm, Hà Nội',
            DATEADD(DAY, -39, SYSDATETIME()), N'Chúc mừng sinh nhật mẹ yêu!', N'Gọi trước khi giao', NULL, 30000, 0, 'COMPLETED');
    SET @o1 = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o1, product_id, 1, price FROM dbo.products WHERE product_code = 'GQ001';

    -- Đơn 2: thiết kế riêng, đã hoàn thành (20 ngày trước), có giảm giá
    INSERT INTO dbo.orders (customer_id, employee_id, order_date, order_type, receiver_name, receiver_phone, delivery_address, delivery_time, greeting_message, delivery_note, custom_note, delivery_fee, discount, status)
    VALUES (@c2, @emp4, DATEADD(DAY, -20, SYSDATETIME()), 'CUSTOM', N'Trần Mai Anh', '0922333444', N'58 Hoàng Quốc Việt, Cầu Giấy, Hà Nội',
            DATEADD(DAY, -19, SYSDATETIME()), N'Chúc mừng kỷ niệm 5 năm ngày cưới!', NULL, N'Bó hoa tông đỏ - trắng, gói giấy kraft', 0, 20000, 'COMPLETED');
    SET @o2 = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o2, product_id, 20, price FROM dbo.products WHERE product_code = 'HR001';
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o2, product_id, 4, price FROM dbo.products WHERE product_code = 'PK001';
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o2, product_id, 2, price FROM dbo.products WHERE product_code = 'PK002';
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o2, product_id, 1, price FROM dbo.products WHERE product_code = 'PK004';

    -- Đơn 3: theo mẫu, hoàn thành (5 ngày trước)
    INSERT INTO dbo.orders (customer_id, employee_id, order_date, order_type, receiver_name, receiver_phone, delivery_address, delivery_time, greeting_message, delivery_note, custom_note, delivery_fee, discount, status)
    VALUES (@c3, @emp3, DATEADD(DAY, -5, SYSDATETIME()), 'TEMPLATE', N'Lê Thị Thu', '0933221144', N'7 Láng Hạ, Đống Đa, Hà Nội',
            DATEADD(DAY, -4, SYSDATETIME()), N'Chúc mừng khai trương!', NULL, NULL, 30000, 0, 'COMPLETED');
    SET @o3 = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o3, product_id, 2, price FROM dbo.products WHERE product_code = 'GQ003';

    -- Đơn 4: thiết kế riêng, đang giao, mới thanh toán một phần
    INSERT INTO dbo.orders (customer_id, employee_id, order_date, order_type, receiver_name, receiver_phone, delivery_address, delivery_time, greeting_message, delivery_note, custom_note, delivery_fee, discount, status)
    VALUES (@c1, @emp4, DATEADD(DAY, -1, SYSDATETIME()), 'CUSTOM', N'Nguyễn Văn Đức', '0944555666', N'21 Nguyễn Chí Thanh, Đống Đa, Hà Nội',
            DATEADD(DAY, 1, SYSDATETIME()), N'Chúc anh mau khỏe!', N'Giao giờ hành chính', N'Giỏ hoa ly trắng nhẹ nhàng, không dùng hoa hồng', 25000, 0, 'DELIVERING');
    SET @o4 = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o4, product_id, 10, price FROM dbo.products WHERE product_code = 'LY001';
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o4, product_id, 5, price FROM dbo.products WHERE product_code = 'HK002';
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o4, product_id, 1, price FROM dbo.products WHERE product_code = 'PK003';
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o4, product_id, 1, price FROM dbo.products WHERE product_code = 'PK002';

    -- Đơn 5: theo mẫu, mới tạo, chờ xác nhận
    INSERT INTO dbo.orders (customer_id, employee_id, order_date, order_type, receiver_name, receiver_phone, delivery_address, delivery_time, greeting_message, delivery_note, custom_note, delivery_fee, discount, status)
    VALUES (@c4, @emp3, SYSDATETIME(), 'TEMPLATE', N'Phạm Thu Trang', '0966777888', N'90 Giảng Võ, Ba Đình, Hà Nội',
            DATEADD(DAY, 2, SYSDATETIME()), N'Happy Birthday!', NULL, NULL, 20000, 0, 'PENDING');
    SET @o5 = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o5, product_id, 1, price FROM dbo.products WHERE product_code = 'GQ002';

    -- Đơn 6: thiết kế riêng, đã hủy
    INSERT INTO dbo.orders (customer_id, employee_id, order_date, order_type, receiver_name, receiver_phone, delivery_address, delivery_time, greeting_message, delivery_note, custom_note, delivery_fee, discount, status)
    VALUES (@c2, @emp3, DATEADD(DAY, -7, SYSDATETIME()), 'CUSTOM', N'Trần Văn Nam', '0987654321', N'33 Xuân Thủy, Cầu Giấy, Hà Nội',
            DATEADD(DAY, -6, SYSDATETIME()), NULL, NULL, N'Khách đổi ý, hủy đơn', 0, 0, 'CANCELLED');
    SET @o6 = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o6, product_id, 10, price FROM dbo.products WHERE product_code = 'HD001';
    INSERT INTO dbo.order_details (order_id, product_id, quantity, unit_price)
        SELECT @o6, product_id, 3, price FROM dbo.products WHERE product_code = 'PK001';

    -- Tính tổng tiền = tổng (số lượng x đơn giá) + phí giao hàng - giảm giá
    UPDATE o
    SET total_amount = ISNULL((SELECT SUM(d.quantity * d.unit_price) FROM dbo.order_details d WHERE d.order_id = o.order_id), 0)
                       + o.delivery_fee - o.discount
    FROM dbo.orders o;

    -- Thanh toán mẫu
    INSERT INTO dbo.payments (order_id, amount, payment_date, method, employee_id, note)
        SELECT order_id, total_amount, DATEADD(DAY, -40, SYSDATETIME()), 'TRANSFER', @emp3, N'Thanh toán đủ khi đặt'
        FROM dbo.orders WHERE order_id = @o1;
    INSERT INTO dbo.payments (order_id, amount, payment_date, method, employee_id, note)
        SELECT order_id, total_amount, DATEADD(DAY, -19, SYSDATETIME()), 'CASH', @emp4, N'Thu tiền mặt khi giao'
        FROM dbo.orders WHERE order_id = @o2;
    INSERT INTO dbo.payments (order_id, amount, payment_date, method, employee_id, note)
        SELECT order_id, total_amount, DATEADD(DAY, -4, SYSDATETIME()), 'TRANSFER', @emp3, N'Chuyển khoản đủ'
        FROM dbo.orders WHERE order_id = @o3;
    INSERT INTO dbo.payments (order_id, amount, payment_date, method, employee_id, note)
        VALUES (@o4, 100000, DATEADD(DAY, -1, SYSDATETIME()), 'TRANSFER', @emp4, N'Khách đặt cọc');
END
GO

/* ---------------------------------------------------------------------
   5. CÂU TRUY VẤN KIỂM TRA VÀ THỐNG KÊ (chọn từng câu rồi nhấn F5 nếu muốn xem riêng)
   --------------------------------------------------------------------- */

-- 5.1 Số dòng dữ liệu của từng bảng
SELECT 'roles' AS bang, COUNT(*) AS so_dong FROM dbo.roles
UNION ALL SELECT 'employees',     COUNT(*) FROM dbo.employees
UNION ALL SELECT 'users',         COUNT(*) FROM dbo.users
UNION ALL SELECT 'categories',    COUNT(*) FROM dbo.categories
UNION ALL SELECT 'products',      COUNT(*) FROM dbo.products
UNION ALL SELECT 'customers',     COUNT(*) FROM dbo.customers
UNION ALL SELECT 'orders',        COUNT(*) FROM dbo.orders
UNION ALL SELECT 'order_details', COUNT(*) FROM dbo.order_details
UNION ALL SELECT 'payments',      COUNT(*) FROM dbo.payments;

-- 5.2 Tài khoản, vai trò và nhân viên liên kết
SELECT u.username, r.role_name, e.employee_code, e.full_name, u.is_active
FROM dbo.users u
JOIN dbo.roles r ON r.role_id = u.role_id
LEFT JOIN dbo.employees e ON e.employee_id = u.employee_id
ORDER BY u.user_id;

-- 5.3 Danh sách đơn hàng, đã thanh toán và còn lại
SELECT o.order_id, c.full_name AS khach_hang, e.full_name AS nhan_vien, o.order_type, o.status,
       o.total_amount,
       ISNULL((SELECT SUM(p.amount) FROM dbo.payments p WHERE p.order_id = o.order_id), 0) AS da_thanh_toan
FROM dbo.orders o
JOIN dbo.customers c ON c.customer_id = o.customer_id
JOIN dbo.employees e ON e.employee_id = o.employee_id
ORDER BY o.order_id;

-- 5.4 Doanh thu theo tháng (chỉ tính đơn Hoàn thành)
SELECT CONVERT(CHAR(7), order_date, 126) AS thang,
       COUNT(*)                          AS so_don_hoan_thanh,
       SUM(total_amount)                 AS doanh_thu
FROM dbo.orders
WHERE status = 'COMPLETED'
GROUP BY CONVERT(CHAR(7), order_date, 126)
ORDER BY thang;

-- 5.5 Số đơn theo trạng thái
SELECT status, COUNT(*) AS so_don
FROM dbo.orders
GROUP BY status;

-- 5.6 Sản phẩm bán chạy (không tính đơn đã hủy)
SELECT TOP 5 p.product_code, p.product_name, SUM(d.quantity) AS tong_so_luong
FROM dbo.order_details d
JOIN dbo.orders   o ON o.order_id   = d.order_id
JOIN dbo.products p ON p.product_id = d.product_id
WHERE o.status <> 'CANCELLED'
GROUP BY p.product_code, p.product_name
ORDER BY tong_so_luong DESC;
GO
