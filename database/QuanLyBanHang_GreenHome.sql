-- ============================================================================
-- QUAN LY BAN HANG SIEU THI DIEN MAY GREEN HOME (UNIFIED ALL-IN-ONE SCRIPT)
-- File SQL duy nhat gom day du:
--   1. Tao CSDL QuanLyBanHang & cau hinh hieu nang (AUTO_CLOSE OFF, RCSI ON)
--   2. 3 SEQUENCE phat sinh ma tu dong (Seq_GH_KH, Seq_GH_DH, Seq_GH_HD)
--   3. 17 bang chuan 3NF + day du cot thanh toan & diemSuDung tren HoaDon
--   4. Day du PK, UNIQUE, Filtered Index, FK, CHECK CONSTRAINT (gom VL00000000)
--   5. 10 Nonclustered Index toi uu truy van Bao cao / Ban hang / Doi tra
--   6. Du lieu khoi tao & lam giau day du 17 bang (50 san pham, 14 thuong hieu,
--      10 nhan vien/tai khoan, 25 khach hang, 12 khuyen mai, 70 SP-KM,
--      36 phan cong ca, 18 lich su SP, 39 don hang, 36 hoa don, 6 phieu doi tra)
--   7. Tu dong dong bo 3 SEQUENCE len (MAX + 1) va cap nhat thong ke Optimizer
--
-- TAI KHOAN DEMO DANG NHAP:
--   - Quan ly (QUAN_LY):            quanly   / Greenhome@123  (NV0001)
--   - Quan ly (QUAN_LY):            quanly02 / Greenhome@123  (NV0004)
--   - Nhan vien (NHAN_VIEN_BAN_HANG): nv0001 / Greenhome@123  (NV0002)
--   - Nhan vien (NHAN_VIEN_BAN_HANG): nv0002 / 123456         (NV0003)
--   - Nhan vien (NHAN_VIEN_BAN_HANG): nv0003..nv0007 / 123456 (NV0005..NV0009)
--   - Tai khoan da khoa (test loc): nv0008   / 123456         (NV0010, nghi viec)
--
-- CACH CHAY:
--   Mo file nay trong SQL Server Management Studio (SSMS) va bam Execute (F5).
--   Script 100% IDEMPOTENT: chay tu DB trang hay chay lai tren DB dang co du lieu
--   deu an toan, KHONG xoa du lieu hoa don hien co.
-- ============================================================================

USE [master];
GO

SET NOCOUNT ON;
GO

-- ============================================================================
-- PHAN 1: TAO CO SO DU LIEU & TOI UU CAU HINH CHONG TREO / BLOCKING
-- ============================================================================
IF DB_ID(N'QuanLyBanHang') IS NULL
BEGIN
    CREATE DATABASE [QuanLyBanHang];
END
GO

IF EXISTS (SELECT 1 FROM sys.databases WHERE name = N'QuanLyBanHang' AND is_auto_close_on = 1)
    ALTER DATABASE [QuanLyBanHang] SET AUTO_CLOSE OFF WITH ROLLBACK IMMEDIATE;
GO

IF EXISTS (SELECT 1 FROM sys.databases WHERE name = N'QuanLyBanHang' AND is_auto_shrink_on = 1)
    ALTER DATABASE [QuanLyBanHang] SET AUTO_SHRINK OFF WITH ROLLBACK IMMEDIATE;
GO

IF EXISTS (SELECT 1 FROM sys.databases WHERE name = N'QuanLyBanHang' AND is_read_committed_snapshot_on = 0)
    ALTER DATABASE [QuanLyBanHang] SET READ_COMMITTED_SNAPSHOT ON WITH ROLLBACK IMMEDIATE;
GO

IF EXISTS (SELECT 1 FROM sys.databases WHERE name = N'QuanLyBanHang' AND recovery_model_desc <> N'SIMPLE')
    ALTER DATABASE [QuanLyBanHang] SET RECOVERY SIMPLE WITH NO_WAIT;
GO

IF EXISTS (SELECT 1 FROM sys.databases WHERE name = N'QuanLyBanHang' AND user_access_desc <> N'MULTI_USER')
    ALTER DATABASE [QuanLyBanHang] SET MULTI_USER WITH ROLLBACK IMMEDIATE;
GO

USE [QuanLyBanHang];
GO

SET NOCOUNT ON;
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_PADDING ON;
GO

-- ============================================================================
-- PHAN 2: 3 SEQUENCE PHAT SINH MA TU DONG (KH, DH, HD)
-- ============================================================================
IF OBJECT_ID(N'dbo.Seq_GH_KH', N'SO') IS NULL
    CREATE SEQUENCE [dbo].[Seq_GH_KH] AS [bigint] START WITH 26 INCREMENT BY 1 MINVALUE 1 MAXVALUE 99999999 CACHE;
GO

IF OBJECT_ID(N'dbo.Seq_GH_DH', N'SO') IS NULL
    CREATE SEQUENCE [dbo].[Seq_GH_DH] AS [bigint] START WITH 140 INCREMENT BY 1 MINVALUE 1 MAXVALUE 99999999 CACHE;
GO

IF OBJECT_ID(N'dbo.Seq_GH_HD', N'SO') IS NULL
    CREATE SEQUENCE [dbo].[Seq_GH_HD] AS [bigint] START WITH 137 INCREMENT BY 1 MINVALUE 1 MAXVALUE 99999999 CACHE;
GO

-- ============================================================================
-- PHAN 3: TAO 17 BANG CSDL CHUAN 3NF (BAO GOM DAY DU COT MIGRATION)
-- ============================================================================

-- 3.1 DanhMuc
IF OBJECT_ID(N'dbo.DanhMuc', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[DanhMuc](
        [maDM]  [varchar](20) NOT NULL,
        [tenDM] [nvarchar](100) NOT NULL,
        CONSTRAINT [PK_DanhMuc] PRIMARY KEY CLUSTERED ([maDM] ASC),
        CONSTRAINT [UQ_DanhMuc_tenDM] UNIQUE NONCLUSTERED ([tenDM] ASC)
    );
END
GO

-- 3.2 ThuongHieu
IF OBJECT_ID(N'dbo.ThuongHieu', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[ThuongHieu](
        [maTH]           [varchar](20) NOT NULL,
        [tenTH]          [nvarchar](100) NOT NULL,
        [moTaThuongHieu] [nvarchar](500) NULL,
        CONSTRAINT [PK_ThuongHieu] PRIMARY KEY CLUSTERED ([maTH] ASC),
        CONSTRAINT [UQ_ThuongHieu_tenTH] UNIQUE NONCLUSTERED ([tenTH] ASC)
    );
END
GO

-- 3.3 CaLamViec
IF OBJECT_ID(N'dbo.CaLamViec', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[CaLamViec](
        [maCa]       [varchar](20) NOT NULL,
        [tenCa]      [nvarchar](100) NOT NULL,
        [gioBatDau]  [time](7) NOT NULL,
        [gioKetThuc] [time](7) NOT NULL,
        CONSTRAINT [PK_CaLamViec] PRIMARY KEY CLUSTERED ([maCa] ASC),
        CONSTRAINT [UQ_CaLamViec_tenCa] UNIQUE NONCLUSTERED ([tenCa] ASC)
    );
END
GO

-- 3.4 NhanVien
IF OBJECT_ID(N'dbo.NhanVien', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[NhanVien](
        [maNV]        [varchar](20) NOT NULL,
        [hoTen]       [nvarchar](100) NOT NULL,
        [sdtNV]       [varchar](15) NOT NULL,
        [soCCCD]      [varchar](20) NOT NULL,
        [ngaySinh]    [date] NOT NULL,
        [ngayVaoLam]  [date] NOT NULL,
        [diaChi]      [nvarchar](255) NULL,
        [dangLamViec] [bit] NOT NULL CONSTRAINT [DF_NhanVien_dangLamViec] DEFAULT ((1)),
        CONSTRAINT [PK_NhanVien] PRIMARY KEY CLUSTERED ([maNV] ASC),
        CONSTRAINT [UQ_NhanVien_soCCCD] UNIQUE NONCLUSTERED ([soCCCD] ASC)
    );
END
GO

-- 3.5 TaiKhoan
IF OBJECT_ID(N'dbo.TaiKhoan', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[TaiKhoan](
        [maTK]         [varchar](20) NOT NULL,
        [tenDangNhap]  [varchar](100) NOT NULL,
        [matKhau]      [varchar](255) NOT NULL,
        [vaiTro]       [varchar](30) NOT NULL,
        [maNV]         [varchar](20) NOT NULL,
        [dangHoatDong] [bit] NOT NULL CONSTRAINT [DF_TaiKhoan_dangHoatDong] DEFAULT ((1)),
        CONSTRAINT [PK_TaiKhoan] PRIMARY KEY CLUSTERED ([maTK] ASC),
        CONSTRAINT [UQ_TaiKhoan_tenDangNhap] UNIQUE NONCLUSTERED ([tenDangNhap] ASC),
        CONSTRAINT [UQ_TaiKhoan_maNV] UNIQUE NONCLUSTERED ([maNV] ASC)
    );
END
GO

-- 3.6 PhanCongCa
IF OBJECT_ID(N'dbo.PhanCongCa', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[PhanCongCa](
        [maPhanCong] [varchar](20) NOT NULL,
        [ngayLam]    [date] NOT NULL,
        [maNV]       [varchar](20) NOT NULL,
        [maCa]       [varchar](20) NOT NULL,
        [trangThai]  [varchar](20) NOT NULL CONSTRAINT [DF_PhanCongCa_trangThai] DEFAULT ('DA_PHAN_CONG'),
        CONSTRAINT [PK_PhanCongCa] PRIMARY KEY CLUSTERED ([maPhanCong] ASC)
    );
END
GO

-- 3.7 KhachHang
IF OBJECT_ID(N'dbo.KhachHang', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[KhachHang](
        [maKH]        [varchar](20) NOT NULL,
        [tenKH]       [nvarchar](100) NOT NULL,
        [sdtKH]       [varchar](15) NOT NULL,
        [diaChi]      [nvarchar](255) NULL,
        [diemTichLuy] [int] NOT NULL CONSTRAINT [DF_KhachHang_diemTichLuy] DEFAULT ((0)),
        CONSTRAINT [PK_KhachHang] PRIMARY KEY CLUSTERED ([maKH] ASC),
        CONSTRAINT [UQ_KhachHang_sdtKH] UNIQUE NONCLUSTERED ([sdtKH] ASC)
    );
END
GO

-- 3.8 SanPham
IF OBJECT_ID(N'dbo.SanPham', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[SanPham](
        [maSP]               [varchar](20) NOT NULL,
        [tenSP]              [nvarchar](150) NOT NULL,
        [maDM]               [varchar](20) NOT NULL,
        [maTH]               [varchar](20) NOT NULL,
        [thongSoKyThuat]     [nvarchar](max) NULL,
        [giaNiemYet]         [decimal](18, 2) NOT NULL,
        [model]              [nvarchar](100) NULL,
        [donViTinh]          [nvarchar](30) NOT NULL,
        [moTaSP]             [nvarchar](500) NULL,
        [tinhTrang]          [varchar](30) NOT NULL,
        [soLuongTon]         [int] NOT NULL CONSTRAINT [DF_SanPham_soLuongTon] DEFAULT ((0)),
        [soLuongLoi]         [int] NOT NULL CONSTRAINT [DF_SanPham_soLuongLoi] DEFAULT ((0)),
        [soLuongTonToiThieu] [int] NOT NULL CONSTRAINT [DF_SanPham_soLuongTonToiThieu] DEFAULT ((0)),
        CONSTRAINT [PK_SanPham] PRIMARY KEY CLUSTERED ([maSP] ASC)
    );
END
GO

IF COL_LENGTH(N'dbo.SanPham', N'hinhAnh') IS NOT NULL
    ALTER TABLE [dbo].[SanPham] DROP COLUMN [hinhAnh];
GO

-- 3.9 LichSuSanPham
IF OBJECT_ID(N'dbo.LichSuSanPham', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[LichSuSanPham](
        [maLichSu]  [bigint] IDENTITY(1,1) NOT NULL,
        [maSP]      [varchar](20) NOT NULL,
        [hanhDong]  [varchar](10) NOT NULL,
        [maNV]      [varchar](20) NULL,
        [thoiDiem]  [datetime2](0) NOT NULL CONSTRAINT [DF_LichSuSanPham_thoiDiem] DEFAULT (SYSDATETIME()),
        [duLieuCu]  [nvarchar](max) NULL,
        [duLieuMoi] [nvarchar](max) NULL,
        CONSTRAINT [PK_LichSuSanPham] PRIMARY KEY CLUSTERED ([maLichSu] ASC)
    );
END
GO

-- 3.10 KhuyenMai
IF OBJECT_ID(N'dbo.KhuyenMai', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[KhuyenMai](
        [maKM]              [varchar](20) NOT NULL,
        [tenKM]             [nvarchar](150) NOT NULL,
        [phanTramGiam]      [decimal](5, 2) NOT NULL CONSTRAINT [DF_KhuyenMai_phanTramGiam] DEFAULT ((0)),
        [ngayBatDau]        [datetime2](7) NOT NULL,
        [ngayKetThuc]       [datetime2](7) NOT NULL,
        [moTaKM]            [nvarchar](500) NULL,
        [loaiGiam]          [varchar](20) NOT NULL,
        [soTienGiam]        [decimal](18, 2) NOT NULL CONSTRAINT [DF_KhuyenMai_soTienGiam] DEFAULT ((0)),
        [canNhapMa]         [bit] NOT NULL CONSTRAINT [DF_KhuyenMai_canNhapMa] DEFAULT ((0)),
        [maCode]            [varchar](30) NULL,
        [giaTriDonToiThieu] [decimal](18, 2) NOT NULL CONSTRAINT [DF_KhuyenMai_giaTriDonToiThieu] DEFAULT ((0)),
        [chiKhachThanhVien] [bit] NOT NULL CONSTRAINT [DF_KhuyenMai_chiKhachThanhVien] DEFAULT ((0)),
        CONSTRAINT [PK_KhuyenMai] PRIMARY KEY CLUSTERED ([maKM] ASC)
    );
END
GO

-- 3.11 SanPhamKhuyenMai
IF OBJECT_ID(N'dbo.SanPhamKhuyenMai', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[SanPhamKhuyenMai](
        [maSP] [varchar](20) NOT NULL,
        [maKM] [varchar](20) NOT NULL,
        CONSTRAINT [PK_SanPhamKhuyenMai] PRIMARY KEY CLUSTERED ([maSP] ASC, [maKM] ASC)
    );
END
GO

-- 3.12 DonHang
IF OBJECT_ID(N'dbo.DonHang', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[DonHang](
        [maDH]        [varchar](20) NOT NULL,
        [ngayDat]     [datetime2](7) NOT NULL,
        [trangThaiDH] [varchar](30) NOT NULL,
        [ghiChu]      [nvarchar](500) NULL,
        [maKH]        [varchar](20) NOT NULL,
        [maNV]        [varchar](20) NOT NULL,
        CONSTRAINT [PK_DonHang] PRIMARY KEY CLUSTERED ([maDH] ASC),
        CONSTRAINT [UQ_DonHang_maDH_maKH] UNIQUE NONCLUSTERED ([maDH] ASC, [maKH] ASC)
    );
END
GO

-- 3.13 ChiTietDonHang
IF OBJECT_ID(N'dbo.ChiTietDonHang', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[ChiTietDonHang](
        [idChiTietDH] [int] IDENTITY(1,1) NOT NULL,
        [maDH]        [varchar](20) NOT NULL,
        [maSP]        [varchar](20) NOT NULL,
        [soLuong]     [int] NOT NULL,
        [donGia]      [decimal](18, 2) NOT NULL,
        [serialIMEI]  [varchar](500) NULL,
        CONSTRAINT [PK_ChiTietDonHang] PRIMARY KEY CLUSTERED ([idChiTietDH] ASC),
        CONSTRAINT [UQ_CTDH_maDH_maSP] UNIQUE NONCLUSTERED ([maDH] ASC, [maSP] ASC)
    );
END
GO
IF COL_LENGTH(N'dbo.ChiTietDonHang', N'serialIMEI') IS NOT NULL AND COL_LENGTH(N'dbo.ChiTietDonHang', N'serialIMEI') < 500
    ALTER TABLE [dbo].[ChiTietDonHang] ALTER COLUMN [serialIMEI] [varchar](500) NULL;
GO

-- 3.14 HoaDon (gom san 4 cot thanh toan thuc te & diemSuDung)
IF OBJECT_ID(N'dbo.HoaDon', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[HoaDon](
        [maHD]                [varchar](20) NOT NULL,
        [ngayLap]             [datetime2](7) NOT NULL,
        [phuongThucThanhToan] [varchar](30) NOT NULL,
        [maKH]                [varchar](20) NOT NULL,
        [maNV]                [varchar](20) NOT NULL,
        [maDH]                [varchar](20) NULL,
        [tienKhachDua]        [decimal](18, 2) NULL,
        [tienThoi]            [decimal](18, 2) NULL,
        [soTienChuyenKhoan]   [decimal](18, 2) NULL,
        [diemSuDung]          [int] NULL,
        CONSTRAINT [PK_HoaDon] PRIMARY KEY CLUSTERED ([maHD] ASC)
    );
END
GO

-- Bao dam 4 cot bo sung tren HoaDon neu chay tren DB cu chua migration
IF COL_LENGTH(N'dbo.HoaDon', N'tienKhachDua') IS NULL
    ALTER TABLE [dbo].[HoaDon] ADD [tienKhachDua] DECIMAL(18, 2) NULL;
IF COL_LENGTH(N'dbo.HoaDon', N'tienThoi') IS NULL
    ALTER TABLE [dbo].[HoaDon] ADD [tienThoi] DECIMAL(18, 2) NULL;
IF COL_LENGTH(N'dbo.HoaDon', N'soTienChuyenKhoan') IS NULL
    ALTER TABLE [dbo].[HoaDon] ADD [soTienChuyenKhoan] DECIMAL(18, 2) NULL;
IF COL_LENGTH(N'dbo.HoaDon', N'diemSuDung') IS NULL
    ALTER TABLE [dbo].[HoaDon] ADD [diemSuDung] INT NULL;
GO

-- 3.15 ChiTietHoaDon
IF OBJECT_ID(N'dbo.ChiTietHoaDon', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[ChiTietHoaDon](
        [idChiTietHD] [int] IDENTITY(1,1) NOT NULL,
        [maHD]        [varchar](20) NOT NULL,
        [maSP]        [varchar](20) NOT NULL,
        [maKM]        [varchar](20) NULL,
        [soLuong]     [int] NOT NULL,
        [donGia]      [decimal](18, 2) NOT NULL,
        [serialIMEI]  [varchar](500) NULL,
        [soTienGiam]  [decimal](18, 2) NOT NULL CONSTRAINT [DF_CTHD_soTienGiam] DEFAULT ((0)),
        CONSTRAINT [PK_ChiTietHoaDon] PRIMARY KEY CLUSTERED ([idChiTietHD] ASC),
        CONSTRAINT [UQ_CTHD_Id_maHD_maSP] UNIQUE NONCLUSTERED ([idChiTietHD] ASC, [maHD] ASC, [maSP] ASC),
        CONSTRAINT [UQ_CTHD_maHD_maSP] UNIQUE NONCLUSTERED ([maHD] ASC, [maSP] ASC)
    );
END
GO
IF COL_LENGTH(N'dbo.ChiTietHoaDon', N'serialIMEI') IS NOT NULL AND COL_LENGTH(N'dbo.ChiTietHoaDon', N'serialIMEI') < 500
    ALTER TABLE [dbo].[ChiTietHoaDon] ALTER COLUMN [serialIMEI] [varchar](500) NULL;
GO

-- 3.16 PhieuDoiTra
IF OBJECT_ID(N'dbo.PhieuDoiTra', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[PhieuDoiTra](
        [maPhieuDoiTra]  [varchar](20) NOT NULL,
        [ngayLap]        [datetime2](7) NOT NULL,
        [trangThaiDuyet] [varchar](20) NOT NULL,
        [maHD]           [varchar](20) NOT NULL,
        [maNV]           [varchar](20) NOT NULL,
        [tenLienHe]      [nvarchar](100) NULL,
        [sdtLienHe]      [varchar](15) NULL,
        [hienTrang]      [nvarchar](500) NULL,
        [phuKien]        [nvarchar](255) NULL,
        [maNVDuyet]      [varchar](20) NULL,
        CONSTRAINT [PK_PhieuDoiTra] PRIMARY KEY CLUSTERED ([maPhieuDoiTra] ASC),
        CONSTRAINT [UQ_PhieuDoiTra_Phieu_HD] UNIQUE NONCLUSTERED ([maPhieuDoiTra] ASC, [maHD] ASC)
    );
END
GO

-- 3.17 ChiTietPhieuDoiTra
IF OBJECT_ID(N'dbo.ChiTietPhieuDoiTra', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[ChiTietPhieuDoiTra](
        [idChiTietDoiTra]    [int] IDENTITY(1,1) NOT NULL,
        [maPhieuDoiTra]      [varchar](20) NOT NULL,
        [maHD]               [varchar](20) NOT NULL,
        [idChiTietHD]        [int] NOT NULL,
        [maSP]               [varchar](20) NOT NULL,
        [soLuong]            [int] NOT NULL,
        [donGia]             [decimal](18, 2) NOT NULL,
        [serialIMEI]         [varchar](500) NULL,
        [lyDo]               [nvarchar](500) NULL,
        [tinhTrangKhiDoiTra] [varchar](30) NOT NULL,
        [hinhThucXuLy]       [varchar](30) NOT NULL,
        CONSTRAINT [PK_ChiTietPhieuDoiTra] PRIMARY KEY CLUSTERED ([idChiTietDoiTra] ASC),
        CONSTRAINT [UQ_CTPDT_Phieu_CTHD] UNIQUE NONCLUSTERED ([maPhieuDoiTra] ASC, [idChiTietHD] ASC)
    );
END
GO
IF COL_LENGTH(N'dbo.ChiTietPhieuDoiTra', N'serialIMEI') IS NOT NULL AND COL_LENGTH(N'dbo.ChiTietPhieuDoiTra', N'serialIMEI') < 500
    ALTER TABLE [dbo].[ChiTietPhieuDoiTra] ALTER COLUMN [serialIMEI] [varchar](500) NULL;
GO

-- ============================================================================
-- PHAN 4: FILTERED UNIQUE INDEXES, FOREIGN KEYS & CHECK CONSTRAINTS
-- ============================================================================

-- 4.1 Filtered Unique Indexes
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'UX_HoaDon_maDH' AND object_id = OBJECT_ID(N'dbo.HoaDon'))
    CREATE UNIQUE NONCLUSTERED INDEX [UX_HoaDon_maDH] ON [dbo].[HoaDon] ([maDH] ASC) WHERE ([maDH] IS NOT NULL);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'UX_PC_CaHieuLuc' AND object_id = OBJECT_ID(N'dbo.PhanCongCa'))
    CREATE UNIQUE NONCLUSTERED INDEX [UX_PC_CaHieuLuc] ON [dbo].[PhanCongCa] ([ngayLam] ASC, [maNV] ASC, [maCa] ASC) WHERE ([trangThai] = 'DA_PHAN_CONG');
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'UX_KhuyenMai_maCode' AND object_id = OBJECT_ID(N'dbo.KhuyenMai'))
    CREATE UNIQUE NONCLUSTERED INDEX [UX_KhuyenMai_maCode] ON [dbo].[KhuyenMai] ([maCode] ASC) WHERE ([maCode] IS NOT NULL);
GO

-- 4.2 Foreign Keys (chi tao neu chua co FK tuong ung)
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.ChiTietDonHang') AND referenced_object_id = OBJECT_ID(N'dbo.DonHang'))
    ALTER TABLE [dbo].[ChiTietDonHang] WITH CHECK ADD CONSTRAINT [FK_CTDH_DonHang] FOREIGN KEY([maDH]) REFERENCES [dbo].[DonHang]([maDH]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.ChiTietDonHang') AND referenced_object_id = OBJECT_ID(N'dbo.SanPham'))
    ALTER TABLE [dbo].[ChiTietDonHang] WITH CHECK ADD CONSTRAINT [FK_CTDH_SanPham] FOREIGN KEY([maSP]) REFERENCES [dbo].[SanPham]([maSP]);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.ChiTietHoaDon') AND referenced_object_id = OBJECT_ID(N'dbo.HoaDon'))
    ALTER TABLE [dbo].[ChiTietHoaDon] WITH CHECK ADD CONSTRAINT [FK_CTHD_HoaDon] FOREIGN KEY([maHD]) REFERENCES [dbo].[HoaDon]([maHD]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.ChiTietHoaDon') AND referenced_object_id = OBJECT_ID(N'dbo.SanPham'))
    ALTER TABLE [dbo].[ChiTietHoaDon] WITH CHECK ADD CONSTRAINT [FK_CTHD_SanPham] FOREIGN KEY([maSP]) REFERENCES [dbo].[SanPham]([maSP]);
IF OBJECT_ID(N'dbo.FK_CTHD_SanPhamKhuyenMai', N'F') IS NULL
    ALTER TABLE [dbo].[ChiTietHoaDon] WITH CHECK ADD CONSTRAINT [FK_CTHD_SanPhamKhuyenMai] FOREIGN KEY([maSP], [maKM]) REFERENCES [dbo].[SanPhamKhuyenMai]([maSP], [maKM]);

IF OBJECT_ID(N'dbo.FK_CTPDT_ChiTietHoaDon', N'F') IS NULL
    ALTER TABLE [dbo].[ChiTietPhieuDoiTra] WITH CHECK ADD CONSTRAINT [FK_CTPDT_ChiTietHoaDon] FOREIGN KEY([idChiTietHD], [maHD], [maSP]) REFERENCES [dbo].[ChiTietHoaDon]([idChiTietHD], [maHD], [maSP]);
IF OBJECT_ID(N'dbo.FK_CTPDT_Phieu_HD', N'F') IS NULL
    ALTER TABLE [dbo].[ChiTietPhieuDoiTra] WITH CHECK ADD CONSTRAINT [FK_CTPDT_Phieu_HD] FOREIGN KEY([maPhieuDoiTra], [maHD]) REFERENCES [dbo].[PhieuDoiTra]([maPhieuDoiTra], [maHD]);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.DonHang') AND referenced_object_id = OBJECT_ID(N'dbo.KhachHang'))
    ALTER TABLE [dbo].[DonHang] WITH CHECK ADD CONSTRAINT [FK_DonHang_KhachHang] FOREIGN KEY([maKH]) REFERENCES [dbo].[KhachHang]([maKH]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.DonHang') AND referenced_object_id = OBJECT_ID(N'dbo.NhanVien'))
    ALTER TABLE [dbo].[DonHang] WITH CHECK ADD CONSTRAINT [FK_DonHang_NhanVien] FOREIGN KEY([maNV]) REFERENCES [dbo].[NhanVien]([maNV]);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.HoaDon') AND referenced_object_id = OBJECT_ID(N'dbo.KhachHang'))
    ALTER TABLE [dbo].[HoaDon] WITH CHECK ADD CONSTRAINT [FK_HoaDon_KhachHang] FOREIGN KEY([maKH]) REFERENCES [dbo].[KhachHang]([maKH]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.HoaDon') AND referenced_object_id = OBJECT_ID(N'dbo.NhanVien'))
    ALTER TABLE [dbo].[HoaDon] WITH CHECK ADD CONSTRAINT [FK_HoaDon_NhanVien] FOREIGN KEY([maNV]) REFERENCES [dbo].[NhanVien]([maNV]);
IF OBJECT_ID(N'dbo.FK_HoaDon_DonHangKhachHang', N'F') IS NULL
    ALTER TABLE [dbo].[HoaDon] WITH CHECK ADD CONSTRAINT [FK_HoaDon_DonHangKhachHang] FOREIGN KEY([maDH], [maKH]) REFERENCES [dbo].[DonHang]([maDH], [maKH]);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.PhanCongCa') AND referenced_object_id = OBJECT_ID(N'dbo.CaLamViec'))
    ALTER TABLE [dbo].[PhanCongCa] WITH CHECK ADD CONSTRAINT [FK_PhanCongCa_CaLamViec] FOREIGN KEY([maCa]) REFERENCES [dbo].[CaLamViec]([maCa]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.PhanCongCa') AND referenced_object_id = OBJECT_ID(N'dbo.NhanVien'))
    ALTER TABLE [dbo].[PhanCongCa] WITH CHECK ADD CONSTRAINT [FK_PhanCongCa_NhanVien] FOREIGN KEY([maNV]) REFERENCES [dbo].[NhanVien]([maNV]);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.PhieuDoiTra') AND referenced_object_id = OBJECT_ID(N'dbo.HoaDon'))
    ALTER TABLE [dbo].[PhieuDoiTra] WITH CHECK ADD CONSTRAINT [FK_PhieuDoiTra_HoaDon] FOREIGN KEY([maHD]) REFERENCES [dbo].[HoaDon]([maHD]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.PhieuDoiTra') AND referenced_object_id = OBJECT_ID(N'dbo.NhanVien') AND name <> N'FK_PhieuDoiTra_NguoiDuyet')
    ALTER TABLE [dbo].[PhieuDoiTra] WITH CHECK ADD CONSTRAINT [FK_PhieuDoiTra_NhanVien] FOREIGN KEY([maNV]) REFERENCES [dbo].[NhanVien]([maNV]);
IF OBJECT_ID(N'dbo.FK_PhieuDoiTra_NguoiDuyet', N'F') IS NULL
    ALTER TABLE [dbo].[PhieuDoiTra] WITH CHECK ADD CONSTRAINT [FK_PhieuDoiTra_NguoiDuyet] FOREIGN KEY([maNVDuyet]) REFERENCES [dbo].[NhanVien]([maNV]);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.SanPham') AND referenced_object_id = OBJECT_ID(N'dbo.DanhMuc'))
    ALTER TABLE [dbo].[SanPham] WITH CHECK ADD CONSTRAINT [FK_SanPham_DanhMuc] FOREIGN KEY([maDM]) REFERENCES [dbo].[DanhMuc]([maDM]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.SanPham') AND referenced_object_id = OBJECT_ID(N'dbo.ThuongHieu'))
    ALTER TABLE [dbo].[SanPham] WITH CHECK ADD CONSTRAINT [FK_SanPham_ThuongHieu] FOREIGN KEY([maTH]) REFERENCES [dbo].[ThuongHieu]([maTH]);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.SanPhamKhuyenMai') AND referenced_object_id = OBJECT_ID(N'dbo.KhuyenMai'))
    ALTER TABLE [dbo].[SanPhamKhuyenMai] WITH CHECK ADD CONSTRAINT [FK_SPKM_KhuyenMai] FOREIGN KEY([maKM]) REFERENCES [dbo].[KhuyenMai]([maKM]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.SanPhamKhuyenMai') AND referenced_object_id = OBJECT_ID(N'dbo.SanPham'))
    ALTER TABLE [dbo].[SanPhamKhuyenMai] WITH CHECK ADD CONSTRAINT [FK_SPKM_SanPham] FOREIGN KEY([maSP]) REFERENCES [dbo].[SanPham]([maSP]);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID(N'dbo.TaiKhoan') AND referenced_object_id = OBJECT_ID(N'dbo.NhanVien'))
    ALTER TABLE [dbo].[TaiKhoan] WITH CHECK ADD CONSTRAINT [FK_TaiKhoan_NhanVien] FOREIGN KEY([maNV]) REFERENCES [dbo].[NhanVien]([maNV]);
GO

-- 4.3 Check Constraints (bao dam khop 100% nghiep vu & ho tro VL00000000)
-- Chuan hoa du lieu CaLamViec cu (neu CSDL truoc do co 3 ca) sang dung 2 ca co dinh (Sang 06-14h, Toi 14-22h)
IF OBJECT_ID(N'dbo.CK_Ca_ThoiGian', N'C') IS NOT NULL
    ALTER TABLE [dbo].[CaLamViec] DROP CONSTRAINT [CK_Ca_ThoiGian];

IF EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maCa = 'CA003')
BEGIN
    UPDATE p3
    SET p3.trangThai = 'DA_HUY'
    FROM dbo.PhanCongCa p3
    WHERE p3.maCa = 'CA003'
      AND p3.trangThai = 'DA_PHAN_CONG'
      AND EXISTS (
          SELECT 1 FROM dbo.PhanCongCa p2
          WHERE p2.ngayLam = p3.ngayLam
            AND p2.maNV = p3.maNV
            AND p2.maCa = 'CA002'
            AND p2.trangThai = 'DA_PHAN_CONG'
      );

    UPDATE dbo.PhanCongCa SET maCa = 'CA002' WHERE maCa = 'CA003';
END

DELETE FROM dbo.CaLamViec WHERE maCa = 'CA003';

UPDATE dbo.CaLamViec
SET tenCa = N'Ca sáng', gioBatDau = '06:00:00', gioKetThuc = '14:00:00'
WHERE maCa = 'CA001';

UPDATE dbo.CaLamViec
SET tenCa = N'Ca tối', gioBatDau = '14:00:00', gioKetThuc = '22:00:00'
WHERE maCa = 'CA002';

ALTER TABLE [dbo].[CaLamViec] WITH CHECK ADD CONSTRAINT [CK_Ca_ThoiGian] CHECK (
    ([maCa]='CA001' AND [gioBatDau]='06:00:00' AND [gioKetThuc]='14:00:00')
    OR ([maCa]='CA002' AND [gioBatDau]='14:00:00' AND [gioKetThuc]='22:00:00')
);

IF OBJECT_ID(N'dbo.CK_DM_Dung7Nhom', N'C') IS NULL
    ALTER TABLE [dbo].[DanhMuc] WITH CHECK ADD CONSTRAINT [CK_DM_Dung7Nhom] CHECK (
        ([maDM]='DM001' AND [tenDM]=N'Điện thoại')
        OR ([maDM]='DM002' AND [tenDM]=N'Laptop')
        OR ([maDM]='DM003' AND [tenDM]=N'Tivi')
        OR ([maDM]='DM004' AND [tenDM]=N'Tủ lạnh')
        OR ([maDM]='DM005' AND [tenDM]=N'Máy giặt')
        OR ([maDM]='DM006' AND [tenDM]=N'Máy lạnh')
        OR ([maDM]='DM007' AND [tenDM]=N'Phụ kiện điện tử')
    );

IF OBJECT_ID(N'dbo.CK_TH_Ma', N'C') IS NULL
    ALTER TABLE [dbo].[ThuongHieu] WITH CHECK ADD CONSTRAINT [CK_TH_Ma] CHECK ([maTH] LIKE 'TH[0-9][0-9][0-9]' AND LEN([maTH]) = 5);
IF OBJECT_ID(N'dbo.CK_TH_Ten', N'C') IS NULL
    ALTER TABLE [dbo].[ThuongHieu] WITH CHECK ADD CONSTRAINT [CK_TH_Ten] CHECK (LEN(LTRIM(RTRIM([tenTH]))) >= 2 AND LEN(LTRIM(RTRIM([tenTH]))) <= 50);

IF OBJECT_ID(N'dbo.CK_GH_NV_MaChuan', N'C') IS NULL
    ALTER TABLE [dbo].[NhanVien] WITH CHECK ADD CONSTRAINT [CK_GH_NV_MaChuan] CHECK (DATALENGTH([maNV]) = 6 AND [maNV] LIKE 'NV[0-9][0-9][0-9][0-9]');
IF OBJECT_ID(N'dbo.CK_NV_CCCD', N'C') IS NULL
    ALTER TABLE [dbo].[NhanVien] WITH CHECK ADD CONSTRAINT [CK_NV_CCCD] CHECK (LEN([soCCCD]) = 12 AND NOT [soCCCD] LIKE '%[^0-9]%');
IF OBJECT_ID(N'dbo.CK_NV_HoTen', N'C') IS NULL
    ALTER TABLE [dbo].[NhanVien] WITH CHECK ADD CONSTRAINT [CK_NV_HoTen] CHECK (LEN(LTRIM(RTRIM([hoTen]))) >= 2 AND LEN(LTRIM(RTRIM([hoTen]))) <= 50);
IF OBJECT_ID(N'dbo.CK_NV_SDT', N'C') IS NULL
    ALTER TABLE [dbo].[NhanVien] WITH CHECK ADD CONSTRAINT [CK_NV_SDT] CHECK (LEN([sdtNV]) = 10 AND [sdtNV] LIKE '0[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]');

IF OBJECT_ID(N'dbo.CK_GH_TK_MaChuan', N'C') IS NULL
    ALTER TABLE [dbo].[TaiKhoan] WITH CHECK ADD CONSTRAINT [CK_GH_TK_MaChuan] CHECK (DATALENGTH([maTK]) = 6 AND [maTK] LIKE 'TK[0-9][0-9][0-9][0-9]');
IF OBJECT_ID(N'dbo.CK_TK_TenDangNhap', N'C') IS NULL
    ALTER TABLE [dbo].[TaiKhoan] WITH CHECK ADD CONSTRAINT [CK_TK_TenDangNhap] CHECK (LEN(LTRIM(RTRIM([tenDangNhap]))) > 0);
IF OBJECT_ID(N'dbo.CK_TK_VaiTro', N'C') IS NULL
    ALTER TABLE [dbo].[TaiKhoan] WITH CHECK ADD CONSTRAINT [CK_TK_VaiTro] CHECK ([vaiTro] IN ('NHAN_VIEN_BAN_HANG', 'QUAN_LY'));

IF OBJECT_ID(N'dbo.CK_PC_TrangThai', N'C') IS NULL
    ALTER TABLE [dbo].[PhanCongCa] WITH CHECK ADD CONSTRAINT [CK_PC_TrangThai] CHECK ([trangThai] IN ('DA_HUY', 'DA_PHAN_CONG'));
GO

-- Cap nhat CK_GH_KH_MaChuan de luon cho phep VL00000000
IF OBJECT_ID(N'dbo.CK_GH_KH_MaChuan', N'C') IS NOT NULL
    ALTER TABLE [dbo].[KhachHang] DROP CONSTRAINT [CK_GH_KH_MaChuan];
GO
ALTER TABLE [dbo].[KhachHang] WITH CHECK ADD CONSTRAINT [CK_GH_KH_MaChuan]
CHECK (
    [maKH] = 'VL00000000'
    OR (DATALENGTH([maKH]) = 10 AND [maKH] LIKE 'KH[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]')
);
GO
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.KhachHang') AND definition LIKE '%diemTichLuy%')
    ALTER TABLE [dbo].[KhachHang] WITH CHECK ADD CONSTRAINT [CK_KH_DiemKhongAm] CHECK ([diemTichLuy] >= 0);

IF OBJECT_ID(N'dbo.CK_SP_DonVi', N'C') IS NULL
    ALTER TABLE [dbo].[SanPham] WITH CHECK ADD CONSTRAINT [CK_SP_DonVi] CHECK (LEN(LTRIM(RTRIM([donViTinh]))) > 0);
IF OBJECT_ID(N'dbo.CK_SP_HangLoi', N'C') IS NULL
    ALTER TABLE [dbo].[SanPham] WITH CHECK ADD CONSTRAINT [CK_SP_HangLoi] CHECK ([soLuongLoi] <= [soLuongTon]);
IF OBJECT_ID(N'dbo.CK_SP_Ten', N'C') IS NULL
    ALTER TABLE [dbo].[SanPham] WITH CHECK ADD CONSTRAINT [CK_SP_Ten] CHECK (LEN(LTRIM(RTRIM([tenSP]))) >= 2 AND LEN(LTRIM(RTRIM([tenSP]))) <= 100);
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.SanPham') AND definition LIKE '%giaNiemYet%')
    ALTER TABLE [dbo].[SanPham] WITH CHECK ADD CONSTRAINT [CK_SP_GiaDuong] CHECK ([giaNiemYet] > 0);
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.SanPham') AND definition LIKE '%tinhTrang%')
    ALTER TABLE [dbo].[SanPham] WITH CHECK ADD CONSTRAINT [CK_SP_TinhTrang] CHECK ([tinhTrang] IN ('HET_HANG', 'NGUNG_KINH_DOANH', 'DANG_KINH_DOANH'));
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.SanPham') AND definition LIKE '%soLuongTonToiThieu%')
    ALTER TABLE [dbo].[SanPham] WITH CHECK ADD CONSTRAINT [CK_SP_SoLuongKhongAm] CHECK ([soLuongTon] >= 0 AND [soLuongLoi] >= 0 AND [soLuongTonToiThieu] >= 0);

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.LichSuSanPham') AND definition LIKE '%hanhDong%')
    ALTER TABLE [dbo].[LichSuSanPham] WITH CHECK ADD CONSTRAINT [CK_LSSP_HanhDong] CHECK ([hanhDong] IN ('THEM', 'SUA', 'XOA'));

IF OBJECT_ID(N'dbo.CK_GH_KM_MaChuan', N'C') IS NULL
    ALTER TABLE [dbo].[KhuyenMai] WITH CHECK ADD CONSTRAINT [CK_GH_KM_MaChuan] CHECK (DATALENGTH([maKM]) = 10 AND [maKM] LIKE 'KM[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]');
IF OBJECT_ID(N'dbo.CK_KM_GiaTriDonToiThieu', N'C') IS NULL
    ALTER TABLE [dbo].[KhuyenMai] WITH CHECK ADD CONSTRAINT [CK_KM_GiaTriDonToiThieu] CHECK ([giaTriDonToiThieu] >= 0);
IF OBJECT_ID(N'dbo.CK_KM_MaRieng', N'C') IS NULL
    ALTER TABLE [dbo].[KhuyenMai] WITH CHECK ADD CONSTRAINT [CK_KM_MaRieng] CHECK (([canNhapMa] = 0 AND [maCode] IS NULL) OR ([canNhapMa] = 1 AND LEN(LTRIM(RTRIM(ISNULL([maCode], '')))) >= 3));
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.KhuyenMai') AND definition LIKE '%loaiGiam%')
    ALTER TABLE [dbo].[KhuyenMai] WITH CHECK ADD CONSTRAINT [CK_KM_HopLe] CHECK ([ngayBatDau] <= [ngayKetThuc] AND [loaiGiam] IN ('SO_TIEN', 'PHAN_TRAM') AND [phanTramGiam] >= 0 AND [phanTramGiam] <= 100 AND [soTienGiam] >= 0);

IF OBJECT_ID(N'dbo.CK_GH_DH_MaChuan', N'C') IS NULL
    ALTER TABLE [dbo].[DonHang] WITH CHECK ADD CONSTRAINT [CK_GH_DH_MaChuan] CHECK (DATALENGTH([maDH]) = 10 AND [maDH] LIKE 'DH[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]');
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.DonHang') AND definition LIKE '%trangThaiDH%')
    ALTER TABLE [dbo].[DonHang] WITH CHECK ADD CONSTRAINT [CK_DH_TrangThai] CHECK ([trangThaiDH] IN ('DA_HUY', 'HOAN_THANH', 'DANG_GIAO', 'DANG_XU_LY', 'DA_XAC_NHAN', 'CHO_XAC_NHAN'));

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.ChiTietDonHang') AND definition LIKE '%donGia%')
    ALTER TABLE [dbo].[ChiTietDonHang] WITH CHECK ADD CONSTRAINT [CK_CTDH_GiaVaSL] CHECK ([donGia] >= 0 AND [soLuong] > 0);

IF OBJECT_ID(N'dbo.CK_GH_HD_MaChuan', N'C') IS NULL
    ALTER TABLE [dbo].[HoaDon] WITH CHECK ADD CONSTRAINT [CK_GH_HD_MaChuan] CHECK (DATALENGTH([maHD]) = 10 AND [maHD] LIKE 'HD[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]');
IF OBJECT_ID(N'dbo.CK_HoaDon_PhuongThucThanhToan', N'C') IS NULL
    ALTER TABLE [dbo].[HoaDon] WITH CHECK ADD CONSTRAINT [CK_HoaDon_PhuongThucThanhToan] CHECK ([phuongThucThanhToan] IN ('CHUYEN_KHOAN', 'TIEN_MAT'));

IF OBJECT_ID(N'dbo.CK_CTHD_GiamToiDa', N'C') IS NULL
    ALTER TABLE [dbo].[ChiTietHoaDon] WITH CHECK ADD CONSTRAINT [CK_CTHD_GiamToiDa] CHECK ([soTienGiam] <= [soLuong] * [donGia]);
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.ChiTietHoaDon') AND definition LIKE '%donGia%')
    ALTER TABLE [dbo].[ChiTietHoaDon] WITH CHECK ADD CONSTRAINT [CK_CTHD_GiaVaSL] CHECK ([donGia] >= 0 AND [soLuong] > 0 AND [soTienGiam] >= 0);

IF OBJECT_ID(N'dbo.CK_GH_DT_MaChuan', N'C') IS NULL
    ALTER TABLE [dbo].[PhieuDoiTra] WITH CHECK ADD CONSTRAINT [CK_GH_DT_MaChuan] CHECK (DATALENGTH([maPhieuDoiTra]) = 10 AND [maPhieuDoiTra] LIKE 'DT[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]');
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.PhieuDoiTra') AND definition LIKE '%trangThaiDuyet%')
    ALTER TABLE [dbo].[PhieuDoiTra] WITH CHECK ADD CONSTRAINT [CK_PDT_TrangThai] CHECK ([trangThaiDuyet] IN ('TU_CHOI', 'DA_DUYET', 'CHO_DUYET'));

-- Dam bao du lieu cu va CHECK cua hinhThucXuLy chi giu DOI_SAN_PHAM / HOAN_TIEN
IF EXISTS (SELECT 1 FROM dbo.ChiTietPhieuDoiTra WHERE hinhThucXuLy NOT IN ('DOI_SAN_PHAM', 'HOAN_TIEN'))
    UPDATE dbo.ChiTietPhieuDoiTra SET hinhThucXuLy = 'DOI_SAN_PHAM' WHERE hinhThucXuLy NOT IN ('DOI_SAN_PHAM', 'HOAN_TIEN');
IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.ChiTietPhieuDoiTra') AND definition LIKE '%hinhThucXuLy%' AND name <> N'CK_CTPDT_HopLe')
BEGIN
    DECLARE @ckOld sysname;
    SELECT TOP 1 @ckOld = name FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID(N'dbo.ChiTietPhieuDoiTra') AND definition LIKE '%hinhThucXuLy%' AND name <> N'CK_CTPDT_HopLe';
    IF @ckOld IS NOT NULL EXEC(N'ALTER TABLE [dbo].[ChiTietPhieuDoiTra] DROP CONSTRAINT [' + @ckOld + N'];');
END
IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_CTPDT_HopLe' AND parent_object_id = OBJECT_ID(N'dbo.ChiTietPhieuDoiTra'))
    ALTER TABLE [dbo].[ChiTietPhieuDoiTra] DROP CONSTRAINT [CK_CTPDT_HopLe];
ALTER TABLE [dbo].[ChiTietPhieuDoiTra] WITH CHECK ADD CONSTRAINT [CK_CTPDT_HopLe] CHECK (
    [donGia] >= 0 AND [soLuong] > 0
    AND [hinhThucXuLy] IN ('DOI_SAN_PHAM', 'HOAN_TIEN')
    AND [tinhTrangKhiDoiTra] IN ('HU_HONG', 'LOI_KY_THUAT', 'CON_NGUYEN_VEN')
);
GO

-- ============================================================================
-- PHAN 5: 10 NONCLUSTERED INDEX TOI UU HIEU NANG TRUY VAN
-- ============================================================================
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_HoaDon_NgayLap' AND object_id = OBJECT_ID(N'dbo.HoaDon'))
    CREATE NONCLUSTERED INDEX [IX_GH_HoaDon_NgayLap] ON [dbo].[HoaDon] ([ngayLap] DESC) INCLUDE ([maKH], [maNV], [phuongThucThanhToan]);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_HoaDon_MaKH' AND object_id = OBJECT_ID(N'dbo.HoaDon'))
    CREATE NONCLUSTERED INDEX [IX_GH_HoaDon_MaKH] ON [dbo].[HoaDon] ([maKH], [ngayLap] DESC);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_CTHD_MaHD' AND object_id = OBJECT_ID(N'dbo.ChiTietHoaDon'))
    CREATE NONCLUSTERED INDEX [IX_GH_CTHD_MaHD] ON [dbo].[ChiTietHoaDon] ([maHD]) INCLUDE ([maSP], [soLuong], [donGia], [soTienGiam]);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_PhieuDoiTra_TrangThai' AND object_id = OBJECT_ID(N'dbo.PhieuDoiTra'))
    CREATE NONCLUSTERED INDEX [IX_GH_PhieuDoiTra_TrangThai] ON [dbo].[PhieuDoiTra] ([trangThaiDuyet], [ngayLap] DESC) INCLUDE ([maHD], [maNV]);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_PhieuDoiTra_MaHD' AND object_id = OBJECT_ID(N'dbo.PhieuDoiTra'))
    CREATE NONCLUSTERED INDEX [IX_GH_PhieuDoiTra_MaHD] ON [dbo].[PhieuDoiTra] ([maHD]);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_CTPDT_MaPhieu' AND object_id = OBJECT_ID(N'dbo.ChiTietPhieuDoiTra'))
    CREATE NONCLUSTERED INDEX [IX_GH_CTPDT_MaPhieu] ON [dbo].[ChiTietPhieuDoiTra] ([maPhieuDoiTra]) INCLUDE ([idChiTietHD], [soLuong], [donGia], [hinhThucXuLy]);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_SanPham_TinhTrang' AND object_id = OBJECT_ID(N'dbo.SanPham'))
    CREATE NONCLUSTERED INDEX [IX_GH_SanPham_TinhTrang] ON [dbo].[SanPham] ([tinhTrang], [tenSP]) INCLUDE ([maDM], [maTH], [giaNiemYet], [soLuongTon], [soLuongLoi]);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_SPKM_MaSP' AND object_id = OBJECT_ID(N'dbo.SanPhamKhuyenMai'))
    CREATE NONCLUSTERED INDEX [IX_GH_SPKM_MaSP] ON [dbo].[SanPhamKhuyenMai] ([maSP], [maKM]);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_PhanCongCa_NgayLam' AND object_id = OBJECT_ID(N'dbo.PhanCongCa'))
    CREATE NONCLUSTERED INDEX [IX_GH_PhanCongCa_NgayLam] ON [dbo].[PhanCongCa] ([trangThai], [ngayLam]) INCLUDE ([maNV], [maCa]);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_KhuyenMai_ThoiGian' AND object_id = OBJECT_ID(N'dbo.KhuyenMai'))
    CREATE NONCLUSTERED INDEX [IX_GH_KhuyenMai_ThoiGian] ON [dbo].[KhuyenMai] ([ngayBatDau], [ngayKetThuc]);
GO

-- ============================================================================
-- PHAN 6: CHUAN HOA KHACH VANG LAI CU (NEU CO) SANG MA CO DINH VL00000000
-- ============================================================================
BEGIN TRY
    BEGIN TRANSACTION;
    DECLARE @maVLCu VARCHAR(20) = NULL;
    SELECT TOP 1 @maVLCu = maKH FROM dbo.KhachHang WHERE sdtKH = '0000000000' AND maKH <> 'VL00000000';

    IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'VL00000000')
    BEGIN
        IF @maVLCu IS NOT NULL
            UPDATE dbo.KhachHang SET sdtKH = '0000000099' WHERE maKH = @maVLCu;
        INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy)
        VALUES ('VL00000000', N'Khách vãng lai', '0000000000', N'', 0);
    END
    ELSE
    BEGIN
        IF @maVLCu IS NOT NULL
            UPDATE dbo.KhachHang SET sdtKH = '0000000099' WHERE maKH = @maVLCu;
        UPDATE dbo.KhachHang SET tenKH = N'Khách vãng lai', sdtKH = '0000000000', diemTichLuy = 0 WHERE maKH = 'VL00000000';
    END

    IF @maVLCu IS NOT NULL
    BEGIN
        IF OBJECT_ID('dbo.FK_HoaDon_DonHangKhachHang', 'F') IS NOT NULL
            ALTER TABLE dbo.HoaDon NOCHECK CONSTRAINT FK_HoaDon_DonHangKhachHang;
        UPDATE dbo.DonHang SET maKH = 'VL00000000' WHERE maKH = @maVLCu;
        UPDATE dbo.HoaDon SET maKH = 'VL00000000' WHERE maKH = @maVLCu;
        IF OBJECT_ID('dbo.FK_HoaDon_DonHangKhachHang', 'F') IS NOT NULL
            ALTER TABLE dbo.HoaDon WITH CHECK CHECK CONSTRAINT FK_HoaDon_DonHangKhachHang;
        IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maKH = @maVLCu)
           AND NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maKH = @maVLCu)
            DELETE FROM dbo.KhachHang WHERE maKH = @maVLCu;
    END
    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH
GO

-- ============================================================================
-- PHAN 7: NAP DU LIEU DAY DU 17 BANG (50 SAN PHAM & CAC PHAN LIEN QUAN)
-- ============================================================================

-- 1. DanhMuc (7 nhom co dinh)
IF NOT EXISTS (SELECT 1 FROM dbo.DanhMuc WHERE maDM = 'DM001') INSERT INTO dbo.DanhMuc (maDM, tenDM) VALUES ('DM001', N'Điện thoại');
IF NOT EXISTS (SELECT 1 FROM dbo.DanhMuc WHERE maDM = 'DM002') INSERT INTO dbo.DanhMuc (maDM, tenDM) VALUES ('DM002', N'Laptop');
IF NOT EXISTS (SELECT 1 FROM dbo.DanhMuc WHERE maDM = 'DM003') INSERT INTO dbo.DanhMuc (maDM, tenDM) VALUES ('DM003', N'Tivi');
IF NOT EXISTS (SELECT 1 FROM dbo.DanhMuc WHERE maDM = 'DM004') INSERT INTO dbo.DanhMuc (maDM, tenDM) VALUES ('DM004', N'Tủ lạnh');
IF NOT EXISTS (SELECT 1 FROM dbo.DanhMuc WHERE maDM = 'DM005') INSERT INTO dbo.DanhMuc (maDM, tenDM) VALUES ('DM005', N'Máy giặt');
IF NOT EXISTS (SELECT 1 FROM dbo.DanhMuc WHERE maDM = 'DM006') INSERT INTO dbo.DanhMuc (maDM, tenDM) VALUES ('DM006', N'Máy lạnh');
IF NOT EXISTS (SELECT 1 FROM dbo.DanhMuc WHERE maDM = 'DM007') INSERT INTO dbo.DanhMuc (maDM, tenDM) VALUES ('DM007', N'Phụ kiện điện tử');
GO

-- 2. CaLamViec (2 ca co dinh: Ca sang 06:00-14:00, Ca toi 14:00-22:00)
IF NOT EXISTS (SELECT 1 FROM dbo.CaLamViec WHERE maCa = 'CA001') INSERT INTO dbo.CaLamViec (maCa, tenCa, gioBatDau, gioKetThuc) VALUES ('CA001', N'Ca sáng', '06:00:00', '14:00:00');
IF NOT EXISTS (SELECT 1 FROM dbo.CaLamViec WHERE maCa = 'CA002') INSERT INTO dbo.CaLamViec (maCa, tenCa, gioBatDau, gioKetThuc) VALUES ('CA002', N'Ca tối', '14:00:00', '22:00:00');
GO

-- 3. ThuongHieu (14 thuong hieu dien may)
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH001') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH001', N'Apple', N'Thiết bị di động và máy tính cao cấp');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH002') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH002', N'Samsung', N'Điện thoại, Tivi và gia dụng thông minh');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH003') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH003', N'Dell', N'Máy tính xách tay văn phòng và đồ họa');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH004') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH004', N'LG', N'Điện máy, máy giặt, tủ lạnh và điều hòa');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH005') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH005', N'Panasonic', N'Tủ lạnh, máy lạnh tiết kiệm điện Inverter');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH006') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH006', N'Sony', N'Thiết bị âm thanh, Tivi Bravia và giải trí');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH007') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH007', N'Asus', N'Laptop Zenbook, Vivobook và ROG hiệu năng cao');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH008') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH008', N'HP', N'Laptop văn phòng Pavilion, Envy và Victus');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH009') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH009', N'Xiaomi', N'Điện thoại, Smart Tivi và phụ kiện hệ sinh thái');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH010') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH010', N'OPPO', N'Điện thoại chụp ảnh đẹp và sạc nhanh SuperVOOC');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH011') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH011', N'Daikin', N'Máy lạnh Inverter chuyên dụng đến từ Nhật Bản');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH012') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH012', N'Toshiba', N'Tủ lạnh, máy giặt và điều hòa bền bỉ Nhật Bản');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH013') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH013', N'Electrolux', N'Máy giặt cửa trước và thiết bị gia dụng châu Âu');
IF NOT EXISTS (SELECT 1 FROM dbo.ThuongHieu WHERE maTH = 'TH014') INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES ('TH014', N'Anker', N'Phụ kiện sạc nhanh GaN, pin dự phòng và cáp dữ liệu');
GO

-- 4 & 5. NhanVien (10) & TaiKhoan (10)
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0001') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0001', N'Trần Minh Quân', '0901110009', '079095000009', '1995-05-15', '2023-01-01', N'Gò Vấp, TP. Hồ Chí Minh', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0001') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0001', 'quanly', 'SHA256$ffce50346a3fe40fc7c5767f65e0433af387b247ab1971d33fdc91fb9ccf3da2', 'QUAN_LY', 'NV0001', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0002') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0002', N'Nguyễn Văn An', '0901110001', '079098000001', '1998-08-20', '2024-02-01', N'Bình Thạnh, TP. Hồ Chí Minh', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0002') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0002', 'nv0001', 'SHA256$ffce50346a3fe40fc7c5767f65e0433af387b247ab1971d33fdc91fb9ccf3da2', 'NHAN_VIEN_BAN_HANG', 'NV0002', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0003') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0003', N'Trần Thị Linh', '0901110002', '079099000002', '1999-11-10', '2024-04-10', N'Quận 12, TP. Hồ Chí Minh', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0003') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0003', 'nv0002', 'SHA256$8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'NHAN_VIEN_BAN_HANG', 'NV0003', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0004') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0004', N'Lê Hoàng Phúc', '0901110004', '079094000004', '1994-03-12', '2023-06-15', N'Phú Nhuận, TP. Hồ Chí Minh', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0004') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0004', 'quanly02', 'SHA256$ffce50346a3fe40fc7c5767f65e0433af387b247ab1971d33fdc91fb9ccf3da2', 'QUAN_LY', 'NV0004', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0005') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0005', N'Phạm Ngọc Hân', '0901110005', '079200000005', '2000-07-22', '2024-05-01', N'Tân Bình, TP. Hồ Chí Minh', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0005') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0005', 'nv0003', 'SHA256$8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'NHAN_VIEN_BAN_HANG', 'NV0005', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0006') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0006', N'Võ Quốc Bảo', '0901110006', '079099000006', '1999-02-18', '2024-06-10', N'Thủ Đức, TP. Hồ Chí Minh', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0006') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0006', 'nv0004', 'SHA256$8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'NHAN_VIEN_BAN_HANG', 'NV0006', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0007') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0007', N'Đặng Thị Thu Hà', '0901110007', '079201000007', '2001-09-05', '2024-08-01', N'Quận 3, TP. Hồ Chí Minh', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0007') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0007', 'nv0005', 'SHA256$8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'NHAN_VIEN_BAN_HANG', 'NV0007', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0008') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0008', N'Bùi Đức Thắng', '0901110008', '079097000008', '1997-12-28', '2024-09-15', N'Quận 7, TP. Hồ Chí Minh', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0008') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0008', 'nv0006', 'SHA256$8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'NHAN_VIEN_BAN_HANG', 'NV0008', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0009') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0009', N'Hoàng Mỹ Duyên', '0901110010', '079202000009', '2002-04-14', '2025-01-10', N'Tân Phú, TP. Hồ Chí Minh', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0009') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0009', 'nv0007', 'SHA256$8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'NHAN_VIEN_BAN_HANG', 'NV0009', 1);
IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNV = 'NV0010') INSERT INTO dbo.NhanVien (maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) VALUES ('NV0010', N'Ngô Thanh Tùng', '0901110011', '079096000010', '1996-10-03', '2023-09-01', N'Quận 10, TP. Hồ Chí Minh', 0);
IF NOT EXISTS (SELECT 1 FROM dbo.TaiKhoan WHERE maTK = 'TK0010') INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) VALUES ('TK0010', 'nv0008', 'SHA256$8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'NHAN_VIEN_BAN_HANG', 'NV0010', 0);
GO

-- 6. KhachHang (25 khach hang gom VL00000000 & KH00000002..KH00000025)
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'VL00000000')
BEGIN
    IF EXISTS (SELECT 1 FROM dbo.KhachHang WHERE sdtKH = '0000000000' AND maKH <> 'VL00000000')
        UPDATE dbo.KhachHang SET sdtKH = '0000000099' WHERE sdtKH = '0000000000' AND maKH <> 'VL00000000';
    INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy)
    VALUES ('VL00000000', N'Khách vãng lai', '0000000000', N'', 0);
END
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000002') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000002', N'Nguyễn Văn Bình', '0901234567', N'Gò Vấp, TP. Hồ Chí Minh', 185);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000003') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000003', N'Trần Thị Mai', '0932345678', N'Quận 3, TP. Hồ Chí Minh', 320);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000004') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000004', N'Lê Hoàng Nam', '0383456789', N'Thủ Đức, TP. Hồ Chí Minh', 110);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000005') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000005', N'Phạm Minh Tuấn', '0912345005', N'Quận 1, TP. Hồ Chí Minh', 450);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000006') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000006', N'Vũ Thị Lan Anh', '0912345006', N'Bình Thạnh, TP. Hồ Chí Minh', 210);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000007') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000007', N'Đỗ Gia Huy', '0912345007', N'Quận 7, TP. Hồ Chí Minh', 540);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000008') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000008', N'Huỳnh Thanh Thảo', '0912345008', N'Tân Bình, TP. Hồ Chí Minh', 160);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000009') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000009', N'Nguyễn Quốc Khánh', '0912345009', N'Phú Nhuận, TP. Hồ Chí Minh', 680);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000010') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000010', N'Trương Bảo Ngọc', '0912345010', N'Quận 10, TP. Hồ Chí Minh', 95);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000011') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000011', N'Lý Thành Đạt', '0912345011', N'Quận 5, TP. Hồ Chí Minh', 275);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000012') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000012', N'Mai Thị Quỳnh Như', '0912345012', N'Gò Vấp, TP. Hồ Chí Minh', 140);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000013') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000013', N'Phan Văn Kiệt', '0912345013', N'Quận 12, TP. Hồ Chí Minh', 60);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000014') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000014', N'Đinh Thị Hồng Nhung', '0912345014', N'Tân Phú, TP. Hồ Chí Minh', 390);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000015') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000015', N'Bùi Nhật Minh', '0912345015', N'Thủ Đức, TP. Hồ Chí Minh', 230);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000016') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000016', N'Cao Thị Kim Ngân', '0912345016', N'Bình Tân, TP. Hồ Chí Minh', 80);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000017') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000017', N'Tô Hữu Phước', '0912345017', N'Quận 4, TP. Hồ Chí Minh', 195);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000018') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000018', N'Dương Ngọc Trâm', '0912345018', N'Quận 6, TP. Hồ Chí Minh', 310);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000019') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000019', N'Lâm Tiến Dũng', '0912345019', N'Quận 8, TP. Hồ Chí Minh', 125);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000020') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000020', N'Châu Thị Yến Nhi', '0912345020', N'Quận 11, TP. Hồ Chí Minh', 415);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000021') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000021', N'Hà Trọng Nghĩa', '0912345021', N'Hóc Môn, TP. Hồ Chí Minh', 45);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000022') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000022', N'Nguyễn Thị Kiều Oanh', '0912345022', N'Bình Chánh, TP. Hồ Chí Minh', 260);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000023') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000023', N'Trần Công Danh', '0912345023', N'Nhà Bè, TP. Hồ Chí Minh', 500);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000024') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000024', N'Lê Thảo Vy', '0912345024', N'Quận 3, TP. Hồ Chí Minh', 30);
IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'KH00000025') INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) VALUES ('KH00000025', N'Võ Minh Triết', '0912345025', N'Gò Vấp, TP. Hồ Chí Minh', 0);
GO

-- 7. SanPham (50 san pham: 7 danh muc, 14 thuong hieu, du 3 tinh trang & canh bao sap het)
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0001') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0001', N'iPhone 15 128GB', 'DM001', 'TH001', N'6.1 inch OLED, A16 Bionic, 128GB, USB-C', 18990000.00, N'A3090', N'Cái', N'Chính hãng VN/A nguyên seal hộp chuẩn Apple', 'DANG_KINH_DOANH', 14, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0008') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0008', N'iPhone 16 Pro Max 256GB', 'DM001', 'TH001', N'6.9 inch Super Retina XDR, A18 Pro, 256GB', 33990000.00, N'A3296', N'Cái', N'Khung Titan tự nhiên, camera 48MP Fusion', 'DANG_KINH_DOANH', 9, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0009') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0009', N'iPhone 14 128GB', 'DM001', 'TH001', N'6.1 inch OLED, A15 Bionic, 128GB, iOS', 13490000.00, N'A2882', N'Cái', N'Thiết kế bền bỉ, kháng nước IP68', 'DANG_KINH_DOANH', 2, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0010') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0010', N'Samsung Galaxy S24 Ultra 256GB', 'DM001', 'TH002', N'6.8 inch Dynamic AMOLED 2X, Snapdragon 8 Gen 3', 26990000.00, N'SM-S928B', N'Cái', N'Tích hợp Galaxy AI và bút S Pen chính hãng', 'DANG_KINH_DOANH', 12, 1, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0011') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0011', N'Samsung Galaxy A55 5G 128GB', 'DM001', 'TH002', N'6.6 inch Super AMOLED 120Hz, Exynos 1480, 5000mAh', 9490000.00, N'SM-A556E', N'Cái', N'Viền kim loại sang trọng, chống nước IP67', 'DANG_KINH_DOANH', 18, 0, 4);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0012') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0012', N'Xiaomi 14T Pro 512GB', 'DM001', 'TH009', N'6.67 inch AMOLED 144Hz, Dimensity 9300+, 12GB/512', 16490000.00, N'2407FPN8EG', N'Cái', N'Ống kính Leica Summilux, sạc nhanh 120W', 'DANG_KINH_DOANH', 11, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0013') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0013', N'Xiaomi Redmi Note 13 Pro 256GB', 'DM001', 'TH009', N'6.67 inch AMOLED 120Hz, Camera 200MP, 8GB/256GB', 7290000.00, N'23117RA68G', N'Cái', N'Sạc nhanh 67W, màn hình Gorilla Glass 5', 'DANG_KINH_DOANH', 22, 0, 5);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0014') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0014', N'OPPO Reno12 5G 256GB', 'DM001', 'TH010', N'6.7 inch AMOLED cong 120Hz, 12GB/256GB, sạc 80W', 11990000.00, N'CPH2625', N'Cái', N'Chuyên gia chân dung AI, thiết kế siêu mỏng', 'DANG_KINH_DOANH', 15, 0, 4);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0002') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0002', N'Dell Inspiron 15 3520', 'DM002', 'TH003', N'Core i5-1235U, RAM 16GB, SSD 512GB, 15.6 FHD', 15990000.00, N'I5-3520', N'Cái', N'Laptop văn phòng màn hình 120Hz mượt mà', 'DANG_KINH_DOANH', 11, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0015') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0015', N'MacBook Air 13 inch M3 16GB/256GB', 'DM002', 'TH001', N'Apple M3 8-core, RAM 16GB, SSD 256GB, Liquid Ret', 27490000.00, N'MC8K4SA/A', N'Cái', N'Siêu mỏng nhẹ 1.24kg, pin lên đến 18 giờ', 'DANG_KINH_DOANH', 8, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0016') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0016', N'MacBook Pro 14 inch M4 16GB/512GB', 'DM002', 'TH001', N'Apple M4 10-core, RAM 16GB, SSD 512GB, XDR 120Hz', 39990000.00, N'MW2U3SA/A', N'Cái', N'Hiệu năng đồ họa chuyên nghiệp, 3 cổng TB4', 'DANG_KINH_DOANH', 5, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0017') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0017', N'Dell XPS 13 9340 Core Ultra 7', 'DM002', 'TH003', N'Core Ultra 7 155H, RAM 16GB, SSD 1TB, 13.4 FHD+', 42990000.00, N'XPS9340-U7', N'Cái', N'Vỏ nhôm CNC nguyên khối, doanh nhân cao cấp', 'DANG_KINH_DOANH', 2, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0018') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0018', N'Asus Vivobook 15 OLED A1505VA', 'DM002', 'TH007', N'Core i5-13500H, RAM 16GB, SSD 512GB, 15.6 OLED', 17490000.00, N'A1505VA-L1113W', N'Cái', N'Màn hình OLED chuẩn màu 100% DCI-P3', 'DANG_KINH_DOANH', 13, 1, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0019') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0019', N'Asus ROG Strix G16 RTX 4060', 'DM002', 'TH007', N'Core i7-13650HX, RAM 16GB, SSD 1TB, RTX 4060 8GB', 34990000.00, N'G614JV-N4261W', N'Cái', N'Laptop gaming tản nhiệt 3 quạt, màn 165Hz', 'DANG_KINH_DOANH', 6, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0020') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0020', N'HP Pavilion 15 eg3093TU i5', 'DM002', 'TH008', N'Core i5-1335U, RAM 16GB, SSD 512GB, Win 11 Home', 16790000.00, N'8C5L4PA', N'Cái', N'Thiết kế thanh lịch, loa B&O sống động', 'DANG_KINH_DOANH', 10, 0, 3);
GO
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0021') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0021', N'HP Victus 16 Gaming RTX 4050', 'DM002', 'TH008', N'Ryzen 5 8645HS, RAM 16GB, SSD 512GB, RTX 4050', 23490000.00, N'16-s1148AX', N'Cái', N'Laptop gaming cân bằng học tập và giải trí', 'HET_HANG', 0, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0003') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0003', N'Samsung Crystal UHD 55"', 'DM003', 'TH002', N'55 inch 4K UHD, HDR10+, Tizen OS, AirSlim', 12900000.00, N'UA55DU8000', N'Cái', N'Smart Tivi 4K viền siêu mỏng', 'DANG_KINH_DOANH', 9, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0022') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0022', N'Samsung QLED 4K 65 inch QA65Q70D', 'DM003', 'TH002', N'65 inch QLED 4K 120Hz, Quantum Processor 4K', 21900000.00, N'QA65Q70D', N'Cái', N'Công nghệ Quantum Dot hiển thị 100% dải màu', 'DANG_KINH_DOANH', 7, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0023') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0023', N'LG OLED evo 4K 55 inch C4', 'DM003', 'TH004', N'55 inch OLED 4K 120Hz, Alpha 9 AI Gen7, webOS', 31900000.00, N'OLED55C4PSA', N'Cái', N'Màu đen tuyệt đối, hỗ trợ Dolby Vision & Atmos', 'DANG_KINH_DOANH', 5, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0024') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0024', N'LG NanoCell 4K 50 inch 50NANO81TSA', 'DM003', 'TH004', N'50 inch 4K NanoCell, Alpha 5 AI Gen7, Magic Rem', 11490000.00, N'50NANO81TSA', N'Cái', N'Màu sắc thuần khiết, tìm kiếm giọng nói tiếng Việt', 'DANG_KINH_DOANH', 10, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0025') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0025', N'Sony Bravia 3 4K 55 inch K-55S30', 'DM003', 'TH006', N'55 inch 4K Google TV, X1 4K HDR, Triluminos Pro', 16490000.00, N'K-55S30', N'Cái', N'Hình ảnh sắc nét chuẩn rạp chiếu phim tại nhà', 'DANG_KINH_DOANH', 8, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0026') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0026', N'Sony Bravia XR OLED 65 inch A80L', 'DM003', 'TH006', N'65 inch OLED 4K 120Hz, Cognitive Processor XR', 44900000.00, N'XR-65A80L', N'Cái', N'Âm thanh phát ra từ màn hình Acoustic Surface', 'NGUNG_KINH_DOANH', 2, 0, 1);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0027') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0027', N'Xiaomi Google TV A Pro 55 inch 4K', 'DM003', 'TH009', N'55 inch QLED 4K, MEMC, Google TV, khung kim loại', 9990000.00, N'L55MA-SSEA', N'Cái', N'Viền tràn siêu mỏng, loa kép 20W Dolby Audio', 'DANG_KINH_DOANH', 12, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0004') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0004', N'Tủ lạnh Panasonic 322L', 'DM004', 'TH005', N'Inverter 322 lít, ngăn đông mềm Prime Fresh', 11500000.00, N'NR-BC361', N'Cái', N'Tiết kiệm điện Econavi, diệt khuẩn Blue Ag+', 'DANG_KINH_DOANH', 8, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0028') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0028', N'Tủ lạnh Panasonic Multi Door 540L', 'DM004', 'TH005', N'4 cánh mặt kính 540 lít, Inverter, Nanoe-X', 27900000.00, N'NR-YW590YMMV', N'Cái', N'Ngăn cấp đông mềm siêu tốc, làm đá tự động', 'DANG_KINH_DOANH', 4, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0029') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0029', N'Tủ lạnh Samsung Side by Side 635L', 'DM004', 'TH002', N'Side by Side 635 lít, Digital Inverter, SpaceMax', 19490000.00, N'RS62R5001B4', N'Cái', N'Không gian rộng tối đa, làm lạnh vòm All-around', 'DANG_KINH_DOANH', 6, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0030') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0030', N'Tủ lạnh Samsung Inverter 382L', 'DM004', 'TH002', N'Ngăn đá trên 382 lít, Optimal Fresh+, AI Energy', 12290000.00, N'RT38CG6584B1', N'Cái', N'Lấy nước ngoài tiện lợi, khử mùi than hoạt tính', 'DANG_KINH_DOANH', 9, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0031') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0031', N'Tủ lạnh LG InstaView 635L', 'DM004', 'TH004', N'Side by Side 635 lít, cửa kính gõ 2 lần sáng đèn', 34900000.00, N'GR-X257BG', N'Cái', N'LinearCooling giữ rau củ tươi lâu đến 7 ngày', 'DANG_KINH_DOANH', 2, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0032') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0032', N'Tủ lạnh LG Inverter 374L', 'DM004', 'TH004', N'Ngăn đá trên 374 lít, Smart Inverter, DoorCooling', 10990000.00, N'LTD37BLM', N'Cái', N'Thiết kế màu đen nhám hiện đại, vận hành êm', 'DANG_KINH_DOANH', 11, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0033') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0033', N'Tủ lạnh Toshiba Inverter 511L', 'DM004', 'TH012', N'Multi Door 4 cánh 511 lít, Origin Inverter, PureB', 18990000.00, N'GR-RF610WE', N'Cái', N'2 dàn lạnh độc lập, giữ ẩm rau củ tối ưu', 'DANG_KINH_DOANH', 6, 0, 2);
GO
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0005') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0005', N'Máy giặt LG Inverter 9kg', 'DM005', 'TH004', N'Cửa trước 9kg, AI DD, giặt hơi nước Steam', 9490000.00, N'FV1409S4W', N'Cái', N'Động cơ truyền động trực tiếp bền bỉ', 'DANG_KINH_DOANH', 10, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0034') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0034', N'Máy giặt LG AI DD 11kg FV1411S4P', 'DM005', 'TH004', N'Cửa trước 11kg, TurboWash 360, kết nối ThinQ', 13490000.00, N'FV1411S4P', N'Cái', N'Giặt sạch nhanh 39 phút, bảo vệ sợi vải 18%', 'DANG_KINH_DOANH', 7, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0035') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0035', N'Máy giặt Electrolux UltimateCare 10kg', 'DM005', 'TH013', N'Cửa trước 10kg, EcoInverter, SensorWash AI', 11990000.00, N'EWF1024D3SC', N'Cái', N'Giặt hơi nước HygienicCare diệt 99.9% vi khuẩn', 'DANG_KINH_DOANH', 9, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0036') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0036', N'Máy giặt sấy Electrolux 11kg/7kg', 'DM005', 'TH013', N'Giặt 11kg sấy 7kg, EcoInverter, UltraMix', 19490000.00, N'EWW1142Q7WB', N'Cái', N'Hòa tan chất giặt tẩy, không để lại cặn trắng', 'DANG_KINH_DOANH', 2, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0037') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0037', N'Máy giặt Samsung EcoBubble 9.5kg', 'DM005', 'TH002', N'Cửa trước 9.5kg, AI EcoBubble, Digital Inverter', 8990000.00, N'WW95TA046AX', N'Cái', N'Bong bóng siêu mịn đánh bay vết bẩn cứng đầu', 'DANG_KINH_DOANH', 12, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0038') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0038', N'Máy giặt Toshiba Inverter 10.5kg', 'DM005', 'TH012', N'Cửa trước 10.5kg, Origin Inverter, Aroma+', 10490000.00, N'TW-T21BU115UWV', N'Cái', N'Công nghệ UFB siêu bọt khí Nano sạch sâu', 'DANG_KINH_DOANH', 8, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0006') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0006', N'Máy lạnh Panasonic 1.5HP', 'DM006', 'TH005', N'1.5 HP Inverter, lọc khí Nanoe-X, Gas R32', 12490000.00, N'CU/CS-PU12', N'Bộ', N'Làm lạnh nhanh iAuto-X, tiết kiệm điện ECO AI', 'DANG_KINH_DOANH', 8, 0, 2);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0039') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0039', N'Máy lạnh Daikin Inverter 1HP ATKF25', 'DM006', 'TH011', N'1.0 HP Inverter, phin lọc Enzyme Blue + PM2.5', 10990000.00, N'ATKF25YVMV', N'Bộ', N'Luồng gió Coanda dễ chịu, chống ẩm mốc tự động', 'DANG_KINH_DOANH', 11, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0040') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0040', N'Máy lạnh Daikin Inverter 1.5HP FTKB', 'DM006', 'TH011', N'1.5 HP Inverter, Powerful làm lạnh nhanh, R32', 13490000.00, N'FTKB35YVMV', N'Bộ', N'Bo mạch Super PCB chống sụt áp bền bỉ', 'DANG_KINH_DOANH', 9, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0041') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0041', N'Máy lạnh LG DualCool Inverter 1.5HP', 'DM006', 'TH004', N'1.5 HP Dual Inverter, lọc bụi mịn PM2.5, WiFi', 11290000.00, N'V13WIN1', N'Bộ', N'Kiểm soát năng lượng chủ động 4 mức Watt', 'DANG_KINH_DOANH', 10, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0042') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0042', N'Máy lạnh Samsung WindFree 1.5HP', 'DM006', 'TH002', N'1.5 HP WindFree 23.000 lỗ khí siêu nhỏ, AI Auto', 12990000.00, N'AR13CYFAAWKNSV', N'Bộ', N'Làm lạnh không gió buốt, êm ái cho phòng ngủ', 'DANG_KINH_DOANH', 2, 0, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0043') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0043', N'Máy lạnh Toshiba Inverter 1HP RAS', 'DM006', 'TH012', N'1.0 HP Hybrid Inverter, chống bám bẩn Magic Coil', 9490000.00, N'RAS-H10Z1KCVG', N'Bộ', N'Lọc khí Ultra Fresh diệt khuẩn, vận hành êm', 'NGUNG_KINH_DOANH', 1, 0, 1);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0007') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0007', N'Tai nghe Sony WH-CH520', 'DM007', 'TH006', N'Bluetooth 5.2, pin 50 giờ, sạc nhanh USB-C', 1250000.00, N'WH-CH520', N'Cái', N'Tai nghe không dây siêu nhẹ, kết nối đa điểm', 'DANG_KINH_DOANH', 24, 0, 5);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0044') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0044', N'Tai nghe Sony WH-1000XM5', 'DM007', 'TH006', N'Chống ồn chủ động 8 micro, pin 30 giờ, LDAC', 7490000.00, N'WH-1000XM5', N'Cái', N'Tai nghe chống ồn cao cấp hàng đầu của Sony', 'DANG_KINH_DOANH', 12, 1, 3);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0045') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0045', N'Tai nghe Apple AirPods Pro 2 USB-C', 'DM007', 'TH001', N'Chip H2, chống ồn chủ động ANC, hộp sạc MagSafe', 5690000.00, N'MTJV3ZA/A', N'Cái', N'Âm thanh không gian cá nhân hóa, kháng bụi IP54', 'DANG_KINH_DOANH', 20, 0, 5);
GO
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0046') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0046', N'Sạc nhanh Anker 735 GaNPrime 65W', 'DM007', 'TH014', N'3 cổng (2 USB-C + 1 USB-A), công suất 65W GaN II', 990000.00, N'A2667', N'Cái', N'Sạc cùng lúc Laptop, điện thoại và tai nghe', 'DANG_KINH_DOANH', 35, 0, 8);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0047') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0047', N'Pin dự phòng Anker 737 24000mAh 140W', 'DM007', 'TH014', N'24.000mAh, sạc 2 chiều PD 3.1 140W, màn hình LED', 2990000.00, N'A1289', N'Cái', N'Sạc nhanh cho MacBook Pro, laptop và smartphone', 'DANG_KINH_DOANH', 16, 0, 4);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0048') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0048', N'Cáp sạc nhanh Anker PowerLine III', 'DM007', 'TH014', N'USB-C to USB-C dài 1.8m, hỗ trợ PD 100W, bọc dù', 290000.00, N'A8856', N'Cái', N'Chịu lực uốn gập 25.000 lần, truyền dữ liệu ổn', 'DANG_KINH_DOANH', 45, 0, 10);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0049') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0049', N'Chuột không dây Samsung Bluetooth', 'DM007', 'TH002', N'Bluetooth 5.0, DPI 1600, thiết kế công thái học', 490000.00, N'EJ-M3400', N'Cái', N'Gọn nhẹ cho laptop, pin dùng đến 12 tháng', 'HET_HANG', 0, 0, 5);
IF NOT EXISTS (SELECT 1 FROM dbo.SanPham WHERE maSP = 'SP0050') INSERT INTO dbo.SanPham (maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu) VALUES ('SP0050', N'Sạc dự phòng Xiaomi 20000mAh 50W', 'DM007', 'TH009', N'20.000mAh, cổng Type-C 50W, sạc 3 thiết bị cùng lúc', 1090000.00, N'PB200SZM', N'Cái', N'Chế độ sạc dòng thấp cho tai nghe & đồng hồ', 'DANG_KINH_DOANH', 28, 0, 6);
GO

-- 8. KhuyenMai (12 chuong trinh du 4 trang thai thoi gian thuc)
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000001') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000001', N'Ưu đãi điện máy 5%', 5.00, DATEADD(DAY, -16, SYSDATETIME()), DATEADD(DAY, 60, SYSDATETIME()), N'Giảm 5% cho điện thoại và tủ lạnh chọn lọc', 'PHAN_TRAM', 0.00, 0, NULL, 0.00, 0);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000002') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000002', N'Giảm trực tiếp 1 triệu', 0.00, DATEADD(DAY, -12, SYSDATETIME()), DATEADD(DAY, 45, SYSDATETIME()), N'Giảm thẳng 1.000.000đ cho các dòng Tivi 4K & QLED', 'SO_TIEN', 1000000.00, 0, NULL, 0.00, 0);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000003') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000003', N'Tri ân khách VIP 12%', 12.00, DATEADD(DAY, -7, SYSDATETIME()), DATEADD(DAY, 60, SYSDATETIME()), N'Khuyến mãi riêng cho thành viên có mã VIP2026, đơn từ 10 triệu', 'PHAN_TRAM', 0.00, 1, 'VIP2026', 10000000.00, 1);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000004') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000004', N'Lễ hội Laptop Back to Work 8%', 8.00, DATEADD(DAY, -20, SYSDATETIME()), DATEADD(DAY, 40, SYSDATETIME()), N'Giảm 8% cho các dòng Laptop văn phòng & đồ họa', 'PHAN_TRAM', 0.00, 0, NULL, 0.00, 0);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000005') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000005', N'Mùa hè mát lạnh - Giảm 800K', 0.00, DATEADD(DAY, -14, SYSDATETIME()), DATEADD(DAY, 35, SYSDATETIME()), N'Giảm trực tiếp 800.000đ cho máy lạnh Inverter lắp đặt mới', 'SO_TIEN', 800000.00, 0, NULL, 0.00, 0);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000006') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000006', N'Combo phụ kiện công nghệ 15%', 15.00, DATEADD(DAY, -19, SYSDATETIME()), DATEADD(DAY, 30, SYSDATETIME()), N'Giảm 15% cho tai nghe, sạc nhanh và pin dự phòng chính hãng', 'PHAN_TRAM', 0.00, 0, NULL, 0.00, 0);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000007') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000007', N'Flash Sale Cuối Tuần 10%', 10.00, DATEADD(DAY, -6, SYSDATETIME()), DATEADD(DAY, 2, SYSDATETIME()), N'Ưu đãi chớp nhoáng sắp kết thúc trong 48 giờ, nhập mã FLASH10', 'PHAN_TRAM', 0.00, 1, 'FLASH10', 5000000.00, 0);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000008') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000008', N'Giảm nóng 1.5 triệu điện lạnh', 0.00, DATEADD(DAY, -7, SYSDATETIME()), DATEADD(DAY, 1, SYSDATETIME()), N'Giảm mạnh 1.500.000đ cho tủ lạnh dung tích lớn & máy giặt sấy', 'SO_TIEN', 1500000.00, 0, NULL, 15000000.00, 0);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000009') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000009', N'Đón năm mới 2027 - Giảm 10%', 10.00, DATEADD(DAY, 7, SYSDATETIME()), DATEADD(DAY, 37, SYSDATETIME()), N'Chương trình sắp diễn ra cho toàn bộ điện thoại & Tivi cao cấp', 'PHAN_TRAM', 0.00, 0, NULL, 0.00, 0);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000010') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000010', N'Voucher Thành viên mới 500K', 0.00, DATEADD(DAY, 10, SYSDATETIME()), DATEADD(DAY, 45, SYSDATETIME()), N'Ưu đãi sắp diễn ra dành cho thành viên nhập mã NEWMEM500', 'SO_TIEN', 500000.00, 1, 'NEWMEM500', 3000000.00, 1);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000011') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000011', N'Xả kho tháng trước 7%', 7.00, DATEADD(DAY, -55, SYSDATETIME()), DATEADD(DAY, -17, SYSDATETIME()), N'Chương trình đã kết thúc áp dụng cho gia dụng & Tivi tháng trước', 'PHAN_TRAM', 0.00, 0, NULL, 0.00, 0);
IF NOT EXISTS (SELECT 1 FROM dbo.KhuyenMai WHERE maKM = 'KM00000012') INSERT INTO dbo.KhuyenMai (maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc, moTaKM, loaiGiam, soTienGiam, canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien) VALUES ('KM00000012', N'Tuần lễ công nghệ - Giảm 1.2tr', 0.00, DATEADD(DAY, -40, SYSDATETIME()), DATEADD(DAY, -8, SYSDATETIME()), N'Chương trình đã kết thúc cho điện thoại flagship và laptop', 'SO_TIEN', 1200000.00, 1, 'TECH1200', 12000000.00, 0);
GO

-- 9. SanPhamKhuyenMai (70 lien ket)
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0001' AND maKM = 'KM00000001') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0001', 'KM00000001');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0004' AND maKM = 'KM00000001') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0004', 'KM00000001');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0008' AND maKM = 'KM00000001') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0008', 'KM00000001');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0010' AND maKM = 'KM00000001') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0010', 'KM00000001');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0011' AND maKM = 'KM00000001') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0011', 'KM00000001');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0012' AND maKM = 'KM00000001') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0012', 'KM00000001');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0014' AND maKM = 'KM00000001') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0014', 'KM00000001');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0030' AND maKM = 'KM00000001') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0030', 'KM00000001');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0032' AND maKM = 'KM00000001') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0032', 'KM00000001');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0003' AND maKM = 'KM00000002') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0003', 'KM00000002');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0022' AND maKM = 'KM00000002') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0022', 'KM00000002');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0023' AND maKM = 'KM00000002') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0023', 'KM00000002');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0024' AND maKM = 'KM00000002') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0024', 'KM00000002');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0025' AND maKM = 'KM00000002') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0025', 'KM00000002');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0027' AND maKM = 'KM00000002') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0027', 'KM00000002');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0001' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0001', 'KM00000003');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0002' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0002', 'KM00000003');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0008' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0008', 'KM00000003');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0010' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0010', 'KM00000003');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0015' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0015', 'KM00000003');
GO
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0016' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0016', 'KM00000003');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0022' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0022', 'KM00000003');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0023' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0023', 'KM00000003');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0028' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0028', 'KM00000003');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0031' AND maKM = 'KM00000003') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0031', 'KM00000003');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0002' AND maKM = 'KM00000004') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0002', 'KM00000004');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0015' AND maKM = 'KM00000004') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0015', 'KM00000004');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0017' AND maKM = 'KM00000004') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0017', 'KM00000004');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0018' AND maKM = 'KM00000004') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0018', 'KM00000004');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0019' AND maKM = 'KM00000004') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0019', 'KM00000004');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0020' AND maKM = 'KM00000004') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0020', 'KM00000004');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0006' AND maKM = 'KM00000005') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0006', 'KM00000005');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0039' AND maKM = 'KM00000005') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0039', 'KM00000005');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0040' AND maKM = 'KM00000005') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0040', 'KM00000005');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0041' AND maKM = 'KM00000005') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0041', 'KM00000005');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0042' AND maKM = 'KM00000005') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0042', 'KM00000005');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0007' AND maKM = 'KM00000006') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0007', 'KM00000006');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0044' AND maKM = 'KM00000006') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0044', 'KM00000006');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0045' AND maKM = 'KM00000006') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0045', 'KM00000006');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0046' AND maKM = 'KM00000006') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0046', 'KM00000006');
GO
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0047' AND maKM = 'KM00000006') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0047', 'KM00000006');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0048' AND maKM = 'KM00000006') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0048', 'KM00000006');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0050' AND maKM = 'KM00000006') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0050', 'KM00000006');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0012' AND maKM = 'KM00000007') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0012', 'KM00000007');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0013' AND maKM = 'KM00000007') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0013', 'KM00000007');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0034' AND maKM = 'KM00000007') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0034', 'KM00000007');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0035' AND maKM = 'KM00000007') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0035', 'KM00000007');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0037' AND maKM = 'KM00000007') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0037', 'KM00000007');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0038' AND maKM = 'KM00000007') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0038', 'KM00000007');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0028' AND maKM = 'KM00000008') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0028', 'KM00000008');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0029' AND maKM = 'KM00000008') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0029', 'KM00000008');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0031' AND maKM = 'KM00000008') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0031', 'KM00000008');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0033' AND maKM = 'KM00000008') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0033', 'KM00000008');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0036' AND maKM = 'KM00000008') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0036', 'KM00000008');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0008' AND maKM = 'KM00000009') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0008', 'KM00000009');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0010' AND maKM = 'KM00000009') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0010', 'KM00000009');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0022' AND maKM = 'KM00000009') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0022', 'KM00000009');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0025' AND maKM = 'KM00000009') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0025', 'KM00000009');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0011' AND maKM = 'KM00000010') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0011', 'KM00000010');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0013' AND maKM = 'KM00000010') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0013', 'KM00000010');
GO
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0045' AND maKM = 'KM00000010') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0045', 'KM00000010');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0005' AND maKM = 'KM00000011') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0005', 'KM00000011');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0035' AND maKM = 'KM00000011') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0035', 'KM00000011');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0037' AND maKM = 'KM00000011') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0037', 'KM00000011');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0024' AND maKM = 'KM00000011') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0024', 'KM00000011');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0030' AND maKM = 'KM00000011') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0030', 'KM00000011');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0001' AND maKM = 'KM00000012') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0001', 'KM00000012');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0015' AND maKM = 'KM00000012') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0015', 'KM00000012');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0018' AND maKM = 'KM00000012') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0018', 'KM00000012');
IF NOT EXISTS (SELECT 1 FROM dbo.SanPhamKhuyenMai WHERE maSP = 'SP0020' AND maKM = 'KM00000012') INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES ('SP0020', 'KM00000012');
GO

-- 10. PhanCongCa (36 ca lam viec quanh ngay hien tai tren 2 ca co dinh CA001, CA002)
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0011') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -5, CAST(GETDATE() AS DATE)) AND maNV = 'NV0002' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0011', DATEADD(DAY, -5, CAST(GETDATE() AS DATE)), 'NV0002', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0012') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -5, CAST(GETDATE() AS DATE)) AND maNV = 'NV0005' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0012', DATEADD(DAY, -5, CAST(GETDATE() AS DATE)), 'NV0005', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0013') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -5, CAST(GETDATE() AS DATE)) AND maNV = 'NV0006' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0013', DATEADD(DAY, -5, CAST(GETDATE() AS DATE)), 'NV0006', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0014') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -4, CAST(GETDATE() AS DATE)) AND maNV = 'NV0003' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0014', DATEADD(DAY, -4, CAST(GETDATE() AS DATE)), 'NV0003', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0015') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -4, CAST(GETDATE() AS DATE)) AND maNV = 'NV0007' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0015', DATEADD(DAY, -4, CAST(GETDATE() AS DATE)), 'NV0007', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0016') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -4, CAST(GETDATE() AS DATE)) AND maNV = 'NV0008' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0016', DATEADD(DAY, -4, CAST(GETDATE() AS DATE)), 'NV0008', 'CA002', 'DA_PHAN_CONG');
GO
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0017') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -3, CAST(GETDATE() AS DATE)) AND maNV = 'NV0005' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0017', DATEADD(DAY, -3, CAST(GETDATE() AS DATE)), 'NV0005', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0018') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -3, CAST(GETDATE() AS DATE)) AND maNV = 'NV0006' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0018', DATEADD(DAY, -3, CAST(GETDATE() AS DATE)), 'NV0006', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0019') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -3, CAST(GETDATE() AS DATE)) AND maNV = 'NV0009' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0019', DATEADD(DAY, -3, CAST(GETDATE() AS DATE)), 'NV0009', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0020') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AND maNV = 'NV0002' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0020', DATEADD(DAY, -2, CAST(GETDATE() AS DATE)), 'NV0002', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0021') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AND maNV = 'NV0008' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0021', DATEADD(DAY, -2, CAST(GETDATE() AS DATE)), 'NV0008', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0022') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AND maNV = 'NV0004' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0022', DATEADD(DAY, -2, CAST(GETDATE() AS DATE)), 'NV0004', 'CA002', 'DA_PHAN_CONG');
GO
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0023') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AND maNV = 'NV0001' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0023', DATEADD(DAY, -1, CAST(GETDATE() AS DATE)), 'NV0001', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0024') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AND maNV = 'NV0005' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0024', DATEADD(DAY, -1, CAST(GETDATE() AS DATE)), 'NV0005', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0025') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AND maNV = 'NV0007' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0025', DATEADD(DAY, -1, CAST(GETDATE() AS DATE)), 'NV0007', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0026') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AND maNV = 'NV0005' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0026', DATEADD(DAY, 0, CAST(GETDATE() AS DATE)), 'NV0005', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0027') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AND maNV = 'NV0006' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0027', DATEADD(DAY, 0, CAST(GETDATE() AS DATE)), 'NV0006', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0028') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AND maNV = 'NV0008' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0028', DATEADD(DAY, 0, CAST(GETDATE() AS DATE)), 'NV0008', 'CA002', 'DA_PHAN_CONG');
GO
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0029') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AND maNV = 'NV0009' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0029', DATEADD(DAY, 0, CAST(GETDATE() AS DATE)), 'NV0009', 'CA001', 'DA_HUY');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0030') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 1, CAST(GETDATE() AS DATE)) AND maNV = 'NV0003' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0030', DATEADD(DAY, 1, CAST(GETDATE() AS DATE)), 'NV0003', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0031') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 1, CAST(GETDATE() AS DATE)) AND maNV = 'NV0007' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0031', DATEADD(DAY, 1, CAST(GETDATE() AS DATE)), 'NV0007', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0032') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 1, CAST(GETDATE() AS DATE)) AND maNV = 'NV0009' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0032', DATEADD(DAY, 1, CAST(GETDATE() AS DATE)), 'NV0009', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0033') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 2, CAST(GETDATE() AS DATE)) AND maNV = 'NV0001' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0033', DATEADD(DAY, 2, CAST(GETDATE() AS DATE)), 'NV0001', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0034') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 2, CAST(GETDATE() AS DATE)) AND maNV = 'NV0002' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0034', DATEADD(DAY, 2, CAST(GETDATE() AS DATE)), 'NV0002', 'CA002', 'DA_PHAN_CONG');
GO
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0035') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 2, CAST(GETDATE() AS DATE)) AND maNV = 'NV0005' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0035', DATEADD(DAY, 2, CAST(GETDATE() AS DATE)), 'NV0005', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0036') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 3, CAST(GETDATE() AS DATE)) AND maNV = 'NV0004' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0036', DATEADD(DAY, 3, CAST(GETDATE() AS DATE)), 'NV0004', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0037') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 3, CAST(GETDATE() AS DATE)) AND maNV = 'NV0006' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0037', DATEADD(DAY, 3, CAST(GETDATE() AS DATE)), 'NV0006', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0038') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 3, CAST(GETDATE() AS DATE)) AND maNV = 'NV0008' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0038', DATEADD(DAY, 3, CAST(GETDATE() AS DATE)), 'NV0008', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0039') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 4, CAST(GETDATE() AS DATE)) AND maNV = 'NV0002' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0039', DATEADD(DAY, 4, CAST(GETDATE() AS DATE)), 'NV0002', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0040') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 4, CAST(GETDATE() AS DATE)) AND maNV = 'NV0003' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0040', DATEADD(DAY, 4, CAST(GETDATE() AS DATE)), 'NV0003', 'CA002', 'DA_PHAN_CONG');
GO
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0041') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 4, CAST(GETDATE() AS DATE)) AND maNV = 'NV0009' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0041', DATEADD(DAY, 4, CAST(GETDATE() AS DATE)), 'NV0009', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0042') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 5, CAST(GETDATE() AS DATE)) AND maNV = 'NV0005' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0042', DATEADD(DAY, 5, CAST(GETDATE() AS DATE)), 'NV0005', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0043') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 5, CAST(GETDATE() AS DATE)) AND maNV = 'NV0007' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0043', DATEADD(DAY, 5, CAST(GETDATE() AS DATE)), 'NV0007', 'CA002', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0044') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 5, CAST(GETDATE() AS DATE)) AND maNV = 'NV0006' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0044', DATEADD(DAY, 5, CAST(GETDATE() AS DATE)), 'NV0006', 'CA002', 'DA_HUY');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0045') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 6, CAST(GETDATE() AS DATE)) AND maNV = 'NV0001' AND maCa = 'CA001' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0045', DATEADD(DAY, 6, CAST(GETDATE() AS DATE)), 'NV0001', 'CA001', 'DA_PHAN_CONG');
IF NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE maPhanCong = 'PC0046') AND NOT EXISTS (SELECT 1 FROM dbo.PhanCongCa WHERE ngayLam = DATEADD(DAY, 6, CAST(GETDATE() AS DATE)) AND maNV = 'NV0008' AND maCa = 'CA002' AND trangThai = 'DA_PHAN_CONG') INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) VALUES ('PC0046', DATEADD(DAY, 6, CAST(GETDATE() AS DATE)), 'NV0008', 'CA002', 'DA_PHAN_CONG');
GO
GO

-- 11. LichSuSanPham (18 ban ghi nhat ky san pham)
IF NOT EXISTS (SELECT 1 FROM dbo.LichSuSanPham)
BEGIN
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0008', 'THEM', 'NV0001', DATEADD(DAY, -28, SYSDATETIME()), NULL, N'{"tenSP":"iPhone 16 Pro Max 256GB","giaNiemYet":33990000,"soLuongTon":12}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0010', 'THEM', 'NV0001', DATEADD(DAY, -27, SYSDATETIME()), NULL, N'{"tenSP":"Samsung Galaxy S24 Ultra 256GB","giaNiemYet":27990000,"soLuongTon":15}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0010', 'SUA', 'NV0001', DATEADD(DAY, -20, SYSDATETIME()), N'{"giaNiemYet":27990000}', N'{"giaNiemYet":26990000,"lyDo":"Điều chỉnh giá niêm yết quý mới"}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0015', 'THEM', 'NV0001', DATEADD(DAY, -26, SYSDATETIME()), NULL, N'{"tenSP":"MacBook Air 13 inch M3 16GB/256GB","giaNiemYet":27490000,"soLuongTon":10}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0018', 'THEM', 'NV0004', DATEADD(DAY, -25, SYSDATETIME()), NULL, N'{"tenSP":"Asus Vivobook 15 OLED A1505VA","giaNiemYet":17990000,"soLuongTon":15}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0018', 'SUA', 'NV0004', DATEADD(DAY, -16, SYSDATETIME()), N'{"giaNiemYet":17990000}', N'{"giaNiemYet":17490000,"lyDo":"Cập nhật giá nhập đợt 2"}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0021', 'SUA', 'NV0001', DATEADD(DAY, -12, SYSDATETIME()), N'{"soLuongTon":2,"tinhTrang":"DANG_KINH_DOANH"}', N'{"soLuongTon":0,"tinhTrang":"HET_HANG"}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0022', 'THEM', 'NV0004', DATEADD(DAY, -24, SYSDATETIME()), NULL, N'{"tenSP":"Samsung QLED 4K 65 inch QA65Q70D","giaNiemYet":21900000,"soLuongTon":9}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0023', 'THEM', 'NV0001', DATEADD(DAY, -23, SYSDATETIME()), NULL, N'{"tenSP":"LG OLED evo 4K 55 inch C4","giaNiemYet":31900000,"soLuongTon":6}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0026', 'SUA', 'NV0001', DATEADD(DAY, -14, SYSDATETIME()), N'{"tinhTrang":"DANG_KINH_DOANH"}', N'{"tinhTrang":"NGUNG_KINH_DOANH","lyDo":"Hãng ngưng phân phối dòng 2023"}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0028', 'THEM', 'NV0004', DATEADD(DAY, -21, SYSDATETIME()), NULL, N'{"tenSP":"Tủ lạnh Panasonic Multi Door 540L","giaNiemYet":27900000,"soLuongTon":5}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0035', 'THEM', 'NV0004', DATEADD(DAY, -19, SYSDATETIME()), NULL, N'{"tenSP":"Máy giặt Electrolux UltimateCare 10kg","giaNiemYet":11990000,"soLuongTon":10}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0039', 'THEM', 'NV0001', DATEADD(DAY, -17, SYSDATETIME()), NULL, N'{"tenSP":"Máy lạnh Daikin Inverter 1HP ATKF25","giaNiemYet":10990000,"soLuongTon":14}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0043', 'XOA', 'NV0001', DATEADD(DAY, -11, SYSDATETIME()), N'{"tinhTrang":"DANG_KINH_DOANH"}', N'{"tinhTrang":"NGUNG_KINH_DOANH","lyDo":"Chuyển mẫu mới tiết kiệm điện hơn"}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0045', 'THEM', 'NV0004', DATEADD(DAY, -15, SYSDATETIME()), NULL, N'{"tenSP":"Tai nghe Apple AirPods Pro 2 USB-C","giaNiemYet":5690000,"soLuongTon":25}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0046', 'SUA', 'NV0004', DATEADD(DAY, -9, SYSDATETIME()), N'{"soLuongTon":20}', N'{"soLuongTon":35,"lyDo":"Nhập bổ sung lô phụ kiện Anker"}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0049', 'SUA', 'NV0001', DATEADD(DAY, -6, SYSDATETIME()), N'{"soLuongTon":3,"tinhTrang":"DANG_KINH_DOANH"}', N'{"soLuongTon":0,"tinhTrang":"HET_HANG"}');
    INSERT INTO dbo.LichSuSanPham (maSP, hanhDong, maNV, thoiDiem, duLieuCu, duLieuMoi) VALUES ('SP0009', 'SUA', 'NV0001', DATEADD(DAY, -3, SYSDATETIME()), N'{"soLuongTon":5}', N'{"soLuongTon":2,"lyDo":"Kiểm kê tồn kho cuối tuần"}');
END
GO

-- 12 & 13. DonHang, ChiTietDonHang, HoaDon, ChiTietHoaDon (36 giao dich 30 ngay gan nhat)
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000101')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000101') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000101', DATEADD(MINUTE, 15, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -28, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Giao hàng tận nơi', 'KH00000002', 'NV0002');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000101', DATEADD(MINUTE, 15, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -28, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000002', 'NV0002', 'DH00000101', NULL, NULL, 9355700.00, 50);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000101' AND maSP = 'SP0005') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000101', 'SP0005', 1, 9490000.00, 'SN-LG9KG-260101');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000101', 'SP0005', 'KM00000011', 1, 9490000.00, 'SN-LG9KG-260101', 711216.76);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000101' AND maSP = 'SP0048') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000101', 'SP0048', 2, 290000.00, 'SN-SP0048-101A, SN-SP0048-101B');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000101', 'SP0048', NULL, 2, 290000.00, 'SN-SP0048-101A, SN-SP0048-101B', 3083.24);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000102')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000102') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000102', DATEADD(MINUTE, 40, DATEADD(HOUR, 14, CAST(DATEADD(DAY, -27, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách mua trực tiếp tại quầy', 'VL00000000', 'NV0003');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000102', DATEADD(MINUTE, 40, DATEADD(HOUR, 14, CAST(DATEADD(DAY, -27, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'VL00000000', 'NV0003', 'DH00000102', 8500000.00, 220000.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000102' AND maSP = 'SP0013') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000102', 'SP0013', 1, 7290000.00, '354829100102001');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000102', 'SP0013', NULL, 1, 7290000.00, '354829100102001', 0.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000102' AND maSP = 'SP0046') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000102', 'SP0046', 1, 990000.00, 'SN-SP0046-102A');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000102', 'SP0046', NULL, 1, 990000.00, 'SN-SP0046-102A', 0.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000103')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000103') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000103', DATEADD(MINUTE, 20, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -25, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách kiểm tra máy kỹ tại quầy', 'KH00000003', 'NV0005');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000103', DATEADD(MINUTE, 20, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -25, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000003', 'NV0005', 'DH00000103', NULL, NULL, 31880000.00, 100);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000103' AND maSP = 'SP0015') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000103', 'SP0015', 1, 27490000.00, 'C02M3AIR260103');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000103', 'SP0015', 'KM00000012', 1, 27490000.00, 'C02M3AIR260103', 1282207.62);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000103' AND maSP = 'SP0045') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000103', 'SP0045', 1, 5690000.00, 'AP2USBC260103');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000103', 'SP0045', NULL, 1, 5690000.00, 'AP2USBC260103', 17792.38);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000104')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000104') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000104', DATEADD(MINUTE, 10, DATEADD(HOUR, 16, CAST(DATEADD(DAY, -24, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Hỗ trợ cài đặt Smart TV', 'KH00000005', 'NV0006');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000104', DATEADD(MINUTE, 10, DATEADD(HOUR, 16, CAST(DATEADD(DAY, -24, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000005', 'NV0006', 'DH00000104', NULL, NULL, 10685700.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000104' AND maSP = 'SP0024') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000104', 'SP0024', 1, 11490000.00, 'SN-LG50NANO-104');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000104', 'SP0024', 'KM00000011', 1, 11490000.00, 'SN-LG50NANO-104', 804300.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000105')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000105') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000105', DATEADD(MINUTE, 5, DATEADD(HOUR, 11, CAST(DATEADD(DAY, -22, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Đã bàn giao tủ lạnh và kiểm tra vận hành', 'KH00000007', 'NV0002');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000105', DATEADD(MINUTE, 5, DATEADD(HOUR, 11, CAST(DATEADD(DAY, -22, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'KH00000007', 'NV0002', 'DH00000105', 12500000.00, 60300.00, NULL, 80);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000105' AND maSP = 'SP0030') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000105', 'SP0030', 1, 12290000.00, 'SN-SS382L-105');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000105', 'SP0030', 'KM00000011', 1, 12290000.00, 'SN-SS382L-105', 933334.97);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000105' AND maSP = 'SP0050') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000105', 'SP0050', 1, 1090000.00, 'SN-SP0050-105A');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000105', 'SP0050', NULL, 1, 1090000.00, 'SN-SP0050-105A', 6965.03);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000106')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000106') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000106', DATEADD(MINUTE, 30, DATEADD(HOUR, 19, CAST(DATEADD(DAY, -21, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách vãng lai mua phụ kiện', 'VL00000000', 'NV0008');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000106', DATEADD(MINUTE, 30, DATEADD(HOUR, 19, CAST(DATEADD(DAY, -21, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'VL00000000', 'NV0008', 'DH00000106', 3500000.00, 10000.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000106' AND maSP = 'SP0007') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000106', 'SP0007', 2, 1250000.00, 'SN-SONY520-106A, SN-SONY520-106B');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000106', 'SP0007', NULL, 2, 1250000.00, 'SN-SONY520-106A, SN-SONY520-106B', 0.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000106' AND maSP = 'SP0046') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000106', 'SP0046', 1, 990000.00, 'SN-SP0046-106A');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000106', 'SP0046', NULL, 1, 990000.00, 'SN-SP0046-106A', 0.00);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000107')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000107') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000107', DATEADD(MINUTE, 45, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -19, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách VIP nâng cấp laptop', 'KH00000009', 'NV0005');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000107', DATEADD(MINUTE, 45, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -19, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000009', 'NV0005', 'DH00000107', NULL, NULL, 19080000.00, 200);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000107' AND maSP = 'SP0018') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000107', 'SP0018', 1, 17490000.00, 'SN-ASUS15O-107');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000107', 'SP0018', 'KM00000012', 1, 17490000.00, 'SN-ASUS15O-107', 1368983.40);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000107' AND maSP = 'SP0047') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000107', 'SP0047', 1, 2990000.00, 'SN-ANKER737-107');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000107', 'SP0047', NULL, 1, 2990000.00, 'SN-ANKER737-107', 31016.60);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000108')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000108') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000108', DATEADD(MINUTE, 20, DATEADD(HOUR, 15, CAST(DATEADD(DAY, -18, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Tặng kèm cáp nguồn', 'KH00000004', 'NV0003');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000108', DATEADD(MINUTE, 20, DATEADD(HOUR, 15, CAST(DATEADD(DAY, -18, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000004', 'NV0003', 'DH00000108', NULL, NULL, 11150700.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000108' AND maSP = 'SP0035') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000108', 'SP0035', 1, 11990000.00, 'SN-ELEC10KG-108');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000108', 'SP0035', 'KM00000011', 1, 11990000.00, 'SN-ELEC10KG-108', 839300.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000109')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000109') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000109', DATEADD(MINUTE, 15, DATEADD(HOUR, 13, CAST(DATEADD(DAY, -17, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách nhận máy ngay', 'KH00000006', 'NV0007');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000109', DATEADD(MINUTE, 15, DATEADD(HOUR, 13, CAST(DATEADD(DAY, -17, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'KH00000006', 'NV0007', 'DH00000109', 16000000.00, 346700.00, NULL, 40);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000109' AND maSP = 'SP0020') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000109', 'SP0020', 1, 16790000.00, 'SN-HPPAV15-109');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000109', 'SP0020', 'KM00000004', 1, 16790000.00, 'SN-HPPAV15-109', 1382571.70);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000109' AND maSP = 'SP0048') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000109', 'SP0048', 1, 290000.00, 'SN-SP0048-109A');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000109', 'SP0048', 'KM00000006', 1, 290000.00, 'SN-SP0048-109A', 44128.30);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000110')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000110') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000110', DATEADD(MINUTE, 50, DATEADD(HOUR, 17, CAST(DATEADD(DAY, -16, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Thanh toán VietQR thành công', 'VL00000000', 'NV0006');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000110', DATEADD(MINUTE, 50, DATEADD(HOUR, 17, CAST(DATEADD(DAY, -16, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'VL00000000', 'NV0006', 'DH00000110', NULL, NULL, 10416500.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000110' AND maSP = 'SP0011') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000110', 'SP0011', 1, 9490000.00, '356192000110001');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000110', 'SP0011', NULL, 1, 9490000.00, '356192000110001', 0.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000110' AND maSP = 'SP0050') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000110', 'SP0050', 1, 1090000.00, 'SN-SP0050-110A');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000110', 'SP0050', 'KM00000006', 1, 1090000.00, 'SN-SP0050-110A', 163500.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000111')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000111') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000111', DATEADD(MINUTE, 35, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -15, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Đặt giao lắp đặt trong ngày', 'KH00000008', 'NV0002');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000111', DATEADD(MINUTE, 35, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -15, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000008', 'NV0002', 'DH00000111', NULL, NULL, 19723500.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000111' AND maSP = 'SP0001') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000111', 'SP0001', 1, 18990000.00, '352981110111001');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000111', 'SP0001', 'KM00000001', 1, 18990000.00, '352981110111001', 949500.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000111' AND maSP = 'SP0046') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000111', 'SP0046', 2, 990000.00, 'SN-SP0046-111A, SN-SP0046-111B');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000111', 'SP0046', 'KM00000006', 2, 990000.00, 'SN-SP0046-111A, SN-SP0046-111B', 297000.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000112')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000112') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000112', DATEADD(MINUTE, 25, DATEADD(HOUR, 18, CAST(DATEADD(DAY, -14, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Đã kiểm tra đủ phụ kiện', 'KH00000010', 'NV0009');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000112', DATEADD(MINUTE, 25, DATEADD(HOUR, 18, CAST(DATEADD(DAY, -14, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'KH00000010', 'NV0009', 'DH00000112', 11000000.00, 105000.00, NULL, 30);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000112' AND maSP = 'SP0004') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000112', 'SP0004', 1, 11500000.00, 'SN-PANA322-112');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000112', 'SP0004', 'KM00000001', 1, 11500000.00, 'SN-PANA322-112', 605000.00);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000113')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000113') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000113', DATEADD(MINUTE, 10, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -13, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách mua trả thẳng', 'KH00000011', 'NV0005');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000113', DATEADD(MINUTE, 10, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -13, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000011', 'NV0005', 'DH00000113', NULL, NULL, 39890000.00, 100);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000113' AND maSP = 'SP0016') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000113', 'SP0016', 1, 39990000.00, 'C02M4PRO260113');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000113', 'SP0016', NULL, 1, 39990000.00, 'C02M4PRO260113', 100000.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000114')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000114') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000114', DATEADD(MINUTE, 55, DATEADD(HOUR, 14, CAST(DATEADD(DAY, -12, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Lắp đặt điều hòa miễn phí công', 'KH00000012', 'NV0007');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000114', DATEADD(MINUTE, 55, DATEADD(HOUR, 14, CAST(DATEADD(DAY, -12, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000012', 'NV0007', 'DH00000114', NULL, NULL, 22880000.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000114' AND maSP = 'SP0039') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000114', 'SP0039', 1, 10990000.00, 'SN-DK1HP-114');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000114', 'SP0039', 'KM00000005', 1, 10990000.00, 'SN-DK1HP-114', 800000.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000114' AND maSP = 'SP0040') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000114', 'SP0040', 1, 13490000.00, 'SN-DK15HP-114');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000114', 'SP0040', 'KM00000005', 1, 13490000.00, 'SN-DK15HP-114', 800000.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000115')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000115') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000115', DATEADD(MINUTE, 40, DATEADD(HOUR, 11, CAST(DATEADD(DAY, -11, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách vãng lai mua phụ kiện', 'VL00000000', 'NV0003');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000115', DATEADD(MINUTE, 40, DATEADD(HOUR, 11, CAST(DATEADD(DAY, -11, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'VL00000000', 'NV0003', 'DH00000115', 5500000.00, 170500.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000115' AND maSP = 'SP0045') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000115', 'SP0045', 1, 5690000.00, 'AP2USBC260115');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000115', 'SP0045', 'KM00000006', 1, 5690000.00, 'AP2USBC260115', 853500.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000115' AND maSP = 'SP0048') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000115', 'SP0048', 2, 290000.00, 'SN-SP0048-115A, SN-SP0048-115B');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000115', 'SP0048', 'KM00000006', 2, 290000.00, 'SN-SP0048-115A, SN-SP0048-115B', 87000.00);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000116')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000116') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000116', DATEADD(MINUTE, 30, DATEADD(HOUR, 16, CAST(DATEADD(DAY, -10, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Giao Tivi tầng 4 có thang máy', 'KH00000013', 'NV0008');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000116', DATEADD(MINUTE, 30, DATEADD(HOUR, 16, CAST(DATEADD(DAY, -10, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000013', 'NV0008', 'DH00000116', NULL, NULL, 20890000.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000116' AND maSP = 'SP0003') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000116', 'SP0003', 1, 12900000.00, 'SN-SS55DU-116');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000116', 'SP0003', 'KM00000002', 1, 12900000.00, 'SN-SS55DU-116', 1000000.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000116' AND maSP = 'SP0027') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000116', 'SP0027', 1, 9990000.00, 'SN-XM55TV-116');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000116', 'SP0027', 'KM00000002', 1, 9990000.00, 'SN-XM55TV-116', 1000000.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000117')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000117') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000117', DATEADD(MINUTE, 5, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -9, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Đơn hàng combo phòng khách', 'KH00000014', 'NV0002');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000117', DATEADD(MINUTE, 5, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -9, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000014', 'NV0002', 'DH00000117', NULL, NULL, 27116500.00, 150);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000117' AND maSP = 'SP0022') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000117', 'SP0022', 1, 21900000.00, 'SN-SS65Q70-117');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000117', 'SP0022', 'KM00000002', 1, 21900000.00, 'SN-SS65Q70-117', 1114976.25);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000117' AND maSP = 'SP0044') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000117', 'SP0044', 1, 7490000.00, 'SN-SONYXM5-117');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000117', 'SP0044', 'KM00000006', 1, 7490000.00, 'SN-SONYXM5-117', 1158523.75);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000118')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000118') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000118', DATEADD(MINUTE, 15, DATEADD(HOUR, 19, CAST(DATEADD(DAY, -8, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách kiểm tra máy nguyên seal tại quầy', 'KH00000015', 'NV0006');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000118', DATEADD(MINUTE, 15, DATEADD(HOUR, 19, CAST(DATEADD(DAY, -8, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'KH00000015', 'NV0006', 'DH00000118', 32500000.00, 209500.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000118' AND maSP = 'SP0008') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000118', 'SP0008', 1, 33990000.00, '358812220118001');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000118', 'SP0008', 'KM00000001', 1, 33990000.00, '358812220118001', 1699500.00);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000119')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000119') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000119', DATEADD(MINUTE, 30, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -6, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Lắp máy lạnh phòng ngủ', 'KH00000016', 'NV0005');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000119', DATEADD(MINUTE, 30, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -6, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000016', 'NV0005', 'DH00000119', NULL, NULL, 11502500.00, 50);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000119' AND maSP = 'SP0041') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000119', 'SP0041', 1, 11290000.00, 'SN-LG15HP-119');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000119', 'SP0041', 'KM00000005', 1, 11290000.00, 'SN-LG15HP-119', 845401.42);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000119' AND maSP = 'SP0007') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000119', 'SP0007', 1, 1250000.00, 'SN-SONY520-119');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000119', 'SP0007', 'KM00000006', 1, 1250000.00, 'SN-SONY520-119', 192098.58);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000120')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000120') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000120', DATEADD(MINUTE, 45, DATEADD(HOUR, 15, CAST(DATEADD(DAY, -6, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách thanh toán tiền mặt', 'VL00000000', 'NV0009');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000120', DATEADD(MINUTE, 45, DATEADD(HOUR, 15, CAST(DATEADD(DAY, -6, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'VL00000000', 'NV0009', 'DH00000120', 12500000.00, 268000.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000120' AND maSP = 'SP0014') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000120', 'SP0014', 1, 11990000.00, '864219000120001');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000120', 'SP0014', 'KM00000001', 1, 11990000.00, '864219000120001', 599500.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000120' AND maSP = 'SP0046') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000120', 'SP0046', 1, 990000.00, 'SN-SP0046-120A');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000120', 'SP0046', 'KM00000006', 1, 990000.00, 'SN-SP0046-120A', 148500.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000121')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000121') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000121', DATEADD(MINUTE, 20, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -5, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Đơn khách hàng thân thiết', 'KH00000017', 'NV0002');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000121', DATEADD(MINUTE, 20, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -5, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000017', 'NV0002', 'DH00000121', NULL, NULL, 34732300.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000121' AND maSP = 'SP0019') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000121', 'SP0019', 1, 34990000.00, 'SN-ROGG16-121');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000121', 'SP0019', 'KM00000004', 1, 34990000.00, 'SN-ROGG16-121', 2799200.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000121' AND maSP = 'SP0047') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000121', 'SP0047', 1, 2990000.00, 'SN-ANKER737-121');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000121', 'SP0047', 'KM00000006', 1, 2990000.00, 'SN-ANKER737-121', 448500.00);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000122')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000122') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000122', DATEADD(MINUTE, 10, DATEADD(HOUR, 17, CAST(DATEADD(DAY, -5, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Áp dụng mã VIP2026', 'KH00000018', 'NV0007');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000122', DATEADD(MINUTE, 10, DATEADD(HOUR, 17, CAST(DATEADD(DAY, -5, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000018', 'NV0007', 'DH00000122', NULL, NULL, 28467700.00, 120);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000122' AND maSP = 'SP0010') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000122', 'SP0010', 1, 26990000.00, '359014550122001');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000122', 'SP0010', 'KM00000003', 1, 26990000.00, '359014550122001', 3338498.26);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000122' AND maSP = 'SP0045') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000122', 'SP0045', 1, 5690000.00, 'AP2USBC260122');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000122', 'SP0045', 'KM00000006', 1, 5690000.00, 'AP2USBC260122', 873801.74);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000123')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000123') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000123', DATEADD(MINUTE, 50, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -4, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Giao tủ lạnh chiều cùng ngày', 'KH00000019', 'NV0003');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000123', DATEADD(MINUTE, 50, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -4, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'KH00000019', 'NV0003', 'DH00000123', 26500000.00, 419000.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000123' AND maSP = 'SP0029') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000123', 'SP0029', 1, 19490000.00, 'SN-SS635L-123');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000123', 'SP0029', 'KM00000008', 1, 19490000.00, 'SN-SS635L-123', 1500000.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000123' AND maSP = 'SP0037') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000123', 'SP0037', 1, 8990000.00, 'SN-SS95KG-123');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000123', 'SP0037', 'KM00000007', 1, 8990000.00, 'SN-SS95KG-123', 899000.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000124')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000124') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000124', DATEADD(MINUTE, 15, DATEADD(HOUR, 14, CAST(DATEADD(DAY, -4, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách vãng lai chuyển khoản QR', 'VL00000000', 'NV0006');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000124', DATEADD(MINUTE, 15, DATEADD(HOUR, 14, CAST(DATEADD(DAY, -4, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'VL00000000', 'NV0006', 'DH00000124', NULL, NULL, 15490000.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000124' AND maSP = 'SP0025') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000124', 'SP0025', 1, 16490000.00, 'SN-SONY55S30-124');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000124', 'SP0025', 'KM00000002', 1, 16490000.00, 'SN-SONY55S30-124', 1000000.00);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000125')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000125') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000125', DATEADD(MINUTE, 0, DATEADD(HOUR, 19, CAST(DATEADD(DAY, -4, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách áp dụng mã VIP2026', 'KH00000020', 'NV0008');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000125', DATEADD(MINUTE, 0, DATEADD(HOUR, 19, CAST(DATEADD(DAY, -4, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000020', 'NV0008', 'DH00000125', NULL, NULL, 34238500.00, 200);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000125' AND maSP = 'SP0023') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000125', 'SP0023', 1, 31900000.00, 'SN-LGOLED55-125');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000125', 'SP0023', 'KM00000003', 1, 31900000.00, 'SN-LGOLED55-125', 3991026.84);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000125' AND maSP = 'SP0044') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000125', 'SP0044', 1, 7490000.00, 'SN-SONYXM5-125');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000125', 'SP0044', 'KM00000006', 1, 7490000.00, 'SN-SONYXM5-125', 1160473.16);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000126')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000126') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000126', DATEADD(MINUTE, 10, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -3, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách mua máy giặt & tai nghe', 'KH00000002', 'NV0002');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000126', DATEADD(MINUTE, 10, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -3, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000002', 'NV0002', 'DH00000126', NULL, NULL, 18507500.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000126' AND maSP = 'SP0034') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000126', 'SP0034', 1, 13490000.00, 'SN-LG11KG-126');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000126', 'SP0034', 'KM00000007', 1, 13490000.00, 'SN-LG11KG-126', 1349000.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000126' AND maSP = 'SP0044') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000126', 'SP0044', 1, 7490000.00, 'SN-SONYXM5-126');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000126', 'SP0044', 'KM00000006', 1, 7490000.00, 'SN-SONYXM5-126', 1123500.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000127')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000127') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000127', DATEADD(MINUTE, 25, DATEADD(HOUR, 16, CAST(DATEADD(DAY, -3, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Kiểm tra seal trước khi nhận', 'KH00000021', 'NV0005');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000127', DATEADD(MINUTE, 25, DATEADD(HOUR, 16, CAST(DATEADD(DAY, -3, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'KH00000021', 'NV0005', 'DH00000127', 16000000.00, 232500.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000127' AND maSP = 'SP0012') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000127', 'SP0012', 1, 16490000.00, '869102330127001');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000127', 'SP0012', 'KM00000007', 1, 16490000.00, '869102330127001', 1649000.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000127' AND maSP = 'SP0050') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000127', 'SP0050', 1, 1090000.00, 'SN-SP0050-127A');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000127', 'SP0050', 'KM00000006', 1, 1090000.00, 'SN-SP0050-127A', 163500.00);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000128')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000128') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000128', DATEADD(MINUTE, 40, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Lắp đặt điều hòa trọn gói', 'KH00000022', 'NV0007');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000128', DATEADD(MINUTE, 40, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000022', 'NV0007', 'DH00000128', NULL, NULL, 23800000.00, 80);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000128' AND maSP = 'SP0006') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000128', 'SP0006', 1, 12490000.00, 'SN-PANA15HP-128');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000128', 'SP0006', 'KM00000005', 1, 12490000.00, 'SN-PANA15HP-128', 839162.47);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000128' AND maSP = 'SP0042') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000128', 'SP0042', 1, 12990000.00, 'SN-SSWF15-128');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000128', 'SP0042', 'KM00000005', 1, 12990000.00, 'SN-SSWF15-128', 840837.53);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000129')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000129') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000129', DATEADD(MINUTE, 30, DATEADD(HOUR, 14, CAST(DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách vãng lai mua laptop học tập', 'VL00000000', 'NV0003');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000129', DATEADD(MINUTE, 30, DATEADD(HOUR, 14, CAST(DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'VL00000000', 'NV0003', 'DH00000129', 17000000.00, 416200.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000129' AND maSP = 'SP0018') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000129', 'SP0018', 1, 17490000.00, 'SN-ASUS15O-129');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000129', 'SP0018', 'KM00000004', 1, 17490000.00, 'SN-ASUS15O-129', 1399200.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000129' AND maSP = 'SP0048') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000129', 'SP0048', 2, 290000.00, 'SN-SP0048-129A, SN-SP0048-129B');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000129', 'SP0048', 'KM00000006', 2, 290000.00, 'SN-SP0048-129A, SN-SP0048-129B', 87000.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000130')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000130') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000130', DATEADD(MINUTE, 45, DATEADD(HOUR, 18, CAST(DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Đơn khách VIP áp mã VIP2026', 'KH00000023', 'NV0008');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000130', DATEADD(MINUTE, 45, DATEADD(HOUR, 18, CAST(DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000023', 'NV0008', 'DH00000130', NULL, NULL, 42292000.00, 250);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000130' AND maSP = 'SP0028') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000130', 'SP0028', 1, 27900000.00, 'SN-PANA540-130');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000130', 'SP0028', 'KM00000003', 1, 27900000.00, 'SN-PANA540-130', 3492280.94);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000130' AND maSP = 'SP0036') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000130', 'SP0036', 1, 19490000.00, 'SN-ELEC117-130');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000130', 'SP0036', 'KM00000008', 1, 19490000.00, 'SN-ELEC117-130', 1605719.06);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000131')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000131') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000131', DATEADD(MINUTE, 15, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách mua iPhone tặng người thân', 'KH00000003', 'NV0005');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000131', DATEADD(MINUTE, 15, DATEADD(HOUR, 10, CAST(DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000003', 'NV0005', 'DH00000131', NULL, NULL, 30652700.00, 100);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000131' AND maSP = 'SP0008') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000131', 'SP0008', 1, 33990000.00, '358812220131001');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000131', 'SP0008', 'KM00000003', 1, 33990000.00, '358812220131001', 4176063.65);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000131' AND maSP = 'SP0046') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000131', 'SP0046', 1, 990000.00, 'SN-SP0046-131A');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000131', 'SP0046', 'KM00000006', 1, 990000.00, 'SN-SP0046-131A', 151236.35);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000132')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000132') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000132', DATEADD(MINUTE, 20, DATEADD(HOUR, 15, CAST(DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Giao hàng quận 3', 'KH00000024', 'NV0006');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000132', DATEADD(MINUTE, 20, DATEADD(HOUR, 15, CAST(DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'KH00000024', 'NV0006', 'DH00000132', 27000000.00, 69000.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000132' AND maSP = 'SP0033') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000132', 'SP0033', 1, 18990000.00, 'SN-TOSH511-132');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000132', 'SP0033', 'KM00000008', 1, 18990000.00, 'SN-TOSH511-132', 1500000.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000132' AND maSP = 'SP0038') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000132', 'SP0038', 1, 10490000.00, 'SN-TOSH105-132');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000132', 'SP0038', 'KM00000007', 1, 10490000.00, 'SN-TOSH105-132', 1049000.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000133')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000133') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000133', DATEADD(MINUTE, 10, DATEADD(HOUR, 19, CAST(DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Thanh toán VietQR nhanh tại quầy', 'VL00000000', 'NV0009');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000133', DATEADD(MINUTE, 10, DATEADD(HOUR, 19, CAST(DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'VL00000000', 'NV0009', 'DH00000133', NULL, NULL, 17252300.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000133' AND maSP = 'SP0002') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000133', 'SP0002', 1, 15990000.00, 'SN-DELL3520-133');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000133', 'SP0002', 'KM00000004', 1, 15990000.00, 'SN-DELL3520-133', 1279200.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000133' AND maSP = 'SP0047') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000133', 'SP0047', 1, 2990000.00, 'SN-ANKER737-133');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000133', 'SP0047', 'KM00000006', 1, 2990000.00, 'SN-ANKER737-133', 448500.00);
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000134')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000134') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000134', DATEADD(MINUTE, 10, DATEADD(HOUR, 9, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Áp mã VIP2026 tại quầy số 1', 'KH00000005', 'NV0002');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000134', DATEADD(MINUTE, 10, DATEADD(HOUR, 9, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'KH00000005', 'NV0002', 'DH00000134', NULL, NULL, 28877700.00, 150);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000134' AND maSP = 'SP0015') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000134', 'SP0015', 1, 27490000.00, 'C02M3AIR260134');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000134', 'SP0015', 'KM00000003', 1, 27490000.00, 'C02M3AIR260134', 3423807.49);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000134' AND maSP = 'SP0045') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000134', 'SP0045', 1, 5690000.00, 'AP2USBC260134');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000134', 'SP0045', 'KM00000006', 1, 5690000.00, 'AP2USBC260134', 878492.51);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000135')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000135') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000135', DATEADD(MINUTE, 25, DATEADD(HOUR, 11, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách thành viên mới đăng ký', 'KH00000025', 'NV0005');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000135', DATEADD(MINUTE, 25, DATEADD(HOUR, 11, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TIEN_MAT', 'KH00000025', 'NV0005', 'DH00000135', 10500000.00, 175500.00, NULL, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000135' AND maSP = 'SP0011') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000135', 'SP0011', 1, 9490000.00, '356192000135001');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000135', 'SP0011', 'KM00000001', 1, 9490000.00, '356192000135001', 474500.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000135' AND maSP = 'SP0007') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000135', 'SP0007', 1, 1250000.00, 'SN-SONY520-135');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000135', 'SP0007', 'KM00000006', 1, 1250000.00, 'SN-SONY520-135', 187500.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000135' AND maSP = 'SP0048') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000135', 'SP0048', 1, 290000.00, 'SN-SP0048-135A');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000135', 'SP0048', 'KM00000006', 1, 290000.00, 'SN-SP0048-135A', 43500.00);
END
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHD = 'HD00000136')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000136') INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000136', DATEADD(MINUTE, 40, DATEADD(HOUR, 13, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'HOAN_THANH', N'Khách vãng lai chuyển khoản', 'VL00000000', 'NV0006');
    INSERT INTO dbo.HoaDon (maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) VALUES ('HD00000136', DATEADD(MINUTE, 40, DATEADD(HOUR, 13, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHUYEN_KHOAN', 'VL00000000', 'NV0006', 'DH00000136', NULL, NULL, 12293500.00, 0);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000136' AND maSP = 'SP0032') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000136', 'SP0032', 1, 10990000.00, 'SN-LG374L-136');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000136', 'SP0032', 'KM00000001', 1, 10990000.00, 'SN-LG374L-136', 549500.00);
    IF NOT EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maDH = 'DH00000136' AND maSP = 'SP0050') INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000136', 'SP0050', 2, 1090000.00, 'SN-SP0050-136A, SN-SP0050-136B');
    INSERT INTO dbo.ChiTietHoaDon (maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) VALUES ('HD00000136', 'SP0050', 'KM00000006', 2, 1090000.00, 'SN-SP0050-136A, SN-SP0050-136B', 327000.00);
END
GO
GO

-- DonHang bo sung cac trang thai khac (DA_HUY, CHO_XAC_NHAN, DANG_XU_LY)
IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000137')
BEGIN
    INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000137', DATEADD(MINUTE, 0, DATEADD(HOUR, 11, CAST(DATEADD(DAY, -3, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'DA_HUY', N'Khách đổi ý chọn mẫu tủ lạnh lớn hơn', 'KH00000012', 'NV0005');
    INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000137', 'SP0032', 1, 10990000.00, 'SN-SP0032-137A');
END
IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000138')
BEGIN
    INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000138', DATEADD(MINUTE, 30, DATEADD(HOUR, 10, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHO_XAC_NHAN', N'Khách hẹn chiều đến kiểm tra máy', 'KH00000014', 'NV0007');
    INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000138', 'SP0017', 1, 42990000.00, 'SN-XPS9340-138');
END
IF NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maDH = 'DH00000139')
BEGIN
    INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) VALUES ('DH00000139', DATEADD(MINUTE, 15, DATEADD(HOUR, 12, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'DANG_XU_LY', N'Đang chuẩn bị kho giao buổi chiều', 'KH00000009', 'NV0002');
    INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000139', 'SP0031', 1, 34900000.00, 'SN-LGINSTA-139');
    INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) VALUES ('DH00000139', 'SP0046', 1, 990000.00, 'SN-SP0046-139A');
END
GO

-- 14 & 15. PhieuDoiTra (6 phieu: 3 DA_DUYET, 2 CHO_DUYET, 1 TU_CHOI) & ChiTietPhieuDoiTra
IF NOT EXISTS (SELECT 1 FROM dbo.PhieuDoiTra WHERE maPhieuDoiTra = 'DT00000001')
BEGIN
    INSERT INTO dbo.PhieuDoiTra (maPhieuDoiTra, ngayLap, trangThaiDuyet, maHD, maNV, tenLienHe, sdtLienHe, hienTrang, phuKien, maNVDuyet) VALUES ('DT00000001', DATEADD(MINUTE, 20, DATEADD(HOUR, 11, CAST(DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'DA_DUYET', 'HD00000126', 'NV0002', N'Nguyễn Văn Bình', '0901234567', N'Tai nghe còn nguyên hộp, chưa trầy xước, đầy đủ tem niêm phong', N'Hộp, cáp USB-C, túi đựng, sách HDSD', 'NV0001');
    INSERT INTO dbo.ChiTietPhieuDoiTra (maPhieuDoiTra, maHD, idChiTietHD, maSP, soLuong, donGia, serialIMEI, lyDo, tinhTrangKhiDoiTra, hinhThucXuLy) SELECT 'DT00000001', ct.maHD, ct.idChiTietHD, ct.maSP, 1, 6366500.00, ct.serialIMEI, N'Khách đổi nhu cầu sang mẫu tai nghe nhỏ gọn hơn', 'CON_NGUYEN_VEN', 'HOAN_TIEN' FROM dbo.ChiTietHoaDon ct WHERE ct.maHD = 'HD00000126' AND ct.maSP = 'SP0044';
END
IF NOT EXISTS (SELECT 1 FROM dbo.PhieuDoiTra WHERE maPhieuDoiTra = 'DT00000002')
BEGIN
    INSERT INTO dbo.PhieuDoiTra (maPhieuDoiTra, ngayLap, trangThaiDuyet, maHD, maNV, tenLienHe, sdtLienHe, hienTrang, phuKien, maNVDuyet) VALUES ('DT00000002', DATEADD(MINUTE, 10, DATEADD(HOUR, 16, CAST(DATEADD(DAY, -2, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'DA_DUYET', 'HD00000122', 'NV0007', N'Dương Ngọc Trâm', '0912345018', N'Màn hình có 1 điểm sọc nhẹ khi mở độ sáng tối đa, vỏ không cấn móp', N'Hộp gốc, cáp sạc Type-C, bút S Pen', 'NV0004');
    INSERT INTO dbo.ChiTietPhieuDoiTra (maPhieuDoiTra, maHD, idChiTietHD, maSP, soLuong, donGia, serialIMEI, lyDo, tinhTrangKhiDoiTra, hinhThucXuLy) SELECT 'DT00000002', ct.maHD, ct.idChiTietHD, ct.maSP, 1, 23651501.74, ct.serialIMEI, N'Lỗi hiển thị màn hình từ nhà sản xuất trong 7 ngày đầu', 'LOI_KY_THUAT', 'HOAN_TIEN' FROM dbo.ChiTietHoaDon ct WHERE ct.maHD = 'HD00000122' AND ct.maSP = 'SP0010';
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.PhieuDoiTra WHERE maPhieuDoiTra = 'DT00000003')
BEGIN
    INSERT INTO dbo.PhieuDoiTra (maPhieuDoiTra, ngayLap, trangThaiDuyet, maHD, maNV, tenLienHe, sdtLienHe, hienTrang, phuKien, maNVDuyet) VALUES ('DT00000003', DATEADD(MINUTE, 45, DATEADD(HOUR, 13, CAST(DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'DA_DUYET', 'HD00000129', 'NV0003', N'Phạm Văn Hòa', '0908776655', N'Bàn phím kẹt phím Enter, thân máy sạch đẹp không rơi vỡ', N'Hộp, bộ sạc zin 65W, phiếu hóa đơn', 'NV0001');
    INSERT INTO dbo.ChiTietPhieuDoiTra (maPhieuDoiTra, maHD, idChiTietHD, maSP, soLuong, donGia, serialIMEI, lyDo, tinhTrangKhiDoiTra, hinhThucXuLy) SELECT 'DT00000003', ct.maHD, ct.idChiTietHD, ct.maSP, 1, 16090800.00, ct.serialIMEI, N'Lỗi bàn phím kỹ thuật, khách yêu cầu đổi máy mới cùng model', 'LOI_KY_THUAT', 'DOI_SAN_PHAM' FROM dbo.ChiTietHoaDon ct WHERE ct.maHD = 'HD00000129' AND ct.maSP = 'SP0018';
END
IF NOT EXISTS (SELECT 1 FROM dbo.PhieuDoiTra WHERE maPhieuDoiTra = 'DT00000004')
BEGIN
    INSERT INTO dbo.PhieuDoiTra (maPhieuDoiTra, ngayLap, trangThaiDuyet, maHD, maNV, tenLienHe, sdtLienHe, hienTrang, phuKien, maNVDuyet) VALUES ('DT00000004', DATEADD(MINUTE, 55, DATEADD(HOUR, 9, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHO_DUYET', 'HD00000127', 'NV0005', N'Hà Trọng Nghĩa', '0912345021', N'Máy còn mới nguyên vẹn, đã kiểm tra không trầy xước', N'Đủ hộp, củ sạc 120W, cáp, ốp lưng', NULL);
    INSERT INTO dbo.ChiTietPhieuDoiTra (maPhieuDoiTra, maHD, idChiTietHD, maSP, soLuong, donGia, serialIMEI, lyDo, tinhTrangKhiDoiTra, hinhThucXuLy) SELECT 'DT00000004', ct.maHD, ct.idChiTietHD, ct.maSP, 1, 14841000.00, ct.serialIMEI, N'Khách muốn hoàn tiền để chuyển sang dòng iPhone', 'CON_NGUYEN_VEN', 'HOAN_TIEN' FROM dbo.ChiTietHoaDon ct WHERE ct.maHD = 'HD00000127' AND ct.maSP = 'SP0012';
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.PhieuDoiTra WHERE maPhieuDoiTra = 'DT00000005')
BEGIN
    INSERT INTO dbo.PhieuDoiTra (maPhieuDoiTra, ngayLap, trangThaiDuyet, maHD, maNV, tenLienHe, sdtLienHe, hienTrang, phuKien, maNVDuyet) VALUES ('DT00000005', DATEADD(MINUTE, 40, DATEADD(HOUR, 11, CAST(DATEADD(DAY, 0, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'CHO_DUYET', 'HD00000133', 'NV0009', N'Lê Thanh Sơn', '0909887766', N'Laptop phát tiếng ồn nhẹ ở quạt tản nhiệt, pin dự phòng nhận sạc chậm', N'Hộp laptop, sạc Dell, hộp pin Anker', NULL);
    INSERT INTO dbo.ChiTietPhieuDoiTra (maPhieuDoiTra, maHD, idChiTietHD, maSP, soLuong, donGia, serialIMEI, lyDo, tinhTrangKhiDoiTra, hinhThucXuLy) SELECT 'DT00000005', ct.maHD, ct.idChiTietHD, ct.maSP, 1, 14710800.00, ct.serialIMEI, N'Quạt tản nhiệt kêu to bất thường khi mở ứng dụng', 'LOI_KY_THUAT', 'DOI_SAN_PHAM' FROM dbo.ChiTietHoaDon ct WHERE ct.maHD = 'HD00000133' AND ct.maSP = 'SP0002';
    INSERT INTO dbo.ChiTietPhieuDoiTra (maPhieuDoiTra, maHD, idChiTietHD, maSP, soLuong, donGia, serialIMEI, lyDo, tinhTrangKhiDoiTra, hinhThucXuLy) SELECT 'DT00000005', ct.maHD, ct.idChiTietHD, ct.maSP, 1, 2541500.00, ct.serialIMEI, N'Cổng Type-C 140W sạc chập chờn không ổn định', 'LOI_KY_THUAT', 'DOI_SAN_PHAM' FROM dbo.ChiTietHoaDon ct WHERE ct.maHD = 'HD00000133' AND ct.maSP = 'SP0047';
END
IF NOT EXISTS (SELECT 1 FROM dbo.PhieuDoiTra WHERE maPhieuDoiTra = 'DT00000006')
BEGIN
    INSERT INTO dbo.PhieuDoiTra (maPhieuDoiTra, ngayLap, trangThaiDuyet, maHD, maNV, tenLienHe, sdtLienHe, hienTrang, phuKien, maNVDuyet) VALUES ('DT00000006', DATEADD(MINUTE, 30, DATEADD(HOUR, 17, CAST(DATEADD(DAY, -1, CAST(GETDATE() AS DATE)) AS DATETIME2))), 'TU_CHOI', 'HD00000131', 'NV0005', N'Trần Thị Mai', '0932345678', N'Góc dưới củ sạc có vết nứt do va đập mạnh, không còn nguyên trạng', N'Chỉ có củ sạc, thiếu hộp gốc', 'NV0001');
    INSERT INTO dbo.ChiTietPhieuDoiTra (maPhieuDoiTra, maHD, idChiTietHD, maSP, soLuong, donGia, serialIMEI, lyDo, tinhTrangKhiDoiTra, hinhThucXuLy) SELECT 'DT00000006', ct.maHD, ct.idChiTietHD, ct.maSP, 1, 838763.65, ct.serialIMEI, N'Từ chối đổi trả theo chính sách do hư hỏng vật lý từ người dùng', 'HU_HONG', 'DOI_SAN_PHAM' FROM dbo.ChiTietHoaDon ct WHERE ct.maHD = 'HD00000131' AND ct.maSP = 'SP0046';
END
GO

-- 16. Dong bo 3 SEQUENCE len (MAX + 1) de thao tac them moi tu app khong bao gio trung ma
DECLARE @maxKH BIGINT = ISNULL((SELECT MAX(TRY_CAST(SUBSTRING(maKH, 3, 8) AS BIGINT)) FROM dbo.KhachHang WHERE maKH LIKE 'KH[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]'), 0);
DECLARE @curKH BIGINT = ISNULL((SELECT TRY_CAST(current_value AS BIGINT) FROM sys.sequences WHERE name = 'Seq_GH_KH'), 0);
IF @curKH <= @maxKH
BEGIN
    DECLARE @sqlKH NVARCHAR(200) = N'ALTER SEQUENCE dbo.Seq_GH_KH RESTART WITH ' + CAST(@maxKH + 1 AS NVARCHAR(20)) + N';';
    EXEC sp_executesql @sqlKH;
END

DECLARE @maxDH BIGINT = ISNULL((SELECT MAX(TRY_CAST(SUBSTRING(maDH, 3, 8) AS BIGINT)) FROM dbo.DonHang WHERE maDH LIKE 'DH[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]'), 0);
DECLARE @curDH BIGINT = ISNULL((SELECT TRY_CAST(current_value AS BIGINT) FROM sys.sequences WHERE name = 'Seq_GH_DH'), 0);
IF @curDH <= @maxDH
BEGIN
    DECLARE @sqlDH NVARCHAR(200) = N'ALTER SEQUENCE dbo.Seq_GH_DH RESTART WITH ' + CAST(@maxDH + 1 AS NVARCHAR(20)) + N';';
    EXEC sp_executesql @sqlDH;
END

DECLARE @maxHD BIGINT = ISNULL((SELECT MAX(TRY_CAST(SUBSTRING(maHD, 3, 8) AS BIGINT)) FROM dbo.HoaDon WHERE maHD LIKE 'HD[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]'), 0);
DECLARE @curHD BIGINT = ISNULL((SELECT TRY_CAST(current_value AS BIGINT) FROM sys.sequences WHERE name = 'Seq_GH_HD'), 0);
IF @curHD <= @maxHD
BEGIN
    DECLARE @sqlHD NVARCHAR(200) = N'ALTER SEQUENCE dbo.Seq_GH_HD RESTART WITH ' + CAST(@maxHD + 1 AS NVARCHAR(20)) + N';';
    EXEC sp_executesql @sqlHD;
END
GO

-- ============================================================================
-- PHAN 8: CAP NHAT THONG KE QUERY OPTIMIZER & HOAN TAT
-- ============================================================================
EXEC sp_updatestats;
GO

PRINT N'Khoi tao va nap du lieu hop nhat QuanLyBanHang (17 bang, 50 san pham) thanh cong!';
GO
