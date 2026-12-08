<div align="center">

# GREEN HOME — Hệ thống Quản lý Bán hàng Siêu thị Điện máy

**Điện máy cho mọi nhà · Kiến trúc 3 tầng chuẩn OOP (`UI → BUS → DAO`)**

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![UI](https://img.shields.io/badge/UI-Java%20Swing%20(Light%20Mode)-10B981?style=flat-square)
![Database](https://img.shields.io/badge/SQL%20Server-QuanLyBanHang%20(17%20b%E1%BA%A3ng)-CC2927?style=flat-square&logo=microsoftsqlserver&logoColor=white)
![Reports](https://img.shields.io/badge/Reports-JasperReports%206.21.3-2563EB?style=flat-square)
![Tests](https://img.shields.io/badge/Tests-QuetMotLanTest-16A34A?style=flat-square)

</div>

---

## Mục lục
1. [Giới thiệu & Công nghệ sử dụng](#1-giới-thiệu--công-nghệ-sử-dụng)
2. [Kiến trúc 3 tầng & Cấu trúc mã nguồn](#2-kiến-trúc-3-tầng--cấu-trúc-mã-nguồn)
3. [Các phân hệ chức năng & Phân quyền](#3-các-phân-hệ-chức-năng--phân-quyền)
4. [Thiết lập Cơ sở dữ liệu (1 bước duy nhất)](#4-thiết-lập-cơ-sở-dữ-liệu-1-bước-duy-nhất)
5. [Biên dịch, Chạy ứng dụng & Kiểm thử (JDK 17)](#5-biên-dịch-chạy-ứng-dụng--kiểm-thử-jdk-17)
6. [Bảng hướng dẫn sử dụng GitHub cho thành viên nhóm](#6-bảng-hướng-dẫn-sử-dụng-github-cho-thành-viên-nhóm)
7. [Phím tắt thao tác nhanh trong ứng dụng](#7-phím-tắt-thao-tác-nhanh-trong-ứng-dụng)

---

## 1. Giới thiệu & Công nghệ sử dụng

**Green Home** là ứng dụng desktop quản lý bán hàng siêu thị điện máy, thiết kế theo mô hình hướng đối tượng **3 tầng độc lập (`UI → BUS → DAO → ConnectDB`)** giúp dễ bảo trì, dễ kiểm thử và phân chia công việc rõ ràng theo từng phân hệ.

| Thành phần | Công nghệ / Thư viện trong dự án | Vai trò |
| :--- | :--- | :--- |
| **Ngôn ngữ & Giao diện** | Java 17 (`JavaSE-17`), Java Swing (`Studio Light Mode`) | Giao diện desktop mượt, chuẩn màu `UiTheme`, hỗ trợ phím tắt toàn cục & hoàn tác `Ctrl + Z` |
| **Cơ sở dữ liệu** | Microsoft SQL Server (`QuanLyBanHang`), `mssql-jdbc-13.2.0.jre11.jar` | 17 bảng chuẩn 3NF, 3 `SEQUENCE`, 10 chỉ mục `IX_GH_*`, `READ_COMMITTED_SNAPSHOT ON` |
| **In ấn & Báo cáo** | JasperReports `6.21.3` + 5 thư viện phụ thuộc trong `lib/` | Xuất & xem trước PDF cho `HoaDon.jrxml` và `PhieuDoiTra.jrxml` |
| **Thanh toán & Quét mã** | Tiền mặt, **VietQR** (Timo `963388`, `util.TaiAnhVietQR`) & Quét Camera **ZXing** (`util.MayQuetCamera`) | Quét một lần tem ghép `MA_SP\|SERIAL` (mã sản phẩm và Serial/IMEI) bằng Camera (cắm cáp USB iOS/Android qua Iriun/DroidCam hoặc Webcam) và máy quét mã vạch USB |
| **Nhập / Xuất Excel** | `util.ExcelXlsx` (đọc/ghi `.xlsx` thuần Java) | Tải mẫu Excel, nhập sản phẩm mới & cộng tồn kho hàng loạt không cần thư viện ngoài |
| **Bảo mật** | `util.MatKhau` (PBKDF2-HMAC-SHA256 & tương thích SHA-256) | Băm mật khẩu an toàn, không lưu plain-text, kiểm tra quyền Quản lý tại tầng BUS |
| **Kiểm thử tự động** | `GreenHomeTestRunner`, `KhuyenMaiTestRunner`, `QuetTemSerialTest`, `DoiTraMultiSelectTest`, `QuetMotLanTest` | Kiểm thử Normal / Boundary / Abnormal, trong đó `QuetMotLanTest` có 22 ca kiểm thử tem ghép |

---

## 2. Kiến trúc 3 tầng & Cấu trúc mã nguồn

```mermaid
flowchart LR
    UI["Tầng Giao diện (src/ui, ui/theme)\n25 file — Chỉ gọi BUS"] --> BUS["Tầng Nghiệp vụ (src/bus, report)\n12 file — Validate, Phân quyền, Quy tắc"]
    BUS --> DAO["Tầng Dữ liệu (src/dao)\n11 file — 1-1 với BUS, PreparedStatement & Transaction"]
    DAO --> DB["ConnectDB (Singleton)\nSQL Server: QuanLyBanHang"]
    MODEL["Miền dữ liệu dùng chung\nentity (15) · dto (6) · enums (11) · util (6) · exception (1)"] -.-> UI
    MODEL -.-> BUS
    MODEL -.-> DAO
```

### Nguyên tắc bắt buộc giữa các tầng
- `ui/` **chỉ** gọi `bus/`, `entity/`, `dto/`, `enums/`, `util/` — **không** import `dao.*` hoặc `java.sql.*`.
- `bus/` chứa toàn bộ kiểm tra hợp lệ, tính toán nghiệp vụ và phân quyền — **không** chứa câu SQL hay component Swing.
- `dao/` làm việc trực tiếp với SQL Server thông qua `ConnectDB.getInstance()`, dùng `PreparedStatement`, `try-with-resources`, `TRANSACTION_SERIALIZABLE` (cho Thanh toán / Đổi trả), `ConnectDB.rollbackAnToan()` và `ConnectDB.khoiPhucMacDinh()`.

### Cây thư mục dự án (`92` file `.java` trong `12` package)

```text
Application_Dev_GreenHome/
├── .github/
│   ├── CODEOWNERS                      # Phân công sở hữu file chuẩn cho 4 thành viên (T.Tai, Quý, Khoa, C.Tai)
│   └── PULL_REQUEST_TEMPLATE.md        # Checklist tự kiểm tra khi mở Pull Request
├── .gitignore                          # Chặn bin/, *.class, config/db.properties, file rác
├── HUONG_DAN_SU_DUNG.md                # Hướng dẫn cài đặt, quét một lần tem ghép qua Camera USB (iOS/Android/Webcam)
├── config/
│   └── db.properties.example           # Mẫu cấu hình kết nối JDBC (sao chép thành db.properties cục bộ)
├── database/
│   ├── QuanLyBanHang_GreenHome.sql     # File SQL hợp nhất duy nhất (17 bảng, 2 ca cố định, 10 index, 3 SEQUENCE, 50 SP)
│   └── Ma_vach/
│       └── Bang_Ma_Quet_GreenHome.html # 150 tem QR ghép cho 50 SP (3 thiết bị/SP), quét một lần + in A4
├── lib/                                # 16 file JAR (mssql-jdbc 13.2.0, jasperreports 6.21.3, zxing 3.5.4, webcam-capture native...)
├── resources/
│   └── reports/                        # HoaDon.jrxml & PhieuDoiTra.jrxml (JasperReports 6.x)
└── src/
    ├── ui/           (26 file)         # 11 màn hình chính (*Panel), hộp thoại (*Dialog, HoaDonDialog, QuetCameraDialog) & khung chính (*Frame)
    ├── ui/theme/     (1 file)          # UiTheme (Studio Light Mode hợp nhất)
    ├── bus/          (11 file)         # Nghiệp vụ & phân quyền đối xứng 1-1 với tầng DAO
    ├── dao/          (11 file)         # Truy vấn SQL Server & giao dịch đa bảng (chỉ SQL, không tính toán nghiệp vụ)
    ├── connectDB/    (1 file)          # Singleton ConnectDB (kết nối, LOCK_TIMEOUT, rollback, SEQUENCE)
    ├── entity/       (15 file)         # 15 Thực thể OOP đầy đủ Copy Constructor & phương thức nội tại
    ├── dto/          (6 file)          # GioHangDTO, BaoGiaDTO, KetQuaQuetDTO, DoiTraDTO, ThongKeDTO, KhachHangThongKeDTO
    ├── enums/        (11 file)         # DanhMucSP, TinhTrangSP, LoaiMaQuet, TrangThaiPhanCong, LoaiGiam, VaiTro, ...
    ├── report/       (1 file)          # InBaoCaoJasper (tích hợp bean dòng in HoaDon & PhieuDoiTra)
    ├── util/         (7 file)          # PhienDangNhap, MatKhau, ExcelXlsx, HoTroPhimTat, QuanLyHoanTac, TaiAnhVietQR, MayQuetCamera
    ├── exception/    (1 file)          # LoiDuLieu (ngoại lệ chuẩn hóa lỗi SQL Server tiếng Việt)
    └── test/                           # Các bộ kiểm thử, gồm QuetMotLanTest (22 ca quét tem ghép)
```

---

## 3. Các phân hệ chức năng & Phân quyền

Hệ thống hỗ trợ 2 vai trò (`QUAN_LY` và `NHAN_VIEN_BAN_HANG`) với **11 màn hình nghiệp vụ**:

| STT | Màn hình | Lớp chính (`UI / BUS / DAO`) | Nhân viên bán hàng | Quản lý | Điểm nổi bật nghiệp vụ |
| :-: | :--- | :--- | :---: | :---: | :--- |
| 1 | **Tổng quan** | `TongQuanPanel` / `ThongKeBUS` / `ThongKeDAO` | Xem cá nhân | Xem toàn cửa hàng | KPI 7 ngày, biểu đồ doanh thu, cảnh báo sắp hết hàng, phiếu chờ duyệt, lịch ca sắp tới |
| 2 | **Bán hàng (POS)** | `BanHangPanel` (+ 3 panel con, `QuetCameraDialog`) / `BanHangBUS` / `BanHangDAO` | Đầy đủ | Đầy đủ | Tách VAT 10%, `KM-05` tự chọn 1 KM lợi nhất, nhập mã KM riêng, quét một lần tem ghép Mã SP & Serial/IMEI bằng Camera trực tiếp (cắm cáp USB iOS/Android hoặc Webcam) và súng quét USB, hỗ trợ mua nhiều máy cùng loại khác Serial, tích/dùng điểm (`1 điểm = 1.000đ`), khách vãng lai `VL00000000`, Tiền mặt / VietQR, in A4 |
| 3 | **Hóa đơn** | `HoaDonPanel` / `HoaDonBUS` / `HoaDonDAO` | Xem & in | Xem & in | Tra cứu lịch sử hóa đơn, hiển thị phiếu đổi trả liên quan, xem trước & in lại hóa đơn JasperReports |
| 4 | **Khách hàng** | `KhachHangPanel` / `KhachHangBUS` / `KhachHangDAO` | Xem & Thêm/Sửa | Xem & Thêm/Sửa | Quản lý điểm tích lũy, lịch sử hóa đơn, tự động bảo vệ hồ sơ `VL00000000` (chặn sửa/xóa) |
| 5 | **Sản phẩm** | `SanPhamPanel`, `SanPhamFormDialog` / `SanPhamBUS` / `SanPhamDAO` | Chỉ xem | Đầy đủ + Excel | 7 danh mục cố định, quản lý tồn/lỗi/sẵn bán, tự chuyển `Đang bán ↔ Hết hàng`, nhập Excel `.xlsx` |
| 6 | **Khuyến mãi** | `KhuyenMaiPanel`, `KhuyenMaiFormDialog`, `BoChonSanPhamKMPanel` / `KhuyenMaiBUS` / `KhuyenMaiDAO` | Chỉ xem | Đầy đủ | KM chung & KM riêng (`maCode`), đơn tối thiểu, chỉ thành viên, bộ lọc tiêu chí SP, 4 trạng thái thực |
| 7 | **Đổi / trả** | `DoiTraPanel`, `DoiTraDialog` / `DoiTraBUS` / `DoiTraDAO` | Lập phiếu | Duyệt/Từ chối | Hạn đổi trả 7 ngày (`DT-01`), hiển thị & lọc/sắp xếp theo Tình trạng SP, hoàn tiền theo giá thực trả (`DT-05`), chỉ hoàn lại điểm đã dùng khi duyệt hoàn tiền (`TD-06`) |
| 8 | **Lịch làm việc** | `LichLamViecPanel` / `PhanCongCaBUS` / `PhanCongCaDAO` | Xem lịch | Phân công & Hủy ca | 2 ca cố định (Ca sáng `06:00–14:00`, Ca tối `14:00–22:00`), chặn trùng ca hiệu lực, hoàn tác `Ctrl + Z` |
| 9 | **Thương hiệu** | `ThuongHieuPanel` / `ThuongHieuBUS` / `ThuongHieuDAO` | — | Đầy đủ | Quản lý danh mục thương hiệu `TH001..TH014`, chặn xóa thương hiệu đang có sản phẩm |
| 10 | **Thống kê** | `ThongKePanel` / `ThongKeBUS` / `ThongKeDAO` | — | Đầy đủ | 4 tab *Doanh thu*, *Sản phẩm*, *Khách hàng*, *Đổi/trả* (tách Thành viên & Vãng lai `VL00000000` đối soát khớp 100%) |
| 11 | **Nhân viên** | `NhanVienPanel`, `NhanVienFormDialog` / `NhanVienBUS` / `NhanVienDAO` | — | Đầy đủ | Quản lý hồ sơ NV (`>= 18 tuổi`), hiển thị & lọc/sắp xếp theo Chức vụ (`Quản lý` / `Nhân viên bán hàng`), tài khoản, khóa/mở và đặt lại mật khẩu |

---

### Quy trình quét tem ghép một lần khi bán hàng

1. Mở màn hình **Bán hàng** và chọn **Quét Camera**, hoặc dùng máy quét USB tương thích với loại tem.
2. Quét một tem chứa `MA_SP|SERIAL`, ví dụ `SP0018|SN-A1505VA-2601`. Hệ thống tự tìm sản phẩm, kiểm tra tồn và ghi nhận Serial trong giỏ, không cần chọn dòng trước. Không quét riêng mã SP rồi Serial.
3. Nhập tay hoặc dán tem vào ô quét rồi nhấn Enter; máy quét USB gửi Enter/Tab, Camera trực tiếp vẫn tự nhận mã. Quét tem của thiết bị khác để tăng số lượng. Tem sai, Serial trùng trong giỏ, hết hàng hoặc vượt tồn bị từ chối. Nếu đã thêm thủ công và còn ô Serial trống, tem ghép điền ô trống trước.
4. Serial chỉ lưu tạm trên giỏ; khi thanh toán thành công mới lưu vào đơn hàng và hóa đơn. Hủy giỏ không ghi Serial vào SQL Server. Không đăng ký Serial trước khi bán và không thay đổi cấu trúc CSDL.
5. Tem mẫu: mở [Bảng 150 tem QR ghép cho 50 sản phẩm](database/Ma_vach/Bang_Ma_Quet_GreenHome.html) bằng trình duyệt (có thể tải file về và mở offline). QR hoặc Barcode Code 128 đều có thể mang chuỗi tem ghép nếu đầu đọc hỗ trợ; ưu tiên QR cho camera. Các tem mẫu chỉ dùng demo, không xác minh được tem dán nhầm lên thiết bị thật.

Xem thêm [Hướng dẫn sử dụng](HUONG_DAN_SU_DUNG.md) và nhấn `F1` trong ứng dụng.

---

## 4. Thiết lập Cơ sở dữ liệu (1 bước duy nhất)

### Bước 1 — Chạy script SQL hợp nhất
Mở file duy nhất [`database/QuanLyBanHang_GreenHome.sql`](database/QuanLyBanHang_GreenHome.sql) trong **SQL Server Management Studio (SSMS)** và nhấn **Execute (`F5`)**.

Script **100% idempotent** (chạy từ máy trắng hay chạy lại trên CSDL sẵn có đều an toàn, không xóa dữ liệu cũ), tự động thực hiện:
- Tạo CSDL `QuanLyBanHang`, tắt `AUTO_CLOSE` / `AUTO_SHRINK` và bật `READ_COMMITTED_SNAPSHOT ON`.
- Tạo đủ **17 bảng**, **3 SEQUENCE** (`Seq_GH_KH`, `Seq_GH_DH`, `Seq_GH_HD`), toàn bộ khóa ngoại, ràng buộc `CHECK` (bao gồm `VL00000000`) và **10 chỉ mục hiệu năng** `IX_GH_*`.
- Nạp sẵn bộ dữ liệu đầy đủ 17 bảng: **50 sản phẩm**, **14 thương hiệu**, **10 nhân viên/tài khoản**, **25 khách hàng**, **12 khuyến mãi** (đủ 4 trạng thái), **70 liên kết SP–KM**, **36 phân công ca**, **18 lịch sử sản phẩm**, **39 đơn hàng**, **36 hóa đơn** (trải 30 ngày) và **6 phiếu đổi trả** (đủ 3 trạng thái duyệt).

### Bước 2 — Tạo file cấu hình kết nối cục bộ
1. Sao chép [`config/db.properties.example`](config/db.properties.example) thành `config/db.properties`.
2. Điền thông tin SQL Server trên máy của bạn (`url`, `user`, `password`).
3. File `config/db.properties` đã được chặn bởi `.gitignore` — **tuyệt đối không commit lên GitHub**.

### Tài khoản demo đăng nhập sẵn
| Vai trò | Tên đăng nhập | Mật khẩu | Ghi chú |
| :--- | :--- | :--- | :--- |
| Quản lý (`QUAN_LY`) | `quanly` / `quanly02` | `Greenhome@123` | Truy cập toàn bộ 11 màn hình & duyệt đổi trả |
| Nhân viên bán hàng (`NHAN_VIEN_BAN_HANG`) | `nv0001` | `Greenhome@123` | Bán hàng, hóa đơn, khách hàng, lập phiếu đổi trả |
| Nhân viên bán hàng (`NHAN_VIEN_BAN_HANG`) | `nv0002` .. `nv0007` | `123456` | Các tài khoản nhân viên đang hoạt động |
| Nhân viên đã nghỉ *(bị khóa)* | `nv0008` | `123456` | Dùng để kiểm thử chặn đăng nhập tài khoản bị khóa |

---

## 5. Biên dịch, Chạy ứng dụng & Kiểm thử (JDK 17)

> Mở **PowerShell** tại thư mục gốc dự án (nếu dùng Eclipse: `File → Import → Existing Projects into Workspace`, chọn JDK 17 rồi Run `ui.LoginFrame`).

### Biên dịch toàn bộ `90` file nguồn
```powershell
New-Item -ItemType Directory -Force bin, bin\reports | Out-Null
Copy-Item resources\reports\*.jrxml bin\reports\ -Force
$files = Get-ChildItem -Recurse -File src -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -encoding UTF-8 -cp "lib\*" -d bin $files
```

### Chạy ứng dụng (màn hình Đăng nhập)
```powershell
java "-Dfile.encoding=UTF-8" -cp "bin;lib\*" ui.LoginFrame
```

### Chạy các bộ kiểm thử tự động (không cần SQL Server)
```powershell
java "-Dfile.encoding=UTF-8" -cp "bin;lib\*" test.GreenHomeTestRunner
java "-Dfile.encoding=UTF-8" -cp "bin;lib\*" test.KhuyenMaiTestRunner
java "-Dfile.encoding=UTF-8" -cp "bin;lib\*" test.QuetMotLanTest
java "-Dfile.encoding=UTF-8" -cp "bin;lib\*" test.QuetTemSerialTest
java "-Dfile.encoding=UTF-8" -cp "bin;lib\*" test.DoiTraMultiSelectTest
```

---

## 6. Bảng hướng dẫn sử dụng GitHub cho thành viên nhóm

### Quy ước nhánh của nhóm
| Nhánh | Mục đích | Ai được đẩy trực tiếp? |
| :--- | :--- | :--- |
| `main` | Phiên bản ổn định cuối cùng dùng để nộp & bảo vệ đồ án | Chỉ gộp từ `develop` sau khi kiểm thử xong |
| `develop` | Nhánh tích hợp chung toàn bộ dự án của cả nhóm | Gộp qua Pull Request từ các nhánh `feature/*` |
| `feature/C.Tai` | Nhánh mẫu phân hệ **Khuyến mãi** (và nhánh cá nhân của từng thành viên: `feature/Khoa`, `feature/Quy`, `feature/T.Tai`) | Thành viên phụ trách tự commit & push hằng ngày |

### Bảng thao tác Git & GitHub từng bước cho thành viên

| Bước | Tình huống / Công việc | Lệnh Git hoặc Thao tác trên GitHub | Lưu ý bắt buộc |
| :-: | :--- | :--- | :--- |
| **1** | **Cài đặt tên & email Git (chỉ làm 1 lần đầu tiên trên máy)** | `git config --global user.name "TenGitHubCuaBan"`<br>`git config --global user.email "email-github@gmail.com"` | Email phải **khớp email tài khoản GitHub** để GitHub tính đúng biểu đồ đóng góp & tên tác giả commit. |
| **2** | **Tải dự án về máy lần đầu** | `git clone https://github.com/chikg45/Application_Dev_GreenHome.git`<br>`cd Application_Dev_GreenHome` | Không tải bằng nút *Download ZIP* nếu muốn đẩy code lên GitHub (file ZIP không có thư mục `.git`). |
| **3** | **Cập nhật code mới nhất từ `develop` trước khi code** | `git checkout develop`<br>`git pull origin develop` | Luôn thực hiện bước này **trước mỗi buổi code** để tránh xung đột (conflict) về sau. |
| **4** | **Tạo hoặc chuyển sang nhánh cá nhân** | Tạo mới: `git checkout -b feature/<TenBan>`<br>Đã có sẵn: `git checkout feature/<TenBan>` | Mỗi thành viên làm trên nhánh `feature/<TenBan>` riêng; không sửa chung trực tiếp trên `main`. |
| **5** | **Đồng bộ thay đổi mới của `develop` vào nhánh cá nhân** | `git checkout feature/<TenBan>`<br>`git merge develop` | Nếu báo conflict, mở file có dấu `<<<<<<<` để chọn giữ đúng phần cần thiết rồi `git add` và `git commit`. |
| **6** | **Kiểm tra thay đổi trước khi lưu commit** | `git status`<br>`git diff --stat` | Đảm bảo **KHÔNG** thấy `bin/`, `*.class`, `config/db.properties` hay file `.zip/.rar` trong danh sách thay đổi. |
| **7** | **Đưa file đã sửa vào vùng chờ & tạo Commit** | `git add src/...` *(chỉ add file thuộc phần mình sửa)*<br>`git commit -m "Mô tả ngắn gọn, rõ việc đã làm"` | Viết commit tiếng Việt tự nhiên, rõ ràng (VD: `Sửa lỗi lọc sản phẩm theo thương hiệu trong khuyến mãi`); chia nhỏ theo từng chức năng, tránh gộp 1 cục lớn. |
| **8** | **Đẩy code lên GitHub** | Lần đầu đẩy nhánh mới: `git push -u origin feature/<TenBan>`<br>Các lần sau: `git push` | Nếu Windows bật hộp thoại **Git Credential Manager**, đăng nhập tài khoản GitHub của bạn trên trình duyệt. |
| **9** | **Mở Pull Request (PR) gộp vào `develop`** | Vào GitHub → tab **Pull requests** → **New pull request** → chọn `base: develop` ← `compare: feature/<TenBan>` → điền checklist theo mẫu → **Create pull request** | Chụp ảnh kết quả chạy các bộ kiểm thử liên quan, gồm `QuetMotLanTest` khi sửa Bán hàng, dán vào mô tả PR để nhóm review nhanh. |
| **10** | **Review chéo & Gộp PR (Merge)** | Thành viên khác đọc mục **Files changed** → để lại nhận xét / bấm **Approve** → bấm **Merge pull request** → **Confirm merge** | - **Open (xanh):** đang chờ duyệt/chỉnh sửa.<br>- **Merged (tím):** code đã vào `develop`.<br>- **Closed (đỏ):** đã đóng/hủy, code chưa vào `develop`. |
| **11** | **Hoàn tác nhanh nếu lỡ sửa hỏng 1 file chưa commit** | `git checkout -- <duong-dan-file>` | Chỉ hoàn tác file chưa commit; không dùng `git push --force` lên `develop` hoặc `main`. |
| **12** | **Gỡ file rác nếu trước đó lỡ track `bin/` hoặc `db.properties`** | `git rm -r --cached bin config/db.properties`<br>`git commit -m "Gỡ thư mục bin và cấu hình cục bộ khỏi Git"` | Lệnh `--cached` chỉ gỡ khỏi Git, **không xóa** file đang chạy trên máy bạn. |

### Checklist nhanh trước khi bấm tạo Pull Request
- [ ] Mã nguồn tuân thủ đúng **3 tầng**: `ui` không gọi `dao`/`java.sql`, `bus` không chứa SQL/Swing.
- [ ] Biên dịch sạch bằng JDK 17 (`0` lỗi) và chạy các bộ kiểm thử liên quan, gồm `test.QuetMotLanTest` khi sửa Bán hàng.
- [ ] Không commit `bin/`, `*.class`, `config/db.properties`, `.settings/`, `.idea/`, `*.zip`.
- [ ] Chỉ chỉnh sửa các file trong phạm vi phân hệ phụ trách (nếu cần sửa file lõi dùng chung như `ConnectDB`, `UiTheme`, `MainFrame`, trao đổi trước với nhóm).

---

## 7. Phím tắt thao tác nhanh trong ứng dụng

| Phím tắt | Tác dụng |
| :--- | :--- |
| `F1` | Mở hộp thoại **Hướng dẫn & Phím tắt** theo đúng màn hình đang đứng |
| `Ctrl + 1` .. `Ctrl + 9` | Chuyển nhanh giữa các màn hình nghiệp vụ trên thanh Sidebar |
| `Ctrl + N` | Thêm mới bản ghi (Sản phẩm / Khách hàng / Khuyến mãi / Nhân viên / Ca làm / Đơn mới) |
| `Ctrl + F` | Đưa con trỏ nhanh vào ô tìm kiếm |
| `F5` | Tải lại / làm mới dữ liệu từ SQL Server |
| `Ctrl + S` hoặc `F9` | Lưu biểu mẫu hoặc xác nhận thanh toán tại quầy |
| `Delete` | Xóa mục đang chọn *(khi không nhập liệu trong ô văn bản)* |
