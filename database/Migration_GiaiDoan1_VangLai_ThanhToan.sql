-- =========================================================================
-- MIGRATION GIAI DOAN 1:
--   1a. Chuan hoa Khach vang lai ma co dinh 'VL00000000'
--   1b. Them 3 cot thanh toan thuc te vao dbo.HoaDon:
--       tienKhachDua, tienThoi, soTienChuyenKhoan (DECIMAL(18, 2) NULL)
-- Script chay lai nhieu lan khong loi (idempotent), KHONG xoa du lieu hoa don.
-- =========================================================================

USE [QuanLyBanHang];
GO

SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_PADDING ON;
GO

-- =========================================================================
-- 1a. Noi rang buoc CK_GH_KH_MaChuan de cho phep ma 'VL00000000'
-- =========================================================================
IF OBJECT_ID('dbo.CK_GH_KH_MaChuan', 'C') IS NOT NULL
BEGIN
    ALTER TABLE dbo.KhachHang DROP CONSTRAINT CK_GH_KH_MaChuan;
END
GO

ALTER TABLE dbo.KhachHang WITH CHECK ADD CONSTRAINT CK_GH_KH_MaChuan
CHECK (
    [maKH] = 'VL00000000'
    OR (DATALENGTH([maKH]) = 10 AND [maKH] LIKE 'KH[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]')
);
GO
ALTER TABLE dbo.KhachHang CHECK CONSTRAINT CK_GH_KH_MaChuan;
GO

-- =========================================================================
-- 1a. Dam bao co dong Khach vang lai co dinh 'VL00000000' va chuyen du lieu cu
-- =========================================================================
BEGIN TRY
    BEGIN TRANSACTION;

    DECLARE @maCu VARCHAR(20) = NULL;
    DECLARE @soDonHangChuyen INT = 0;
    DECLARE @soHoaDonChuyen INT = 0;
    DECLARE @soHoaDonNull INT = 0;

    SELECT TOP 1 @maCu = maKH
    FROM dbo.KhachHang
    WHERE sdtKH = '0000000000' AND maKH <> 'VL00000000';

    IF NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE maKH = 'VL00000000')
    BEGIN
        IF @maCu IS NOT NULL
        BEGIN
            -- Tam giai phong SDT '0000000000' (cot UNIQUE) de chen VL00000000
            UPDATE dbo.KhachHang SET sdtKH = '0000000099' WHERE maKH = @maCu;
        END

        INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy)
        VALUES ('VL00000000', N'Khách vãng lai', '0000000000', N'', 0);
    END
    ELSE
    BEGIN
        -- Dam bao thong tin chuan cho VL00000000
        IF @maCu IS NOT NULL
        BEGIN
            UPDATE dbo.KhachHang SET sdtKH = '0000000099' WHERE maKH = @maCu;
        END
        UPDATE dbo.KhachHang
        SET tenKH = N'Khách vãng lai', sdtKH = '0000000000', diemTichLuy = 0
        WHERE maKH = 'VL00000000';
    END

    -- Chuyen toan bo DonHang va HoaDon cua ma vang lai cu (neu co) sang VL00000000
    IF @maCu IS NOT NULL
    BEGIN
        -- Tam tat FK kep (maDH, maKH) trong giao dich de cap nhat dong bo ca 2 bang
        IF OBJECT_ID('dbo.FK_HoaDon_DonHangKhachHang', 'F') IS NOT NULL
            ALTER TABLE dbo.HoaDon NOCHECK CONSTRAINT FK_HoaDon_DonHangKhachHang;

        UPDATE dbo.DonHang SET maKH = 'VL00000000' WHERE maKH = @maCu;
        SET @soDonHangChuyen = @@ROWCOUNT;

        UPDATE dbo.HoaDon SET maKH = 'VL00000000' WHERE maKH = @maCu;
        SET @soHoaDonChuyen = @@ROWCOUNT;

        IF OBJECT_ID('dbo.FK_HoaDon_DonHangKhachHang', 'F') IS NOT NULL
            ALTER TABLE dbo.HoaDon WITH CHECK CHECK CONSTRAINT FK_HoaDon_DonHangKhachHang;

        -- Chi xoa ho so ma cu khi da khong con ban ghi nao tham chieu
        IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maKH = @maCu)
           AND NOT EXISTS (SELECT 1 FROM dbo.DonHang WHERE maKH = @maCu)
        BEGIN
            DELETE FROM dbo.KhachHang WHERE maKH = @maCu;
        END
    END

    -- Cap nhat hoa don cu co maKH IS NULL (neu co) sang VL00000000
    UPDATE dbo.HoaDon SET maKH = 'VL00000000' WHERE maKH IS NULL;
    SET @soHoaDonNull = @@ROWCOUNT;

    COMMIT TRANSACTION;

    SELECT
        ISNULL(@maCu, '(khong co)') AS maVangLaiCu,
        @soDonHangChuyen AS soDonHangDaChuyen,
        @soHoaDonChuyen AS soHoaDonDaChuyen,
        @soHoaDonNull AS soHoaDonNullDaChuyen;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH
GO

-- =========================================================================
-- 1b. Them 3 cot thong tin thanh toan thuc te vao dbo.HoaDon (cho phep NULL)
-- =========================================================================
IF COL_LENGTH('dbo.HoaDon', 'tienKhachDua') IS NULL
BEGIN
    ALTER TABLE dbo.HoaDon ADD tienKhachDua DECIMAL(18, 2) NULL;
END
GO

IF COL_LENGTH('dbo.HoaDon', 'tienThoi') IS NULL
BEGIN
    ALTER TABLE dbo.HoaDon ADD tienThoi DECIMAL(18, 2) NULL;
END
GO

IF COL_LENGTH('dbo.HoaDon', 'soTienChuyenKhoan') IS NULL
BEGIN
    ALTER TABLE dbo.HoaDon ADD soTienChuyenKhoan DECIMAL(18, 2) NULL;
END
GO

-- Kiem tra ket qua sau migration
SELECT maKH, tenKH, sdtKH, diemTichLuy FROM dbo.KhachHang WHERE maKH = 'VL00000000';
SELECT maHD, maKH, phuongThucThanhToan, tienKhachDua, tienThoi, soTienChuyenKhoan FROM dbo.HoaDon ORDER BY maHD;
GO
