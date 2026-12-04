package bus;

import dao.DangNhapDAO;
import entity.NhanVien;
import java.util.Arrays;
import util.MatKhau;

/**
 * Lớp nghiệp vụ xử lý đăng nhập, xác thực và đổi mật khẩu tài khoản (UC011).
 */
public class DangNhapBUS {
    private final DangNhapDAO dangNhapDAO = new DangNhapDAO();

    /** Kiểm tra kết nối tới SQL Server trước khi cho phép người dùng đăng nhập. */
    public boolean kiemTraKetNoi() {
        return dangNhapDAO.kiemTraKetNoi();
    }

    /** Đóng kết nối CSDL khi người dùng đăng xuất. */
    public void dangXuat() {
        dangNhapDAO.dongKetNoi();
    }

    /** Kiểm tra thông tin đầu vào, trạng thái hoạt động và mật khẩu đăng nhập. */
    public NhanVien dangNhap(String tenDangNhap, char[] matKhau) {
        if (tenDangNhap == null || tenDangNhap.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập tên đăng nhập.");
        }
        if (matKhau == null || matKhau.length == 0) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu.");
        }
        NhanVien nv = dangNhapDAO.timTheoTenDangNhap(tenDangNhap.trim());
        if (nv == null || nv.getTaiKhoan() == null
                || !nv.getTaiKhoan().dangHoatDongHopLe()
                || !MatKhau.khop(matKhau, nv.getTaiKhoan().getMatKhau())) {
            throw new IllegalArgumentException(
                    "Tên đăng nhập hoặc mật khẩu không đúng, hoặc tài khoản đã bị khóa.");
        }
        return nv;
    }

    /** Đổi mật khẩu cho nhân viên đang đăng nhập sau khi xác thực mật khẩu hiện tại. */
    public void doiMatKhau(String maNV, char[] matKhauCu, char[] matKhauMoi, char[] xacNhanMoi) {
        if (maNV == null || maNV.isBlank()) {
            throw new SecurityException("Chưa đăng nhập.");
        }
        if (matKhauCu == null || matKhauCu.length == 0) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu hiện tại.");
        }
        if (matKhauMoi == null || matKhauMoi.length < 6) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }
        if (xacNhanMoi == null || !Arrays.equals(matKhauMoi, xacNhanMoi)) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }
        if (Arrays.equals(matKhauCu, matKhauMoi)) {
            throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại.");
        }
        NhanVien nv = dangNhapDAO.timTheoMaNV(maNV.trim());
        if (nv == null || nv.getTaiKhoan() == null || !nv.getTaiKhoan().dangHoatDongHopLe()) {
            throw new IllegalStateException("Tài khoản không còn hoạt động.");
        }
        if (!MatKhau.khop(matKhauCu, nv.getTaiKhoan().getMatKhau())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng.");
        }
        String hashMoi = MatKhau.taoHash(matKhauMoi);
        if (!dangNhapDAO.capNhatMatKhau(nv.getMaNV(), hashMoi)) {
            throw new IllegalStateException("Không cập nhật được mật khẩu.");
        }
    }
}
