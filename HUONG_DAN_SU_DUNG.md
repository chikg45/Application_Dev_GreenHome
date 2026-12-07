# HƯỚNG DẪN SỬ DỤNG HỆ THỐNG GREEN HOME (BẢN FINAL)

Tài liệu hướng dẫn ngắn gọn, thực tế để chạy ứng dụng, quét **một lần tem ghép Mã sản phẩm & Serial/IMEI theo thời gian thực bằng Camera (cắm cáp USB iOS/Android hoặc Webcam laptop)** và demo bảo vệ đồ án mượt mà.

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
   - Giơ tem QR/mã vạch ghép chứa `MA_SP|SERIAL` vào khung xanh trên cửa sổ Camera → hệ thống tự tách mã SP và Serial, kiểm tra hợp lệ rồi thêm vào giỏ chỉ với một lần quét.

---

## 3. Quét một lần tem ghép Mã SP và Serial/IMEI

1. Quét một tem QR chứa `MA_SP|SERIAL`, ví dụ `SP0018|SN-A1505VA-2601`. Hệ thống tự tìm sản phẩm và ghi nhận Serial ngay vào giỏ, không cần chọn dòng trước. Barcode Code 128 cũng có thể chứa chuỗi này nếu đầu đọc hỗ trợ; mã SP hoặc Serial riêng lẻ không đủ dữ liệu.
2. Quét tem khác cùng loại để tăng số lượng; tem trùng bị từ chối. Nếu đã thêm thủ công hoặc xóa Serial, tem sẽ điền ô trống trước. Dùng `[+]` để xem từng thiết bị.
3. Serial chỉ nằm trong giỏ cho đến khi thanh toán thành công. Hủy giỏ không ghi Serial vào SQL Server. Hóa đơn vẫn lưu Serial gốc, phân cách bằng dấu phẩy.
4. Tạo ảnh QR mẫu offline bằng lớp `test.QuetMotLanTest`: chạy với tham số `--tem SP0018 SN-A1505VA-2601` (ảnh `tem-ghep.png` ở thư mục chạy). Mở [bảng 150 tem QR ghép cho 50 sản phẩm](database/Ma_vach/Bang_Ma_Quet_GreenHome.html) bằng trình duyệt để tìm, phóng to hoặc in tem offline. Đây là dữ liệu demo; không phải danh sách Serial đã đăng ký trong CSDL.
5. Nhấn `F1` để xem hướng dẫn trong ứng dụng. Không cần nhập Serial vào kho trước khi bán. Tem phải dán đúng thiết bị, vì hệ thống không có danh sách Serial từng máy trong kho để xác minh tem.

---

## 4. Tóm tắt kiến trúc 3 tầng OOP

- **`ui` (Giao diện Swing):** Chỉ hiển thị dữ liệu, bắt sự kiện chuột/phím/camera (`QuetCameraDialog`) và gọi xuống `bus`. Tuyệt đối không import `dao` hay `java.sql`.
- **`bus` (Nghiệp vụ):** Chứa toàn bộ luật nghiệp vụ, kiểm tra hợp lệ, phân quyền (`SecurityException`), quy trình quét tem ghép một lần, tính giá / khuyến mãi `KM-05` / điểm `TD-01..TD-06` / đổi trả 7 ngày `DT-01..DT-07`.
- **`dao` + `connectDB` (Truy cập dữ liệu):** 11 lớp DAO đối xứng 1-1 với 11 lớp BUS, thực thi `PreparedStatement` và `Transaction` (`SERIALIZABLE`) trên 17 bảng chuẩn 3NF của SQL Server (`QuanLyBanHang`).
- **`util` (Tiện ích độc lập):** `MayQuetCamera` (DirectShow + ZXing), `ExcelXlsx`, `MatKhau`, `TaiAnhVietQR`, `QuanLyHoanTac`, `PhienDangNhap`, `HoTroPhimTat`.
- **`entity` (15 thực thể OOP):** Đóng gói chặt trong setter, có Copy Constructor và phương thức nội tại (`SanPham.getSoLuongCoTheBan()`, `KhachHang.tinhDiemCongThem()`, `HoaDon.tinhGiaChuaThueVAT()`, `PhieuDoiTra.kiemTraTrongHan7Ngay()`...).
