package bus;

import dao.NhanVienDAO;
import dao.ThuongHieuDAO;
import entity.ThuongHieu;
import java.util.List;

/**
 * Lớp nghiệp vụ quản lý Thương hiệu.
 */
public class ThuongHieuBUS {
    private final String maNVDangNhap;
    private final ThuongHieuDAO dao = new ThuongHieuDAO();
    private final NhanVienDAO nhanVienDAO = new NhanVienDAO();

    /** Khởi tạo với mã nhân viên đăng nhập. */
    public ThuongHieuBUS(String maNVDangNhap) {
        this.maNVDangNhap = maNVDangNhap;
    }

    /** Lấy danh sách toàn bộ thương hiệu. */
    public List<ThuongHieu> layTatCa() {
        return dao.layTatCa();
    }

    /** Thêm mới thương hiệu (chỉ Quản lý). */
    public boolean themThuongHieu(ThuongHieu th) {
        yeuCauQuanLy();
        kiemTraDuLieu(th);
        if (dao.timTheoMa(th.getMaThuongHieu()) != null) {
            throw new IllegalArgumentException("Mã thương hiệu đã tồn tại.");
        }
        return dao.them(th);
    }

    /** Cập nhật thông tin thương hiệu (chỉ Quản lý). */
    public boolean capNhatThuongHieu(ThuongHieu th) {
        yeuCauQuanLy();
        kiemTraDuLieu(th);
        return dao.capNhat(th);
    }

    /** Xóa thương hiệu nếu chưa có sản phẩm nào tham chiếu (chỉ Quản lý). */
    public boolean xoaThuongHieu(String maTH) {
        yeuCauQuanLy();
        if (maTH == null || !maTH.matches("TH\\d{3}")) {
            throw new IllegalArgumentException("Mã thương hiệu phải có dạng TH001.");
        }
        if (dao.dangCoSanPham(maTH)) {
            throw new IllegalStateException("Không thể xóa thương hiệu đang có sản phẩm.");
        }
        return dao.xoa(maTH);
    }

    private void yeuCauQuanLy() {
        if (maNVDangNhap == null || maNVDangNhap.isBlank()) {
            throw new SecurityException("Chưa đăng nhập.");
        }
        if (!nhanVienDAO.laQuanLyHoatDong(maNVDangNhap)) {
            throw new SecurityException("Chỉ Quản lý đang hoạt động mới được thực hiện thao tác này.");
        }
    }

    private void kiemTraDuLieu(ThuongHieu th) {
        if (th == null) {
            throw new IllegalArgumentException("Thương hiệu không được null.");
        }
        if (th.getMaThuongHieu() == null || !th.getMaThuongHieu().matches("TH\\d{3}")) {
            throw new IllegalArgumentException("Mã thương hiệu phải có dạng TH001.");
        }
        String ten = th.getTenThuongHieu();
        if (ten == null || ten.trim().length() < 2 || ten.trim().length() > 50) {
            throw new IllegalArgumentException("Tên thương hiệu phải từ 2 đến 50 ký tự.");
        }
    }
}
