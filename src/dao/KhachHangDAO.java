package dao;

import connectDB.ConnectDB;
import dto.KhachHangThongKeDTO;
import entity.KhachHang;
import exception.LoiDuLieu;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Lớp truy cập dữ liệu cho bảng dbo.KhachHang.
 */
public class KhachHangDAO {

    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Lấy danh sách khách hàng kèm số hóa đơn, tổng chi tiêu và ngày mua gần nhất. */
    public List<KhachHangThongKeDTO> layDanhSach() {
        List<KhachHangThongKeDTO> ketQua = new ArrayList<>();
        String sql = "SELECT k.maKH, k.tenKH, k.sdtKH, k.diaChi, k.diemTichLuy, "
                + "MAX(h.ngayLap) AS ngayMuaGanNhat, COUNT(h.maHD) AS soHoaDon, "
                + "COALESCE(SUM(t.tien), 0) AS tongChiTieu "
                + "FROM dbo.KhachHang k "
                + "LEFT JOIN dbo.HoaDon h ON h.maKH = k.maKH "
                + "LEFT JOIN (SELECT ct.maHD, SUM(ct.soLuong * ct.donGia - ct.soTienGiam) AS tien "
                + "           FROM dbo.ChiTietHoaDon ct GROUP BY ct.maHD) t ON t.maHD = h.maHD "
                + "GROUP BY k.maKH, k.tenKH, k.sdtKH, k.diaChi, k.diemTichLuy "
                + "ORDER BY k.tenKH, k.maKH";

        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    KhachHang kh = docKhachHang(rs);
                    Timestamp ts = rs.getTimestamp("ngayMuaGanNhat");
                    java.time.LocalDateTime mocGanNhat = (ts == null) ? null : ts.toLocalDateTime();
                    String ngayGanNhat = (mocGanNhat == null) ? "—" : mocGanNhat.toLocalDate().format(DINH_DANG_NGAY);
                    ketQua.add(new KhachHangThongKeDTO(
                            kh, ngayGanNhat, mocGanNhat, rs.getInt("soHoaDon"),
                            rs.getBigDecimal("tongChiTieu").longValue()));
                }
                return ketQua;
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Lấy lịch sử các hóa đơn của một khách hàng. */
    public List<String[]> layLichSuHoaDon(String maKH) {
        List<String[]> ketQua = new ArrayList<>();
        String sql = "SELECT h.maHD, h.ngayLap AS ngay, "
                + "COALESCE(SUM(ct.soLuong * ct.donGia - ct.soTienGiam), 0) AS tien "
                + "FROM dbo.HoaDon h "
                + "LEFT JOIN dbo.ChiTietHoaDon ct ON ct.maHD = h.maHD "
                + "WHERE h.maKH = ? "
                + "GROUP BY h.maHD, h.ngayLap "
                + "ORDER BY h.ngayLap DESC";

        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maKH);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String ngayStr = rs.getTimestamp("ngay").toLocalDateTime().toString().replace("T", " ");
                        ketQua.add(new String[]{
                            rs.getString("maHD"),
                            ngayStr,
                            rs.getBigDecimal("tien").toPlainString()
                        });
                    }
                }
            }
            return ketQua;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Tìm khách hàng theo số điện thoại. */
    public KhachHang timTheoSDT(String sdt) {
        String sql = "SELECT maKH, tenKH, sdtKH, diaChi, diemTichLuy FROM dbo.KhachHang WHERE sdtKH = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, sdt);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return docKhachHang(rs);
                    }
                    return null;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Thêm khách hàng mới (tự sinh mã từ dbo.Seq_GH_KH trong transaction). */
    public KhachHang them(String ten, String sdt, String diaChi) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                kiemTraTrungSDT(conn, sdt, null);
                String maKH = ConnectDB.getInstance().phatSinhMaSequence(conn, "KH");
                KhachHang kh = new KhachHang(maKH, ten, sdt, diaChi, 0);

                String sql = "INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) "
                        + "VALUES (?, ?, ?, ?, 0)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, kh.getMaKH());
                    ps.setNString(2, kh.getTenKH());
                    ps.setString(3, kh.getSdtKH());
                    ps.setNString(4, kh.getDiaChi());
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Không lưu được hồ sơ khách hàng.");
                    }
                }
                conn.commit();
                return kh;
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

    /** Cập nhật thông tin khách hàng (kiểm tra trùng SĐT với hồ sơ khác). */
    public boolean capNhat(String maKH, String ten, String sdt, String diaChi) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                kiemTraTrungSDT(conn, sdt, maKH);
                String sql = "UPDATE dbo.KhachHang SET tenKH = ?, sdtKH = ?, diaChi = ? WHERE maKH = ?";
                int soDong;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setNString(1, ten);
                    ps.setString(2, sdt);
                    ps.setNString(3, diaChi);
                    ps.setString(4, maKH);
                    soDong = ps.executeUpdate();
                }
                conn.commit();
                return soDong == 1;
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

    private KhachHang docKhachHang(ResultSet rs) throws SQLException {
        return new KhachHang(
                rs.getString("maKH"),
                rs.getString("tenKH"),
                rs.getString("sdtKH"),
                rs.getString("diaChi"),
                rs.getInt("diemTichLuy"));
    }

    private void kiemTraTrungSDT(Connection conn, String sdt, String truMaKH) throws SQLException {
        String sql = "SELECT maKH FROM dbo.KhachHang WITH (UPDLOCK, HOLDLOCK) WHERE sdtKH = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sdt);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && !rs.getString("maKH").equals(truMaKH)) {
                    throw new IllegalArgumentException(
                            "Số điện thoại " + sdt + " đã tồn tại ở hồ sơ " + rs.getString("maKH") + ".");
                }
            }
        }
    }
}
