-- ============================================================================
-- Migration_ToiUu_Database.sql
-- Tối ưu hóa hiệu năng và chống khóa chéo (blocking) cho CSDL QuanLyBanHang.
-- Script an toàn, chạy lại nhiều lần không lỗi, không xóa dữ liệu hiện có.
-- ============================================================================

USE [master];
GO

-- 1. Tắt AUTO_CLOSE và AUTO_SHRINK để SQL Server Express không tự đóng DB gây đứng app
IF EXISTS (SELECT 1 FROM sys.databases WHERE name = N'QuanLyBanHang' AND is_auto_close_on = 1)
    ALTER DATABASE [QuanLyBanHang] SET AUTO_CLOSE OFF;
GO

IF EXISTS (SELECT 1 FROM sys.databases WHERE name = N'QuanLyBanHang' AND is_auto_shrink_on = 1)
    ALTER DATABASE [QuanLyBanHang] SET AUTO_SHRINK OFF;
GO

-- 2. Bật READ_COMMITTED_SNAPSHOT để SELECT không bị khóa chặn bởi INSERT/UPDATE/SSMS
IF EXISTS (SELECT 1 FROM sys.databases WHERE name = N'QuanLyBanHang' AND is_read_committed_snapshot_on = 0)
    ALTER DATABASE [QuanLyBanHang] SET READ_COMMITTED_SNAPSHOT ON WITH ROLLBACK IMMEDIATE;
GO

USE [QuanLyBanHang];
GO

SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

-- 3. Bổ sung các Nonclustered Index cho các cột JOIN / WHERE / ORDER BY thường dùng nhất
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_HoaDon_NgayLap' AND object_id = OBJECT_ID(N'dbo.HoaDon'))
    CREATE NONCLUSTERED INDEX IX_GH_HoaDon_NgayLap ON dbo.HoaDon (ngayLap DESC) INCLUDE (maKH, maNV, phuongThucThanhToan);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_HoaDon_MaKH' AND object_id = OBJECT_ID(N'dbo.HoaDon'))
    CREATE NONCLUSTERED INDEX IX_GH_HoaDon_MaKH ON dbo.HoaDon (maKH, ngayLap DESC);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_CTHD_MaHD' AND object_id = OBJECT_ID(N'dbo.ChiTietHoaDon'))
    CREATE NONCLUSTERED INDEX IX_GH_CTHD_MaHD ON dbo.ChiTietHoaDon (maHD) INCLUDE (maSP, soLuong, donGia, soTienGiam);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_PhieuDoiTra_TrangThai' AND object_id = OBJECT_ID(N'dbo.PhieuDoiTra'))
    CREATE NONCLUSTERED INDEX IX_GH_PhieuDoiTra_TrangThai ON dbo.PhieuDoiTra (trangThaiDuyet, ngayLap DESC) INCLUDE (maHD, maNV);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_PhieuDoiTra_MaHD' AND object_id = OBJECT_ID(N'dbo.PhieuDoiTra'))
    CREATE NONCLUSTERED INDEX IX_GH_PhieuDoiTra_MaHD ON dbo.PhieuDoiTra (maHD);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_CTPDT_MaPhieu' AND object_id = OBJECT_ID(N'dbo.ChiTietPhieuDoiTra'))
    CREATE NONCLUSTERED INDEX IX_GH_CTPDT_MaPhieu ON dbo.ChiTietPhieuDoiTra (maPhieuDoiTra) INCLUDE (idChiTietHD, soLuong, donGia, hinhThucXuLy);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_SanPham_TinhTrang' AND object_id = OBJECT_ID(N'dbo.SanPham'))
    CREATE NONCLUSTERED INDEX IX_GH_SanPham_TinhTrang ON dbo.SanPham (tinhTrang, tenSP) INCLUDE (maDM, maTH, giaNiemYet, soLuongTon, soLuongLoi);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_SPKM_MaSP' AND object_id = OBJECT_ID(N'dbo.SanPhamKhuyenMai'))
    CREATE NONCLUSTERED INDEX IX_GH_SPKM_MaSP ON dbo.SanPhamKhuyenMai (maSP, maKM);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_PhanCongCa_NgayLam' AND object_id = OBJECT_ID(N'dbo.PhanCongCa'))
    CREATE NONCLUSTERED INDEX IX_GH_PhanCongCa_NgayLam ON dbo.PhanCongCa (trangThai, ngayLam) INCLUDE (maNV, maCa);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_GH_KhuyenMai_ThoiGian' AND object_id = OBJECT_ID(N'dbo.KhuyenMai'))
    CREATE NONCLUSTERED INDEX IX_GH_KhuyenMai_ThoiGian ON dbo.KhuyenMai (ngayBatDau, ngayKetThuc);
GO

-- 4. Cập nhật thống kê cho SQL Server Query Optimizer
EXEC sp_updatestats;
GO
