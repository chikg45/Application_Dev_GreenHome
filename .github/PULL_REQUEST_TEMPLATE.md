## Mô tả thay đổi
- **Module phụ trách:** (Ví dụ: Khuyến mãi / Bán hàng / Đổi trả / Thống kê)
- **Tóm tắt công việc đã làm:**
  - ...

## Kiến trúc 3 lớp (UI -> BUS -> DAO)
- [ ] `ui/` không gọi trực tiếp `dao/` hoặc `java.sql.*`
- [ ] `bus/` chứa toàn bộ validate & nghiệp vụ, không chứa câu SQL
- [ ] `dao/` chỉ truy cập SQL Server qua `ConnectDB`, sử dụng `PreparedStatement` và khôi phục transaction đầy đủ
- [ ] Không commit `bin/`, `*.class`, hoặc `config/db.properties` chứa mật khẩu cục bộ

## Kiểm thử trước khi merge vào `develop`
- [ ] Biên dịch sạch bằng JDK 17 (`javac` 0 lỗi)
- [ ] Chạy `test.GreenHomeTestRunner` đạt **59/59 PASS | 0 FAIL**
- [ ] Đã kiểm tra chạy ứng dụng với SQL Server (`QuanLyBanHang`)

## Bằng chứng (Ảnh chụp / Kết quả test)
- Dán kết quả chạy `GreenHomeTestRunner` hoặc ảnh màn hình chức năng vừa sửa tại đây.
