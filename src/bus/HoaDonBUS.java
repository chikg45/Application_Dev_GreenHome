package bus;

import dao.HoaDonDAO;
import entity.ChiTietHoaDon;
import entity.HoaDon;
import entity.KhachHang;
import entity.KhuyenMai;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Lớp nghiệp vụ tra cứu danh sách hóa đơn bán hàng và phiếu đổi/trả liên quan.
 */
public class HoaDonBUS {

    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();

    /** Lấy danh sách hóa đơn (hoặc 1 hóa đơn theo mã nếu maHD != null). */
    public List<HoaDon> layDanhSach(String maHD) {
        return hoaDonDAO.layDanhSach(maHD);
    }

    /** Lấy danh sách mã phiếu đổi/trả liên quan đến một hóa đơn. */
    public List<String> layPhieuLienQuan(String maHD) {
        if (maHD == null || maHD.isBlank()) {
            return List.of();
        }
        return hoaDonDAO.layPhieuLienQuan(maHD.trim());
    }

    /** Lọc danh sách hóa đơn theo mã HĐ, tên/SĐT khách, nhân viên, mã SP hoặc Serial/IMEI. */
    public List<HoaDon> locDanhSach(List<HoaDon> danhSach, String tuKhoa) {
        if (danhSach == null) {
            return List.of();
        }
        String key = tuKhoa == null ? "" : tuKhoa.trim().toLowerCase();
        if (key.isEmpty()) {
            return new ArrayList<>(danhSach);
        }
        List<HoaDon> ketQua = new ArrayList<>();
        for (HoaDon hd : danhSach) {
            if (khopTuKhoa(hd, key)) {
                ketQua.add(hd);
            }
        }
        return ketQua;
    }

    private boolean khopTuKhoa(HoaDon hd, String key) {
        if (hd.getMaHD().toLowerCase().contains(key)
                || hd.getKhachHang().getTenKH().toLowerCase().contains(key)
                || hd.getKhachHang().getSdtKH().toLowerCase().contains(key)
                || hd.getNhanVien().getHoTen().toLowerCase().contains(key)) {
            return true;
        }
        for (ChiTietHoaDon ct : hd.getDanhSachChiTietHoaDon()) {
            if (ct.getSanPham() != null && ct.getSanPham().getMaSP() != null
                    && ct.getSanPham().getMaSP().toLowerCase().contains(key)) {
                return true;
            }
            if (ct.getSerialIMEI() != null && ct.getSerialIMEI().toLowerCase().contains(key)) {
                return true;
            }
            KhuyenMai km = ct.getKhuyenMai();
            if (km != null) {
                if (km.getMaKM() != null && km.getMaKM().toLowerCase().contains(key)) {
                    return true;
                }
                if (km.getMaCode() != null && km.getMaCode().toLowerCase().contains(key)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Định dạng nhãn mã khuyến mãi đã áp dụng (phân biệt tự động hay nhập mã riêng). */
    public static String dinhDangNhanKhuyenMai(KhuyenMai km) {
        if (km == null || km.getMaKM() == null || km.getMaKM().isBlank()) {
            return "";
        }
        if (km.isCanNhapMa() && km.getMaCode() != null && !km.getMaCode().isBlank()) {
            return km.getMaKM() + " [Mã: " + km.getMaCode() + "]";
        }
        return km.getMaKM() + " (Tự động)";
    }

    /** Tóm tắt tất cả mã khuyến mãi đã áp dụng trên một hóa đơn (đã khử trùng). */
    public static String tomTatKhuyenMaiHoaDon(HoaDon hd) {
        if (hd == null) {
            return "Không áp dụng";
        }
        Set<String> ds = new LinkedHashSet<>();
        for (ChiTietHoaDon ct : hd.getDanhSachChiTietHoaDon()) {
            String nhan = dinhDangNhanKhuyenMai(ct.getKhuyenMai());
            if (!nhan.isEmpty()) {
                ds.add(nhan);
            }
        }
        return ds.isEmpty() ? "Không áp dụng" : String.join(", ", ds);
    }

    /** Tính số điểm tích lũy được cộng thêm từ hóa đơn (TD-01, TD-03). */
    public static int tinhDiemTichLuyHoaDon(HoaDon hd) {
        if (hd == null || hd.getKhachHang() == null || hd.getKhachHang().laKhachVangLai()) {
            return 0;
        }
        return hd.getKhachHang().tinhDiemCongThem(hd.tinhTongTienThanhToan());
    }

    /** Tóm tắt gọn thông tin điểm tích lũy (đã dùng / cộng thêm) cho bảng tra cứu hóa đơn. */
    public static String tomTatTichDiemHoaDon(HoaDon hd) {
        if (hd == null || hd.getKhachHang() == null || hd.getKhachHang().laKhachVangLai()) {
            return "—";
        }
        int diemCong = tinhDiemTichLuyHoaDon(hd);
        Integer diemDung = hd.getDiemSuDung();
        if (diemDung != null && diemDung > 0) {
            return "Dùng " + diemDung + " / +" + diemCong + " điểm";
        }
        return "+" + diemCong + " điểm";
    }

    /** Chuỗi chi tiết điểm tích lũy hiển thị trên chứng từ hóa đơn in JasperReports. */
    public static String tomTatTichDiemChoIn(HoaDon hd) {
        if (hd == null || hd.getKhachHang() == null || hd.getKhachHang().laKhachVangLai()) {
            return "Khách vãng lai (không áp dụng tích/dùng điểm)";
        }
        int diemCong = tinhDiemTichLuyHoaDon(hd);
        Integer diemDung = hd.getDiemSuDung();
        if (diemDung != null && diemDung > 0) {
            return "Đã dùng: -" + diemDung + " điểm  |  Tích thêm: +" + diemCong + " điểm";
        }
        return "Tích thêm: +" + diemCong + " điểm (1 điểm / "
                + String.format(java.util.Locale.forLanguageTag("vi-VN"), "%,d đ", KhachHang.MUC_TICH_MOT_DIEM)
                + " thực trả)";
    }
}
