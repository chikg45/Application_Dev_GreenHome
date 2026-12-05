package ui;

import bus.HoaDonBUS;
import entity.HoaDon;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import net.sf.jasperreports.engine.JasperPrint;
import report.InBaoCaoJasper;
import ui.theme.UiTheme;
import util.HoTroPhimTat;

/**
 * Màn hình riêng cho chức năng Tra cứu & In hóa đơn đã thanh toán (Studio Light Mode).
 * Chỉ gọi HoaDonBUS và sử dụng trực tiếp entity.HoaDon.
 */
public class HoaDonPanel extends JPanel implements HoTroPhimTat {

    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final HoaDonBUS hoaDonBUS = new HoaDonBUS();
    private final List<HoaDon> dsTatCa = new ArrayList<>();
    private final List<HoaDon> dsDangHienThi = new ArrayList<>();

    private final JTextField txtTimKiem = new JTextField();
    private final JLabel lblTongHoaDon = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.TEXT_PRIMARY);
    private final JLabel lblTongDoanhThu = UiTheme.taoNhan("0 đ", 22, Font.BOLD, UiTheme.BRAND_EMERALD);

    private final DefaultTableModel mdlHoaDon = UiTheme.taoModelBang(
            "Mã hóa đơn", "Khách hàng", "Số điện thoại", "Nhân viên",
            "Phương thức", "Thực thanh toán", "Thời gian");
    private final JTable tblHoaDon = new JTable(mdlHoaDon);

    public HoaDonPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.BG_APP);
        setBorder(new EmptyBorder(22, 26, 22, 26));
        taoGiaoDien();
        lamMoiTuCSDL();
    }

    @Override
    public void phimTimKiem() {
        txtTimKiem.requestFocusInWindow();
        txtTimKiem.selectAll();
    }

    @Override
    public void phimLamMoi() {
        lamMoiTuCSDL();
    }

    private void taoGiaoDien() {
        JPanel pnlDau = new JPanel(new BorderLayout(0, 14));
        pnlDau.setOpaque(false);

        JPanel pnlTieuDe = new JPanel(new BorderLayout());
        pnlTieuDe.setOpaque(false);
        JPanel pnlChu = UiTheme.taoBoxDoc();
        pnlChu.add(UiTheme.taoNhan("Tra cứu hóa đơn", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlChu.add(UiTheme.taoNhan("Tra cứu lịch sử hóa đơn bán hàng, xem chi tiết tách VAT 10%, Serial/IMEI và in hóa đơn.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlTieuDe.add(pnlChu, BorderLayout.WEST);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnXemIn = UiTheme.taoNutChinh("Xem / In hóa đơn");
        btnXemIn.setToolTipText("Xem chi tiết tách VAT 10%, Serial/IMEI và in hóa đơn");
        JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");
        btnLamMoi.setToolTipText("Làm mới danh sách hóa đơn (F5)");
        btnXemIn.addActionListener(e -> moChiTietDangChon());
        btnLamMoi.addActionListener(e -> lamMoiTuCSDL());
        pnlNut.add(btnXemIn);
        pnlNut.add(btnLamMoi);
        pnlTieuDe.add(pnlNut, BorderLayout.EAST);
        pnlDau.add(pnlTieuDe, BorderLayout.NORTH);

        JPanel pnlKpi = new JPanel(new GridLayout(1, 2, 14, 0));
        pnlKpi.setOpaque(false);
        pnlKpi.add(UiTheme.taoTheKpi("Tổng số hóa đơn", lblTongHoaDon, "Hóa đơn đã thanh toán", UiTheme.ACCENT_BLUE));
        pnlKpi.add(UiTheme.taoTheKpi("Tổng giá trị hóa đơn", lblTongDoanhThu, "Tổng tiền khách đã thanh toán", UiTheme.BRAND_EMERALD));
        pnlDau.add(pnlKpi, BorderLayout.CENTER);
        add(pnlDau, BorderLayout.NORTH);

        UiTheme.RoundedPanel pnlBang = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlBang.setLayout(new BorderLayout(0, 12));
        pnlBang.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel pnlTim = new JPanel(new BorderLayout(10, 0));
        pnlTim.setOpaque(false);
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setToolTipText("Tìm theo mã hóa đơn, tên khách hàng, SĐT hoặc nhân viên (Ctrl + F)");
        UiTheme.khiThayDoiText(txtTimKiem, this::locBang);
        pnlTim.add(UiTheme.taoNhan("Tìm kiếm:", 13, Font.BOLD, UiTheme.TEXT_MUTED), BorderLayout.WEST);
        pnlTim.add(txtTimKiem, BorderLayout.CENTER);
        pnlBang.add(pnlTim, BorderLayout.NORTH);

        UiTheme.dinhDangBang(tblHoaDon);
        tblHoaDon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    moChiTietDangChon();
                }
            }
        });
        pnlBang.add(UiTheme.bocScrollPane(tblHoaDon), BorderLayout.CENTER);
        add(pnlBang, BorderLayout.CENTER);
    }

    /** Tải lại danh sách hóa đơn từ CSDL qua HoaDonBUS. */
    public void lamMoiTuCSDL() {
        try {
            dsTatCa.clear();
            dsTatCa.addAll(hoaDonBUS.layDanhSach(null));
            double tongTien = 0;
            for (HoaDon hd : dsTatCa) {
                tongTien += hd.tinhTongTienThanhToan();
            }
            lblTongHoaDon.setText(String.valueOf(dsTatCa.size()));
            lblTongDoanhThu.setText(UiTheme.dinhDangTien(tongTien));
            locBang();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void locBang() {
        String tuKhoa = txtTimKiem.getText().trim().toLowerCase();
        mdlHoaDon.setRowCount(0);
        dsDangHienThi.clear();
        for (HoaDon hd : dsTatCa) {
            String ma = hd.getMaHD().toLowerCase();
            String tenKH = hd.getKhachHang().getTenKH().toLowerCase();
            String sdt = hd.getKhachHang().getSdtKH().toLowerCase();
            String tenNV = hd.getNhanVien().getHoTen().toLowerCase();
            if (tuKhoa.isEmpty() || ma.contains(tuKhoa) || tenKH.contains(tuKhoa)
                    || sdt.contains(tuKhoa) || tenNV.contains(tuKhoa)) {
                dsDangHienThi.add(hd);
                mdlHoaDon.addRow(new Object[]{
                    hd.getMaHD(),
                    hd.getKhachHang().getTenKH(),
                    hd.getKhachHang().getSdtKH(),
                    hd.getNhanVien().getHoTen(),
                    hd.getPhuongThucThanhToan().getTenHienThi(),
                    UiTheme.dinhDangTien(hd.tinhTongTienThanhToan()),
                    hd.getNgayLap().format(DINH_DANG_GIO)
                });
            }
        }
    }

    private void moChiTietDangChon() {
        int dong = tblHoaDon.getSelectedRow();
        if (dong < 0 || dong >= dsDangHienThi.size()) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một hóa đơn để xem và in.");
            return;
        }
        moChiTiet(this, dsDangHienThi.get(dong).getMaHD());
    }

    /** Mở cửa sổ xem trước và in hóa đơn bằng JasperReports theo mã hóa đơn. */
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
