package report;

import bus.HoaDonBUS;
import dto.DoiTraDTO;
import entity.ChiTietHoaDon;
import entity.HoaDon;
import entity.KhachHang;
import entity.KhuyenMai;
import enums.HinhThucXuLy;
import enums.PhuongThucThanhToan;
import enums.TinhTrangKhiDoiTra;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.swing.JRViewer;
import ui.theme.UiTheme;

/**
 * Lớp tiện ích xem trước và in Hóa đơn & Phiếu đổi/trả bằng JasperReports 6.x.
 * Không xuất file PDF, không viết SQL trong JRXML, chỉ biên dịch mẫu 1 lần rồi tái sử dụng.
 */
public final class InBaoCaoJasper {

    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Locale LOCALE_VI = Locale.forLanguageTag("vi-VN");

    private static JasperReport mauHoaDon;
    private static JasperReport mauPhieuDoiTra;

    private InBaoCaoJasper() {
    }

    /** Tạo đối tượng JasperPrint cho Hóa đơn bán hàng từ Entity HoaDon. */
    public static JasperPrint taoBanInHoaDon(HoaDon hd, List<String> phieuLienQuan) {
        if (hd == null) {
            throw new IllegalArgumentException("Hóa đơn không được null.");
        }
        try {
            JasperReport report = layMauHoaDon();
            Map<String, Object> params = taoThamSoHoaDon(hd, phieuLienQuan);
            List<DongHoaDonIn> dsDong = taoDanhSachDongHoaDon(hd);
            return JasperFillManager.fillReport(report, params, new JRBeanCollectionDataSource(dsDong));
        } catch (JRException | IOException ex) {
            throw new IllegalStateException("Không tạo được bản in Hóa đơn: " + ex.getMessage(), ex);
        }
    }

    /** Tạo đối tượng JasperPrint cho Phiếu đổi/trả hàng từ DTO DoiTraDTO.Phieu. */
    public static JasperPrint taoBanInPhieuDoiTra(DoiTraDTO.Phieu phieu, String tenTrangThai) {
        if (phieu == null) {
            throw new IllegalArgumentException("Phiếu đổi/trả không được null.");
        }
        try {
            JasperReport report = layMauPhieuDoiTra();
            Map<String, Object> params = taoThamSoPhieuDoiTra(phieu, tenTrangThai);
            List<DongDoiTraIn> dsDong = taoDanhSachDongDoiTra(phieu);
            return JasperFillManager.fillReport(report, params, new JRBeanCollectionDataSource(dsDong));
        } catch (JRException | IOException ex) {
            throw new IllegalStateException("Không tạo được bản in Phiếu đổi/trả: " + ex.getMessage(), ex);
        }
    }

    /** Mở cửa sổ xem trước (JRViewer) kèm nút In trực tiếp bằng JasperPrintManager. */
    public static void xemTruocVaIn(Component parent, String tieuDe, JasperPrint jasperPrint) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(owner, "Xem trước & In — " + tieuDe, Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(900, 740);
        dlg.setMinimumSize(new Dimension(720, 560));
        dlg.setLocationRelativeTo(parent);

        JPanel pnlGoc = new JPanel(new BorderLayout(0, 10));
        pnlGoc.setBackground(UiTheme.BG_APP);
        pnlGoc.setBorder(new EmptyBorder(10, 12, 12, 12));

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnIn = UiTheme.taoNutChinh("In trực tiếp");
        JButton btnDong = UiTheme.taoNutPhu("Đóng");
        btnIn.addActionListener(e -> inTrucTiep(dlg, jasperPrint));
        btnDong.addActionListener(e -> dlg.dispose());
        pnlNut.add(btnIn);
        pnlNut.add(btnDong);

        JRViewer viewer = new JRViewer(jasperPrint);
        pnlGoc.add(pnlNut, BorderLayout.NORTH);
        pnlGoc.add(viewer, BorderLayout.CENTER);

        dlg.setContentPane(pnlGoc);
        dlg.setVisible(true);
    }

    private static void inTrucTiep(Component parent, JasperPrint jasperPrint) {
        try {
            JasperPrintManager.printReport(jasperPrint, true);
        } catch (JRException ex) {
            UiTheme.hienThiLoi(parent, new IllegalStateException("Lỗi khi gửi lệnh in: " + ex.getMessage(), ex));
        }
    }

    private static synchronized JasperReport layMauHoaDon() throws JRException, IOException {
        if (mauHoaDon == null) {
            // Biên dịch HoaDon.jrxml 1 lần duy nhất rồi lưu lại dùng cho các lần in sau
            mauHoaDon = bienDichTuNguon("reports/HoaDon.jrxml");
        }
        return mauHoaDon;
    }

    private static synchronized JasperReport layMauPhieuDoiTra() throws JRException, IOException {
        if (mauPhieuDoiTra == null) {
            mauPhieuDoiTra = bienDichTuNguon("reports/PhieuDoiTra.jrxml");
        }
        return mauPhieuDoiTra;
    }

    private static JasperReport bienDichTuNguon(String duongDanTuongDoi) throws JRException, IOException {
        try (InputStream is = moStreamJrxml(duongDanTuongDoi)) {
            return JasperCompileManager.compileReport(is);
        }
    }

    private static InputStream moStreamJrxml(String duongDanTuongDoi) throws IOException {
        InputStream fromClasspath = InBaoCaoJasper.class.getClassLoader().getResourceAsStream(duongDanTuongDoi);
        if (fromClasspath != null) {
            return fromClasspath;
        }
        Path filePath = Path.of("resources", duongDanTuongDoi);
        if (Files.exists(filePath)) {
            return new FileInputStream(filePath.toFile());
        }
        throw new IOException("Không tìm thấy mẫu báo cáo: " + duongDanTuongDoi);
    }

    private static Map<String, Object> taoThamSoHoaDon(HoaDon hd, List<String> phieuLienQuan) {
        Map<String, Object> p = new HashMap<>();
        p.put(JRParameter.REPORT_LOCALE, LOCALE_VI);

        KhachHang kh = hd.getKhachHang();
        boolean laVangLai = kh.laKhachVangLai();
        String tenKH = laVangLai ? "Khách vãng lai" : kh.getTenKH();
        String sdt = laVangLai ? "-" : kh.getSdtKH();

        p.put("maHD", hd.getMaHD());
        p.put("ngayLap", hd.getNgayLap().format(DINH_DANG_GIO));
        p.put("tenKhachHang", tenKH);
        p.put("soDienThoai", sdt);
        p.put("thuNgan", hd.getNhanVien().getHoTen() + " (" + hd.getNhanVien().getMaNV() + ")");
        p.put("hinhThucThanhToan", hd.getPhuongThucThanhToan().getTenHienThi());

        double tongHang = hd.tinhTongTienHang();
        double tongGiam = hd.tinhTongTienGiamGia();
        double thucTra = hd.tinhTongTienThanhToan();
        p.put("tongTienHang", BigDecimal.valueOf(tongHang));

        // Tách rõ giảm khuyến mãi và số điểm tích lũy đã trừ (hóa đơn cũ NULL giữ hiển thị gộp)
        Integer diemDung = hd.getDiemSuDung();
        if (diemDung != null) {
            double tienGiamDiem = diemDung * (double) KhachHang.GIA_TRI_MOT_DIEM;
            double tienGiamKM = Math.max(0.0, tongGiam - tienGiamDiem);
            p.put("coThongTinDiem", Boolean.TRUE);
            p.put("nhanGiamGia", "Giảm giá khuyến mãi:");
            p.put("tongGiamGia", BigDecimal.valueOf(tienGiamKM));
            p.put("nhanTruDiem", "Trừ điểm tích lũy (" + diemDung + " điểm):");
            p.put("tienGiamDiem", BigDecimal.valueOf(tienGiamDiem));
        } else {
            p.put("coThongTinDiem", Boolean.FALSE);
            p.put("nhanGiamGia", "Tổng giảm giá (KM + Điểm):");
            p.put("tongGiamGia", BigDecimal.valueOf(tongGiam));
            p.put("nhanTruDiem", "");
            p.put("tienGiamDiem", BigDecimal.ZERO);
        }

        p.put("giaTruocThue", BigDecimal.valueOf(hd.tinhGiaChuaThueVAT()));
        p.put("thueVAT", BigDecimal.valueOf(hd.tinhTienVAT()));
        p.put("tongThanhToan", BigDecimal.valueOf(thucTra));

        // Chỉ hiện khối thanh toán khi hóa đơn có lưu số thực tế (hóa đơn cũ là NULL sẽ tự ẩn)
        boolean coTienMat = hd.getPhuongThucThanhToan() == PhuongThucThanhToan.TIEN_MAT
                && hd.getTienKhachDua() != null && hd.getTienThoi() != null;
        boolean coChuyenKhoan = hd.getPhuongThucThanhToan() == PhuongThucThanhToan.CHUYEN_KHOAN
                && hd.getSoTienChuyenKhoan() != null;
        p.put("coThongTinTienMat", coTienMat);
        p.put("tienKhachDua", hd.getTienKhachDua());
        p.put("tienThoi", hd.getTienThoi());
        p.put("coThongTinChuyenKhoan", coChuyenKhoan);
        p.put("soTienChuyenKhoan", hd.getSoTienChuyenKhoan());

        String dsPhieu = (phieuLienQuan == null || phieuLienQuan.isEmpty())
                ? "Không có" : String.join(", ", phieuLienQuan);
        p.put("phieuDoiTraLienQuan", dsPhieu);
        p.put("maKhuyenMaiApDung", HoaDonBUS.tomTatKhuyenMaiHoaDon(hd));
        p.put("thongTinTichDiem", HoaDonBUS.tomTatTichDiemChoIn(hd));
        return p;
    }

    private static List<DongHoaDonIn> taoDanhSachDongHoaDon(HoaDon hd) {
        List<DongHoaDonIn> ketQua = new ArrayList<>();
        int stt = 1;
        for (ChiTietHoaDon ct : hd.getDanhSachChiTietHoaDon()) {
            String ten = ct.getTenSP();
            String serialSach = dinhDangSerialPhanCachPhay(ct.getSerialIMEI());
            if (!serialSach.isEmpty()) {
                ten = ten + " [SN: " + serialSach + "]";
            }
            KhuyenMai km = ct.getKhuyenMai();
            if (km != null) {
                String nhanKM = HoaDonBUS.dinhDangNhanKhuyenMai(km);
                if (!nhanKM.isEmpty()) {
                    ten = ten + " [KM: " + nhanKM + "]";
                }
            }
            ketQua.add(new DongHoaDonIn(
                    stt++,
                    ten,
                    ct.getSoLuong(),
                    BigDecimal.valueOf(ct.getDonGia()),
                    BigDecimal.valueOf(ct.getSoTienGiam()),
                    BigDecimal.valueOf(ct.tinhThanhTienThucTra())));
        }
        return ketQua;
    }

    /** Chuẩn hóa chuỗi nhiều mã Serial/IMEI cùng loại phân cách gọn gàng bởi dấu phẩy (", "). */
    public static String dinhDangSerialPhanCachPhay(String chuoiSerial) {
        if (chuoiSerial == null || chuoiSerial.isBlank()) {
            return "";
        }
        List<String> ds = new ArrayList<>();
        for (String phan : chuoiSerial.split("[,;]+")) {
            String s = phan.trim();
            if (!s.isEmpty()) {
                ds.add(s);
            }
        }
        return String.join(", ", ds);
    }

    private static Map<String, Object> taoThamSoPhieuDoiTra(DoiTraDTO.Phieu phieu, String tenTrangThai) {
        Map<String, Object> p = new HashMap<>();
        p.put(JRParameter.REPORT_LOCALE, LOCALE_VI);

        String trangThai = (tenTrangThai == null || tenTrangThai.isBlank())
                ? phieu.getTrangThai().getTenHienThi() : tenTrangThai;
        String sdt = KhachHang.SDT_KHACH_VANG_LAI.equals(phieu.getSdtLienHe()) ? "-" : phieu.getSdtLienHe();
        String tenLienHe = "Vãng lai".equalsIgnoreCase(phieu.getTenLienHe())
                ? "Khách vãng lai" : phieu.getTenLienHe();
        String huong = phieu.getMoTaHuongXuLy();

        p.put("maPhieu", phieu.getMaPhieu());
        p.put("ngayLap", phieu.getNgayLap().format(DINH_DANG_GIO));
        p.put("maHD", phieu.getMaHD());
        p.put("trangThaiPhieu", trangThai);
        p.put("nguoiLienHe", tenLienHe + " (" + sdt + ")");
        p.put("huongXuLy", huong);
        p.put("nhanVienLap", phieu.getTenNguoiLap());
        p.put("quanLyDuyet", phieu.getTenNguoiDuyet().isEmpty() ? "Chưa phê duyệt" : phieu.getTenNguoiDuyet());
        p.put("tongTienHoan", phieu.getTongTienHoan());
        p.put("diemThuHoi", phieu.getDiemHoanLaiDuKien());
        return p;
    }

    private static List<DongDoiTraIn> taoDanhSachDongDoiTra(DoiTraDTO.Phieu phieu) {
        List<DongDoiTraIn> ketQua = new ArrayList<>();
        String sp = phieu.getTomTatSanPham().isEmpty() ? "(Xem theo hóa đơn gốc)" : phieu.getTomTatSanPham();
        ketQua.add(new DongDoiTraIn("Sản phẩm & Serial/IMEI", sp));
        ketQua.add(new DongDoiTraIn("Tình trạng khi nhận lại", phieu.getMoTaTinhTrang()));
        ketQua.add(new DongDoiTraIn("Hiện trạng thực tế", phieu.getHienTrang()));
        ketQua.add(new DongDoiTraIn("Phụ kiện đi kèm", phieu.getPhuKien()));
        ketQua.add(new DongDoiTraIn("Lý do đổi/trả", phieu.getLyDo()));
        return ketQua;
    }

    private static String moTaTinhTrang(TinhTrangKhiDoiTra tinhTrang) {
        if (tinhTrang == TinhTrangKhiDoiTra.CON_NGUYEN_VEN) {
            return "Còn nguyên vẹn (nhập lại kho sẵn bán)";
        }
        if (tinhTrang == TinhTrangKhiDoiTra.LOI_KY_THUAT) {
            return "Lỗi kỹ thuật (nhập kho hàng lỗi)";
        }
        return "Hư hỏng (nhập kho hàng lỗi)";
    }

    /** Bean đại diện 1 dòng sản phẩm trên mẫu HoaDon.jrxml (dùng cho JRBeanCollectionDataSource). */
    public static class DongHoaDonIn {
        private final int stt;
        private final String sanPhamVaSerial;
        private final int soLuong;
        private final BigDecimal donGia;
        private final BigDecimal giamGia;
        private final BigDecimal thanhTien;

        public DongHoaDonIn(int stt, String sanPhamVaSerial, int soLuong,
                            BigDecimal donGia, BigDecimal giamGia, BigDecimal thanhTien) {
            this.stt = stt;
            this.sanPhamVaSerial = sanPhamVaSerial;
            this.soLuong = soLuong;
            this.donGia = donGia;
            this.giamGia = giamGia;
            this.thanhTien = thanhTien;
        }

        public int getStt() { return stt; }
        public String getSanPhamVaSerial() { return sanPhamVaSerial; }
        public int getSoLuong() { return soLuong; }
        public BigDecimal getDonGia() { return donGia; }
        public BigDecimal getGiamGia() { return giamGia; }
        public BigDecimal getThanhTien() { return thanhTien; }
    }

    /** Bean đại diện 1 dòng kiểm định trên mẫu PhieuDoiTra.jrxml (dùng cho JRBeanCollectionDataSource). */
    public static class DongDoiTraIn {
        private final String mucKiemDinh;
        private final String noiDung;

        public DongDoiTraIn(String mucKiemDinh, String noiDung) {
            this.mucKiemDinh = mucKiemDinh;
            this.noiDung = noiDung;
        }

        public String getMucKiemDinh() { return mucKiemDinh; }
        public String getNoiDung() { return noiDung; }
    }
}
