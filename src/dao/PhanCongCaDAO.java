package dao;

import connectDB.ConnectDB;
import entity.CaLamViec;
import entity.NhanVien;
import entity.PhanCongCa;
import exception.LoiDuLieu;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lớp truy cập dữ liệu cho bảng dbo.PhanCongCa.
 */
public class PhanCongCaDAO {

    private static final String SELECT_PC =
            "SELECT pc.maPhanCong, pc.ngayLam, pc.maNV, nv.hoTen, "
            + "pc.maCa, ca.tenCa, ca.gioBatDau, ca.gioKetThuc "
            + "FROM dbo.PhanCongCa pc "
            + "JOIN dbo.NhanVien nv ON pc.maNV = nv.maNV "
            + "JOIN dbo.CaLamViec ca ON pc.maCa = ca.maCa ";

    /** Lấy lịch phân công ca đang hiệu lực trong khoảng ngày (lọc theo maNVLoc nếu có). */
    public List<PhanCongCa> layLich(LocalDate tuNgay, LocalDate denNgay, String maNVLoc) {
        List<PhanCongCa> ketQua = new ArrayList<>();
        boolean coLocNV = (maNVLoc != null && !maNVLoc.isBlank());
        String sql = SELECT_PC
                + "WHERE pc.trangThai = 'DA_PHAN_CONG' AND pc.ngayLam BETWEEN ? AND ? "
                + (coLocNV ? "AND pc.maNV = ? " : "")
                + "ORDER BY pc.ngayLam, ca.gioBatDau, nv.maNV";

        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(tuNgay));
                ps.setDate(2, Date.valueOf(denNgay));
                if (coLocNV) {
                    ps.setString(3, maNVLoc);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        NhanVien nv = new NhanVien();
                        nv.setMaNV(rs.getString("maNV"));
                        nv.setHoTen(rs.getString("hoTen"));

                        CaLamViec ca = new CaLamViec(
                                rs.getString("maCa"),
                                rs.getString("tenCa"),
                                rs.getTime("gioBatDau").toLocalTime(),
                                rs.getTime("gioKetThuc").toLocalTime());

                        ketQua.add(new PhanCongCa(
                                rs.getString("maPhanCong"),
                                rs.getDate("ngayLam").toLocalDate(),
                                nv, ca));
                    }
                }
            }
            return ketQua;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Thêm phân công ca mới trong transaction SERIALIZABLE. */
    public String them(String maNV, LocalDate ngayLam, String maCa) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                String maMoi = phatSinhMaPhanCong(conn);
                String sql = "INSERT INTO dbo.PhanCongCa (maPhanCong, ngayLam, maNV, maCa, trangThai) "
                        + "VALUES (?, ?, ?, ?, 'DA_PHAN_CONG')";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, maMoi);
                    ps.setDate(2, Date.valueOf(ngayLam));
                    ps.setString(3, maNV);
                    ps.setString(4, maCa);
                    ps.executeUpdate();
                }
                conn.commit();
                return maMoi;
            } catch (SQLException | RuntimeException ex) {
                ConnectDB.rollbackAnToan(conn);
                if (ex instanceof SQLException sqlEx) {
                    throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(sqlEx), sqlEx);
                }
                throw (RuntimeException) ex;
            } finally {
                ConnectDB.khoiPhucMacDinh(conn);
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Hủy mềm phân công ca (chuyển trạng thái sang DA_HUY). */
    public boolean huy(String maPhanCong) {
        String sql = "UPDATE dbo.PhanCongCa SET trangThai = 'DA_HUY' "
                + "WHERE maPhanCong = ? AND trangThai = 'DA_PHAN_CONG'";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maPhanCong);
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private String phatSinhMaPhanCong(Connection conn) throws SQLException {
        String sql = "SELECT MAX(TRY_CONVERT(INT, SUBSTRING(maPhanCong, 3, 20))) "
                + "FROM dbo.PhanCongCa WITH (UPDLOCK, HOLDLOCK)";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            int tiepTheo = rs.getInt(1) + 1;
            if (tiepTheo > 9999) {
                throw new SQLException("Đã hết khoảng mã phân công PC.");
            }
            return "PC" + String.format(Locale.ROOT, "%04d", tiepTheo);
        }
    }
}
