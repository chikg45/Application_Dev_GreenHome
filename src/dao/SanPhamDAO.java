package dao;

import connectDB.ConnectDB;
import entity.SanPham;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.TinhTrangSP;
import exception.LoiDuLieu;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Lớp truy cập dữ liệu cho bảng dbo.SanPham.
 */
public class SanPhamDAO {

    private static final String SELECT_SP =
            "SELECT sp.maSP, sp.tenSP, sp.maDM, dm.tenDM, sp.maTH, th.tenTH, th.moTaThuongHieu, "
            + "sp.thongSoKyThuat, sp.giaNiemYet, sp.model, sp.donViTinh, sp.moTaSP, sp.tinhTrang, "
            + "sp.soLuongTon, sp.soLuongLoi, sp.soLuongTonToiThieu, sp.hinhAnh "
            + "FROM dbo.SanPham sp "
            + "JOIN dbo.DanhMuc dm ON dm.maDM = sp.maDM "
            + "JOIN dbo.ThuongHieu th ON th.maTH = sp.maTH ";

    /** Lấy toàn bộ danh sách sản phẩm. */
    public List<SanPham> layTatCa() {
        List<SanPham> ketQua = new ArrayList<>();
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(SELECT_SP + "ORDER BY sp.maSP");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ketQua.add(docSanPham(rs));
                }
            }
            return ketQua;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Tìm sản phẩm theo mã. */
    public SanPham timTheoMa(String maSP) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(SELECT_SP + "WHERE sp.maSP = ?")) {
                ps.setString(1, maSP);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return docSanPham(rs);
                    }
                    return null;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Kiểm tra sản phẩm đã xuất hiện trong đơn hàng hoặc hóa đơn hay chưa. */
    public boolean daPhatSinhGiaoDich(String maSP) {
        String sql = "SELECT 1 WHERE EXISTS (SELECT 1 FROM dbo.ChiTietDonHang WHERE maSP = ?) "
                + "OR EXISTS (SELECT 1 FROM dbo.ChiTietHoaDon WHERE maSP = ?)";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maSP);
                ps.setString(2, maSP);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Thêm mới một sản phẩm. */
    public boolean them(SanPham sp) {
        String sql = "INSERT INTO dbo.SanPham "
                + "(maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, "
                + "donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu, hinhAnh) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ganThamSoSanPham(ps, sp);
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Thêm hàng loạt sản phẩm trong cùng 1 transaction. */
    public int themHangLoat(List<SanPham> danhSach) {
        if (danhSach == null || danhSach.isEmpty()) {
            return 0;
        }
        String sql = "INSERT INTO dbo.SanPham "
                + "(maSP, tenSP, maDM, maTH, thongSoKyThuat, giaNiemYet, model, "
                + "donViTinh, moTaSP, tinhTrang, soLuongTon, soLuongLoi, soLuongTonToiThieu, hinhAnh) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    for (SanPham sp : danhSach) {
                        ganThamSoSanPham(ps, sp);
                        ps.addBatch();
                    }
                    int[] ketQua = ps.executeBatch();
                    for (int kq : ketQua) {
                        if (kq == 0 || kq == Statement.EXECUTE_FAILED) {
                            throw new SQLException("Có dòng sản phẩm không thể lưu vào CSDL.");
                        }
                    }
                }
                conn.commit();
                return danhSach.size();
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

    /** Cập nhật thông tin sản phẩm (không đổi mã SP). */
    public boolean capNhat(SanPham sp) {
        String sql = "UPDATE dbo.SanPham SET tenSP = ?, maDM = ?, maTH = ?, "
                + "thongSoKyThuat = ?, giaNiemYet = ?, model = ?, donViTinh = ?, "
                + "moTaSP = ?, tinhTrang = ?, soLuongTon = ?, soLuongLoi = ?, "
                + "soLuongTonToiThieu = ?, hinhAnh = ? WHERE maSP = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setNString(1, sp.getTenSP());
                ps.setString(2, maDanhMuc(sp.getDanhMuc()));
                ps.setString(3, sp.getThuongHieu().getMaThuongHieu());
                ps.setNString(4, sp.getThongSoKyThuat());
                ps.setBigDecimal(5, BigDecimal.valueOf(sp.getGiaNiemYet()));
                ps.setNString(6, sp.getModel());
                ps.setNString(7, sp.getDonViTinh());
                ps.setNString(8, sp.getMoTaSP());
                ps.setString(9, sp.getTinhTrang().getGiaTriCSDL());
                ps.setInt(10, sp.getSoLuongTon());
                ps.setInt(11, sp.getSoLuongLoi());
                ps.setInt(12, sp.getSoLuongTonToiThieu());
                ps.setNString(13, sp.getHinhAnh());
                ps.setString(14, sp.getMaSP());
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Xóa sản phẩm và các liên kết khuyến mãi trong 1 transaction. */
    public boolean xoa(String maSP) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.SanPhamKhuyenMai WHERE maSP = ?")) {
                    ps.setString(1, maSP);
                    ps.executeUpdate();
                }
                int soDong;
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.SanPham WHERE maSP = ?")) {
                    ps.setString(1, maSP);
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

    /** Chuyển Enum DanhMucSP sang mã danh mục trong bảng dbo.DanhMuc. */
    public static String maDanhMuc(DanhMucSP dm) {
        if (dm == null) {
            throw new IllegalArgumentException("Danh mục không được null.");
        }
        return switch (dm) {
            case DIEN_THOAI -> "DM001";
            case LAPTOP -> "DM002";
            case TIVI -> "DM003";
            case TU_LANH -> "DM004";
            case MAY_GIAT -> "DM005";
            case MAY_LANH -> "DM006";
            case PHU_KIEN_DIEN_TU -> "DM007";
        };
    }

    private SanPham docSanPham(ResultSet rs) throws SQLException {
        ThuongHieu th = new ThuongHieu(rs.getString("maTH"), rs.getString("tenTH"));
        th.setMoTaThuongHieu(rs.getString("moTaThuongHieu"));
        return new SanPham(
                rs.getString("maSP"),
                rs.getString("tenSP"),
                DanhMucSP.tuTen(rs.getString("tenDM")),
                th,
                rs.getString("thongSoKyThuat"),
                rs.getBigDecimal("giaNiemYet").doubleValue(),
                rs.getString("model"),
                rs.getString("donViTinh"),
                rs.getString("moTaSP"),
                TinhTrangSP.tuCSDL(rs.getString("tinhTrang")),
                rs.getInt("soLuongTon"),
                rs.getInt("soLuongLoi"),
                rs.getInt("soLuongTonToiThieu"),
                rs.getString("hinhAnh"));
    }

    private void ganThamSoSanPham(PreparedStatement ps, SanPham sp) throws SQLException {
        ps.setString(1, sp.getMaSP());
        ps.setNString(2, sp.getTenSP());
        ps.setString(3, maDanhMuc(sp.getDanhMuc()));
        ps.setString(4, sp.getThuongHieu().getMaThuongHieu());
        ps.setNString(5, sp.getThongSoKyThuat());
        ps.setBigDecimal(6, BigDecimal.valueOf(sp.getGiaNiemYet()));
        ps.setNString(7, sp.getModel());
        ps.setNString(8, sp.getDonViTinh());
        ps.setNString(9, sp.getMoTaSP());
        ps.setString(10, sp.getTinhTrang().getGiaTriCSDL());
        ps.setInt(11, sp.getSoLuongTon());
        ps.setInt(12, sp.getSoLuongLoi());
        ps.setInt(13, sp.getSoLuongTonToiThieu());
        ps.setNString(14, sp.getHinhAnh());
    }
}
