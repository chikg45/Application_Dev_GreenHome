# HƯỚNG DẪN SỬ DỤNG HỆ THỐNG GREEN HOME (BẢN FINAL)

Tài liệu hướng dẫn ngắn gọn, thực tế để chạy ứng dụng, biến **điện thoại iOS / Android thành máy quét mã vạch & Serial/IMEI** và demo bảo vệ đồ án mượt mà.

---

## 1. Khởi chạy nhanh ứng dụng

### Bước 1 — Khởi tạo CSDL SQL Server (chỉ cần chạy 1 lần)
1. Mở **SQL Server Management Studio (SSMS)**.
2. Mở file [`database/QuanLyBanHang_GreenHome.sql`](database/QuanLyBanHang_GreenHome.sql) và bấm **Execute (`F5`)**.
3. Sao chép [`config/db.properties.example`](config/db.properties.example) thành `config/db.properties` và điền `url`, `user`, `password` SQL Server trên máy.

### Bước 2 — Biên dịch & Chạy bằng JDK 17
Mở **PowerShell** tại thư mục `Application_Dev_GreenHome` (hoặc mở bằng Eclipse và Run `ui.LoginFrame`):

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

## 2. Biến điện thoại iOS & Android thành máy quét Mã SP + Serial/IMEI

### Ứng dụng khuyên dùng (chạy tốt trên cả iPhone & Android)
- **Ưu tiên số 1 (Khuyên dùng nhất): `Barcode to PC: Wi-Fi scanner`**
  - **Trên iPhone (iOS):** Vào **App Store**, tìm và cài **`Barcode to PC: Wi-Fi scanner`**.
  - **Trên Android:** Vào **Google Play**, tìm và cài **`Barcode to PC: Wi-Fi scanner`**.
  - **Trên Laptop Windows:** Tải miễn phí phần mềm nhận **`Barcode to PC server`** tại `https://barcodetopc.com/` và cài đặt.
  - *Ưu điểm:* Dùng camera gốc của điện thoại (lấy nét tự động cực nhanh, đọc tốt cả mã vạch 1D Code 128 lẫn QR Code trên giấy A4 hoặc màn hình khác), tự gõ mã + nhấn `Enter` trực tiếp vào Green Home hệt như súng quét mã vạch siêu thị thật. Bản miễn phí cho sẵn 300 lượt quét (dư sức test và demo bảo vệ).
- **Phương án dự phòng:** **`WiScanner`** (có trên cả App Store, Google Play và Windows tại `https://wiscanner.com/`) hoặc bất kỳ súng bắn mã vạch USB/Bluetooth chuẩn HID nào.

### 3 bước kết nối trong 60 giây
1. **Kết nối chung mạng giữa Laptop và Điện thoại:**
   > **MẸO QUAN TRỌNG KHI ĐI BẢO VỆ TẠI TRƯỜNG:** Wi-Fi công cộng ở trường thường bật chế độ chặn kết nối nội bộ (*AP Isolation*), khiến điện thoại không tìm thấy Laptop. Cách chắc ăn 100%: **bật Phát Wi-Fi 4G/5G (Điểm truy cập cá nhân / Hotspot) trên chính điện thoại của bạn rồi cho Laptop bắt Wi-Fi đó!**
2. **Ghép nối 1 lần duy nhất:**
   - Mở **`Barcode to PC server`** trên Windows (nếu Windows Firewall hỏi quyền truy cập mạng, chọn **Allow / Cho phép**).
   - Mở app **`Barcode to PC`** trên điện thoại → chọn **Connect / Pair** → đưa camera quét mã QR hiển thị trên màn hình `Barcode to PC server` của Laptop.
   - Đảm bảo trong cài đặt Output của `Barcode to PC server` có kết thúc bằng phím **`ENTER`** (mặc định đã bật sẵn).
3. **Tắt gõ tiếng Việt & Bắt đầu quét trên Green Home:**
   - **Quan trọng:** Chuyển **UniKey / EVKey** trên Windows về chế độ **`E` (English)** để ký tự trong Serial (như `SN-AIR`, `SN-UA55`) không bị bỏ dấu tiếng Việt.
   - Mở màn hình **Bán hàng** trong Green Home (con trỏ tự động đứng sẵn ở ô Quét mã; nếu cần đưa lại con trỏ chỉ bấm **`Ctrl + F`**).
   - Mở [`database/Ma_vach/Bang_Ma_Quet_GreenHome.html`](database/Ma_vach/Bang_Ma_Quet_GreenHome.html) (hoặc ảnh trong `Barcode_SanPham/` & `Serial_IMEI/`) → **đưa điện thoại quét ô mã QR bên trái** (nhạy 0.05 giây, nhận cả `Enter` lẫn `Tab` kèm tiếng *beep* xác nhận!).

---

## 3. Quy trình quét cả Mã sản phẩm & Serial/IMEI tại quầy

Bộ mã vạch mẫu của 50 sản phẩm và 50 Serial/IMEI đã có sẵn trong thư mục `database/Ma_vach/`:
- Mở [`database/Ma_vach/Bang_Ma_Quet_GreenHome.html`](database/Ma_vach/Bang_Ma_Quet_GreenHome.html) trên điện thoại thứ 2 / máy tính bảng, **hoặc** in file [`database/Ma_vach/Ma_vach_va_Serial_A4.pdf`](database/Ma_vach/Ma_vach_va_Serial_A4.pdf) ra giấy A4 để demo cực kỳ chuyên nghiệp.

### 3 chế độ quét ngay trên thanh quét của màn hình Bán hàng
1. **`Tự động (Mã SP + Serial)` *(mặc định — tiện nhất)*:**
   - **Quét lần 1 — Mã sản phẩm** (VD: `SP0001` hoặc Model `A3090`): Hệ thống tự thêm `+1` **iPhone 15 128GB** vào giỏ hàng, chọn sẵn dòng `SP0001` và báo dòng chữ xanh phía dưới.
   - **Quét lần 2 — Mã Serial / IMEI** (VD: `352981110126013`): Hệ thống tự nhận diện đây là Serial/IMEI và gắn thẳng vào dòng `SP0001` (`1/1`), không cần bấm thêm nút nào!
   - Nếu khách mua **SL = 2**, quét `SP0001` lần nữa (hoặc gõ `2` vào cột SL) rồi quét tiếp Serial thứ 2 (`352981110126021`) → hệ thống tự nối `352981110126013, 352981110126021 (2/2)`.
   - Hệ thống tự động **chặn quét trùng Serial** trong cùng giỏ hàng và **chặn quét vượt quá số lượng mua**.
2. **`Chỉ quét Mã SP`:**
   - Mọi lượt quét chỉ tìm đúng Mã SP / Model để cộng số lượng vào giỏ (hữu ích khi quét nhanh nhiều phụ kiện không cần ghi Serial).
3. **`Chỉ quét Serial / IMEI`:**
   - Mọi lượt quét (kể cả mã Serial ngắn đặc thù của nhà sản xuất) đều gắn thẳng vào sản phẩm đang chọn trong giỏ hàng.

### Quét Serial cho từng dòng riêng & Tra cứu bảo hành / Đổi trả
- **Trên giỏ hàng:** Nhấp đúp vào dòng sản phẩm (hoặc bấm **`Quét / Nhập Serial`**) để mở hộp thoại quét nhanh từng mã Serial/IMEI cho sản phẩm đó; khi đủ số lượng Serial hộp thoại tự đóng và quay lại giỏ.
- **Tra cứu Hóa đơn bằng Serial/IMEI:** Vào màn hình **Hóa đơn**, đặt con trỏ ô Tìm kiếm (`Ctrl + F`) và bắn mã Serial/IMEI của máy → lọc ra ngay đúng hóa đơn đã bán.
- **Đổi / Trả bằng Serial/IMEI:** Vào **Đổi / trả** → **`+ Tiếp nhận đổi / trả`** → bắn mã Serial/IMEI vào ô tìm kiếm Bước 1 → hiện ngay đúng hóa đơn gốc để lập phiếu trong hạn 7 ngày.

---

## 4. Tóm tắt kiến trúc 3 tầng OOP (để trả lời nhanh khi bảo vệ)

- **`ui` (Giao diện Swing):** Chỉ hiển thị dữ liệu, bắt sự kiện chuột/phím và gọi xuống `bus`. Tuyệt đối không import `dao` hay `java.sql`.
- **`bus` (Nghiệp vụ):** Chứa toàn bộ luật nghiệp vụ, kiểm tra hợp lệ, phân quyền (`SecurityException`), tính giá / khuyến mãi `KM-05` / điểm `TD-01..TD-06` / đổi trả 7 ngày `DT-01..DT-07` bằng phép toán cơ bản rõ ràng, dùng Enum chuẩn (`TinhTrangKhiDoiTra`, `HinhThucXuLy`, `TrangThaiDuyet`, `CheDoQuet`, `TinhTrangSP`, `DanhMucSP`, `VaiTro`...).
- **`dao` + `connectDB` (Truy cập dữ liệu):** 11 lớp DAO đối xứng 1-1 với 11 lớp BUS, chỉ thực thi `PreparedStatement` và `Transaction` (`SERIALIZABLE`) với SQL Server — không chứa phép tính nghiệp vụ.
- **`entity` (15 thực thể OOP):** Đóng gói chặt trong setter, có Copy Constructor và phương thức nội tại (`SanPham.getSoLuongCoTheBan()`, `KhachHang.tinhDiemCongThem()`, `HoaDon.tinhGiaChuaThueVAT()`, `PhieuDoiTra.kiemTraTrongHan7Ngay()`...).
