package bus;

import dao.NhanVienDAO;
import dao.PhanCongCaDAO;
import entity.CaLamViec;
import entity.NhanVien;
import entity.PhanCongCa;
import enums.VaiTro;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Lớp nghiệp vụ phân công ca làm việc (UC010, CL-01..CL-07).
 */
public class PhanCongCaBUS {
    public static final int SO_NGUOI_TOI_DA_MOT_CA = 4;

    private final String maDangNhap;
    private final PhanCongCaDAO dao = new PhanCongCaDAO();
    private final NhanVienDAO nhanVienDAO = new NhanVienDAO();

    /** Khởi tạo với mã nhân viên đăng nhập. */
    public PhanCongCaBUS(String maDangNhap) {
        this.maDangNhap = Objects.requireNonNull(maDangNhap, "Mã nhân viên đăng nhập không được null.");
    }

    /** Lấy danh sách toàn bộ ca làm việc cố định. */
    public List<CaLamViec> layDanhSachCa() {
        return dao.layTatCaCaLamViec();
    }

    /** Đếm số ca được phân công cho nhân viên trong tuần (từ thứ Hai). */
    public static int demSoCaTrongTuan(NhanVien nhanVien, LocalDate ngayDauTuan) {
        if (nhanVien == null) {
            throw new IllegalArgumentException("Nhân viên không được null.");
        }
        return nhanVien.demSoCaTrongTuan(ngayDauTuan);
    }

    /** Đếm tổng số ca đã được phân công cho nhân viên. */
    public static int demTongSoCa(NhanVien nhanVien) {
        if (nhanVien == null) {
            throw new IllegalArgumentException("Nhân viên không được null.");
        }
        return nhanVien.demTongSoCa();
    }

    /** Lấy lịch phân công ca theo khoảng ngày (nhân viên thường chỉ xem lịch của chính mình). */
    public List<PhanCongCa> layLich(LocalDate dau, LocalDate cuoi, String nhanVienLoc) {
        if (dau == null || cuoi == null || cuoi.isBefore(dau)) {
            throw new IllegalArgumentException("Khoảng ngày xem lịch không hợp lệ.");
        }
        NhanVien nguoiXem = nhanVienDAO.timTheoMa(maDangNhap);
        if (nguoiXem == null || nguoiXem.getTaiKhoan() == null
                || !nguoiXem.getTaiKhoan().dangHoatDongHopLe()) {
            throw new SecurityException("Tài khoản không còn hoạt động.");
        }
        boolean laQuanLy = (nguoiXem.getTaiKhoan().getVaiTro() == VaiTro.QUAN_LY);
        if (!laQuanLy && nhanVienLoc != null && !nhanVienLoc.isBlank() && !nhanVienLoc.equals(maDangNhap)) {
            throw new SecurityException("Nhân viên chỉ được xem lịch làm việc của bản thân.");
        }
        String maLoc = laQuanLy ? ((nhanVienLoc == null || nhanVienLoc.isBlank()) ? null : nhanVienLoc) : maDangNhap;
        return dao.layLich(dau, cuoi, maLoc);
    }

    /** Thêm phân công ca mới (kiểm tra quyền Quản lý, nhân viên hoạt động và trùng giờ ca). */
    public String them(String maNV, LocalDate ngay, String maCa) {
        yeuCauQuanLy();
        kiemTraHopLePhanCong(maNV, ngay, maCa);
        return dao.them(maNV, ngay, maCa);
    }

    /** Hủy mềm phân công ca (chỉ Quản lý). */
    public boolean huy(String id) {
        yeuCauQuanLy();
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Thiếu mã phân công.");
        }
        return dao.huy(id);
    }

    private void yeuCauQuanLy() {
        if (maDangNhap == null || maDangNhap.isBlank()) {
            throw new SecurityException("Chưa đăng nhập.");
        }
        if (!nhanVienDAO.laQuanLyHoatDong(maDangNhap)) {
            throw new SecurityException("Chỉ Quản lý đang hoạt động mới được thực hiện thao tác này.");
        }
    }

    private void kiemTraHopLePhanCong(String maNV, LocalDate ngay, String maCa) {
        if (maNV == null || maNV.isBlank() || maCa == null || maCa.isBlank() || ngay == null) {
            throw new IllegalArgumentException("Phải chọn nhân viên, ngày và ca hợp lệ.");
        }
        NhanVien nv = nhanVienDAO.timTheoMa(maNV);
        if (nv == null || nv.getTaiKhoan() == null || !nv.getTaiKhoan().dangHoatDongHopLe()) {
            throw new IllegalArgumentException(
                    "Không thể phân ca cho nhân viên đã nghỉ hoặc tài khoản bị khóa.");
        }
        CaLamViec caMoi = dao.timCaLamViecTheoMa(maCa);
        if (caMoi == null) {
            throw new IllegalArgumentException("Ca làm việc không tồn tại.");
        }
        List<PhanCongCa> lichTrongNgayToanShop = dao.layLich(ngay, ngay, null);
        int soNguoiTrongCa = 0;
        for (PhanCongCa pc : lichTrongNgayToanShop) {
            if (pc.getNhanVien() != null && maNV.equals(pc.getNhanVien().getMaNV())
                    && caMoi.kiemTraGiaoNhau(pc.getCaLamViec())) {
                throw new IllegalArgumentException(
                        "Nhân viên đã được phân công ca trùng thời gian trong ngày này.");
            }
            if (pc.getCaLamViec() != null && maCa.equals(pc.getCaLamViec().getMaCa())) {
                soNguoiTrongCa++;
            }
        }
        if (soNguoiTrongCa >= SO_NGUOI_TOI_DA_MOT_CA) {
            throw new IllegalArgumentException(
                    "Mỗi ca làm việc chỉ được phân công tối đa " + SO_NGUOI_TOI_DA_MOT_CA + " nhân viên.");
        }
    }
}
