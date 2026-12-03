-- =========================================================================
-- DU LIEU KHOI TAO CHUAN CHO CSDL QuanLyBanHang (SIEU THI DIEN MAY GREEN HOME)
-- Chay script nay SAU KHI da chay database/SQLQuery27.sql
-- Khop 100% moi CHECK CONSTRAINT, PK, FK, UNIQUE cua SQLQuery27.sql
--
-- TAI KHOAN DEMO DANG NHAP:
--   1. Quan ly:            quanly  / Greenhome@123
--   2. Nhan vien ban hang: nv0001  / Greenhome@123
--   3. Nhan vien ban hang: nv0002  / 123456
-- =========================================================================

USE [QuanLyBanHang]
GO

-- 1. 7 Danh muc san pham co dinh (CK_DM_Dung7Nhom)
IF NOT EXISTS (SELECT 1 FROM dbo.DanhMuc WHERE maDM = 'DM001')
INSERT INTO dbo.DanhMuc (maDM, tenDM) VALUES
('DM001', N'Điện thoại'),
('DM002', N'Laptop'),
('DM003', N'Tivi'),
('DM004', N'Tủ lạnh'),
('DM005', N'Máy giặt'),
('DM006', N'Máy lạnh'),
('DM007', N'Phụ kiện điện tử');
GO

-- 2. 3 Ca lam viec co dinh (CK_Ca_ThoiGian)
IF NOT EXISTS (SELECT 1 FROM dbo.CaLamViec WHERE maCa = 'CA001')
INSERT INTO dbo.CaLamViec (maCa, tenCa, gioBatDau, gioKetThuc) VALUES
('CA001', N'Ca sáng',  '08:00:00', '14:00:00'),
('CA002', N'Ca chiều', '14:00:00', '18:00:00'),
('CA003', N'Ca tối',   '18:00:00', '22:00:00');
GO

-- 3. Thuong hieu (TH + 3 chu so)
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH001')
INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES
('TH001', N'Apple',     N'Thiết bị di động và máy tính cao cấp'),
('TH002', N'Samsung',   N'Điện thoại, Tivi và gia dụng thông minh'),
('TH003', N'Dell',      N'Máy tính xách tay văn phòng và đồ họa'),
('TH004', N'LG',        N'Điện máy, máy giặt, tủ lạnh và điều hòa'),
('TH005', N'Panasonic', N'Tủ lạnh, máy lạnh tiết kiệm điện Inverter'),
('TH006', N'Sony',      N'Thiết bị âm thanh, tai nghe và giải trí');
GO

-- 4. Nhan vien (NV + 4 chu so)
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0001')
INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES
('NV0001', N'Trần Minh Quân', '0901110009', '079095000009', '1995-05-15', '2023-01-01', N'Gò Vấp, TP. Hồ Chí Minh', 1),
('NV0002', N'Nguyễn Văn An',  '0901110001', '079098000001', '1998-08-20', '2024-02-01', N'Bình Thạnh, TP. Hồ Chí Minh', 1),
('NV0003', N'Trần Thị Linh',  '0901110002', '079099000002', '1999-11-10', '2024-04-10', N'Quận 12, TP. Hồ Chí Minh', 1);
GO

-- 5. Tai khoan (TK + 4 chu so; matKhau da bam SHA-256)
-- Greenhome@123 => SHA256$ffce50346a3fe40fc7c5767f65e0433af387b247ab1971d33fdc91fb9ccf3da2
-- 123456        => SHA256$8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0001')
INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES
('TK0001', 'quanly', 'SHA256$ffce50346a3fe40fc7c5767f65e0433af387b247ab1971d33fdc91fb9ccf3da2', 'QUAN_LY', 'NV0001', 1),
('TK0002', 'nv0001', 'SHA256$ffce50346a3fe40fc7c5767f65e0433af387b247ab1971d33fdc91fb9ccf3da2', 'NHAN_VIEN_BAN_HANG', 'NV0002', 1),
('TK0003', 'nv0002', 'SHA256$8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'NHAN_VIEN_BAN_HANG', 'NV0003', 1);
GO

-- 6. Khach hang (KH + 8 chu so, bao gom Khach vang lai SDT 0000000000)
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000001')
INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES
('KH00000001', N'Vãng lai',       '0000000000', N'', 0),
('KH00000002', N'Nguyễn Văn Bình', '0901234567', N'Gò Vấp, TP. Hồ Chí Minh', 120),
('KH00000003', N'Trần Thị Mai',   '0932345678', N'Quận 3, TP. Hồ Chí Minh', 250),
('KH00000004', N'Lê Hoàng Nam',   '0383456789', N'Thủ Đức, TP. Hồ Chí Minh', 70);
GO

-- 7. San pham mau (7 danh muc)
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0001')
INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu, hinhAnh) VALUES
('SP0001', N'iPhone 15 128GB',          'DM001', 'TH001', N'6.1 inch OLED, A16 Bionic, 128GB', 18990000, 'A3090',    N'Cái', N'Chính hãng VN/A bảo hành 12 tháng', 'DANG_KINH_DOANH', 10, 0, 3, NULL),
('SP0002', N'Dell Inspiron 15 3520',    'DM002', 'TH003', N'Core i5-1235U, RAM 16GB, SSD 512GB', 15990000, 'I5-3520', N'Cái', N'Laptop văn phòng màn hình 120Hz',   'DANG_KINH_DOANH', 8,  0, 2, NULL),
('SP0003', N'Samsung Crystal UHD 55"',  'DM003', 'TH002', N'55 inch 4K UHD, HDR10+, Tizen OS', 12900000, 'UA55DU8000', N'Cái', N'Smart Tivi 4K viền siêu mỏng',    'DANG_KINH_DOANH', 6,  0, 2, NULL),
('SP0004', N'Tủ lạnh Panasonic 322L',   'DM004', 'TH005', N'Inverter 322 lít, ngăn đông mềm',  11500000, 'NR-BC361', N'Cái', N'Tiết kiệm điện Econavi',           'DANG_KINH_DOANH', 5,  0, 2, NULL),
('SP0005', N'Máy giặt LG Inverter 9kg', 'DM005', 'TH004', N'Cửa trước 9kg, AI DD, giặt hơi nước', 9490000, 'FV1409S4W', N'Cái', N'Động cơ truyền động trực tiếp',   'DANG_KINH_DOANH', 7,  0, 2, NULL),
('SP0006', N'Máy lạnh Panasonic 1.5HP', 'DM006', 'TH005', N'1.5 HP Inverter, lọc khí Nanoe-X', 12490000, 'CU/CS-PU12', N'Bộ',  N'Làm lạnh nhanh iAuto-X',          'DANG_KINH_DOANH', 4,  0, 2, NULL),
('SP0007', N'Tai nghe Sony WH-CH520',   'DM007', 'TH006', N'Bluetooth 5.2, pin 50 giờ, USB-C',  1250000, 'WH-CH520', N'Cái', N'Tai nghe không dây siêu nhẹ',      'DANG_KINH_DOANH', 20, 0, 5, NULL);
GO

-- 8. Khuyen mai mau (KM + 8 chu so: gom KM chung va KM rieng co dieu kien)
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000001')
INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES
('KM00000001', N'Ưu đãi điện máy 5%',   5.00,  DATEADD(DAY, -15, SYSDATETIME()), DATEADD(DAY, 60, SYSDATETIME()), N'Giảm 5% cho điện thoại và tủ lạnh', 'PHAN_TRAM', 0, 0, NULL, 0, 0),
('KM00000002', N'Giảm trực tiếp 1 triệu', 0.00, DATEADD(DAY, -10, SYSDATETIME()), DATEADD(DAY, 45, SYSDATETIME()), N'Giảm thẳng 1.000.000đ cho Tivi 4K', 'SO_TIEN', 1000000, 0, NULL, 0, 0),
('KM00000003', N'Tri ân khách VIP 12%', 12.00, DATEADD(DAY, -5, SYSDATETIME()),  DATEADD(DAY, 60, SYSDATETIME()), N'Khuyến mãi riêng cho khách thành viên có mã VIP2026, đơn từ 10 triệu', 'PHAN_TRAM', 0, 1, 'VIP2026', 10000000, 1);
GO

IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0001' AND maKM = 'KM00000001')
INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES
('SP0001', 'KM00000001'),
('SP0004', 'KM00000001'),
('SP0003', 'KM00000002'),
('SP0001', 'KM00000003'),
('SP0002', 'KM00000003');
GO

-- 9. Phan cong ca mau cho hom nay va ngay mai
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0001')
INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES
('PC0001', CAST(GETDATE() AS DATE), 'NV0002', 'CA001', 'DA_PHAN_CONG'),
('PC0002', CAST(GETDATE() AS DATE), 'NV0003', 'CA002', 'DA_PHAN_CONG'),
('PC0003', DATEADD(DAY, 1, CAST(GETDATE() AS DATE)), 'NV0002', 'CA003', 'DA_PHAN_CONG');
GO

PRINT N'Nạp dữ liệu khởi tạo Green Home thành công!';
GO
