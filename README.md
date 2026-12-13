# Flower Shop Management System

Phần mềm quản lý cửa hàng hoa và thiết kế giỏ quà theo yêu cầu — bài tập lớn môn Lập trình Java.

| Thành phần | Công nghệ |
|---|---|
| Ngôn ngữ | Java 17 |
| Giao diện | Java Swing |
| Cơ sở dữ liệu | Microsoft SQL Server (database `FlowerShopDB`) |
| Kết nối | Microsoft JDBC Driver for SQL Server (`mssql-jdbc`) |
| Mật khẩu | Băm BCrypt (`jbcrypt`) |
| Quản lý thư viện | Maven |
| IDE | Visual Studio Code |

---

## 1. Tài khoản đăng nhập mẫu

| Vai trò | Tên đăng nhập | Mật khẩu |
|---|---|---|
| Quản trị viên (ADMIN) | `admin` | `admin123` |
| Quản lý (MANAGER) | `manager` | `manager123` |
| Nhân viên (STAFF) | `staff1` | `staff123` |
| Nhân viên (STAFF) | `staff2` | `staff123` |

Mật khẩu trong database được lưu dạng **BCrypt hash**, không lưu văn bản thuần. Hãy đổi mật khẩu (nút **Đổi mật khẩu** trên thanh tiêu đề) sau khi chạy thử.

## 2. Phân quyền

| Chức năng | ADMIN | MANAGER | STAFF |
|---|:-:|:-:|:-:|
| Trang chủ | Có | Có | Có (chỉ số liệu đơn của mình) |
| Quản lý nhân sự | Có | Có (không ngừng hoạt động nhân viên giữ tài khoản Admin/Quản lý) | Không |
| Tài khoản: tạo, khóa, đặt lại mật khẩu | Có | Chỉ tài khoản Nhân viên | Không |
| Tài khoản: **đổi vai trò** | Có | **Không** | Không |
| Danh mục | Có | Có | Không |
| Hoa và phụ kiện | Thêm/sửa/xóa | Thêm/sửa/xóa | Chỉ xem |
| Khách hàng | Thêm/sửa | Thêm/sửa | Xem + thêm mới |
| Tạo đơn (theo mẫu / thiết kế riêng) | Có | Có | Có |
| Xem đơn hàng | Tất cả | Tất cả | Chỉ đơn mình phụ trách |
| Cập nhật trạng thái đơn | Có | Có | Có (trên đơn của mình) |
| **Hủy đơn** | Có | Có | Không |
| Ghi nhận thanh toán | Có | Có | Có (đơn của mình) |
| Xóa khoản thanh toán | Có | Có | Không |
| Thống kê doanh thu, báo cáo | Có | Có | Không |

Quyền được kiểm tra ở **3 lớp**: (1) menu chỉ hiện chức năng được phép; (2) constructor của mỗi màn hình từ chối nếu thiếu quyền (`BasePanel`); (3) **tầng service** kiểm tra lại trước khi xử lý (`Session.require(...)`), nên gọi trực tiếp một thao tác trái quyền vẫn bị chặn.

---

## 3. Cài đặt trên Windows 11

### Bước 1. Cài JDK 17
1. Tải **Eclipse Temurin JDK 17** (hoặc Microsoft Build of OpenJDK 17).
2. Cài đặt, tick tùy chọn **Set JAVA_HOME** và **Add to PATH**.
3. Mở PowerShell, kiểm tra: `java -version` (phải hiện 17.x).

### Bước 2. Cài Visual Studio Code
Tải từ https://code.visualstudio.com và cài đặt.

### Bước 3. Cài Extension Pack for Java
Trong VS Code: mở **Extensions** (Ctrl+Shift+X), tìm **Extension Pack for Java** (của Microsoft), bấm **Install**. Gói này gồm Language Support, Debugger, Test Runner, **Maven for Java**, Project Manager.

### Bước 4. Cài Maven (nếu cần)
Extension Pack for Java có sẵn Maven nhúng nên thường **không cần cài riêng**. Nếu muốn chạy lệnh `mvn` trong terminal: tải Apache Maven, giải nén, thêm thư mục `bin` vào PATH, kiểm tra `mvn -v`.

### Bước 5. Mở dự án
Giải nén file ZIP, trong VS Code chọn **File → Open Folder…** và chọn thư mục `FlowerShopManagement`. VS Code tự đọc `pom.xml` và tải thư viện (xem thanh trạng thái phía dưới; lần đầu mất vài phút, cần Internet).

> Dự án đã được tạo sẵn dưới dạng Maven (bước "Tạo Maven Project" và "Cấu hình pom.xml" đã làm sẵn): `pom.xml` khai báo `mssql-jdbc`, `jbcrypt`, JUnit 5 và các plugin cần thiết.

### Bước 6. Cài SQL Server Database Engine
1. Tải **SQL Server Express** (hoặc Developer) từ trang Microsoft.
2. Chọn cài đặt **Basic** hoặc **Custom**. Nếu chọn Custom, ở bước *Database Engine Configuration* chọn **Mixed Mode (SQL Server authentication and Windows authentication)** và **đặt mật khẩu cho tài khoản `sa`** (nhớ mật khẩu này).
3. Bản Express mặc định tạo instance tên **`SQLEXPRESS`**.

> Chương trình đăng nhập SQL Server bằng **tài khoản SQL (user/mật khẩu)**, nên cần bật Mixed Mode. Nếu đã cài ở chế độ Windows Authentication: trong SSMS, chuột phải tên server → Properties → Security → chọn *SQL Server and Windows Authentication mode* → khởi động lại dịch vụ SQL Server; sau đó mở rộng Security → Logins → `sa` → Properties → đặt mật khẩu và ở tab Status chọn *Login: Enabled*.

### Bước 7. Cài SSMS 22
Tải **SQL Server Management Studio 22** từ trang Microsoft và cài đặt (SSMS 22 cài qua Visual Studio Installer, chọn workload SSMS).

### Bước 8. Bật TCP/IP cho SQL Server (bắt buộc để Java kết nối)
Java kết nối qua TCP/IP, mặc định của bản Express thường đang **tắt**.
1. Mở **SQL Server Configuration Manager** (gõ tên vào menu Start).
2. **SQL Server Network Configuration → Protocols for SQLEXPRESS → TCP/IP** → chuột phải → **Enable**.
3. Chuột phải **TCP/IP → Properties → tab IP Addresses**, kéo xuống mục **IPAll**: để trống **TCP Dynamic Ports**, nhập **TCP Port = `1433`** → OK.
4. **SQL Server Services** → chuột phải *SQL Server (SQLEXPRESS)* → **Restart**.

Với cấu hình này, trong chương trình bạn để trống Instance và dùng Port `1433` (không cần chạy dịch vụ SQL Server Browser).

### Bước 9. Chạy file `database/FlowerShopDB.sql`
1. Mở **SSMS 22**, ở hộp thoại **Connect to Server** điền Server name (xem mục 4 bên dưới), Authentication chọn **SQL Server Authentication** (hoặc Windows Authentication để chạy script), tick **Trust server certificate**, bấm **Connect**.
2. **File → Open → File…** chọn `database/FlowerShopDB.sql`.
3. Bấm **Execute** (F5) để chạy toàn bộ script.
4. Kết quả: database `FlowerShopDB` với 9 bảng, dữ liệu mẫu, và cuối script là các bảng kết quả truy vấn kiểm tra. Có thể chạy lại script nhiều lần: script **không xóa** database hay dữ liệu cũ, chỉ tạo phần còn thiếu và chỉ chèn dữ liệu mẫu khi bảng còn trống.

### Bước 10. Cấu hình kết nối JDBC
Có hai cách (cả hai cùng ghi vào file `config/db.properties`, **đây là nơi duy nhất** chứa thông tin kết nối):

- **Cách 1 (dễ nhất)**: chạy chương trình, ở màn hình đăng nhập bấm **Cấu hình kết nối**, điền thông tin, bấm **Kiểm tra kết nối**, rồi **Lưu**.
- **Cách 2**: mở `config/db.properties` trong VS Code và sửa trực tiếp.

```properties
server=localhost
instance=
port=1433
database=FlowerShopDB
user=sa
password=MẬT_KHẨU_CỦA_BẠN
encrypt=true
trustServerCertificate=true
```

### Bước 11. Chạy chương trình trong VS Code
- Mở file `src/main/java/com/flowershop/Main.java`, bấm **Run** phía trên hàm `main`; hoặc
- Vào **Run and Debug** (Ctrl+Shift+D), chọn cấu hình **Chạy Flower Shop** (đã tạo sẵn trong `.vscode/launch.json`), bấm F5; hoặc
- Dùng terminal: `mvn compile exec:java`; hoặc đóng gói file chạy được: `mvn package` rồi `java -jar target/FlowerShopManagement-1.0.0.jar` (chạy từ thư mục gốc dự án để chương trình tìm thấy `config/db.properties`).

### Bước 12. Đăng nhập bằng tài khoản mẫu
Dùng bảng ở mục 1. Nếu chưa chắc kết nối được hay chưa, bấm **Kiểm tra kết nối** ngay trên màn hình đăng nhập.

---

## 4. Cách lấy Server Name trong SSMS 22 và điền vào Java

### 4.1. Lấy Server Name
Khi mở SSMS 22, hộp thoại **Connect to Server** có ô **Server name**. Giá trị bạn gõ vào đó để kết nối được chính là Server name. Các dạng thường gặp:

| Bạn thấy / gõ trong SSMS | Nghĩa |
|---|---|
| `localhost` hoặc `.` | Instance mặc định trên máy này |
| `localhost\SQLEXPRESS` hoặc `.\SQLEXPRESS` | Instance tên `SQLEXPRESS` trên máy này |
| `DESKTOP-ABC123\SQLEXPRESS` | Giống trên, dùng tên máy (xem tên máy ở Settings → System → About) |

Nếu quên, đã kết nối được thì mở **New Query** và chạy:

```sql
SELECT @@SERVERNAME AS ServerName,
       SERVERPROPERTY('InstanceName') AS InstanceName;

-- Xem cổng TCP đang dùng (chạy khi kết nối bằng TCP):
SELECT local_tcp_port FROM sys.dm_exec_connections WHERE session_id = @@SPID;
```

Cũng có thể xem trong cây Object Explorer: tên ở nút trên cùng, ví dụ `DESKTOP-ABC123\SQLEXPRESS (SQL Server 16.x - sa)`.

### 4.2. Điền vào Java (`config/db.properties` hoặc hộp thoại Cấu hình kết nối)

| Trong SSMS | `server` | `instance` | `port` |
|---|---|---|---|
| `localhost` (instance mặc định) | `localhost` | *(để trống)* | `1433` |
| `localhost\SQLEXPRESS` + **đã cố định port 1433 ở Bước 8** (khuyên dùng) | `localhost` | *(để trống)* | `1433` |
| `localhost\SQLEXPRESS` và chạy dịch vụ SQL Server Browser | `localhost` | `SQLEXPRESS` | *(bỏ qua)* |
| `DESKTOP-ABC123\SQLEXPRESS` | `DESKTOP-ABC123` | `SQLEXPRESS` hoặc để trống + port | — |

Quy tắc: **phần trước dấu `\` là `server`, phần sau dấu `\` là `instance`**. Nếu điền `instance` thì `port` bị bỏ qua và driver cần dịch vụ *SQL Server Browser* đang chạy (UDP 1434). `user` = `sa` (hoặc tài khoản SQL bạn tạo), `password` = mật khẩu đã đặt ở Bước 6, `database` = `FlowerShopDB`.

Chuỗi JDBC chương trình tạo ra có dạng:
`jdbc:sqlserver://localhost:1433;databaseName=FlowerShopDB;encrypt=true;trustServerCertificate=true;loginTimeout=10`

---

## 5. Sửa lỗi kết nối thường gặp

| Thông báo lỗi | Nguyên nhân và cách xử lý |
|---|---|
| `The TCP/IP connection to the host ... has failed` / `Connection refused` | TCP/IP chưa bật hoặc sai port. Làm lại **Bước 8**, nhớ **Restart** dịch vụ SQL Server. Kiểm tra dịch vụ *SQL Server (...)* đang **Running**. |
| `Login failed for user 'sa'` | Sai mật khẩu, hoặc `sa` chưa được bật / chưa bật Mixed Mode (xem ghi chú ở Bước 6). |
| `Cannot open database "FlowerShopDB" requested by the login` | Chưa chạy `FlowerShopDB.sql` (Bước 9), hoặc gõ sai tên database. |
| `PKIX path building failed` / `unable to find valid certification path` | Đặt `trustServerCertificate=true` trong `config/db.properties` (đã là mặc định). |
| `The server selected protocol version TLS10 is not accepted` | Dùng SQL Server cũ: cập nhật SQL Server, hoặc dùng bản hỗ trợ TLS 1.2. |
| Treo rồi báo hết thời gian (timeout) khi dùng `instance` | Dịch vụ *SQL Server Browser* đang tắt. Bật nó, hoặc bỏ `instance`, cố định port 1433 theo Bước 8. |
| `Thiếu Microsoft JDBC Driver for SQL Server` | Maven chưa tải thư viện. Trong VS Code: mở Command Palette → *Java: Clean Java Language Server Workspace*, hoặc chạy `mvn clean compile`. Cần có Internet lần đầu. |
| Tiếng Việt bị lỗi font trong console | Không ảnh hưởng chương trình. `launch.json` đã đặt `-Dfile.encoding=UTF-8`. |
| Cổng 1433 bị tường lửa chặn (kết nối từ máy khác) | Chạy trên cùng một máy thì không bị. Từ máy khác: mở cổng TCP 1433 trong Windows Defender Firewall. |

---

## 6. Hướng dẫn sử dụng theo chức năng

**Quản trị viên / Quản lý**
1. **Nhân viên**: Thêm (mã tự sinh NV00x), Sửa, **Ngừng hoạt động** (khóa luôn tài khoản liên kết; dữ liệu đơn hàng cũ được giữ nguyên), Kích hoạt lại. Tìm theo tên, mã hoặc số điện thoại.
2. **Tài khoản và phân quyền**: chọn nhân viên chưa có tài khoản → nhập tên đăng nhập, mật khẩu, vai trò → *Tạo tài khoản*. *Khóa / Mở khóa*, *Đặt lại mật khẩu*. *Đổi vai trò* chỉ có ở Quản trị viên.
3. **Danh mục** và **Hoa và phụ kiện**: thêm/sửa/xóa; mỗi sản phẩm thuộc loại *Hoa*, *Phụ kiện* hoặc *Giỏ quà / mẫu*. Sản phẩm đã có trong đơn hàng không xóa được — bỏ tick *Đang bán* để ngừng bán.
4. **Thống kê doanh thu**: chọn Theo ngày/tháng/năm và khoảng ngày → *Thống kê*; có bảng, biểu đồ cột, số đơn theo trạng thái, sản phẩm bán chạy, thống kê nhân viên.

**Mọi vai trò**
1. **Khách hàng**: thêm khách; chọn khách → *Lịch sử đặt hàng*.
2. **Đặt hoa theo mẫu**: lọc/tìm mẫu → chọn mẫu, nhập số lượng → *Thêm vào đơn* (hoặc nhấp đúp). Chọn khách, nhập người nhận, địa chỉ, giờ giao (`dd/MM/yyyy HH:mm`), lời chúc, phí giao, giảm giá. Tổng tiền cập nhật ngay; bấm *Lưu đơn hàng* để xem lại tổng tiền và xác nhận.
3. **Thiết kế giỏ quà**: giống trên nhưng chọn nhiều loại **hoa và phụ kiện** với số lượng từng loại, kèm ô *Yêu cầu riêng*.
4. **Đơn hàng**: tìm theo mã (`DH0001` hoặc `1`), tên khách, người nhận, ngày đặt, trạng thái; chọn đơn để xem chi tiết; đổi trạng thái *Chờ xác nhận → Đã xác nhận → Đang chuẩn bị → Đang giao → Hoàn thành* hoặc *Đã hủy* (hủy chỉ Quản lý/Admin, tự hoàn kho). Đơn Hoàn thành/Đã hủy bị khóa.
5. **Thanh toán**: chọn đơn → nhập số tiền (hoặc *Thu đủ*), chọn Tiền mặt / Chuyển khoản → *Ghi nhận thanh toán*. Có thể thanh toán nhiều lần; hệ thống không cho vượt quá số còn phải thu và hiển thị *Chưa thanh toán / Thanh toán một phần / Đã thanh toán*.

**Công thức**: Thành tiền = Số lượng × Đơn giá · Tổng tiền đơn = Tổng thành tiền + Phí giao hàng − Giảm giá. Đơn giá được **chốt tại thời điểm đặt** (bảng `order_details.unit_price`), đổi giá sản phẩm sau đó không làm sai đơn cũ. Tổng tiền do **tầng database/DAO tính lại** từ giá hiện hành, không tin số liệu từ giao diện.

---

## 7. Cấu trúc dự án

```
FlowerShopManagement/
├── .vscode/                 settings.json, launch.json
├── config/db.properties     Cấu hình kết nối SQL Server (nơi duy nhất)
├── database/FlowerShopDB.sql  Duy nhất 1 file SQL
├── docs/                    Báo cáo đồ án + sơ đồ
├── src/main/java/com/flowershop/
│   ├── Main.java
│   ├── database/DBConnection.java   Lớp kết nối, kiểm tra kết nối
│   ├── model/                       Role, Perm, User, Employee, Product, Order, ...
│   ├── dao/                         Chỉ chứa SQL (PreparedStatement)
│   ├── service/                     Nghiệp vụ + kiểm tra quyền + kiểm tra dữ liệu
│   ├── view/                        Giao diện Swing (không có SQL)
│   └── utils/                       Session, Validator, Fmt, PasswordUtil, ...
├── src/test/java/           Kiểm thử đơn vị (JUnit 5)
├── pom.xml
└── README.md
```

Luồng xử lý: **View → Service (kiểm tra quyền, dữ liệu) → DAO (SQL) → SQL Server**. Mọi truy vấn chạy ở luồng nền (`SwingWorker`) nên giao diện không bị treo.

Có thêm lớp `service/` so với cấu trúc tối thiểu vì phân quyền cần được kiểm tra ngoài giao diện; mỗi lớp chỉ làm một việc nên vẫn đơn giản để trình bày.

## 8. Kiểm thử

Chạy kiểm thử đơn vị: `mvn test` (hoặc dùng *Testing* trong VS Code). Các test không cần SQL Server: kiểm tra phân quyền bị chặn ở tầng service, BCrypt với hash mẫu, định dạng tiền/ngày, công thức tính tiền. Danh sách kiểm thử thủ công với database thật nằm trong `docs/BaoCao_DoAn.md` (Chương 4); hãy chạy và điền kết quả của bạn vào đó.

## 9. Ghi chú

- Thông tin trong `config/db.properties` có chứa mật khẩu, đã được đưa vào `.gitignore`; đừng đưa lên GitHub.
- Chỉ có **một** database `FlowerShopDB` và **một** file SQL.
