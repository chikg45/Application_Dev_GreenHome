package dao;

import connectDB.ConnectDB;
import entity.NhanVien;
import entity.TaiKhoan;
import enums.VaiTro;
import exception.LoiDuLieu;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Lớp truy cập dữ liệu thống nhất cho bảng dbo.TaiKhoan (xác thực đăng nhập, đổi mật khẩu và quản lý tài khoản).
 */
public class TaiKhoanDAO {

    private static final String SELECT_TAI_KHOAN =
            "SELECT nv.maNV, nv.hoTen, nv.dangLamViec, "
            + "tk.maTK, tk.tenDangNhap, tk.matKhau, tk.vaiTro, tk.dangHoatDong "
            + "FROM dbo.TaiKhoan tk "
            + "JOIN dbo.NhanVien nv ON nv.maNV = tk.maNV ";

    /** Kiểm tra nhanh khả năng mở kết nối tới SQL Server (timeout 3 giây). */
    public boolean kiemTraKetNoi() {
        return ConnectDB.getInstance().kiemTraKetNoi(3);
    }

    /** Đóng kết nối dùng chung khi người dùng đăng xuất. */
    public void dongKetNoi() {
        ConnectDB.getInstance().dongKetNoi();
    }

    /** Tìm thông tin nhân viên kèm tài khoản theo tên đăng nhập. */
    public NhanVien timTheoTenDangNhap(String tenDangNhap) {
        return timMotNhanVien(SELECT_TAI_KHOAN + "WHERE tk.tenDangNhap = ?", tenDangNhap);
    }

    /** Tìm thông tin nhân viên kèm tài khoản theo mã nhân viên. */
    public NhanVien timTheoMaNV(String maNV) {
        return timMotNhanVien(SELECT_TAI_KHOAN + "WHERE nv.maNV = ?", maNV);
    }

    /** Cập nhật mật khẩu đã băm cho tài khoản của nhân viên đang đăng nhập. */
    public boolean capNhatMatKhau(String maNV, String matKhauHash) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            return capNhatMatKhauTrongGiaoDich(conn, maNV, matKhauHash);
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private NhanVien timMotNhanVien(String sql, String giaTri) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, giaTri);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    NhanVien nv = new NhanVien();
                    nv.setMaNV(rs.getString("maNV"));
                    nv.setHoTen(rs.getString("hoTen"));
                    nv.setDangLamViec(rs.getBoolean("dangLamViec"));

                    TaiKhoan tk = docTuResultSet(rs);
                    if (tk != null) {
                        tk.setNhanVien(nv);
                        nv.setTaiKhoan(tk);
                    }
                    return nv;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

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
