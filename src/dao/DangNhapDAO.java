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
 * Lớp truy cập dữ liệu phục vụ xác thực đăng nhập qua dbo.TaiKhoan và dbo.NhanVien.
 */
public class DangNhapDAO {

    /** Kiểm tra nhanh khả năng mở kết nối tới SQL Server (timeout 3 giây). */
    public boolean kiemTraKetNoi() {
        return ConnectDB.getInstance().kiemTraKetNoi(3);
    }

    /** Đóng kết nối dùng chung khi người dùng đăng xuất. */
    public void dongKetNoi() {
        ConnectDB.getInstance().dongKetNoi();
    }

    private static final String SELECT_TAI_KHOAN =
            "SELECT nv.maNV, nv.hoTen, nv.dangLamViec, "
            + "tk.maTK, tk.tenDangNhap, tk.matKhau, tk.vaiTro, tk.dangHoatDong "
            + "FROM dbo.TaiKhoan tk "
            + "JOIN dbo.NhanVien nv ON nv.maNV = tk.maNV ";

    private final TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();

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
            return taiKhoanDAO.capNhatMatKhauTrongGiaoDich(conn, maNV, matKhauHash);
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

                    TaiKhoan tk = new TaiKhoan();
                    tk.setMaTK(rs.getString("maTK"));
                    tk.setTenDangNhap(rs.getString("tenDangNhap"));
                    tk.setMatKhau(rs.getString("matKhau"));
                    tk.setVaiTro(VaiTro.tuCSDL(rs.getString("vaiTro")));
                    tk.setDangHoatDong(rs.getBoolean("dangHoatDong"));
                    tk.setNhanVien(nv);
                    nv.setTaiKhoan(tk);
                    return nv;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }
}
