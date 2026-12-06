# HƯỚNG DẪN SỬ DỤNG HỆ THỐNG GREEN HOME (BẢN FINAL)

Tài liệu hướng dẫn ngắn gọn, thực tế để chạy ứng dụng, quét **Mã sản phẩm & Serial/IMEI theo thời gian thực bằng Camera (cắm cáp USB iOS/Android hoặc Webcam laptop)** và demo bảo vệ đồ án mượt mà.

---

## 1. Khởi chạy nhanh ứng dụng

### Bước 1 — Khởi tạo CSDL SQL Server (chỉ cần chạy 1 lần)
1. Mở **SQL Server Management Studio (SSMS)**.
2. Mở file [`database/QuanLyBanHang_GreenHome.sql`](database/QuanLyBanHang_GreenHome.sql) và bấm **Execute (`F5`)**.
3. Sao chép [`config/db.properties.example`](config/db.properties.example) thành `config/db.properties` và điền `url`, `user`, `password` SQL Server trên máy.

### Bước 2 — Biên dịch & Chạy bằng JDK 17
Mở **PowerShell** tại thư mục `Application_Dev_GreenHome` (hoặc mở bằng Eclipse, bấm **Refresh `F5`** rồi Run `ui.LoginFrame`):

```powershell
New-Item -ItemType Directory -Force bin, bin\reports | Out-Null
Copy-Item resources\reports\*.jrxml bin\reports\ -Force
$files = Get-ChildItem -Recurse -File src -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -encoding UTF-8 -cp "lib\*" -d bin $files
java "-Dfile.encoding=UTF-8" -cp "bin;lib\*" ui.LoginFrame
```

### Bước 3 — Tài khoản đăng nhập demo
| Chức vụ | Tên đăng nhập | Mật khẩu | Quyền hạn chính |
| :--- | :--- | :--- | :--- |
| **Quản lý** | `quanly` | `Greenhome@123` | Toàn bộ 11 màn hình, duyệt/từ chối đổi trả, quản lý SP/KM/NV/Lịch/Thống kê |
| **Nhân viên bán hàng** | `nv0001` | `Greenhome@123` | Bán hàng, quét mã, tra cứu hóa đơn, khách hàng, lập phiếu đổi/trả, xem lịch cá nhân |
| **Tài khoản đã khóa** | `nv0008` | `123456` | Dùng để demo chức năng chặn đăng nhập tài khoản bị khóa |

---

## 2. Quét mã trực tiếp bằng Camera (iOS, Android cắm dây USB & Webcam)

Green Home tích hợp sẵn bộ giải mã QR/Barcode (**ZXing**) đọc trực tiếp từ **Camera** (miễn phí 100%, không cần Wi-Fi, không cần phần mềm trả phí):

1. **Dùng điện thoại iOS hoặc Android qua cáp USB (khuyên dùng):**
   - Cài **Iriun Webcam** (hoặc **DroidCam** / **Camo**) miễn phí trên cả iPhone/Android và máy tính Windows.
   - Cắm cáp USB kết nối điện thoại vào máy tính và mở app trên điện thoại.
   - Trong màn hình **Bán hàng**, bấm nút **`Quét Camera`** trên thanh quét → ứng dụng tự ưu tiên chọn camera điện thoại (`Iriun Webcam`, `DroidCam`...). Nếu mới cắm cáp sau khi mở app, bấm **`Làm mới`** ngay trên cửa sổ Camera.
2. **Dùng Webcam laptop hoặc Máy quét mã vạch USB vật lý:**
   - Có thể chọn `HD Webcam` trong danh sách Camera hoặc cắm trực tiếp đầu đọc mã vạch USB vào máy tính.
3. **Tự động điền & nhận diện real-time:**
   - Giơ mã QR/mã vạch vào khung xanh trên cửa sổ Camera → mã trả ngay lên thanh quét phía trên và tự động thêm vào danh sách mua / gắn Serial ngay lập tức.

---

## 3. Quy trình quét 2 lần (Mã sản phẩm → Serial/IMEI) & Dropdown từng máy

Toàn bộ **50 sản phẩm và bộ 3 Serial/IMEI mỗi sản phẩm** nằm gọn trong file [`database/Ma_vach/Bang_Ma_Quet_GreenHome.html`](database/Ma_vach/Bang_Ma_Quet_GreenHome.html) (có thể mở trên màn hình khác hoặc bấm **In A4 / Lưu PDF**):
1. **Lần 1 — Quét Mã sản phẩm** (VD: `SP0018`):
   - Mã hiển thị ngay trên thanh quét phía trên, thêm sản phẩm vào danh sách mua và tô sáng ngay sản phẩm đó trong danh mục bên trái.
2. **Lần 2 — Nhấn vào dòng sản phẩm để quét Serial/IMEI (không cần tắt cửa sổ Camera):**
   - **Khi mua 1 sản phẩm (`SL = 1`):** Nhấn vào dòng sản phẩm đó rồi quét mã Serial/IMEI.
   - **Khi mua nhiều sản phẩm cùng loại khác Serial (`SL > 1`):**
     - **Cách 1 (Mở dropdown từng sản phẩm):** Nhấn vào **`[+]`** trên dòng sản phẩm để xổ xuống từng dòng con (`• Sản phẩm #1`, `• Sản phẩm #2`, `• Sản phẩm #3`...), nhấn vào từng dòng con để quét hoặc xóa riêng Serial của máy đó.
     - **Cách 2 (Quét liên tiếp nhanh):** Không nhấn mở dropdown mà chỉ nhấn vào dòng sản phẩm đó, sau đó quét liên tiếp nhiều lần cho đến khi đủ số lượng Serial cần quét.
3. **Xuất hóa đơn:** Khi khách mua nhiều sản phẩm cùng loại khác Serial, toàn bộ các mã Serial trên hóa đơn được **phân cách gọn gàng bởi dấu phẩy** (`[SN: SN1, SN2, SN3]`).
4. **Nhấn phím `F1`** bất kỳ lúc nào trong ứng dụng để xem hướng dẫn chi tiết và bảng phím tắt.

---

## 4. Tóm tắt kiến trúc 3 tầng OOP

- **`ui` (Giao diện Swing):** Chỉ hiển thị dữ liệu, bắt sự kiện chuột/phím/camera (`QuetCameraDialog`) và gọi xuống `bus`. Tuyệt đối không import `dao` hay `java.sql`.
- **`bus` (Nghiệp vụ):** Chứa toàn bộ luật nghiệp vụ, kiểm tra hợp lệ, phân quyền (`SecurityException`), quy trình quét 2 bước, tính giá / khuyến mãi `KM-05` / điểm `TD-01..TD-06` / đổi trả 7 ngày `DT-01..DT-07`.
- **`dao` + `connectDB` (Truy cập dữ liệu):** 11 lớp DAO đối xứng 1-1 với 11 lớp BUS, thực thi `PreparedStatement` và `Transaction` (`SERIALIZABLE`) trên 17 bảng chuẩn 3NF của SQL Server (`QuanLyBanHang`).
- **`util` (Tiện ích độc lập):** `MayQuetCamera` (DirectShow + ZXing), `ExcelXlsx`, `MatKhau`, `TaiAnhVietQR`, `QuanLyHoanTac`, `PhienDangNhap`, `HoTroPhimTat`.
- **`entity` (15 thực thể OOP):** Đóng gói chặt trong setter, có Copy Constructor và phương thức nội tại (`SanPham.getSoLuongCoTheBan()`, `KhachHang.tinhDiemCongThem()`, `HoaDon.tinhGiaChuaThueVAT()`, `PhieuDoiTra.kiemTraTrongHan7Ngay()`...).
