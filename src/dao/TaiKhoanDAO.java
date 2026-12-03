package dao;

import entity.TaiKhoan;
import enums.VaiTro;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Lớp truy cập dữ liệu cho bảng dbo.TaiKhoan.
 */
public class TaiKhoanDAO {

    void themTrongGiaoDich(Connection conn, TaiKhoan tk, String maNV) throws SQLException {
        String sql = "INSERT INTO dbo.TaiKhoan (maTK, tenDangNhap, matKhau, vaiTro, maNV, dangHoatDong) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tk.getMaTK());
            ps.setString(2, tk.getTenDangNhap());
            ps.setString(3, tk.getMatKhau());
            ps.setString(4, tk.getVaiTro().name());
            ps.setString(5, maNV);
            ps.setBoolean(6, tk.isDangHoatDong());
            ps.executeUpdate();
        }
    }

    boolean capNhatTrongGiaoDich(Connection conn, TaiKhoan tk, String maNV) throws SQLException {
        String sql = "UPDATE dbo.TaiKhoan SET tenDangNhap = ?, vaiTro = ?, dangHoatDong = ? WHERE maNV = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tk.getTenDangNhap());
            ps.setString(2, tk.getVaiTro().name());
            ps.setBoolean(3, tk.isDangHoatDong());
            ps.setString(4, maNV);
            return ps.executeUpdate() == 1;
        }
    }

    boolean doiTrangThaiTrongGiaoDich(Connection conn, String maNV, boolean mo) throws SQLException {
        String sql = "UPDATE dbo.TaiKhoan SET dangHoatDong = ? WHERE maNV = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, mo);
            ps.setString(2, maNV);
            return ps.executeUpdate() == 1;
        }
    }

    boolean capNhatMatKhauTrongGiaoDich(Connection conn, String maNV, String matKhauHash) throws SQLException {
        String sql = "UPDATE dbo.TaiKhoan SET matKhau = ? WHERE maNV = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, matKhauHash);
            ps.setString(2, maNV);
            return ps.executeUpdate() == 1;
        }
    }

    static TaiKhoan docTuResultSet(ResultSet rs) throws SQLException {
        String maTK = rs.getString("maTK");
        if (maTK == null) {
            return null;
        }
        TaiKhoan tk = new TaiKhoan(
                maTK,
                rs.getString("tenDangNhap"),
                rs.getString("matKhau"),
                VaiTro.tuCSDL(rs.getString("vaiTro")));
        tk.setDangHoatDong(rs.getBoolean("dangHoatDong"));
        return tk;
    }
}
