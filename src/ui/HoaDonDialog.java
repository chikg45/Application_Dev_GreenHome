package ui;

import bus.HoaDonBUS;
import entity.HoaDon;
import java.awt.Component;
import java.util.List;
import net.sf.jasperreports.engine.JasperPrint;
import report.InBaoCaoJasper;
import ui.theme.UiTheme;

/**
 * Hộp thoại xem trước và in Hóa đơn bán hàng bằng JasperReports 6.x (chỉ xem trước & in, không xuất PDF).
 * Luồng chuẩn 3 tầng: UI (HoaDonDialog) -> BUS (HoaDonBUS) -> report (InBaoCaoJasper).
 */
public final class HoaDonDialog {

    private HoaDonDialog() {
    }

    /** Mở cửa sổ xem trước và in hóa đơn theo mã hóa đơn. */
    public static void moChiTiet(Component parent, String maHoaDon) {
        HoaDonBUS bus = new HoaDonBUS();
        try {
            List<HoaDon> ds = bus.layDanhSach(maHoaDon);
            if (ds.isEmpty()) {
                UiTheme.hienThiThongBao(parent, "Không tìm thấy hóa đơn " + maHoaDon + ".");
                return;
            }
            HoaDon hd = ds.get(0);
            List<String> phieuDoiTra = bus.layPhieuLienQuan(maHoaDon);
            JasperPrint banIn = InBaoCaoJasper.taoBanInHoaDon(hd, phieuDoiTra);
            InBaoCaoJasper.xemTruocVaIn(parent, "Hóa đơn " + hd.getMaHD(), banIn);
        } catch (Exception ex) {
            UiTheme.hienThiLoi(parent, ex);
        }
    }
}
