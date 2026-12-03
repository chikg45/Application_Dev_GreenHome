# Green Home — Phân hệ Quản lý Khuyến mãi (`UC006`) · Nhánh mẫu `feature/C.Tai`

> **Thành viên phụ trách:** Nguyễn Chí Tài (`24688761`) — Nhóm 08, Khoa CNTT, ĐH Công nghiệp TP.HCM (IUH).  
> **Mục tiêu nhánh:** Đóng gói sạch sẽ, chuẩn **OOP & kiến trúc 3 tầng (`UI → BUS → DAO`)** cho phân hệ **Quản lý Khuyến mãi (`UC006`)** để làm **nhánh mẫu tham khảo** cho các thành viên khác trong nhóm.

---

## 1. Nguyên tắc chuẩn mẫu áp dụng trên nhánh

- **Phân tầng tuyệt đối (`0` vi phạm):**
  - `ui.*` chỉ gọi `bus.*` và `entity.*`/`enums.*` — **tuyệt đối không** import `dao.*` hay `java.sql.*`.
  - `bus.*` chứa toàn bộ nghiệp vụ, kiểm tra dữ liệu và phân quyền Quản lý — **tuyệt đối không** import `javax.swing.*` hay `java.sql.*`.
  - `dao.*` làm việc với SQL Server qua `connectDB.ConnectDB`, dùng `PreparedStatement`, `try-with-resources` và Transaction tường minh (`commit`/`rollback`).
- **Bảo mật & sạch sẽ trên Git:**
  - Có `.gitignore` chuẩn Java — **không** đẩy `bin/`, `*.class`, `*.zip`, `*.rar` và **không** đẩy mật khẩu CSDL thật (chỉ đẩy `config/db.properties.example`).
- **Tài liệu & Kiểm thử đi kèm:**
  - Kèm sẵn sơ đồ Sequence & Activity PlantUML (`docs/`) và bộ **10 ca kiểm thử tự động** (`test.KhuyenMaiTestRunner`) chạy không cần SQL Server.

---

## 2. Cấu trúc thư mục

```text
feature/C.Tai
├── .gitignore
├── README.md
├── config/
│   └── db.properties.example          # Mẫu cấu hình kết nối SQL Server
├── database/
│   └── QuanLyBanHang_GreenHome.sql    # File SQL hợp nhất duy nhất (17 bảng, ràng buộc, 10 index, 50 SP & 12 KM)
├── docs/
│   ├── sequence_UC006_QuanLyKhuyenMai.puml
│   └── activity_UC006_QuanLyKhuyenMai.puml
├── lib/
│   └── mssql-jdbc-13.2.0.jre11.jar    # JDBC Driver SQL Server
└── src/
    ├── connectDB/ConnectDB.java       # Kết nối SQL Server Singleton + LOCK_TIMEOUT
    ├── entity/                        # Thực thể OOP chính: KhuyenMai, SanPhamKhuyenMai (+ phụ thuộc tối thiểu)
    ├── enums/                         # LoaiGiam, DanhMucSP, TinhTrangSP, VaiTro
    ├── exception/LoiDuLieu.java       # Ngoại lệ bao bọc lỗi tầng dữ liệu
    ├── dao/                           # KhuyenMaiDAO (+ DAO tra cứu tối thiểu)
    ├── bus/KhuyenMaiBUS.java          # Toàn bộ nghiệp vụ & phân quyền UC006
    ├── ui/
    │   ├── KhuyenMaiPanel.java        # Màn hình chính (4 KPI, tìm kiếm, lọc phạm vi/trạng thái)
    │   ├── KhuyenMaiFormDialog.java   # Form Thêm / Sửa KM chung & KM riêng (maCode)
    │   ├── BoChonSanPhamKMPanel.java  # Bộ lọc tiêu chí chọn nhanh SP áp dụng KM
    │   ├── KhuyenMaiDemoApp.java      # Điểm chạy demo độc lập 2 vai trò (Quản lý / NV bán hàng)
    │   └── theme/                     # Bộ giao diện Studio Light Mode (UiTheme, LightTheme)
    ├── util/                          # HoTroPhimTat, PhienDangNhap
    └── test/KhuyenMaiTestRunner.java  # Bộ 10 ca kiểm thử tự động (Normal/Boundary/Abnormal)
```

---

## 3. Nghiệp vụ cốt lõi đã hiện thực (`UC006` · `KM-01..KM-05`)

| Tính năng | Chi tiết hiện thực |
|---|---|
| **Phân quyền 2 vai trò** | Quản lý đang hoạt động: full CRUD; Nhân viên bán hàng: chỉ xem danh sách & chi tiết. Mọi thao tác ghi trong `KhuyenMaiBUS` đều chặn `SecurityException` khi chưa đăng nhập hoặc không phải Quản lý. |
| **Tự sinh mã `KM`** | Tự động phát sinh mã chuẩn `KM + 8 chữ số` (`KM00000001`…) và hỗ trợ xem trước mã tiếp theo. |
| **2 hình thức giảm giá** | Giảm theo phần trăm (`PHAN_TRAM`: `0 < % <= 100`) hoặc giảm theo số tiền (`SO_TIEN > 0`). |
| **2 phạm vi áp dụng** | **Khuyến mãi chung** (tự động áp dụng) và **Khuyến mãi riêng** (bắt buộc mã `maCode` 3–30 ký tự IN HOA duy nhất). |
| **Điều kiện nâng cao** | Hỗ trợ `giaTriDonToiThieu >= 0` và cờ `chiKhachThanhVien` (chặn khách vãng lai dùng mã ưu đãi thành viên). |
| **Lọc sản phẩm áp dụng** | `BoChonSanPhamKMPanel` + `KhuyenMaiBUS.locTheoTieuChi()` lọc nhanh theo từ khóa, 7 danh mục, thương hiệu, khoảng giá và tồn khả dụng (tự loại SP `NgungBan`). |
| **Bảo toàn lịch sử hóa đơn** | Chặn xóa chương trình khuyến mãi đã từng được áp dụng trên `ChiTietHoaDon` (`daDuocSuDung`). |
| **4 trạng thái thời gian thực** | Tự động hiển thị: *Sắp diễn ra*, *Đang diễn ra*, *Sắp kết thúc* (còn ≤ 3 ngày), *Đã kết thúc*. |

---

## 4. Hướng dẫn biên dịch, chạy test & chạy demo nhanh (JDK 17+)

### Bước 1 — Cấu hình kết nối SQL Server (chỉ cần khi chạy Demo UI)
```bash
cp config/db.properties.example config/db.properties
# Mở config/db.properties và điền user / password SQL Server cục bộ
```

### Bước 2 — Biên dịch toàn bộ nhánh
```powershell
mkdir bin -Force
$files = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib/*" -d bin $files
```

### Bước 3 — Chạy kiểm thử tự động (không cần SQL Server)
```powershell
java "-Dfile.encoding=UTF-8" -cp "bin;lib/*" test.KhuyenMaiTestRunner
# Kết quả kỳ vọng: TONG KET: 10/10 PASS | 0 FAIL
```

### Bước 4 — Chạy giao diện Demo phân hệ Khuyến mãi (cần SQL Server đã chạy `database/QuanLyBanHang_GreenHome.sql`)
```powershell
java "-Dfile.encoding=UTF-8" -cp "bin;lib/*" ui.KhuyenMaiDemoApp
```

---

## 5. Quy ước Git mẫu dành cho các thành viên nhóm 08

- **Tên nhánh:** `feature/<TenThanhVien>` (VD: `feature/C.Tai`, `feature/Khoa`, `feature/Quy`, `feature/T.Tai`).
- **Quy ước Commit Message (Conventional Commits):**
  - `feat(khuyen-mai): thêm khuyến mãi riêng maCode và bộ lọc sản phẩm theo tiêu chí`
  - `fix(khuyen-mai): chặn thao tác ghi khi chưa đăng nhập trong KhuyenMaiBUS`
  - `refactor(khuyen-mai): chuẩn hóa kiến trúc 3 tầng UI -> BUS -> DAO`
  - `docs(khuyen-mai): cập nhật README mẫu và sơ đồ Sequence/Activity UC006`
- **Không commit** thư mục `bin/`, file `.class`, file `.zip`/`.rar`, hay mật khẩu CSDL trong `config/db.properties`.
