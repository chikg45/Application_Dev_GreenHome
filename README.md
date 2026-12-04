<div align="center">

# GREEN HOME — Hệ thống Quản lý Bán hàng Siêu thị Điện máy

**Điện máy cho mọi nhà · Kiến trúc 3 tầng chuẩn OOP (`UI → BUS → DAO`)**

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![UI](https://img.shields.io/badge/UI-Java%20Swing%20(Light%20Mode)-10B981?style=flat-square)
![Database](https://img.shields.io/badge/SQL%20Server-QuanLyBanHang%20(17%20b%E1%BA%A3ng)-CC2927?style=flat-square&logo=microsoftsqlserver&logoColor=white)
![Reports](https://img.shields.io/badge/Reports-JasperReports%206.21.3-2563EB?style=flat-square)
![Tests](https://img.shields.io/badge/Automated%20Tests-62%2F62%20PASS-16A34A?style=flat-square)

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
| **Ngôn ngữ & Giao diện** | Java 17 (`JavaSE-17`), Java Swing (`Studio Light Mode`) | Giao diện desktop mượt, chuẩn màu `UiTheme` / `LightTheme`, hỗ trợ phím tắt toàn cục & hoàn tác `Ctrl + Z` |
| **Cơ sở dữ liệu** | Microsoft SQL Server (`QuanLyBanHang`), `mssql-jdbc-13.2.0.jre11.jar` | 17 bảng chuẩn 3NF, 3 `SEQUENCE`, 10 chỉ mục `IX_GH_*`, `READ_COMMITTED_SNAPSHOT ON` |
| **In ấn & Báo cáo** | JasperReports `6.21.3` + 5 thư viện phụ thuộc trong `lib/` | Xuất & xem trước PDF cho `HoaDon.jrxml` và `PhieuDoiTra.jrxml` |
| **Thanh toán & Quét mã** | Tiền mặt, **VietQR** (Timo `963388`) & Quét mã LAN (`DichVuQuetMaDienThoai`) | Tạo mã QR `compact2` tự điền số tiền và ghép nối camera điện thoại qua mạng nội bộ |
| **Nhập / Xuất Excel** | `util.ExcelXlsx` (đọc/ghi `.xlsx` thuần Java) | Tải mẫu Excel, nhập sản phẩm mới & cộng tồn kho hàng loạt không cần thư viện ngoài |
| **Bảo mật** | `util.MatKhau` (PBKDF2-HMAC-SHA256 & tương thích SHA-256) | Băm mật khẩu an toàn, không lưu plain-text, kiểm tra quyền Quản lý tại tầng BUS |
| **Kiểm thử tự động** | `test.GreenHomeTestRunner` (`62` test cases) | Kiểm thử Normal / Boundary / Abnormal cho Entity, Nghiệp vụ, Excel, VietQR, Jasper, Hoàn tác |

---

## 2. Kiến trúc 3 tầng & Cấu trúc mã nguồn

```mermaid
flowchart LR
    UI["Tầng Giao diện (src/ui, ui/theme)\n27 file — Chỉ gọi BUS"] --> BUS["Tầng Nghiệp vụ (src/bus, report)\n14 file — Validate, Phân quyền, Quy tắc"]
    BUS --> DAO["Tầng Dữ liệu (src/dao)\n13 file — PreparedStatement & Transaction"]
    DAO --> DB["ConnectDB (Singleton)\nSQL Server: QuanLyBanHang"]
    MODEL["Miền dữ liệu dùng chung\nentity (15) · dto (14) · enums (9) · util (7) · exception (1)"] -.-> UI
    MODEL -.-> BUS
    MODEL -.-> DAO
