package ui;

import bus.DoiTraBUS;
import dto.DoiTraDTO;
import enums.HinhThucXuLy;
import enums.TrangThaiDuyet;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import net.sf.jasperreports.engine.JasperPrint;
import report.InBaoCaoJasper;
import ui.theme.UiTheme;
import util.HoTroPhimTat;

/**
 * Man hinh Tiep nhan va Phe duyet Doi/Tra san pham theo quy trinh 3 buoc ro rang (UC007, UC008).
 * Chi goi DoiTraBUS va dung cac lop DTO trong package dto.
 */
public class DoiTraPanel extends JPanel implements HoTroPhimTat {

    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final String GOI_Y_TIM_KIEM =
            "Tìm theo: Mã phiếu, Mã HĐ, Tên/Mã SP, Serial/IMEI, Tình trạng SP, Khách hàng, SĐT, Lý do...";

    private final boolean laQuanLy;
    private final DoiTraBUS doiTraBUS;
    private final List<DoiTraDTO.Phieu> dsTatCaPhieu = new ArrayList<>();
    private final List<DoiTraDTO.Phieu> dsPhieuHienThi = new ArrayList<>();

    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<String> cmbTinhTrangSP = new JComboBox<>(
            new String[]{"Tất cả tình trạng SP", "Còn nguyên vẹn", "Lỗi kỹ thuật", "Hư hỏng"});
    private final JComboBox<String> cmbHuongXuLy = new JComboBox<>(
            new String[]{"Tất cả hướng xử lý", HinhThucXuLy.HOAN_TIEN.getTenHienThi(),
                HinhThucXuLy.DOI_SAN_PHAM.getTenHienThi()});
    private final JComboBox<String> cmbTrangThai = new JComboBox<>(
            new String[]{"Tất cả trạng thái", "Chờ duyệt", "Đã duyệt", "Từ chối"});
    private final JComboBox<String> cmbSapXep = new JComboBox<>(
            new String[]{"Thời gian: Mới nhất", "Thời gian: Trễ nhất (cũ nhất)"});
    private final UiTheme.BoLocNgay boLocNgay = new UiTheme.BoLocNgay();
    private final JLabel lblChoDuyet = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.WARN_AMBER);
    private final JLabel lblDaDuyet = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.BRAND_EMERALD);
    private final JLabel lblTuChoi = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.DANGER_RED);

    private final DefaultTableModel mdlBang = UiTheme.taoModelBang(
            "Mã phiếu", "Mã hóa đơn", "Sản phẩm đổi/trả", "Người liên hệ", "SĐT",
            "Tình trạng SP", "Hướng xử lý", "Tiền hoàn dự kiến", "Trạng thái", "Ngày lập");
    private final JTable tblPhieu = new JTable(mdlBang);

    public DoiTraPanel(boolean laQuanLy) {
        this.laQuanLy = laQuanLy;
        this.doiTraBUS = new DoiTraBUS();
        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(new EmptyBorder(20, 26, 20, 26));
        taoGiaoDien();
        lamMoiTuCSDL();
    }

    @Override
    public void phimThemMoi() {
        if (laQuanLy) {
            UiTheme.hienThiThongBao(this,
                    "Quản lý không tự lập phiếu đổi/trả. Vui lòng chọn phiếu Chờ duyệt để xét duyệt.");
            return;
        }
        DoiTraDialog.moChonHoaDon(this, doiTraBUS, this::lamMoiTuCSDL);
    }

    @Override
    public void phimTimKiem() {
        txtTimKiem.requestFocusInWindow();
        if (!laGoiYTimKiem()) {
            txtTimKiem.selectAll();
        }
    }

    @Override
    public void phimLamMoi() {
        lamMoiTuCSDL();
    }

    private void taoGiaoDien() {
        add(taoPhanDauTrang(), BorderLayout.NORTH);
        add(taoKhungBang(), BorderLayout.CENTER);
    }

    private JPanel taoPhanDauTrang() {
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);

        JPanel pnlTieuDe = new JPanel(new BorderLayout());
        pnlTieuDe.setOpaque(false);
        JPanel pnlChu = UiTheme.taoBoxDoc();
        pnlChu.add(UiTheme.taoNhan("Xử lý Đổi / Trả hàng (Hạn 7 ngày)", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlChu.add(Box.createVerticalStrut(4));
        pnlChu.add(UiTheme.taoNhan(
                laQuanLy ? "Đối chiếu hóa đơn gốc, kiểm tra hàng nhận lại và phê duyệt cập nhật kho & điểm."
                         : "Tra cứu hóa đơn trong hạn 7 ngày, lập phiếu đổi/trả và gửi Quản lý duyệt.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlTieuDe.add(pnlChu, BorderLayout.WEST);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        if (!laQuanLy) {
            JButton btnTiepNhan = UiTheme.taoNutChinh("+ Tiếp nhận đổi / trả");
            btnTiepNhan.setToolTipText("Chọn hóa đơn trong hạn 7 ngày để lập phiếu đổi/trả (Ctrl + N)");
            btnTiepNhan.addActionListener(e -> DoiTraDialog.moChonHoaDon(this, doiTraBUS, this::lamMoiTuCSDL));
            pnlNut.add(btnTiepNhan);
        }
        JButton btnXemChiTiet = UiTheme.taoNutChinh(laQuanLy ? "Xem & Phê duyệt" : "Xem chi tiết phiếu");
        JButton btnInPhieu = UiTheme.taoNutPhu("In phiếu");
        btnInPhieu.setToolTipText("Xem trước bản in A4 & in phiếu đổi/trả bằng JasperReports");
        JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");
        btnLamMoi.setToolTipText("Tải lại danh sách phiếu (F5)");
        btnXemChiTiet.addActionListener(e -> moChiTietPhieu());
        btnInPhieu.addActionListener(e -> inPhieuDangChon());
        btnLamMoi.addActionListener(e -> lamMoiTuCSDL());
        pnlNut.add(btnXemChiTiet);
        pnlNut.add(btnInPhieu);
        pnlNut.add(btnLamMoi);
        pnlTieuDe.add(pnlNut, BorderLayout.EAST);
        pnlDau.add(pnlTieuDe, BorderLayout.NORTH);

        JPanel pnlKpi = new JPanel(new GridLayout(1, 3, 14, 0));
        pnlKpi.setOpaque(false);
        pnlKpi.setPreferredSize(new Dimension(0, 96));
        pnlKpi.add(UiTheme.taoTheKpi("Chờ duyệt", lblChoDuyet, "Đang chờ Quản lý xét duyệt", UiTheme.WARN_AMBER));
        pnlKpi.add(UiTheme.taoTheKpi("Đã duyệt", lblDaDuyet, "Đã cập nhật tồn kho & điểm", UiTheme.BRAND_EMERALD));
        pnlKpi.add(UiTheme.taoTheKpi("Từ chối", lblTuChoi, "Không đủ điều kiện đổi/trả", UiTheme.DANGER_RED));

        pnlDau.add(pnlKpi, BorderLayout.CENTER);
        return pnlDau;
    }

    private JPanel taoKhungBang() {
        UiTheme.RoundedPanel pnlBang = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlBang.setLayout(new BorderLayout(0, 12));
        pnlBang.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel pnlLoc = new JPanel(new BorderLayout(0, 8));
        pnlLoc.setOpaque(false);
        cauHinhOTimKiem();

        JPanel pnlBoLocDuoi = new JPanel(new GridLayout(1, 4, 8, 0));
        pnlBoLocDuoi.setOpaque(false);
        UiTheme.dinhDangComboBox(cmbTinhTrangSP);
        UiTheme.dinhDangComboBox(cmbHuongXuLy);
        UiTheme.dinhDangComboBox(cmbTrangThai);
        UiTheme.dinhDangComboBox(cmbSapXep);
        pnlBoLocDuoi.add(cmbTinhTrangSP);
        pnlBoLocDuoi.add(cmbHuongXuLy);
        pnlBoLocDuoi.add(cmbTrangThai);
        pnlBoLocDuoi.add(cmbSapXep);

        UiTheme.khiThayDoiText(txtTimKiem, this::locBang);
        cmbTinhTrangSP.addActionListener(e -> locBang());
        cmbHuongXuLy.addActionListener(e -> locBang());
        cmbTrangThai.addActionListener(e -> locBang());
        cmbSapXep.addActionListener(e -> {
            if (tblPhieu.getRowSorter() != null) {
                tblPhieu.getRowSorter().setSortKeys(null);
            }
            locBang();
        });
        boLocNgay.khiThayDoi(this::locBang);
        pnlLoc.add(txtTimKiem, BorderLayout.NORTH);
        pnlLoc.add(pnlBoLocDuoi, BorderLayout.CENTER);
        pnlLoc.add(boLocNgay, BorderLayout.SOUTH);
        pnlBang.add(pnlLoc, BorderLayout.NORTH);

        cauHinhBang();
        pnlBang.add(UiTheme.bocScrollPane(tblPhieu), BorderLayout.CENTER);
        return pnlBang;
    }

    private void cauHinhOTimKiem() {
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setToolTipText(GOI_Y_TIM_KIEM + " (Ctrl + F)");
        UiTheme.datPlaceholder(txtTimKiem, GOI_Y_TIM_KIEM);
    }

    private boolean laGoiYTimKiem() {
        return GOI_Y_TIM_KIEM.equals(txtTimKiem.getText());
    }

    private void cauHinhBang() {
        UiTheme.dinhDangBang(tblPhieu);
        tblPhieu.setAutoCreateRowSorter(true);
        tblPhieu.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (isSelected) {
                    setBackground(UiTheme.BG_ROW_SELECTED);
                    setForeground(UiTheme.TEXT_ROW_SELECTED);
                } else {
                    setBackground(row % 2 == 0 ? UiTheme.BG_SURFACE : UiTheme.BG_ROW_ALT);
                    setForeground(UiTheme.TEXT_PRIMARY);
                    int modelCol = table.convertColumnIndexToModel(column);
                    if (modelCol == 5) {
                        setFont(UiTheme.font(13, Font.BOLD));
                        if ("Còn nguyên vẹn".equals(value)) setForeground(UiTheme.BRAND_EMERALD_DARK);
                        else if ("Lỗi kỹ thuật".equals(value)) setForeground(UiTheme.WARN_AMBER_TEXT);
                        else if ("Nhiều tình trạng".equals(value)) setForeground(UiTheme.ACCENT_BLUE);
                        else setForeground(UiTheme.DANGER_RED);
                    } else if (modelCol == 8) {
                        setFont(UiTheme.font(13, Font.BOLD));
                        if ("Đã duyệt".equals(value)) setForeground(UiTheme.BRAND_EMERALD_DARK);
                        else if ("Chờ duyệt".equals(value)) setForeground(UiTheme.WARN_AMBER_TEXT);
                        else setForeground(UiTheme.DANGER_RED);
                    }
                }
                return this;
            }
        });
        tblPhieu.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    moChiTietPhieu();
                }
            }
        });
    }

    /** Tai lai danh sach phieu doi/tra tu CSDL qua DoiTraBUS. */
    public void lamMoiTuCSDL() {
        try {
            dsTatCaPhieu.clear();
            dsTatCaPhieu.addAll(doiTraBUS.layDanhSachPhieu());
            List<LocalDate> dsNgay = new ArrayList<>();
            for (DoiTraDTO.Phieu p : dsTatCaPhieu) {
                if (p.getNgayLap() != null) {
                    dsNgay.add(p.getNgayLap().toLocalDate());
                }
            }
            boLocNgay.capNhatDanhSachNam(dsNgay);
            capNhatKpi();
            locBang();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void capNhatKpi() {
        int cho = 0;
        int duyet = 0;
        int tuChoi = 0;
        for (DoiTraDTO.Phieu p : dsTatCaPhieu) {
            if (p.getTrangThai() == TrangThaiDuyet.CHO_DUYET) cho++;
            else if (p.getTrangThai() == TrangThaiDuyet.DA_DUYET) duyet++;
            else tuChoi++;
        }
        lblChoDuyet.setText(String.valueOf(cho));
        lblDaDuyet.setText(String.valueOf(duyet));
        lblTuChoi.setText(String.valueOf(tuChoi));
    }

    private void locBang() {
        String tuKhoa = laGoiYTimKiem() ? "" : txtTimKiem.getText().trim().toLowerCase();
        String tinhTrangLoc = String.valueOf(cmbTinhTrangSP.getSelectedItem());
        String trangThaiLoc = String.valueOf(cmbTrangThai.getSelectedItem());
        String huongLoc = String.valueOf(cmbHuongXuLy.getSelectedItem());
        mdlBang.setRowCount(0);
        dsPhieuHienThi.clear();

        for (DoiTraDTO.Phieu p : dsTatCaPhieu) {
            String tenTrangThai = p.getTrangThai().getTenHienThi();
            String tenTinhTrang = p.getMoTaTinhTrang();
            String tenHuong = p.getMoTaHuongXuLy();
            String ngayLapStr = p.getNgayLap().format(DINH_DANG_GIO);

            boolean khopTinhTrang = "Tất cả tình trạng SP".equals(tinhTrangLoc) || java.util.Arrays.stream(enums.TinhTrangKhiDoiTra.values()).anyMatch(t -> t.getTenHienThi().equals(tinhTrangLoc) && p.coTinhTrang(t));
            boolean khopTT = "Tất cả trạng thái".equals(trangThaiLoc) || tenTrangThai.equals(trangThaiLoc);
            boolean khopHuong = "Tất cả hướng xử lý".equals(huongLoc) || java.util.Arrays.stream(enums.HinhThucXuLy.values()).anyMatch(h -> h.getTenHienThi().equals(huongLoc) && p.coHuongXuLy(h));
            boolean khopTK = tuKhoa.isEmpty()
                    || p.getMaPhieu().toLowerCase().contains(tuKhoa)
                    || p.getMaHD().toLowerCase().contains(tuKhoa)
                    || p.getTomTatSanPham().toLowerCase().contains(tuKhoa)
                    || tenTinhTrang.toLowerCase().contains(tuKhoa)
                    || p.getTenLienHe().toLowerCase().contains(tuKhoa)
                    || p.getSdtLienHe().toLowerCase().contains(tuKhoa)
                    || p.getTenNguoiLap().toLowerCase().contains(tuKhoa)
                    || p.getTenNguoiDuyet().toLowerCase().contains(tuKhoa)
                    || p.getLyDo().toLowerCase().contains(tuKhoa)
                    || ngayLapStr.toLowerCase().contains(tuKhoa);
            LocalDate ngayLap = p.getNgayLap() == null ? null : p.getNgayLap().toLocalDate();
            if (khopTinhTrang && khopTT && khopHuong && khopTK && boLocNgay.khop(ngayLap)) {
                dsPhieuHienThi.add(p);
            }
        }
        sapXepPhieu(dsPhieuHienThi, String.valueOf(cmbSapXep.getSelectedItem()));
        for (DoiTraDTO.Phieu p : dsPhieuHienThi) {
            BigDecimal hoan = p.getTongTienHoan();
            String hienThiTienHoan = hoan.signum() > 0
                    ? UiTheme.dinhDangTien(hoan)
                    : "0 đ";
            mdlBang.addRow(new Object[]{
                p.getMaPhieu(),
                p.getMaHD(),
                p.getTomTatSanPham().isEmpty() ? "—" : p.getTomTatSanPham(),
                p.getTenLienHe(),
                p.getSdtLienHe(),
                p.getMoTaTinhTrang(),
                p.getMoTaHuongXuLy(),
                hienThiTienHoan,
                p.getTrangThai().getTenHienThi(),
                p.getNgayLap().format(DINH_DANG_GIO)
            });
        }
    }

    private static void sapXepPhieu(List<DoiTraDTO.Phieu> ds, String kieu) {
        Comparator<DoiTraDTO.Phieu> cmp = "Thời gian: Trễ nhất (cũ nhất)".equals(kieu)
                ? Comparator.comparing(DoiTraDTO.Phieu::getNgayLap, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(DoiTraDTO.Phieu::getMaPhieu)
                : Comparator.comparing(DoiTraDTO.Phieu::getNgayLap, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(DoiTraDTO.Phieu::getMaPhieu, Comparator.reverseOrder());
        ds.sort(cmp);
    }

    private void moChiTietPhieu() {
        int r = tblPhieu.getSelectedRow();
        if (r < 0) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một phiếu đổi/trả trên bảng.");
            return;
        }
        int modelRow = tblPhieu.convertRowIndexToModel(r);
        if (modelRow < 0 || modelRow >= dsPhieuHienThi.size()) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một phiếu đổi/trả trên bảng.");
            return;
        }
        DoiTraDTO.Phieu p = dsPhieuHienThi.get(modelRow);
        DoiTraDialog.moChiTietPhieu(this, doiTraBUS, p, laQuanLy, p.getTrangThai().getTenHienThi(), this::lamMoiTuCSDL);
    }

    private void inPhieuDangChon() {
        int r = tblPhieu.getSelectedRow();
        if (r < 0) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một phiếu đổi/trả trên bảng để in.");
            return;
        }
        int modelRow = tblPhieu.convertRowIndexToModel(r);
        if (modelRow < 0 || modelRow >= dsPhieuHienThi.size()) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một phiếu đổi/trả trên bảng để in.");
            return;
        }
        DoiTraDTO.Phieu p = dsPhieuHienThi.get(modelRow);
        try {
            JasperPrint banIn = InBaoCaoJasper.taoBanInPhieuDoiTra(p, p.getTrangThai().getTenHienThi());
            InBaoCaoJasper.xemTruocVaIn(this, "Phiếu đổi/trả " + p.getMaPhieu(), banIn);
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }
}
