package bus;

import dao.HoaDonDAO;
import entity.HoaDon;
import java.util.List;

/**
 * Lớp nghiệp vụ tra cứu và xem chi tiết hóa đơn bán hàng.
 */
public class HoaDonBUS {
    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();

    /** Lấy danh sách tất cả hóa đơn hoặc 1 hóa đơn theo mã. */
    public List<HoaDon> layDanhSach(String maHD) {
        return hoaDonDAO.layDanhSach(maHD);
    }

    /** Lấy danh sách phiếu đổi/trả liên quan đến hóa đơn. */
    public List<String> layPhieuLienQuan(String maHD) {
        if (maHD == null || maHD.isBlank()) {
            return List.of();
        }
        return hoaDonDAO.layPhieuLienQuan(maHD.trim());
    }
}
