package dao;

import connectDB.ConnectDB;
import entity.ThuongHieu;
import exception.LoiDuLieu;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lớp truy cập dữ liệu cho bảng dbo.ThuongHieu.
 */
public class ThuongHieuDAO {

    /** Lấy toàn bộ danh sách thương hiệu. */
    public List<ThuongHieu> layTatCa() {
        List<ThuongHieu> ketQua = new ArrayList<>();
        String sql = "SELECT maTH, tenTH, moTaThuongHieu FROM dbo.ThuongHieu ORDER BY maTH";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ketQua.add(docThuongHieu(rs));
                }
            }
            return ketQua;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Tìm thương hiệu theo mã. */
    public ThuongHieu timTheoMa(String maTH) {
        String sql = "SELECT maTH, tenTH, moTaThuongHieu FROM dbo.ThuongHieu WHERE maTH = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maTH);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return docThuongHieu(rs);
                    }
                    return null;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Kiểm tra thương hiệu đang có sản phẩm tham chiếu hay không. */
    public boolean dangCoSanPham(String maTH) {
        String sql = "SELECT 1 FROM dbo.SanPham WHERE maTH = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maTH);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Thêm mới thương hiệu. */
    public boolean them(ThuongHieu th) {
        String sql = "INSERT INTO dbo.ThuongHieu (maTH, tenTH, moTaThuongHieu) VALUES (?, ?, ?)";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, th.getMaThuongHieu());
                ps.setNString(2, th.getTenThuongHieu());
                ps.setNString(3, th.getMoTaThuongHieu());
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Cập nhật tên và mô tả thương hiệu. */
    public boolean capNhat(ThuongHieu th) {
        String sql = "UPDATE dbo.ThuongHieu SET tenTH = ?, moTaThuongHieu = ? WHERE maTH = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setNString(1, th.getTenThuongHieu());
                ps.setNString(2, th.getMoTaThuongHieu());
                ps.setString(3, th.getMaThuongHieu());
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Xóa thương hiệu theo mã. */
    public boolean xoa(String maTH) {
        String sql = "DELETE FROM dbo.ThuongHieu WHERE maTH = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maTH);
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private ThuongHieu docThuongHieu(ResultSet rs) throws SQLException {
        ThuongHieu th = new ThuongHieu(rs.getString("maTH"), rs.getString("tenTH"));
        th.setMoTaThuongHieu(rs.getString("moTaThuongHieu"));
        return th;
    }
}
