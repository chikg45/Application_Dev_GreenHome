package dao;

import connectDB.ConnectDB;
import exception.LoiDuLieu;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Liên kết tem trên bao bì với mã sản phẩm trong danh mục v7. */
public class MaQuetSanPhamDAO {
    public String timMaSanPham(String tem) {
        String sql = "SELECT maSP FROM dbo.MaQuetSanPham WHERE maQuet = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setNString(1, tem);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getString(1) : null;
                }
            }
        } catch (SQLException ex) {
            throw loiQuetMa(ex);
        }
    }

    public void ganTem(String tem, String maSP) {
        String sql = "INSERT INTO dbo.MaQuetSanPham (maQuet, maSP) VALUES (?, ?)";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setNString(1, tem);
                ps.setString(2, maSP);
                ps.executeUpdate();
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 2601 || ex.getErrorCode() == 2627) {
                if (maSP.equalsIgnoreCase(timMaSanPham(tem))) {
                    return;
                }
                throw new IllegalArgumentException("Tem này đã được gắn với một sản phẩm khác.");
            }
            throw loiQuetMa(ex);
        }
    }

    private LoiDuLieu loiQuetMa(SQLException ex) {
        String thongBao = ex.getErrorCode() == 208
                ? "Hãy chạy database/Migration_QuetMaBanHang.sql trong SQL Server rồi quét lại."
                : ConnectDB.thongBaoLoiSQL(ex);
        return new LoiDuLieu(thongBao, ex);
    }
}
