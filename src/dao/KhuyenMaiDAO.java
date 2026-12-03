package dao;

import connectDB.ConnectDB;
import entity.KhuyenMai;
import enums.LoaiGiam;
import exception.LoiDuLieu;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Lớp truy cập dữ liệu cho bảng dbo.KhuyenMai và dbo.SanPhamKhuyenMai.
 */
public class KhuyenMaiDAO {

    private static final String COT_KM =
            "maKM, tenKM, moTaKM, loaiGiam, phanTramGiam, soTienGiam, ngayBatDau, ngayKetThuc, "
            + "canNhapMa, maCode, giaTriDonToiThieu, chiKhachThanhVien";

    /** Lấy toàn bộ danh sách khuyến mãi. */
    public List<KhuyenMai> layTatCa() {
        List<KhuyenMai> ketQua = new ArrayList<>();
        String sql = "SELECT " + COT_KM + " FROM dbo.KhuyenMai ORDER BY maKM";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ketQua.add(docKhuyenMai(rs));
                }
            }
            return ketQua;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Kiểm tra khuyến mãi đã từng được áp dụng trên hóa đơn hay chưa. */
    public boolean daDuocSuDung(String maKM) {
        String sql = "SELECT 1 FROM dbo.ChiTietHoaDon WHERE maKM = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maKM);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Kiểm tra mã áp dụng riêng (maCode) đã tồn tại ở chương trình khác hay chưa. */
    public boolean tonTaiMaCode(String maCode, String maKMBoQua) {
        if (maCode == null || maCode.trim().isEmpty()) {
            return false;
        }
        String sql = "SELECT 1 FROM dbo.KhuyenMai WHERE UPPER(maCode) = UPPER(?) "
                + (maKMBoQua == null ? "" : "AND maKM <> ?");
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maCode.trim());
                if (maKMBoQua != null) {
                    ps.setString(2, maKMBoQua.trim());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Thêm mới khuyến mãi tự sinh mã tăng dần và gán danh sách sản phẩm áp dụng. */
    public KhuyenMai themTuDong(KhuyenMai draft, List<String> maSPs) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                long tiepTheo;
                String sqlMax = "SELECT ISNULL(MAX(CASE WHEN LEN(maKM) BETWEEN 5 AND 10 "
                        + "AND maKM LIKE 'KM%' AND SUBSTRING(maKM, 3, 8) NOT LIKE '%[^0-9]%' "
                        + "THEN TRY_CONVERT(BIGINT, SUBSTRING(maKM, 3, 8)) ELSE 0 END), 0) "
                        + "FROM dbo.KhuyenMai WITH (TABLOCKX, HOLDLOCK)";
                try (PreparedStatement ps = conn.prepareStatement(sqlMax);
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    tiepTheo = rs.getLong(1) + 1;
                }
                if (tiepTheo > 99999999L) {
                    throw new SQLException("Đã hết dải mã khuyến mãi 8 chữ số.");
                }
                String maMoi = String.format(Locale.ROOT, "KM%08d", tiepTheo);
                KhuyenMai km = new KhuyenMai(
                        maMoi, draft.getTenKM(), draft.getPhanTramGiam(),
                        draft.getNgayBatDau(), draft.getNgayKetThuc(),
                        draft.getMoTaKM(), draft.getLoaiGiam(), draft.getSoTienGiam());
                km.setDieuKienApDung(
                        draft.isCanNhapMa(), draft.getMaCode(),
                        draft.getGiaTriDonToiThieu(), draft.isChiKhachThanhVien());

                String sqlInsert = "INSERT INTO dbo.KhuyenMai (" + COT_KM + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                    ps.setString(1, maMoi);
                    ganThamSoKhuyenMai(ps, km, 2);
                    ps.executeUpdate();
                }
                luuLienKetSanPham(conn, maMoi, maSPs);
                conn.commit();
                return km;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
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

    /** Xem trước mã khuyến mãi tiếp theo sẽ được sinh. */
    public String xemTruocMaTiepTheo() {
        String sql = "SELECT ISNULL(MAX(CASE WHEN LEN(maKM) BETWEEN 5 AND 10 "
                + "AND maKM LIKE 'KM%' AND SUBSTRING(maKM, 3, 8) NOT LIKE '%[^0-9]%' "
                + "THEN TRY_CONVERT(BIGINT, SUBSTRING(maKM, 3, 8)) ELSE 0 END), 0) FROM dbo.KhuyenMai";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                long tiepTheo = rs.getLong(1) + 1;
                return String.format(Locale.ROOT, "KM%08d", tiepTheo);
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Cập nhật khuyến mãi kèm danh sách sản phẩm áp dụng trong cùng 1 transaction. */
    public boolean capNhatKemSanPham(KhuyenMai km, List<String> maSPs) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                int soDong;
                String sql = "UPDATE dbo.KhuyenMai SET tenKM = ?, moTaKM = ?, loaiGiam = ?, "
                        + "phanTramGiam = ?, soTienGiam = ?, ngayBatDau = ?, ngayKetThuc = ?, "
                        + "canNhapMa = ?, maCode = ?, giaTriDonToiThieu = ?, chiKhachThanhVien = ? WHERE maKM = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ganThamSoKhuyenMai(ps, km, 1);
                    ps.setString(12, km.getMaKM());
                    soDong = ps.executeUpdate();
                }
                if (soDong == 1) {
                    luuLienKetSanPham(conn, km.getMaKM(), maSPs);
                }
                conn.commit();
                return soDong == 1;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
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

    /** Xóa khuyến mãi và liên kết sản phẩm trong cùng 1 transaction. */
    public boolean xoa(String maKM) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.SanPhamKhuyenMai WHERE maKM = ?")) {
                    ps.setString(1, maKM);
                    ps.executeUpdate();
                }
                int soDong;
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.KhuyenMai WHERE maKM = ?")) {
                    ps.setString(1, maKM);
                    soDong = ps.executeUpdate();
                }
                conn.commit();
                return soDong == 1;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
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

    /** Lấy danh sách mã sản phẩm đang áp dụng khuyến mãi. */
    public List<String> layMaSanPhamApDung(String maKM) {
        List<String> ketQua = new ArrayList<>();
        String sql = "SELECT maSP FROM dbo.SanPhamKhuyenMai WHERE maKM = ? ORDER BY maSP";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maKM);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ketQua.add(rs.getString("maSP"));
                    }
                }
            }
            return ketQua;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Lấy map (maSP -> tenSP) các sản phẩm đang áp dụng khuyến mãi. */
    public LinkedHashMap<String, String> laySanPhamApDung(String maKM) {
        LinkedHashMap<String, String> ketQua = new LinkedHashMap<>();
        String sql = "SELECT s.maSP, s.tenSP FROM dbo.SanPham s "
                + "JOIN dbo.SanPhamKhuyenMai sk ON sk.maSP = s.maSP "
                + "WHERE sk.maKM = ? ORDER BY s.tenSP, s.maSP";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maKM);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ketQua.put(rs.getString("maSP"), rs.getString("tenSP"));
                    }
                }
            }
            return ketQua;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private KhuyenMai docKhuyenMai(ResultSet rs) throws SQLException {
        KhuyenMai km = new KhuyenMai(
                rs.getString("maKM"),
                rs.getString("tenKM"),
                rs.getDouble("phanTramGiam"),
                rs.getTimestamp("ngayBatDau").toLocalDateTime(),
                rs.getTimestamp("ngayKetThuc").toLocalDateTime(),
                rs.getString("moTaKM"),
                LoaiGiam.tuCSDL(rs.getString("loaiGiam")),
                rs.getDouble("soTienGiam"));
        km.setDieuKienApDung(
                rs.getBoolean("canNhapMa"),
                rs.getString("maCode"),
                rs.getDouble("giaTriDonToiThieu"),
                rs.getBoolean("chiKhachThanhVien"));
        return km;
    }

    private void ganThamSoKhuyenMai(PreparedStatement ps, KhuyenMai km, int batDau) throws SQLException {
        ps.setNString(batDau, km.getTenKM());
        ps.setNString(batDau + 1, km.getMoTaKM());
        ps.setString(batDau + 2, km.getLoaiGiam().name());
        ps.setBigDecimal(batDau + 3, BigDecimal.valueOf(km.getPhanTramGiam()));
        ps.setBigDecimal(batDau + 4, BigDecimal.valueOf(km.getSoTienGiam()));
        ps.setTimestamp(batDau + 5, Timestamp.valueOf(km.getNgayBatDau()));
        ps.setTimestamp(batDau + 6, Timestamp.valueOf(km.getNgayKetThuc()));
        ps.setBoolean(batDau + 7, km.isCanNhapMa());
        ps.setString(batDau + 8, km.isCanNhapMa() ? km.getMaCode() : null);
        ps.setBigDecimal(batDau + 9, BigDecimal.valueOf(km.getGiaTriDonToiThieu()));
        ps.setBoolean(batDau + 10, km.isChiKhachThanhVien());
    }

    private void luuLienKetSanPham(Connection conn, String maKM, List<String> maSPs) throws SQLException {
        if (maSPs == null) {
            throw new IllegalArgumentException("Danh sách sản phẩm không được null.");
        }
        Set<String> daChon = new LinkedHashSet<>();
        for (String maSP : maSPs) {
            if (maSP == null || maSP.trim().isEmpty()) {
                throw new IllegalArgumentException("Mã sản phẩm không hợp lệ.");
            }
            daChon.add(maSP.trim());
        }

        Set<String> hienCo = new LinkedHashSet<>();
        String sqlCu = "SELECT maSP FROM dbo.SanPhamKhuyenMai WITH (UPDLOCK, HOLDLOCK) WHERE maKM = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlCu)) {
            ps.setString(1, maKM);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hienCo.add(rs.getString("maSP"));
                }
            }
        }

        String sqlKiemTraHD = "SELECT 1 FROM dbo.ChiTietHoaDon WHERE maKM = ? AND maSP = ?";
        String sqlXoa = "DELETE FROM dbo.SanPhamKhuyenMai WHERE maKM = ? AND maSP = ?";
        for (String maSP : hienCo) {
            if (daChon.contains(maSP)) {
                continue;
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlKiemTraHD)) {
                ps.setString(1, maKM);
                ps.setString(2, maSP);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        throw new IllegalStateException(
                                "Không thể bỏ sản phẩm " + maSP + " khỏi khuyến mãi " + maKM
                                + " vì đã có hóa đơn sử dụng.");
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlXoa)) {
                ps.setString(1, maKM);
                ps.setString(2, maSP);
                ps.executeUpdate();
            }
        }

        String sqlThem = "INSERT INTO dbo.SanPhamKhuyenMai (maSP, maKM) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlThem)) {
            for (String maSP : daChon) {
                if (!hienCo.contains(maSP)) {
                    ps.setString(1, maSP);
                    ps.setString(2, maKM);
                    ps.addBatch();
                }
            }
            ps.executeBatch();
        }
    }
}
