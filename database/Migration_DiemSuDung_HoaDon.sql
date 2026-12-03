USE QuanLyBanHang;
GO

-- Thêm cột lưu số điểm tích lũy thực tế đã trừ trên hóa đơn (hóa đơn cũ giữ NULL, không ghi số giả).
IF COL_LENGTH('dbo.HoaDon', 'diemSuDung') IS NULL
BEGIN
    ALTER TABLE dbo.HoaDon
        ADD diemSuDung INT NULL;
    PRINT N'Đã thêm cột diemSuDung vào dbo.HoaDon.';
END
ELSE
BEGIN
    PRINT N'Cột diemSuDung đã tồn tại trong dbo.HoaDon.';
END;
GO
