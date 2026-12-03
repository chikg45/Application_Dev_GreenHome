package bus;

import dao.NhanVienDAO;
import entity.NhanVien;
import entity.TaiKhoan;
import enums.VaiTro;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import util.MatKhau;

/**
 * Lớp nghiệp vụ quản lý nhân viên và tài khoản (UC009, NV-01..NV-03).
 */
public class NhanVienBUS {
    public static final String MAT_KHAU_MAC_DINH = "123456";

    private final String maQuanLy;
    private final NhanVienDAO dao = new NhanVienDAO();

    /** Khởi tạo với mã người đăng nhập. */
    public NhanVienBUS(String maQuanLy) {
        this.maQuanLy = maQuanLy;
    }

    /** Lấy danh sách toàn bộ nhân viên (chỉ Quản lý). */
    public List<NhanVien> layTatCa() {
        yeuCauQuanLy();
        return dao.layTatCa();
    }

    /** Lấy danh sách nhân viên đang làm việc và tài khoản đang mở để phân công ca. */
    public List<NhanVien> layNhanVienCoThePhanCong() {
        yeuCauQuanLy();
        return dao.layNhanVienCoThePhanCong();
    }

    /** Tìm nhân viên theo mã (nhân viên xem chính mình, Quản lý xem tất cả). */
    public NhanVien timTheoMa(String maNV) {
        if (!Objects.equals(maQuanLy, maNV)) {
            yeuCauQuanLy();
        }
        return dao.timTheoMa(maNV);
    }

    /** Thêm mới nhân viên và cấp tài khoản mặc định (mật khẩu 123456 đã băm). */
    public NhanVien themNhanVien(NhanVien nv) {
        yeuCauQuanLy();
        kiemTra(nv);
        char[] password = MAT_KHAU_MAC_DINH.toCharArray();
        try {
            nv.getTaiKhoan().setMatKhau(MatKhau.taoHash(password));
        } finally {
            Arrays.fill(password, '\0');
        }
        return dao.them(nv, nv.getTaiKhoan());
    }

    /** Cập nhật thông tin nhân viên và tài khoản (chặn Quản lý tự khóa/hạ quyền chính mình). */
    public boolean capNhatNhanVien(NhanVien nv) {
        yeuCauQuanLy();
        kiemTra(nv);
        if (nv.getMaNV() == null || nv.getMaNV().isBlank()) {
            throw new IllegalArgumentException("Thiếu mã nhân viên cần cập nhật.");
        }
        if (maQuanLy.equals(nv.getMaNV()) && (!nv.isDangLamViec()
                || !nv.getTaiKhoan().isDangHoatDong()
                || nv.getTaiKhoan().getVaiTro() != VaiTro.QUAN_LY)) {
            throw new IllegalArgumentException(
                    "Không thể tự khóa, nghỉ việc hoặc bỏ quyền Quản lý của chính mình.");
        }
        return dao.capNhat(nv);
    }

    /** Khóa hoặc mở khóa tài khoản nhân viên (chặn tự khóa và chặn mở khóa người đã nghỉ). */
    public boolean khoaMoTaiKhoan(String maNV, boolean mo) {
        yeuCauQuanLy();
        if (maQuanLy.equals(maNV)) {
            throw new IllegalArgumentException("Không thể tự khóa tài khoản của chính mình.");
        }
        NhanVien nv = dao.timTheoMa(maNV);
        if (nv == null) {
            return false;
        }
        if (mo && !nv.isDangLamViec()) {
            throw new IllegalArgumentException("Nhân viên đã nghỉ việc không thể mở khóa tài khoản.");
        }
        return dao.khoaMoTaiKhoan(maNV, mo);
    }

    /** Đặt lại mật khẩu tài khoản nhân viên về mặc định 123456 (chỉ Quản lý). */
    public boolean datLaiMatKhau(String maNV) {
        yeuCauQuanLy();
        if (maNV == null || maNV.isBlank()) {
            throw new IllegalArgumentException("Thiếu mã nhân viên cần đặt lại mật khẩu.");
        }
        NhanVien nv = dao.timTheoMa(maNV.trim());
        if (nv == null || nv.getTaiKhoan() == null) {
            return false;
        }
        if (!nv.isDangLamViec()) {
            throw new IllegalArgumentException("Không thể đặt lại mật khẩu cho nhân viên đã nghỉ việc.");
        }
        char[] password = MAT_KHAU_MAC_DINH.toCharArray();
        try {
            return dao.capNhatMatKhau(nv.getMaNV(), MatKhau.taoHash(password));
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void yeuCauQuanLy() {
        if (maQuanLy == null || maQuanLy.isBlank()) {
            throw new SecurityException("Chưa đăng nhập.");
        }
        if (!dao.laQuanLyHoatDong(maQuanLy)) {
            throw new SecurityException("Chỉ Quản lý đang hoạt động mới được thực hiện thao tác này.");
        }
    }

    private static void kiemTra(NhanVien nv) {
        if (nv == null || nv.getTaiKhoan() == null) {
            throw new IllegalArgumentException("Thiếu hồ sơ hoặc tài khoản.");
        }
        TaiKhoan tk = nv.getTaiKhoan();
        if (nv.getHoTen() == null || nv.getHoTen().trim().length() < 2
                || nv.getHoTen().trim().length() > 50) {
            throw new IllegalArgumentException("Họ tên phải từ 2 đến 50 ký tự.");
        }
        if (nv.getSdtNV() == null || !nv.getSdtNV().matches("0\\d{9}")) {
            throw new IllegalArgumentException("Số điện thoại phải gồm 10 số, bắt đầu bằng 0.");
        }
        if (nv.getSoCCCD() == null || !nv.getSoCCCD().matches("\\d{12}")) {
            throw new IllegalArgumentException("CCCD phải gồm đúng 12 chữ số.");
        }
        if (!nv.duTuoiLaoDong()) {
            throw new IllegalArgumentException("Nhân viên phải đủ 18 tuổi.");
        }
        if (nv.getNgayVaoLam() == null || nv.getNgayVaoLam().isAfter(LocalDate.now())
                || nv.getNgayVaoLam().isBefore(nv.getNgaySinh())) {
            throw new IllegalArgumentException("Ngày vào làm không hợp lệ.");
        }
        if (tk.getTenDangNhap() == null || !tk.getTenDangNhap().matches("[a-zA-Z0-9_]{4,30}")) {
            throw new IllegalArgumentException("Tên đăng nhập 4–30 ký tự, chỉ chữ/số/_.");
        }
        if (tk.getVaiTro() == null) {
            throw new IllegalArgumentException("Chưa chọn vai trò.");
        }
        if (!nv.isDangLamViec()) {
            tk.setDangHoatDong(false);
        }
    }
}
