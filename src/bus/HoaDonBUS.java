package bus;

import dao.HoaDonDAO;
import entity.ChiTietHoaDon;
import entity.HoaDon;
import java.util.ArrayList;
import java.util.List;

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
        }
        return false;
    }
}
