package bus;

import dao.KhachHangDAO;
import dto.KhachHangThongKeDTO;
import entity.KhachHang;
import java.util.List;

/**
 * Lớp nghiệp vụ quản lý hồ sơ khách hàng (UC004, KH-01..KH-04).
 */
public class KhachHangBUS {
    private final KhachHangDAO khachHangDAO = new KhachHangDAO();

    /** Lấy danh sách khách hàng kèm thống kê mua hàng. */
    public List<KhachHangThongKeDTO> layDanhSach() {
        return khachHangDAO.layDanhSach();
    }

    /** Lấy lịch sử các hóa đơn của một khách hàng. */
    public List<String[]> layLichSuHoaDon(String maKH) {
        if (maKH == null || maKH.isBlank()) {
            throw new IllegalArgumentException("Mã khách hàng không được trống.");
        }
        return khachHangDAO.layLichSuHoaDon(maKH.trim());
    }

    /** Kiểm tra hợp lệ, kiểm tra trùng SĐT và thêm mới khách hàng. */
    public KhachHang them(String ten, String sdt, String diaChi) {
        kiemTra(ten, sdt, diaChi);
        String sdtChuan = sdt.trim();
        KhachHang daTonTai = khachHangDAO.timTheoSDT(sdtChuan);
        if (daTonTai != null) {
            throw new IllegalArgumentException(
                    "Số điện thoại " + sdtChuan + " đã tồn tại ở hồ sơ " + daTonTai.getMaKH() + ".");
        }
        return khachHangDAO.them(ten.trim(), sdtChuan, diaChi == null ? "" : diaChi.trim());
    }

    /** Kiểm tra hợp lệ, kiểm tra trùng SĐT và cập nhật thông tin khách hàng. */
    public void capNhat(String maKH, String ten, String sdt, String diaChi) {
        kiemTraKhongPhaiVangLai(maKH);
        if (maKH == null || !maKH.matches("KH[0-9]{8}")) {
            throw new IllegalArgumentException("Mã khách hàng phải có dạng KH00000001 (KH + 8 chữ số).");
        }
        kiemTra(ten, sdt, diaChi);
        String sdtChuan = sdt.trim();
        KhachHang khTrung = khachHangDAO.timTheoSDT(sdtChuan);
        if (khTrung != null && !maKH.equals(khTrung.getMaKH())) {
            throw new IllegalArgumentException(
                    "Số điện thoại " + sdtChuan + " đã tồn tại ở hồ sơ " + khTrung.getMaKH() + ".");
        }
        if (!khachHangDAO.capNhat(maKH, ten.trim(), sdtChuan, diaChi == null ? "" : diaChi.trim())) {
            throw new IllegalArgumentException("Không tìm thấy khách hàng mã " + maKH + ".");
        }
    }

    /** Chặn thao tác xóa hồ sơ Khách vãng lai (và thông báo giữ nguyên lịch sử khách hàng). */
    public void kiemTraKhongPhaiVangLai(String maKH) {
        if (maKH != null && KhachHang.MA_KHACH_VANG_LAI.equals(maKH.trim())) {
            throw new IllegalArgumentException(
                    "Không được sửa hoặc xóa hồ sơ Khách vãng lai (" + KhachHang.MA_KHACH_VANG_LAI + ").");
        }
    }

    /** Kiểm tra tính hợp lệ của họ tên, số điện thoại và địa chỉ khách hàng. */
    public static void kiemTra(String ten, String sdt, String diaChi) {
        if (ten == null || ten.trim().isEmpty()) {
            throw new IllegalArgumentException("Họ tên khách hàng không được để trống.");
        }
        int doDaiTen = ten.trim().length();
        if (doDaiTen < 2 || doDaiTen > 50) {
            throw new IllegalArgumentException("Họ tên khách hàng phải dài từ 2 đến 50 ký tự.");
        }
        if (sdt == null || !sdt.trim().matches("0[0-9]{9}")) {
            throw new IllegalArgumentException("Số điện thoại phải gồm đúng 10 chữ số, bắt đầu bằng 0.");
        }
        if (KhachHang.SDT_KHACH_VANG_LAI.equals(sdt.trim())) {
            throw new IllegalArgumentException(
                    "Số điện thoại " + KhachHang.SDT_KHACH_VANG_LAI + " chỉ dành riêng cho Khách vãng lai.");
        }
        if (diaChi != null && diaChi.trim().length() > 255) {
            throw new IllegalArgumentException("Địa chỉ tối đa 255 ký tự.");
        }
    }
}
