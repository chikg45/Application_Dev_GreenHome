package dao;

import connectDB.ConnectDB;
import entity.CaLamViec;
import entity.NhanVien;
import entity.PhanCongCa;
import enums.TrangThaiPhanCong;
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
 * Lớp truy cập dữ liệu cho phân công ca làm việc (dbo.PhanCongCa & dbo.CaLamViec).
 */
public class PhanCongCaDAO {

    private static final String SELECT_PC =
            "SELECT pc.maPhanCong, pc.ngayLam, pc.maNV, nv.hoTen, "
            + "pc.maCa, ca.tenCa, ca.gioBatDau, ca.gioKetThuc "
            + "FROM dbo.PhanCongCa pc "
            + "JOIN dbo.NhanVien nv ON pc.maNV = nv.maNV "
            + "JOIN dbo.CaLamViec ca ON pc.maCa = ca.maCa ";

    /** Lấy toàn bộ danh sách ca làm việc cố định sắp xếp theo giờ bắt đầu. */
    public List<CaLamViec> layTatCaCaLamViec() {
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

    /** Tìm ca làm việc cố định theo mã ca. */
    public CaLamViec timCaLamViecTheoMa(String maCa) {
        String sql = "SELECT maCa, tenCa, gioBatDau, gioKetThuc FROM dbo.CaLamViec WHERE maCa = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maCa);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? docCaLamViec(rs) : null;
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

    /** Lấy lịch phân công ca đang hiệu lực trong khoảng ngày (lọc theo maNVLoc nếu có). */
    public List<PhanCongCa> layLich(LocalDate tuNgay, LocalDate denNgay, String maNVLoc) {
        List<PhanCongCa> ketQua = new ArrayList<>();
        boolean coLocNV = (maNVLoc != null && !maNVLoc.isBlank());
        String sql = SELECT_PC
                + "WHERE pc.trangThai = ? AND pc.ngayLam BETWEEN ? AND ? "
                + (coLocNV ? "AND pc.maNV = ? " : "")
                + "ORDER BY pc.ngayLam, ca.gioBatDau, nv.maNV";

        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, TrangThaiPhanCong.DA_PHAN_CONG.name());
                ps.setDate(2, Date.valueOf(tuNgay));
                ps.setDate(3, Date.valueOf(denNgay));
                if (coLocNV) {
                    ps.setString(4, maNVLoc);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        NhanVien nv = new NhanVien();
                        nv.setMaNV(rs.getString("maNV"));
                        nv.setHoTen(rs.getString("hoTen"));

                        CaLamViec ca = docCaLamViec(rs);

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
                        + "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, maMoi);
                    ps.setDate(2, Date.valueOf(ngayLam));
                    ps.setString(3, maNV);
                    ps.setString(4, maCa);
                    ps.setString(5, TrangThaiPhanCong.DA_PHAN_CONG.name());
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
        String sql = "UPDATE dbo.PhanCongCa SET trangThai = ? "
                + "WHERE maPhanCong = ? AND trangThai = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, TrangThaiPhanCong.DA_HUY.name());
                ps.setString(2, maPhanCong);
                ps.setString(3, TrangThaiPhanCong.DA_PHAN_CONG.name());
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
