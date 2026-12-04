-- Chạy một lần trên CSDL v7 hiện có trước khi dùng chức năng quét camera.
USE [QuanLyBanHang];
GO
IF OBJECT_ID(N'dbo.MaQuetSanPham', N'U') IS NULL
    CREATE TABLE dbo.MaQuetSanPham (
        maQuet nvarchar(128) PRIMARY KEY,
        maSP varchar(20) NOT NULL REFERENCES dbo.SanPham(maSP) ON DELETE CASCADE
    );
GO
