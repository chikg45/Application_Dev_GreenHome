# GreenHome — Hệ thống Quản lý Bán hàng Siêu thị Điện máy

Ứng dụng desktop quản lý bán hàng siêu thị điện máy **GreenHome**, xây dựng bằng **Java 17 (Swing)** kết nối **SQL Server (`QuanLyBanHang`)** theo kiến trúc hướng đối tượng **3 lớp (UI -> BUS -> DAO)**, tích hợp xuất hóa đơn/phiếu đổi trả bằng **JasperReports 6.21.3** và thanh toán chuyển khoản VietQR.

---

## 1. Cấu trúc mã nguồn (`98` file `.java` trong `12` package)

```text
Application_Dev_GreenHome-develop/
├── config/
│   └── db.properties.example           # Mẫu cấu hình JDBC (sao chép thành db.properties cục bộ)
├── database/
│   └── QuanLyBanHang_GreenHome.sql     # File SQL hợp nhất duy nhất (CSDL, 17 bảng, ràng buộc, 10 index, 3 SEQUENCE & dữ liệu 50 SP)
├── lib/                                # 7 thư viện JAR (mssql-jdbc 13.2.0, jasperreports 6.21.3, ...)
├── resources/reports/
│   ├── HoaDon.jrxml                    # Mẫu in hóa đơn bán hàng
│   └── PhieuDoiTra.jrxml               # Mẫu in phiếu đổi/trả
└── src/
    ├── ui/         (24 file)           # Giao diện Swing — chỉ gọi tầng BUS
    ├── bus/        (11 file)           # Nghiệp vụ, validate, phân quyền — gọi tầng DAO
    ├── dao/        (13 file)           # Truy cập SQL Server qua JDBC PreparedStatement & Transaction
    ├── connectDB/  (1 file)            # Singleton ConnectDB (kết nối, lock timeout, rollback, SEQUENCE)
    ├── entity/     (15 file)           # Thực thể miền dữ liệu (OOP)
    ├── dto/        (14 file)           # Đối tượng truyền dữ liệu báo cáo/màn hình
    ├── enums/      (9 file)            # Hằng số trạng thái & vai trò nghiệp vụ
    ├── report/     (3 file)            # Xuất báo cáo PDF / xem trước JasperReports
    ├── theme/      (2 file)            # Bảng màu & icon UI nhất quán
    ├── util/       (4 file)            # Phiên đăng nhập, định dạng, mã hóa mật khẩu, VietQR
    ├── exception/  (1 file)            # Ngoại lệ tầng dữ liệu (LoiDuLieu)
    └── test/       (1 file)            # Bộ kiểm thử tự động GreenHomeTestRunner (59 test cases)
```

---

## 2. Thiết lập Cơ sở dữ liệu (SQL Server)

Chỉ cần mở và chạy **1 file duy nhất** trong SQL Server Management Studio (SSMS) bằng phím **F5**:

- [`database/QuanLyBanHang_GreenHome.sql`](database/QuanLyBanHang_GreenHome.sql) *(100% idempotent — tự tạo CSDL `QuanLyBanHang`, bật `AUTO_CLOSE OFF` & `READ_COMMITTED_SNAPSHOT ON`, tạo đủ 17 bảng, 3 SEQUENCE, toàn bộ khóa ngoại/CHECK kể cả `VL00000000`, 10 chỉ mục hiệu năng và nạp sẵn 50 sản phẩm cùng dữ liệu liên kết đầy đủ 17 bảng).*

Sau đó cấu hình kết nối cục bộ:
- Sao chép `config/db.properties.example` thành `config/db.properties`.
- Cập nhật `url`, `user`, `password` theo SQL Server trên máy của bạn (`config/db.properties` đã được chặn bởi `.gitignore`, không đẩy lên GitHub).

### Tài khoản demo khởi tạo (trong `database/QuanLyBanHang_GreenHome.sql`)
| Vai trò | Tên đăng nhập | Mật khẩu |
| :--- | :--- | :--- |
| Quản lý (`QUAN_LY`) | `quanly` / `quanly02` | `Greenhome@123` |
| Nhân viên bán hàng (`NHAN_VIEN_BAN_HANG`) | `nv0001` | `Greenhome@123` |
| Nhân viên bán hàng (`NHAN_VIEN_BAN_HANG`) | `nv0002` .. `nv0007` | `123456` |

---

## 3. Biên dịch, Chạy ứng dụng & Kiểm thử (JDK 17)

### Biên dịch toàn bộ dự án (PowerShell)
```powershell
New-Item -ItemType Directory -Force bin, bin\reports | Out-Null
Copy-Item resources\reports\*.jrxml bin\reports\ -Force
$files = Get-ChildItem -Recurse -File src -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib\*" -d bin $files
```

### Chạy ứng dụng
```powershell
java "-Dfile.encoding=UTF-8" -cp "bin;lib\*" ui.LoginFrame
```

### Chạy bộ kiểm thử tự động (`59` test cases)
```powershell
java "-Dfile.encoding=UTF-8" -cp "bin;lib\*" test.GreenHomeTestRunner
```

---

## 4. Quy ước nhánh khi làm việc nhóm trên GitHub

- Mỗi thành viên làm việc trên nhánh riêng `feature/<ten-thanh-vien>` và mở Pull Request về `develop`.
- Không commit thư mục `bin/`, file `*.class`, hoặc file `config/db.properties` chứa thông tin đăng nhập cục bộ.
- Giữ nguyên tắc 3 lớp nghiêm ngặt: **`ui` -> `bus` -> `dao` -> `connectDB`**.
