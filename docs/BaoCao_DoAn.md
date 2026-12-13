# BÁO CÁO ĐỒ ÁN MÔN LẬP TRÌNH JAVA

## ĐỀ TÀI: PHẦN MỀM QUẢN LÝ CỬA HÀNG HOA VÀ THIẾT KẾ GIỎ QUÀ THEO YÊU CẦU
### (Flower Shop Management System)

| | |
|---|---|
| Sinh viên thực hiện | …………………………… |
| Mã sinh viên | …………………………… |
| Lớp | …………………………… |
| Giảng viên hướng dẫn | …………………………… |
| Năm học | …………………………… |

> **Lưu ý khi dùng tài liệu này:** các mục có dấu `[CHÈN ẢNH …]` là vị trí dán ảnh chụp màn hình **thực tế** từ máy bạn (hướng dẫn chụp ở phụ lục A). Các cột "Kết quả thực tế" trong Chương 4 để trống vì phải do bạn chạy chương trình với SQL Server rồi ghi lại; không điền trước khi chưa chạy.

---

## CHƯƠNG 1: GIỚI THIỆU ĐỀ TÀI

### 1.1. Lý do chọn đề tài
Các cửa hàng hoa nhỏ thường ghi đơn bằng sổ tay hoặc tin nhắn, dẫn tới nhầm lẫn thông tin người nhận, giờ giao, lời chúc; khó tính đúng giá khi khách yêu cầu thiết kế bó hoa hoặc giỏ quà riêng (nhiều loại hoa, nhiều phụ kiện); khó theo dõi đơn đã thanh toán hay chưa và doanh thu theo ngày, tháng. Ngoài ra, cửa hàng có nhiều nhân viên nên cần phân quyền để nhân viên chỉ làm đúng phần việc của mình. Vì vậy đề tài xây dựng một phần mềm quản lý tập trung, dễ dùng, lưu dữ liệu trên hệ quản trị cơ sở dữ liệu thực tế.

### 1.2. Mục tiêu
- Quản lý danh mục, hoa, phụ kiện, giá bán và tồn kho.
- Tạo đơn đặt hoa theo mẫu có sẵn hoặc thiết kế giỏ quà theo yêu cầu riêng, tự động tính tiền.
- Lưu đầy đủ thông tin giao hoa: người nhận, số điện thoại, địa chỉ, thời gian giao, lời chúc, ghi chú.
- Theo dõi trạng thái đơn, ghi nhận thanh toán, thống kê doanh thu.
- Đăng nhập, phân quyền 3 vai trò (Quản trị viên, Quản lý, Nhân viên) và quản lý nhân sự.
- Mật khẩu được mã hóa BCrypt; dữ liệu lưu trên SQL Server.

### 1.3. Phạm vi
Phần mềm desktop chạy trên một máy (hoặc nhiều máy cùng trỏ tới một SQL Server), phục vụ nghiệp vụ bán hàng tại cửa hàng. **Không** bao gồm: bán hàng trực tuyến cho khách tự đặt, chấm công, tính lương, bảo hiểm, tích hợp cổng thanh toán, in hóa đơn.

### 1.4. Công nghệ sử dụng
| Thành phần | Công nghệ |
|---|---|
| Ngôn ngữ | Java 17 |
| Giao diện | Java Swing |
| Cơ sở dữ liệu | Microsoft SQL Server, công cụ quản trị SSMS 22 |
| Kết nối | Microsoft JDBC Driver for SQL Server, `PreparedStatement` |
| Bảo mật mật khẩu | BCrypt (thư viện jBCrypt) |
| Quản lý thư viện | Maven |
| Môi trường phát triển | Visual Studio Code + Extension Pack for Java |
| Kiểm thử đơn vị | JUnit 5 |

---

## CHƯƠNG 2: PHÂN TÍCH VÀ THIẾT KẾ

### 2.1. Phân tích yêu cầu

**Yêu cầu chức năng**

| Mã | Yêu cầu |
|---|---|
| YC1 | Đăng nhập, đăng xuất; hiển thị tên và vai trò; menu thay đổi theo quyền |
| YC2 | Quản lý nhân sự (thêm, sửa, ngừng hoạt động, tìm kiếm) và liên kết tài khoản |
| YC3 | Quản lý tài khoản và phân quyền |
| YC4 | Quản lý danh mục; quản lý hoa, phụ kiện, giỏ quà mẫu (giá, tồn kho) |
| YC5 | Quản lý khách hàng, xem lịch sử đặt hàng |
| YC6 | Tạo đơn theo mẫu; thiết kế giỏ quà theo yêu cầu (nhiều loại hoa, phụ kiện) |
| YC7 | Lưu thông tin người nhận, giao hàng, lời chúc, ghi chú |
| YC8 | Tính tiền tự động theo công thức |
| YC9 | Quản lý đơn hàng: tìm kiếm, xem chi tiết, cập nhật trạng thái, nhân viên phụ trách |
| YC10 | Ghi nhận thanh toán tiền mặt / chuyển khoản, trạng thái đã/chưa thanh toán |
| YC11 | Thống kê doanh thu theo ngày, tháng, năm; số đơn theo trạng thái; sản phẩm bán chạy; nhân viên |

**Yêu cầu phi chức năng:** giao diện dễ dùng (hồng pastel, trắng, xanh lá nhạt); không treo khi truy vấn (xử lý nền); kiểm tra dữ liệu nhập; thông báo lỗi tiếng Việt; không lưu mật khẩu văn bản thuần; phân quyền kiểm tra cả ở tầng nghiệp vụ.

### 2.2. Các chức năng chính theo vai trò

| Chức năng | Quản trị viên | Quản lý | Nhân viên |
|---|:-:|:-:|:-:|
| Quản lý nhân sự | ✔ | ✔ | ✘ |
| Tạo/khóa/đặt lại mật khẩu tài khoản | ✔ (mọi vai trò) | ✔ (chỉ nhân viên) | ✘ |
| Đổi vai trò | ✔ | ✘ | ✘ |
| Quản lý danh mục | ✔ | ✔ | ✘ |
| Thêm/sửa/xóa sản phẩm | ✔ | ✔ | Chỉ xem |
| Khách hàng | Thêm/sửa | Thêm/sửa | Xem, thêm |
| Tạo đơn theo mẫu / thiết kế riêng | ✔ | ✔ | ✔ |
| Xem đơn hàng | Tất cả | Tất cả | Đơn mình phụ trách |
| Cập nhật trạng thái đơn | ✔ | ✔ | Đơn của mình |
| Hủy đơn | ✔ | ✔ | ✘ |
| Ghi nhận thanh toán | ✔ | ✔ | Đơn của mình |
| Xóa khoản thanh toán | ✔ | ✔ | ✘ |
| Thống kê doanh thu | ✔ | ✔ | ✘ |

### 2.3. Use Case tổng quát
Ba tác nhân có quan hệ kế thừa về quyền: Quản trị viên ⊃ Quản lý ⊃ Nhân viên (Quản lý có mọi quyền xem/thao tác của Nhân viên và thêm quyền quản lý cửa hàng; Quản trị viên thêm quyền quản trị hệ thống).

![Use Case tổng quát](images/usecase.png)

**Mô tả Use Case "Tạo đơn thiết kế giỏ quà theo yêu cầu"**

| Mục | Nội dung |
|---|---|
| Tác nhân | Nhân viên, Quản lý, Quản trị viên |
| Tiền điều kiện | Đã đăng nhập; tài khoản liên kết với một nhân viên đang làm việc |
| Luồng chính | 1) Mở màn hình *Thiết kế giỏ quà*. 2) Tìm và chọn hoa/phụ kiện, nhập số lượng, *Thêm vào đơn* (lặp lại cho nhiều loại). 3) Chọn khách hàng (hoặc *Khách mới*). 4) Nhập người nhận, SĐT, địa chỉ, giờ giao, lời chúc, yêu cầu riêng, phí giao, giảm giá. 5) Hệ thống hiển thị tổng tiền. 6) Bấm *Lưu đơn hàng*, xác nhận. 7) Hệ thống lưu đơn, chi tiết, trừ tồn kho. |
| Luồng thay thế | Không đủ tồn kho / sản phẩm ngừng bán / dữ liệu sai → báo lỗi, không lưu gì |
| Hậu điều kiện | Đơn ở trạng thái *Chờ xác nhận*, nhân viên phụ trách là người đang đăng nhập |

### 2.4. Thiết kế cơ sở dữ liệu
Chỉ dùng **một** database `FlowerShopDB`, tạo bằng **một** file `database/FlowerShopDB.sql`. Gồm 9 bảng (6 bảng chính của đề bài và 3 bảng bổ sung cho đăng nhập, phân quyền, nhân sự).

**Lý do bổ sung 3 bảng:** `roles`, `users` phục vụ đăng nhập và phân quyền; `employees` phục vụ quản lý nhân sự và ghi nhận nhân viên phụ trách đơn / thu tiền. Việc tách `users` khỏi `employees` giúp một nhân viên nghỉ việc vẫn giữ lịch sử đơn hàng nhưng tài khoản bị khóa.

**Mô tả các bảng**

| Bảng | Mục đích | Cột chính và ràng buộc |
|---|---|---|
| `roles` | Vai trò | `role_id` PK, `role_name` UNIQUE (ADMIN, MANAGER, STAFF) |
| `employees` | Nhân viên | `employee_id` PK; `employee_code` UNIQUE; họ tên, ngày sinh, giới tính (CHECK Nam/Nữ/Khác), SĐT, địa chỉ, email, chức vụ, ngày vào làm; `status` CHECK (ACTIVE/INACTIVE) |
| `users` | Tài khoản | `user_id` PK; `username` UNIQUE; `password_hash` (BCrypt); `role_id` FK→roles; `employee_id` FK→employees (UNIQUE có điều kiện: mỗi nhân viên tối đa 1 tài khoản); `is_active` |
| `categories` | Danh mục | `category_id` PK; `category_name` UNIQUE; mô tả |
| `products` | Hoa, phụ kiện, giỏ quà mẫu | `product_id` PK; `product_code` UNIQUE; `category_id` FK; `product_type` CHECK (FLOWER/ACCESSORY/GIFT); `price` DECIMAL(18,0) ≥ 0; `stock` ≥ 0; `is_active` |
| `customers` | Khách hàng | `customer_id` PK; họ tên; `phone` UNIQUE; email; địa chỉ |
| `orders` | Đơn hàng, người nhận, giao hàng | `order_id` PK; `customer_id` FK; `employee_id` FK (nhân viên phụ trách); loại đơn CHECK (TEMPLATE/CUSTOM); người nhận, SĐT, địa chỉ, giờ giao, lời chúc, ghi chú giao hàng, yêu cầu riêng; phí giao, giảm giá, tổng tiền ≥ 0; `status` CHECK 6 trạng thái |
| `order_details` | Chi tiết đơn | `order_detail_id` PK; `order_id` FK; `product_id` FK; `quantity` > 0; **`unit_price` = đơn giá tại thời điểm đặt**; UNIQUE(order_id, product_id) |
| `payments` | Thanh toán | `payment_id` PK; `order_id` FK; `amount` > 0; ngày; `method` CHECK (CASH/TRANSFER); `employee_id` FK (người thu) |

Kiểu dữ liệu: `IDENTITY` cho khóa tự tăng, `NVARCHAR` cho tiếng Việt, `DECIMAL(18,0)` cho tiền (VNĐ).

### 2.5. Sơ đồ ERD

![Sơ đồ ERD](images/erd.png)

### 2.6. Công thức tính tiền
- Thành tiền từng sản phẩm = Số lượng × Đơn giá.
- Tổng tiền đơn hàng = Tổng thành tiền các sản phẩm + Phí giao hàng − Giảm giá.
- Số còn phải thu = Tổng tiền − Tổng các khoản đã thanh toán.

---

## CHƯƠNG 3: XÂY DỰNG PHẦN MỀM

### 3.1. Cấu trúc chương trình
Mô hình MVC kết hợp DAO, thêm một lớp Service nhỏ để chứa nghiệp vụ và kiểm tra quyền:

```
com.flowershop
├── Main.java            Khởi động, mở màn hình đăng nhập
├── database/            DBConnection: kết nối SQL Server, kiểm tra kết nối
├── model/               Đối tượng dữ liệu (record) và enum: Role, Perm, OrderStatus...
├── dao/                 Truy vấn SQL bằng PreparedStatement
├── service/             Nghiệp vụ, kiểm tra quyền, kiểm tra dữ liệu
├── view/                Giao diện Swing (không chứa SQL)
└── utils/               Session, Validator, Fmt, PasswordUtil, exception
```

Luồng: **View → Service → DAO → SQL Server**. Giao diện không chứa SQL; DAO không chứa quy tắc nghiệp vụ trừ các thao tác cần toàn vẹn dữ liệu (transaction).

**Các điểm thiết kế đáng chú ý (dùng khi thuyết trình)**
1. **Phân quyền 3 lớp:** menu ẩn chức năng; constructor màn hình (`BasePanel`) từ chối nếu thiếu quyền; **service** kiểm tra lại bằng `Session.require(Perm.X)`. Quyền định nghĩa tập trung trong enum `Role`/`Perm`.
2. **BCrypt:** `PasswordUtil.hash/verify`; database chỉ lưu hash (mỗi lần băm có salt khác nhau).
3. **Transaction:** tạo đơn (thêm đơn + chi tiết + trừ kho), hủy đơn (hoàn kho), ghi nhận thanh toán, ngừng hoạt động nhân viên (khóa tài khoản) đều chạy trong một transaction, lỗi thì rollback toàn bộ.
4. **Chống sai giá:** đơn giá lấy từ database tại thời điểm lưu, tổng tiền do tầng dữ liệu tính lại, không tin số liệu từ giao diện; `order_details.unit_price` giữ giá lúc đặt.
5. **Không treo giao diện:** mọi truy vấn chạy bằng `SwingWorker` (lớp `Async`).
6. **Cấu hình kết nối tập trung:** chỉ `DBConnection` + `config/db.properties`.

### 3.2. Kết nối SQL Server
`DBConnection` đọc `config/db.properties` (server, instance, port, database, user, password), tạo chuỗi JDBC, mở kết nối bằng `DriverManager`, đóng bằng try-with-resources. Có hàm `testConnection()` được gọi từ nút **Kiểm tra kết nối** ở màn hình đăng nhập và hộp thoại **Cấu hình kết nối**. Lỗi `SQLException` được bắt và hiển thị bằng hộp thoại thông báo tiếng Việt. Hướng dẫn lấy Server Name trong SSMS 22 và sửa lỗi thường gặp nằm trong `README.md` (mục 4 và 5).

### 3.3. Giao diện và chức năng

| STT | Màn hình | Lớp | Chức năng chính |
|---|---|---|---|
| 1 | Đăng nhập | `LoginFrame` | Đăng nhập, cấu hình và kiểm tra kết nối |
| 2 | Trang chủ | `HomePanel` | Lời chào, số liệu nhanh |
| 3 | Nhân viên | `EmployeePanel` | Thêm, sửa, ngừng hoạt động, kích hoạt lại, tìm kiếm |
| 4 | Tài khoản và phân quyền | `AccountPanel` | Tạo tài khoản, khóa/mở khóa, đặt lại mật khẩu, đổi vai trò |
| 5 | Danh mục | `CategoryPanel` | Thêm, sửa, xóa, tìm kiếm |
| 6 | Hoa và phụ kiện | `ProductPanel` | Thêm, sửa, xóa, tìm kiếm, lọc theo loại |
| 7 | Khách hàng | `CustomerPanel` | Thêm, sửa, tìm kiếm, lịch sử đặt hàng |
| 8 | Đặt hoa theo mẫu | `OrderCreatePanel(TEMPLATE)` | Chọn mẫu có sẵn, thông tin giao hoa, tính tiền |
| 9 | Thiết kế giỏ quà | `OrderCreatePanel(CUSTOM)` | Chọn nhiều loại hoa và phụ kiện, yêu cầu riêng |
| 10 | Đơn hàng | `OrderPanel` | Tìm kiếm, xem chi tiết, cập nhật trạng thái |
| 11 | Thanh toán | `PaymentPanel` | Ghi nhận thanh toán, theo dõi đã trả/còn lại |
| 12 | Thống kê doanh thu | `RevenuePanel` | Doanh thu ngày/tháng/năm, biểu đồ cột, báo cáo |

**[CHÈN ẢNH 1 – Màn hình đăng nhập]**
**[CHÈN ẢNH 2 – Trang chủ (đăng nhập Quản trị viên)]**
**[CHÈN ẢNH 3 – Quản lý nhân sự]**
**[CHÈN ẢNH 4 – Quản lý tài khoản và phân quyền]**
**[CHÈN ẢNH 5 – Quản lý danh mục]**
**[CHÈN ẢNH 6 – Quản lý hoa và phụ kiện]**
**[CHÈN ẢNH 7 – Quản lý khách hàng]**
**[CHÈN ẢNH 8 – Tạo đơn đặt hoa theo mẫu]**
**[CHÈN ẢNH 9 – Thiết kế giỏ quà theo yêu cầu (có ít nhất 3 dòng trong giỏ)]**
**[CHÈN ẢNH 10 – Quản lý đơn hàng, chi tiết một đơn]**
**[CHÈN ẢNH 11 – Thanh toán]**
**[CHÈN ẢNH 12 – Thống kê doanh thu (tab Doanh thu có biểu đồ)]**
**[CHÈN ẢNH 13 – Menu của tài khoản Nhân viên (so sánh với Quản trị viên để minh họa phân quyền)]**

---

## CHƯƠNG 4: KIỂM THỬ VÀ ĐÁNH GIÁ

### 4.1. Kiểm thử đơn vị tự động (JUnit 5)
Có hai lớp kiểm thử trong `src/test/java/com/flowershop`, **không cần SQL Server**:

| Lớp | Nội dung kiểm tra |
|---|---|
| `PermissionTest` | Ma trận quyền của 3 vai trò; Nhân viên bị chặn khi gọi dịch vụ quản trị (tài khoản, nhân sự, xóa sản phẩm, danh mục, báo cáo); Nhân viên không hủy được đơn; Quản lý không đổi được vai trò và không tạo được tài khoản Admin/Quản lý; chưa đăng nhập bị từ chối |
| `UtilsTest` | Hash BCrypt mẫu khớp đúng mật khẩu; sai mật khẩu bị từ chối; mỗi lần băm có salt khác nhau; định dạng tiền; đọc tiền; ngày giờ nghiêm ngặt (31/02 bị từ chối); mã đơn; kiểm tra số điện thoại, email; công thức tính tiền; nhãn thanh toán |

Chạy: `mvn test`. *Ghi chú của người thực hiện đề tài:* trong quá trình phát triển, các test này đã được biên dịch và chạy với một bộ giả lập API JUnit tối giản (17/17 đạt). Hãy chạy lại bằng Maven trên máy bạn và dán kết quả vào đây: **[CHÈN ẢNH – kết quả `mvn test`]**.

### 4.2. Kiểm thử chức năng thủ công với SQL Server
Điền cột **Kết quả thực tế** và **Đạt/Không đạt** sau khi chạy chương trình thật. Dùng tài khoản và dữ liệu mẫu trong README.

| STT | Tình huống | Các bước | Kết quả mong đợi | Kết quả thực tế | Đạt? |
|---|---|---|---|---|---|
| 1 | Kết nối SQL Server | Bấm *Kiểm tra kết nối* ở màn hình đăng nhập | "Kết nối SQL Server thành công" | | |
| 2 | Kết nối sai | Nhập sai mật khẩu `sa` trong *Cấu hình kết nối* → *Kiểm tra* | Thông báo lỗi tiếng Việt kèm nội dung lỗi, chương trình không bị treo | | |
| 3 | Đăng nhập đúng | `admin` / `admin123` | Vào khung chính, tiêu đề hiện "Nguyễn Quốc Quản \| Quản trị viên" | | |
| 4 | Đăng nhập sai mật khẩu | `admin` / `sai` | "Sai tên đăng nhập hoặc mật khẩu" | | |
| 5 | Nhân viên không vào được quản trị | Đăng nhập `staff1`: xem menu | Không có Nhân viên, Tài khoản, Danh mục, Thống kê | | |
| 6 | Nhân viên không xem đơn của người khác | `staff1`: mở *Đơn hàng* | Chỉ thấy đơn do NV003 phụ trách | | |
| 7 | Nhân viên không hủy được đơn | `staff1`: mở *Đơn hàng*, mở danh sách trạng thái mới | Không có "Đã hủy" | | |
| 8 | Quản lý không đổi quyền quản trị | `manager`: mở *Tài khoản* | Không thấy tài khoản Admin; không có nút *Đổi vai trò*; vai trò tạo mới chỉ có Nhân viên | | |
| 9 | Admin quản lý tài khoản, nhân sự | `admin`: tạo tài khoản cho nhân viên mới, đổi vai trò, khóa | Thành công, hiển thị thông báo | | |
| 10 | Không tự khóa / hạ quyền Admin cuối cùng | `admin`: thử khóa chính mình | Có thông báo từ chối | | |
| 11 | Thêm nhân viên | *Nhân viên* → nhập đủ → *Thêm* | Nhân viên mới có mã NV006, hiện trong bảng | | |
| 12 | Sửa, tìm nhân viên | Sửa chức vụ; tìm theo tên, mã, SĐT | Dữ liệu cập nhật; tìm đúng | | |
| 13 | Khóa tài khoản nhân viên nghỉ việc | Tạo tài khoản cho nhân viên mới, *Ngừng hoạt động* nhân viên đó, thử đăng nhập bằng tài khoản đó | Đăng nhập bị từ chối | | |
| 14 | Thêm, sửa, xóa danh mục | *Danh mục*: thêm "Hoa test" → sửa → xóa | Thành công; xóa hỏi xác nhận | | |
| 15 | Xóa danh mục đang có sản phẩm | Xóa "Hoa hồng" | Báo "Danh mục đang có sản phẩm…" | | |
| 16 | Thêm, sửa, xóa sản phẩm | *Hoa và phụ kiện*: thêm mã `TEST01` → sửa giá → xóa | Thành công | | |
| 17 | Xóa sản phẩm đã có trong đơn | Xóa `HR001` | Báo không xóa được, gợi ý ngừng bán | | |
| 18 | Kiểm tra nhập liệu sản phẩm | Để trống tên, giá "abc", tồn kho âm | Có thông báo lỗi rõ ràng, không lưu | | |
| 19 | Thêm khách hàng | *Khách hàng* → thêm; thử thêm SĐT đã tồn tại | Thêm được; SĐT trùng bị từ chối | | |
| 20 | Tạo đơn theo mẫu | *Đặt hoa theo mẫu*: chọn `GQ001`, SL 2, nhập thông tin giao, lưu | Đơn mới *Chờ xác nhận*; tồn kho `GQ001` giảm 2 | | |
| 21 | Tạo đơn thiết kế riêng | *Thiết kế giỏ quà*: 10 `HR001` + 4 `PK001` + 2 `PK002` + 1 `PK004`, phí giao 30.000, giảm 10.000 | Tổng tiền = 150.000 + 20.000 + 16.000 + 10.000 + 30.000 − 10.000 = **216.000 đ** | | |
| 22 | Tính tổng tiền, hiển thị trước khi lưu | Thay đổi số lượng, phí, giảm giá | Tổng cập nhật ngay; hộp thoại xác nhận hiển thị tổng | | |
| 23 | Lưu người nhận, lời chúc | Mở đơn vừa tạo trong *Đơn hàng* | Đủ tên, SĐT, địa chỉ, giờ giao, lời chúc, yêu cầu riêng | | |
| 24 | Vượt tồn kho | Thêm số lượng lớn hơn tồn | Báo "chỉ còn … trong kho" | | |
| 25 | Giờ giao ở quá khứ / sai định dạng | Nhập `01/01/2020 09:00`, `abc` | Báo lỗi, không lưu | | |
| 26 | Cập nhật trạng thái | Chuyển đơn qua các trạng thái đến *Hoàn thành* | Trạng thái đổi; sau khi hoàn thành không đổi được nữa | | |
| 27 | Hủy đơn (Quản lý) | `manager` hủy một đơn *Chờ xác nhận* | Trạng thái *Đã hủy*; tồn kho hoàn lại | | |
| 28 | Ghi nhận thanh toán | *Thanh toán*: chọn đơn, nhập một phần, rồi *Thu đủ* | Hiển thị Thanh toán một phần → Đã thanh toán; "Còn lại" đúng | | |
| 29 | Thanh toán vượt số còn lại | Nhập số tiền lớn hơn còn lại | Bị từ chối | | |
| 30 | Thống kê doanh thu | *Thống kê doanh thu*: theo ngày, tháng, năm | Bảng và biểu đồ khớp với truy vấn thống kê cuối file SQL (chỉ tính đơn *Hoàn thành*) | | |
| 31 | Chạy lại script SQL | Chạy lại `FlowerShopDB.sql` lần 2 | Không lỗi, không trùng dữ liệu, không mất dữ liệu cũ | | |

### 4.3. Kết quả thực tế
*(Điền sau khi chạy thử: số test đạt/không đạt, lỗi phát hiện và cách đã sửa.)*

### 4.4. Ưu điểm
- Đủ các chức năng đề bài, dữ liệu thật trên SQL Server, không dùng dữ liệu giả.
- Phân quyền 3 lớp; mật khẩu BCrypt; tránh mất toàn vẹn dữ liệu bằng transaction.
- Đơn giá lưu theo thời điểm đặt nên hóa đơn cũ không bị sai khi đổi giá.
- Mã nguồn tách lớp rõ ràng, có chú thích, dễ thuyết trình.
- Cấu hình kết nối tập trung, có công cụ kiểm tra kết nối trong chương trình.

### 4.5. Hạn chế
- Chưa có in hóa đơn, xuất Excel/PDF.
- Chưa có ảnh sản phẩm.
- Biểu đồ doanh thu đơn giản (cột), chưa có biểu đồ tròn.
- Chưa có nhật ký thao tác (audit log) và khóa tài khoản sau nhiều lần đăng nhập sai.
- Giao diện Swing chưa responsive hoàn toàn khi thu nhỏ rất nhỏ.
- Kết nối dùng tài khoản SQL; chưa hỗ trợ Windows Authentication.

---

## CHƯƠNG 5: KẾT LUẬN

### 5.1. Kết quả đạt được
Hoàn thành phần mềm quản lý cửa hàng hoa với đăng nhập và phân quyền 3 vai trò, quản lý nhân sự, tài khoản, danh mục, sản phẩm, khách hàng, đặt hoa theo mẫu và thiết kế giỏ quà theo yêu cầu, quản lý giao hàng và đơn hàng, thanh toán và thống kê doanh thu; dữ liệu lưu trên SQL Server, mã nguồn Maven chạy được trong VS Code.

### 5.2. Hướng phát triển
- In hóa đơn / phiếu giao hàng, xuất báo cáo Excel/PDF.
- Thêm ảnh sản phẩm và bản xem trước giỏ hoa.
- Nhật ký thao tác, khóa tài khoản khi nhập sai nhiều lần.
- Quản lý nhập kho và nhà cung cấp.
- Đặt hoa trực tuyến cho khách, tích hợp thanh toán điện tử, thông báo trạng thái qua SMS/Zalo.

---

## PHỤ LỤC A. HƯỚNG DẪN CHỤP ẢNH GIAO DIỆN

1. Chạy chương trình, đăng nhập bằng tài khoản phù hợp từng ảnh (xem README mục 1).
2. Mở đúng màn hình cần chụp; để dữ liệu mẫu hiển thị trong bảng (chọn một dòng nếu muốn thấy form điền sẵn).
3. Chụp cửa sổ đang hoạt động: **Alt + Print Screen**, hoặc dùng **Snipping Tool** (Windows + Shift + S), lưu PNG.
4. Đặt tên theo thứ tự (`anh01_dangnhap.png`, …) vào thư mục `docs/images/`, rồi chèn vào báo cáo thay cho dòng `[CHÈN ẢNH …]`.
5. Với ảnh phân quyền: chụp menu của `admin` và của `staff1` để so sánh.
6. Với ảnh kết nối: chụp hộp thoại *Cấu hình kết nối* và thông báo *Kết nối thành công* (che mật khẩu nếu có).
7. Với ảnh SQL Server: chụp SSMS 22 hiển thị database `FlowerShopDB` và kết quả các truy vấn thống kê cuối file SQL.

## PHỤ LỤC B. TÀI KHOẢN MẪU

| Vai trò | Tên đăng nhập | Mật khẩu |
|---|---|---|
| Quản trị viên | admin | admin123 |
| Quản lý | manager | manager123 |
| Nhân viên | staff1, staff2 | staff123 |
