package dao;

import connectDB.ConnectDB;
import entity.CaLamViec;
import exception.LoiDuLieu;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lớp truy cập dữ liệu cho bảng dbo.CaLamViec.
 */
public class CaLamViecDAO {

    /** Lấy toàn bộ danh sách ca làm việc sắp xếp theo giờ bắt đầu. */
    public List<CaLamViec> layTatCa() {
        List<CaLamViec> danhSach = new ArrayList<>();
        String sql = "SELECT maCa, tenCa, gioBatDau, gioKetThuc FROM dbo.CaLamViec ORDER BY gioBatDau";

        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(docCaLamViec(rs));
                }
            }
            return danhSach;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Tìm ca làm việc theo mã ca. */
    public CaLamViec timTheoMa(String maCa) {
        String sql = "SELECT maCa, tenCa, gioBatDau, gioKetThuc FROM dbo.CaLamViec WHERE maCa = ?";

        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maCa);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return docCaLamViec(rs);
                    }
                    return null;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private CaLamViec docCaLamViec(ResultSet rs) throws SQLException {
        return new CaLamViec(
                rs.getString("maCa"),
                rs.getString("tenCa"),
                rs.getTime("gioBatDau").toLocalTime(),
                rs.getTime("gioKetThuc").toLocalTime());
    }
}
