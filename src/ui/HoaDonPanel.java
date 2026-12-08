package ui;

import bus.HoaDonBUS;
import entity.HoaDon;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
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
    private final UiTheme.BoLocNgay boLocNgay = new UiTheme.BoLocNgay();
    private final JComboBox<String> cmbSapXep = new JComboBox<>(new String[]{
        "Thời gian: Mới nhất",
        "Thời gian: Cũ nhất",
        "Mệnh giá: Cao → thấp",
        "Mệnh giá: Thấp → cao"
    });
    private final JLabel lblTongHoaDon = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.TEXT_PRIMARY);
    private final JLabel lblTongDoanhThu = UiTheme.taoNhan("0 đ", 22, Font.BOLD, UiTheme.BRAND_EMERALD);

    private final DefaultTableModel mdlHoaDon = UiTheme.taoModelBang(
            "Mã hóa đơn", "Khách hàng", "Số điện thoại", "Nhân viên",
            "Mã khuyến mãi", "Tích điểm", "Phương thức", "Thực thanh toán", "Thời gian");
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

        JPanel pnlThanhLoc = new JPanel(new BorderLayout(0, 8));
        pnlThanhLoc.setOpaque(false);

        JPanel pnlTim = new JPanel(new BorderLayout(10, 0));
        pnlTim.setOpaque(false);
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setToolTipText("Quét Serial/IMEI hoặc tìm theo mã HĐ, mã KM, tên KH, SĐT, mã SP, nhân viên (Ctrl + F)");
        UiTheme.khiThayDoiText(txtTimKiem, this::locBang);
        cmbSapXep.addActionListener(e -> locBang());
        boLocNgay.khiThayDoi(this::locBang);
        pnlTim.add(UiTheme.taoNhan("Tìm kiếm:", 13, Font.BOLD, UiTheme.TEXT_MUTED), BorderLayout.WEST);
        pnlTim.add(txtTimKiem, BorderLayout.CENTER);
        pnlTim.add(UiTheme.taoCumSapXep(cmbSapXep, 200), BorderLayout.EAST);

        pnlThanhLoc.add(pnlTim, BorderLayout.NORTH);
        pnlThanhLoc.add(boLocNgay, BorderLayout.SOUTH);
        pnlBang.add(pnlThanhLoc, BorderLayout.NORTH);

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
            List<LocalDate> dsNgay = new ArrayList<>();
            double tongTien = 0;
            for (HoaDon hd : dsTatCa) {
                tongTien += hd.tinhTongTienThanhToan();
                if (hd.getNgayLap() != null) {
                    dsNgay.add(hd.getNgayLap().toLocalDate());
                }
            }
            boLocNgay.capNhatDanhSachNam(dsNgay);
            lblTongHoaDon.setText(String.valueOf(dsTatCa.size()));
            lblTongDoanhThu.setText(UiTheme.dinhDangTien(tongTien));
            locBang();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void locBang() {
        mdlHoaDon.setRowCount(0);
        dsDangHienThi.clear();
        for (HoaDon hd : hoaDonBUS.locDanhSach(dsTatCa, txtTimKiem.getText())) {
            LocalDate ngay = hd.getNgayLap() == null ? null : hd.getNgayLap().toLocalDate();
            if (boLocNgay.khop(ngay)) {
                dsDangHienThi.add(hd);
            }
        }
        sapXepHoaDon(dsDangHienThi, String.valueOf(cmbSapXep.getSelectedItem()));
        for (HoaDon hd : dsDangHienThi) {
            String maKM = HoaDonBUS.tomTatKhuyenMaiHoaDon(hd);
            mdlHoaDon.addRow(new Object[]{
                hd.getMaHD(),
                hd.getKhachHang().getTenKH(),
                hd.getKhachHang().getSdtKH(),
                hd.getNhanVien().getHoTen(),
                "Không áp dụng".equals(maKM) ? "—" : maKM,
                HoaDonBUS.tomTatTichDiemHoaDon(hd),
                hd.getPhuongThucThanhToan().getTenHienThi(),
                UiTheme.dinhDangTien(hd.tinhTongTienThanhToan()),
                hd.getNgayLap().format(DINH_DANG_GIO)
            });
        }
    }

    private static void sapXepHoaDon(List<HoaDon> ds, String kieu) {
        Comparator<HoaDon> cmpNgayGiam = Comparator.comparing(
                HoaDon::getNgayLap, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(HoaDon::getMaHD, Comparator.reverseOrder());
        Comparator<HoaDon> cmp = switch (kieu) {
            case "Thời gian: Cũ nhất" -> Comparator.comparing(
                    HoaDon::getNgayLap, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(HoaDon::getMaHD);
            case "Mệnh giá: Cao → thấp" -> Comparator.comparingDouble(HoaDon::tinhTongTienThanhToan)
                    .reversed().thenComparing(cmpNgayGiam);
            case "Mệnh giá: Thấp → cao" -> Comparator.comparingDouble(HoaDon::tinhTongTienThanhToan)
                    .thenComparing(cmpNgayGiam);
            default -> cmpNgayGiam;
        };
        ds.sort(cmp);
    }

    /** Điểm vào duy nhất cho xem/in hóa đơn từ các trang khác. */
    public void moHoaDonTheoMa(String maHD) {
        HoaDonDialog.moChiTiet(this, maHD);
    }

    private void moChiTietDangChon() {
        int dong = tblHoaDon.getSelectedRow();
        if (dong < 0 || dong >= dsDangHienThi.size()) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một hóa đơn để xem và in.");
            return;
        }
        moHoaDonTheoMa(dsDangHienThi.get(tblHoaDon.convertRowIndexToModel(dong)).getMaHD());
    }
}
