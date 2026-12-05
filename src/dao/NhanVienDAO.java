package dao;

import connectDB.ConnectDB;
import entity.NhanVien;
import entity.TaiKhoan;
import enums.TrangThaiPhanCong;
import enums.VaiTro;
import exception.LoiDuLieu;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lớp truy cập dữ liệu cho bảng dbo.NhanVien và đồng bộ giao dịch với dbo.TaiKhoan.
 */
public class NhanVienDAO {

    private static final String SELECT_NV =
            "SELECT nv.maNV, nv.hoTen, nv.sdtNV, nv.soCCCD, nv.ngaySinh, nv.ngayVaoLam, "
            + "nv.diaChi, nv.dangLamViec, tk.maTK, tk.tenDangNhap, tk.matKhau, tk.vaiTro, tk.dangHoatDong "
            + "FROM dbo.NhanVien nv "
            + "LEFT JOIN dbo.TaiKhoan tk ON nv.maNV = tk.maNV ";

    private final TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();

    /** Tìm vai trò hiện tại của nhân viên đang làm việc và tài khoản đang mở (null nếu bị khóa/không tồn tại). */
    public VaiTro timVaiTroHoatDong(String maNV) {
        if (maNV == null || maNV.isBlank()) {
            return null;
        }
        String sql = "SELECT tk.vaiTro FROM dbo.NhanVien nv "
                + "JOIN dbo.TaiKhoan tk ON nv.maNV = tk.maNV "
                + "WHERE nv.maNV = ? AND nv.dangLamViec = 1 AND tk.dangHoatDong = 1";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maNV);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? VaiTro.tuCSDL(rs.getString("vaiTro")) : null;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Kiểm tra nhân viên có đang làm việc, tài khoản đang mở và giữ vai trò Quản lý hay không. */
    public boolean laQuanLyHoatDong(String maNV) {
        return timVaiTroHoatDong(maNV) == VaiTro.QUAN_LY;
    }

    /** Lấy danh sách toàn bộ nhân viên kèm tài khoản. */
    public List<NhanVien> layTatCa() {
        List<NhanVien> danhSach = new ArrayList<>();
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(SELECT_NV + "ORDER BY nv.maNV");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(docNhanVien(rs));
                }
            }
            return danhSach;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Tìm nhân viên kèm tài khoản theo mã nhân viên. */
    public NhanVien timTheoMa(String maNV) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(SELECT_NV + "WHERE nv.maNV = ?")) {
                ps.setString(1, maNV);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return docNhanVien(rs);
                    }
                    return null;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Lấy danh sách nhân viên đang làm việc và tài khoản đang mở để phân công ca. */
    public List<NhanVien> layNhanVienCoThePhanCong() {
        List<NhanVien> danhSach = new ArrayList<>();
        String sql = SELECT_NV + "WHERE nv.dangLamViec = 1 AND tk.dangHoatDong = 1 ORDER BY nv.maNV";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(docNhanVien(rs));
                }
            }
            return danhSach;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Thêm 1 nhân viên và tài khoản trong cùng 1 transaction SERIALIZABLE. */
    public NhanVien them(NhanVien nv, TaiKhoan tk) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                NhanVien ketQua = themTrongGiaoDich(conn, nv, tk);
                conn.commit();
                return ketQua;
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

    /** Cập nhật thông tin nhân viên và tài khoản trong 1 transaction. */
    public boolean capNhat(NhanVien nv) {
        String sql = "UPDATE dbo.NhanVien SET hoTen = ?, sdtNV = ?, soCCCD = ?, "
                + "ngaySinh = ?, ngayVaoLam = ?, diaChi = ?, dangLamViec = ? WHERE maNV = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setNString(1, nv.getHoTen());
                    ps.setString(2, nv.getSdtNV());
                    ps.setString(3, nv.getSoCCCD());
                    ps.setDate(4, Date.valueOf(nv.getNgaySinh()));
                    ps.setDate(5, Date.valueOf(nv.getNgayVaoLam()));
                    ps.setNString(6, nv.getDiaChi());
                    ps.setBoolean(7, nv.isDangLamViec());
                    ps.setString(8, nv.getMaNV());
                    if (ps.executeUpdate() != 1) {
                        ConnectDB.rollbackAnToan(conn);
                        return false;
                    }
                }
                if (!taiKhoanDAO.capNhatTrongGiaoDich(conn, nv.getTaiKhoan(), nv.getMaNV())) {
                    ConnectDB.rollbackAnToan(conn);
                    return false;
                }
                if (!nv.isDangLamViec() || !nv.getTaiKhoan().isDangHoatDong()) {
                    huyCaTuongLaiTrongGiaoDich(conn, nv.getMaNV());
                }
                conn.commit();
                return true;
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

    /** Khóa hoặc mở khóa tài khoản nhân viên; nếu khóa sẽ tự động hủy các ca trực từ hôm nay trở đi. */
    public boolean khoaMoTaiKhoan(String maNV, boolean mo) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                boolean thanhCong = taiKhoanDAO.doiTrangThaiTrongGiaoDich(conn, maNV, mo);
                if (!thanhCong) {
                    ConnectDB.rollbackAnToan(conn);
                    return false;
                }
                if (!mo) {
                    huyCaTuongLaiTrongGiaoDich(conn, maNV);
                }
                conn.commit();
                return true;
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

    /** Cập nhật mật khẩu đã băm cho tài khoản nhân viên. */
    public boolean capNhatMatKhau(String maNV, String matKhauHash) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            return taiKhoanDAO.capNhatMatKhauTrongGiaoDich(conn, maNV, matKhauHash);
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private void huyCaTuongLaiTrongGiaoDich(Connection conn, String maNV) throws SQLException {
        String sql = "UPDATE dbo.PhanCongCa SET trangThai = ? "
                + "WHERE maNV = ? AND trangThai = ? "
                + "AND ngayLam >= CAST(GETDATE() AS DATE)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TrangThaiPhanCong.DA_HUY.name());
            ps.setString(2, maNV);
            ps.setString(3, TrangThaiPhanCong.DA_PHAN_CONG.name());
            ps.executeUpdate();
        }
    }

    private NhanVien themTrongGiaoDich(Connection conn, NhanVien nv, TaiKhoan tk) throws SQLException {
        String maNV = phatSinhMaTangDan(conn, "NhanVien", "maNV", "NV");
        String maTK = phatSinhMaTangDan(conn, "TaiKhoan", "maTK", "TK");

        String sql = "INSERT INTO dbo.NhanVien "
                + "(maNV, hoTen, sdtNV, soCCCD, ngaySinh, ngayVaoLam, diaChi, dangLamViec) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNV);
            ps.setNString(2, nv.getHoTen());
            ps.setString(3, nv.getSdtNV());
            ps.setString(4, nv.getSoCCCD());
            ps.setDate(5, Date.valueOf(nv.getNgaySinh()));
            ps.setDate(6, Date.valueOf(nv.getNgayVaoLam()));
            ps.setNString(7, nv.getDiaChi());
            ps.setBoolean(8, nv.isDangLamViec());
            ps.executeUpdate();
        }

        tk.setMaTK(maTK);
        tk.setDangHoatDong(nv.isDangLamViec() && tk.isDangHoatDong());
        taiKhoanDAO.themTrongGiaoDich(conn, tk, maNV);
        nv.setMaNV(maNV);
        nv.setTaiKhoan(tk);
        return nv;
    }

    private String phatSinhMaTangDan(Connection conn, String tenBang, String tenCot, String tienTo)
            throws SQLException {
        String sql = "SELECT MAX(TRY_CONVERT(INT, SUBSTRING(" + tenCot + ", " + (tienTo.length() + 1)
                + ", 20))) FROM dbo." + tenBang + " WITH (UPDLOCK, HOLDLOCK)";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            int tiepTheo = rs.getInt(1) + 1;
            if (tiepTheo > 9999) {
                throw new SQLException("Đã hết khoảng mã " + tienTo + ".");
            }
            return tienTo + String.format(Locale.ROOT, "%04d", tiepTheo);
        }
    }

    private NhanVien docNhanVien(ResultSet rs) throws SQLException {
        NhanVien nv = new NhanVien();
        nv.setMaNV(rs.getString("maNV"));
        nv.setHoTen(rs.getString("hoTen"));
        nv.setSdtNV(rs.getString("sdtNV"));
        nv.setSoCCCD(rs.getString("soCCCD"));
        nv.setNgaySinh(rs.getDate("ngaySinh").toLocalDate());
        nv.setNgayVaoLam(rs.getDate("ngayVaoLam").toLocalDate());
        nv.setDiaChi(rs.getString("diaChi"));
        nv.setDangLamViec(rs.getBoolean("dangLamViec"));

        TaiKhoan tk = TaiKhoanDAO.docTuResultSet(rs);
        if (tk != null) {
            nv.setTaiKhoan(tk);
            tk.setNhanVien(nv);
        }
        return nv;
    }
}
