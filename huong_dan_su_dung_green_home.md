# HƯỚNG DẪN CÀI ĐẶT VÀ SỬ DỤNG PHẦN MỀM GREEN HOME

## 1. Yêu cầu môi trường

Để chạy ứng dụng trên máy tính, cần chuẩn bị sẵn:

* **Java (JDK):** Phiên bản 17 trở lên.

* **Hệ quản trị CSDL:** SQL Server (khuyến nghị bản 2019 hoặc 2022).

* **IDE (nếu mở mã nguồn):** Eclipse IDE hoặc IntelliJ IDEA.

## 2. Thiết lập Cơ sở dữ liệu

1. Mở **SQL Server Management Studio (SSMS)** và đăng nhập vào server.

2. Mở tệp kịch bản `database/QuanLyBanHang_GreenHome.sql` có sẵn trong thư mục dự án.

3. Nhấn **Execute (F5)** để hệ thống tự động tạo cơ sở dữ liệu `QuanLyBanHang_GreenHome`, các bảng dữ liệu, ràng buộc và dữ liệu mẫu phục vụ kiểm thử.

## 3. Cấu hình kết nối và chạy ứng dụng

### Cách 1: Chạy trực tiếp bằng tệp đóng gói (`.jar`)

1. Mở thư mục `FileDongGoi`, kiểm tra tệp cấu hình `config/db.properties`.

2. Điền thông tin kết nối SQL Server của máy hiện tại vào tệp (nếu chưa có, có thể sao chép từ `db.properties.example` và đổi tên thành `db.properties`):

   ```
   db.url=jdbc:sqlserver://localhost:1433;databaseName=QuanLyBanHang_GreenHome;encrypt=true;trustServerCertificate=true
   db.user=sa
   db.password=123456
   
   ```

3. Nhấn đúp chuột vào tệp **`GreenHome.jar`** để khởi động phần mềm (lưu ý giữ nguyên thư mục thư viện đi kèm nằm cạnh tệp `.jar`).

### Cách 2: Mở và chạy từ mã nguồn trên Eclipse

1. Mở Eclipse, chọn **File** -> **Import...** -> **General** -> **Existing Projects into Workspace** -> chọn thư mục `SourceCode/GreenHome`.

2. Nếu dự án báo lỗi thư viện, chuột phải vào tên dự án chọn **Build Path** -> **Configure Build Path...** -> thẻ **Libraries**, trỏ lại toàn bộ các tệp `.jar` trong thư mục `lib/`.

3. Cập nhật thông tin tài khoản SQL Server trong `config/db.properties` giống như Cách 1.

4. Tìm lớp `ui/LoginFrame.java`, chuột phải chọn **Run As** -> **Java Application**.

## 4. Tài khoản đăng nhập mẫu

Hệ thống phân quyền theo 2 vai trò chính với tài khoản mặc định như sau:

| Vai trò | Tên đăng nhập | Mật khẩu | Phạm vi chức năng | 
| ----- | ----- | ----- | ----- | 
| **Quản lý** | `quanly` | Greenhome@123 | Toàn quyền: Quản lý sản phẩm, thương hiệu, khuyến mãi, nhân viên, phân công ca và xem thống kê doanh thu. | 
| **Nhân viên bán hàng** | `nv0002` | `123456` | Bán hàng tại quầy, tra cứu khách hàng, xem lịch làm việc cá nhân và tiếp nhận yêu cầu đổi/trả hàng. | 

## 5. Hướng dẫn thao tác các nghiệp vụ chính

### 5.1. Bán hàng và Thanh toán tại quầy

1. Vào mục **Bán hàng**, chọn sản phẩm cần mua bằng cách tìm kiếm trên danh sách hoặc bấm nút **Quét mã** (hỗ trợ nhập mã sản phẩm hoặc quét tem ghép `MA_SP|SERIAL` qua camera).

2. Nhập số điện thoại khách hàng để tích điểm hoặc quy đổi điểm thưởng (nếu khách không cung cấp thông tin, hệ thống tự động áp dụng hồ sơ **Khách vãng lai**).

3. Kiểm tra chương trình khuyến mãi tự động áp dụng (hoặc nhập mã khuyến mãi nếu có).

4. Sang bước **Thanh toán**, chọn hình thức **Tiền mặt** (nhập tiền khách đưa để tính tiền thối) hoặc **Chuyển khoản** (hệ thống tự tạo mã VietQR theo đúng số tiền đơn hàng), sau đó bấm **Xác nhận thanh toán** và in hóa đơn.

### 5.2. Tiếp nhận và duyệt Đổi/Trả hàng

1. Tại màn hình **Đổi/Trả hàng**, nhập mã hóa đơn gốc hoặc số điện thoại khách hàng để tra cứu giao dịch trong vòng 7 ngày kể từ ngày mua.

2. Chọn đúng sản phẩm và số Serial/IMEI thiết bị khách mang tới, chọn tình trạng máy và hình thức xử lý (**Đổi sản phẩm mới** hoặc **Hoàn tiền**).

3. Lưu phiếu yêu cầu ở trạng thái **Chờ duyệt**. Tài khoản **Quản lý** kiểm tra thực tế thiết bị và bấm **Duyệt phiếu** để hệ thống tự động cập nhật lại tồn kho và điểm tích lũy.

### 5.3. Quản lý Sản phẩm & Thương hiệu (Dành cho Quản lý)

* **Thêm/Sửa sản phẩm:** Vào mục **Sản phẩm**, bấm **Thêm mới** (mã sản phẩm dạng `SPxxxx` được gợi ý tự động theo số kế tiếp). Nhập đầy đủ giá niêm yết, số lượng tồn kho và số lượng hàng lỗi vỏ hộp (nếu có).

* **Nhập hàng loạt từ Excel:** Bấm **Import Excel**, chọn tệp `.xlsx` đúng theo biểu mẫu trong thư mục `database/excel_templates/` để thêm sản phẩm mới hoặc cộng dồn tồn kho.

* **Hoàn tác nhanh:** Nhấn tổ hợp phím **`Ctrl + Z`** trên màn hình danh mục nếu vừa thao tác chỉnh sửa nhầm.

### 5.4. Phân công ca làm việc (Dành cho Quản lý)

* Vào mục **Lịch làm việc**, chọn tuần cần xếp lịch.

* Nhấn dấu **`+`** trực tiếp tại ô ngày/ca tương ứng (Ca sáng hoặc Ca tối) để gán nhân viên. Hệ thống tự động chặn xếp trùng ca cho cùng một nhân viên và giới hạn tối đa **4 nhân viên/ca**.

## 6. Phím tắt hỗ trợ thao tác nhanh

* **`F1`:** Mở bảng hướng dẫn sử dụng nhanh ngay trên ứng dụng.

* **`Ctrl + Z`:** Hoàn tác thao tác vừa thực hiện ở các màn hình quản lý danh mục.

* **`Enter`:** Xác nhận nhanh tại các ô tìm kiếm và quét mã sản phẩm.