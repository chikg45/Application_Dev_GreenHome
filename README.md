# GreenHome — Hệ thống Quản lý Bán hàng Siêu thị Điện máy

Ứng dụng desktop quản lý bán hàng siêu thị điện máy **GreenHome**, xây dựng bằng **Java 17 (Swing)** kết nối **SQL Server (`QuanLyBanHang`)** theo kiến trúc hướng đối tượng **3 lớp (UI -> BUS -> DAO)**, tích hợp xuất hóa đơn/phiếu đổi trả bằng **JasperReports 6.21.3** và thanh toán chuyển khoản VietQR.

---

## 1. Cấu trúc mã nguồn (`98` file `.java` trong `12` package)

```text
Application_Dev_GreenHome-develop/
├── config/
│   └── db.properties.example           # Mẫu cấu hình JDBC (sao chép thành db.properties cục bộ)
├── database/
│   ├── SQLQuery27.sql                  # 1. Tạo CSDL QuanLyBanHang (17 bảng, ràng buộc, SEQUENCE)
│   ├── SeedData.sql                    # 2. Dữ liệu khởi tạo chuẩn & 3 tài khoản demo
│   ├── Migration_GiaiDoan1_VangLai_ThanhToan.sql  # 3. Chuẩn hóa VL00000000 & 3 cột thanh toán HoaDon
│   ├── Migration_DiemSuDung_HoaDon.sql # 4. Thêm cột diemSuDung vào HoaDon
│   ├── Migration_ToiUu_Database.sql    # 5. Tối ưu cấu hình DB (RCSI, chỉ mục)
│   └── SeedData_Rich.sql               # 6. (Tùy chọn) Nạp dữ liệu phong phú đủ 17 bảng (~50 sản phẩm)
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

Chạy lần lượt **5 script cốt lõi** (và tùy chọn bước 6 để có bộ dữ liệu demo phong phú đủ 17 bảng, 50 sản phẩm) trong thư mục `database/` trên SQL Server Management Studio (SSMS):

1. `database/SQLQuery27.sql`
2. `database/SeedData.sql`
3. `database/Migration_GiaiDoan1_VangLai_ThanhToan.sql`
4. `database/Migration_DiemSuDung_HoaDon.sql`
5. `database/Migration_ToiUu_Database.sql`
6. `database/SeedData_Rich.sql` *(tùy chọn — idempotent, nạp đủ 50 sản phẩm, 14 thương hiệu, 10 nhân viên, 25 khách hàng, 12 khuyến mãi, 36 hóa đơn, 6 phiếu đổi trả và đồng bộ SEQUENCE)*

Sau đó cấu hình kết nối cục bộ:
- Sao chép `config/db.properties.example` thành `config/db.properties`.
- Cập nhật `url`, `user`, `password` theo SQL Server trên máy của bạn (`config/db.properties` đã được chặn bởi `.gitignore`, không đẩy lên GitHub).

### Tài khoản demo khởi tạo (từ `database/SeedData.sql`)
| Vai trò | Tên đăng nhập | Mật khẩu |
| :--- | :--- | :--- |
| Quản lý (`QUAN_LY`) | `quanly` | `Greenhome@123` |
| Nhân viên bán hàng (`NHAN_VIEN_BAN_HANG`) | `nv0001` | `Greenhome@123` |
| Nhân viên bán hàng (`NHAN_VIEN_BAN_HANG`) | `nv0002` | `123456` |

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
