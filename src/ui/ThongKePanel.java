package ui;

import bus.ThongKeBUS;
import dto.ThongKeDTO;
import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Window;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JDialog;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JSpinner;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;
import util.HoTroPhimTat;
import util.PhienDangNhap;
import javax.swing.JOptionPane;
/**
 * Màn hình Báo cáo & Thống kê (UC003, BC-01..BC-04 - Studio Light Mode).
 * Thiết kế gọn gàng, trực quan; chỉ gọi ThongKeBUS và dùng DTO.
 */
public class ThongKePanel extends JPanel implements HoTroPhimTat {

    private static final DateTimeFormatter DINH_DANG_NGAY =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final String[] DANH_SACH_TAB = {"Doanh thu", "Sản phẩm", "Khách hàng", "Đổi / trả"};

    private final ThongKeBUS thongKeBUS;
    private ThongKeDTO.DuLieu duLieu = new ThongKeDTO.DuLieu(List.of(), List.of());
    private String tabHienTai = "Doanh thu";

    private final JComboBox<String> cmbKhoangNhanh = new JComboBox<>(
            new String[]{"7 ngày gần nhất", "Hôm nay", "Tháng này", "Tùy chọn ngày"});
    private final JTextField txtTuNgay = new JTextField(9);
    private final JTextField txtDenNgay = new JTextField(9);
    private final JButton btnLichTuNgay = taoNutLich("Chọn ngày bắt đầu");
    private final JButton btnLichDenNgay = taoNutLich("Chọn ngày kết thúc");
    private final JComboBox<String> cmbNhom = new JComboBox<>(new String[]{"Theo ngày", "Theo tuần", "Theo tháng"});
    private final JButton btnXem = UiTheme.taoNutChinh("Xem");

    private final JPanel pnlKpi = new JPanel(new GridLayout(1, 4, 14, 0));
    private final JPanel pnlTab = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel lblTieuDeBieuDo = UiTheme.taoNhan("Doanh thu bán hàng", 15, Font.BOLD, UiTheme.TEXT_PRIMARY);
    private final JLabel lblGhiChu = UiTheme.taoNhan("Chọn khoảng thời gian để xem báo cáo.", 13, Font.PLAIN, UiTheme.TEXT_MUTED);
    private final BieuDoCotPanel pnlBieuDo = new BieuDoCotPanel();

    private final DefaultTableModel mdlBang = UiTheme.taoModelBang();
    private final JTable tblThongKe = new JTable(mdlBang);

    public ThongKePanel(ThongKeBUS thongKeBUS) {
        this.thongKeBUS = thongKeBUS != null ? thongKeBUS : new ThongKeBUS();
        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.BG_APP);
        setBorder(new EmptyBorder(22, 26, 22, 26));

        taoGiaoDien();
        apDungKhoangNhanh();
    }

    @Override
    public void phimTimKiem() {
        cmbKhoangNhanh.setSelectedIndex(3);
        txtTuNgay.requestFocusInWindow();
        txtTuNgay.selectAll();
    }

    @Override
    public void phimLamMoi() {
        lamMoiDuLieu();
    }

    private void taoGiaoDien() {
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);

        JPanel pnlTieuDe = new JPanel();
        pnlTieuDe.setOpaque(false);
        pnlTieuDe.setLayout(new BoxLayout(pnlTieuDe, BoxLayout.Y_AXIS));
        pnlTieuDe.add(UiTheme.taoNhan("Báo cáo & Thống kê", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlTieuDe.add(Box.createVerticalStrut(4));
        pnlTieuDe.add(lblGhiChu);
        pnlDau.add(pnlTieuDe, BorderLayout.NORTH);

        pnlDau.add(taoThanhLoc(), BorderLayout.CENTER);

        pnlKpi.setOpaque(false);
        pnlKpi.setPreferredSize(new Dimension(0, 102));
        pnlDau.add(pnlKpi, BorderLayout.SOUTH);
        add(pnlDau, BorderLayout.NORTH);

        JPanel pnlNoiDung = new JPanel(new BorderLayout(0, 12));
        pnlNoiDung.setOpaque(false);
        pnlNoiDung.add(taoThanhTabVaNhom(), BorderLayout.NORTH);

        JPanel pnlGiua = new JPanel(new GridLayout(2, 1, 0, 14));
        pnlGiua.setOpaque(false);

        UiTheme.RoundedPanel pnlKhungBieuDo = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlKhungBieuDo.setLayout(new BorderLayout(0, 6));
        pnlKhungBieuDo.setBorder(new EmptyBorder(14, 16, 10, 16));
        pnlKhungBieuDo.add(lblTieuDeBieuDo, BorderLayout.NORTH);
        pnlKhungBieuDo.add(pnlBieuDo, BorderLayout.CENTER);
        pnlGiua.add(pnlKhungBieuDo);

        UiTheme.dinhDangBang(tblThongKe);
        pnlGiua.add(UiTheme.bocScrollPane(tblThongKe));
        pnlNoiDung.add(pnlGiua, BorderLayout.CENTER);

        add(pnlNoiDung, BorderLayout.CENTER);
    }

    private JPanel taoThanhLoc() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 10);
        pnl.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 10));

        UiTheme.dinhDangComboBox(cmbKhoangNhanh);
        UiTheme.dinhDangInput(txtTuNgay);
        UiTheme.dinhDangInput(txtDenNgay);
        txtTuNgay.setToolTipText("Có thể nhập dd/MM/yyyy hoặc chọn bằng biểu tượng lịch");
        txtDenNgay.setToolTipText("Có thể nhập dd/MM/yyyy hoặc chọn bằng biểu tượng lịch");

        btnLichTuNgay.addActionListener(e -> moLichChonNgay(txtTuNgay));
        btnLichDenNgay.addActionListener(e -> moLichChonNgay(txtDenNgay));
        cmbKhoangNhanh.addActionListener(e -> apDungKhoangNhanh());
        btnXem.addActionListener(e -> lamMoiDuLieu());

        pnl.add(UiTheme.taoNhan("Thời gian:", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(cmbKhoangNhanh);
        pnl.add(UiTheme.taoNhan("Từ:", 13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnl.add(taoOChonNgay(txtTuNgay, btnLichTuNgay));
        pnl.add(UiTheme.taoNhan("Đến:", 13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnl.add(taoOChonNgay(txtDenNgay, btnLichDenNgay));
        pnl.add(btnXem);
        return pnl;
    }

    private JPanel taoOChonNgay(JTextField txtNgay, JButton btnLich) {
        JPanel pnl = new JPanel(new BorderLayout(4, 0));
        pnl.setOpaque(false);
        pnl.add(txtNgay, BorderLayout.CENTER);
        pnl.add(btnLich, BorderLayout.EAST);
        return pnl;
    }

    private JButton taoNutLich(String tooltip) {
        JButton btn = new JButton(new BieuTuongLich());
        btn.setToolTipText(tooltip);
        btn.setPreferredSize(new Dimension(34, 32));
        btn.setMinimumSize(new Dimension(34, 32));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(true);
        btn.setOpaque(true);
        btn.setBackground(UiTheme.BTN_SECONDARY_BG);
        btn.setForeground(UiTheme.ACCENT_BLUE);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_INPUT, 1, true),
                BorderFactory.createEmptyBorder(5, 7, 5, 7)));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void moLichChonNgay(JTextField truongNgay) {
        LocalDate ngayBanDau = LocalDate.now();
        try {
            ngayBanDau = docNgay(truongNgay.getText().trim(), "Ngày");
        } catch (IllegalArgumentException ignored) {
            // Nếu ô ngày đang trống hoặc sai định dạng, mở lịch tại ngày hiện tại.
        }

        Window cuaSoCha = SwingUtilities.getWindowAncestor(this);
        HopChonNgay hopChon = new HopChonNgay(cuaSoCha, ngayBanDau);
        hopChon.setVisible(true);
        if (hopChon.getNgayDaChon() != null) {
            truongNgay.setText(DINH_DANG_NGAY.format(hopChon.getNgayDaChon()));
        }
    }

    /** Icon lịch vẽ bằng Java2D, không phụ thuộc emoji hoặc thư viện bên ngoài. */
    private static final class BieuTuongLich implements Icon {
        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(UiTheme.ACCENT_BLUE);
            g2.drawRoundRect(x + 2, y + 3, 14, 13, 3, 3);
            g2.drawLine(x + 2, y + 7, x + 16, y + 7);
            g2.drawLine(x + 6, y + 1, x + 6, y + 5);
            g2.drawLine(x + 12, y + 1, x + 12, y + 5);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawLine(x + 5, y + 10, x + 5, y + 10);
            g2.drawLine(x + 9, y + 10, x + 9, y + 10);
            g2.drawLine(x + 13, y + 10, x + 13, y + 10);
            g2.drawLine(x + 5, y + 13, x + 5, y + 13);
            g2.drawLine(x + 9, y + 13, x + 9, y + 13);
            g2.dispose();
        }
    }

    /** Hộp lịch chọn ngày: có điều hướng tháng và chỉnh năm trực tiếp. */
    private static final class HopChonNgay extends JDialog {
        private static final String[] TEN_THANG = {
            "Tháng 1", "Tháng 2", "Tháng 3", "Tháng 4", "Tháng 5", "Tháng 6",
            "Tháng 7", "Tháng 8", "Tháng 9", "Tháng 10", "Tháng 11", "Tháng 12"
        };
        private static final String[] TEN_THU = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

        private final JComboBox<String> cmbThang = new JComboBox<>(TEN_THANG);
        private final JSpinner spnNam;
        private final JPanel pnlNgay = new JPanel(new GridLayout(7, 7, 4, 4));
        private final LocalDate ngayBanDau;
        private LocalDate ngayDaChon;

        HopChonNgay(Window owner, LocalDate ngayBanDau) {
            super(owner, "Chọn ngày", Dialog.ModalityType.APPLICATION_MODAL);
            LocalDate ngay = ngayBanDau != null ? ngayBanDau : LocalDate.now();
            this.ngayBanDau = ngay;
            ngayDaChon = null;
            spnNam = new JSpinner(new SpinnerNumberModel(ngay.getYear(), 1900, 2100, 1));
            JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spnNam, "####");
            spnNam.setEditor(editor);
            spnNam.setPreferredSize(new Dimension(82, 32));
            cmbThang.setSelectedIndex(ngay.getMonthValue() - 1);
            cmbThang.setFont(UiTheme.font(13, Font.PLAIN));
            spnNam.setFont(UiTheme.font(13, Font.PLAIN));

            JPanel noiDung = new JPanel(new BorderLayout(0, 12));
            noiDung.setBackground(UiTheme.BG_SURFACE);
            noiDung.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

            JButton btnThangTruoc = taoNutDieuHuong("‹");
            JButton btnThangSau = taoNutDieuHuong("›");
            JPanel tieuDeLich = new JPanel(new BorderLayout(8, 0));
            tieuDeLich.setOpaque(false);
            JPanel chonThangNam = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
            chonThangNam.setOpaque(false);
            chonThangNam.add(cmbThang);
            chonThangNam.add(spnNam);
            tieuDeLich.add(btnThangTruoc, BorderLayout.WEST);
            tieuDeLich.add(chonThangNam, BorderLayout.CENTER);
            tieuDeLich.add(btnThangSau, BorderLayout.EAST);

            pnlNgay.setOpaque(false);
            JPanel chan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            chan.setOpaque(false);
            JButton btnHuy = UiTheme.taoNutPhu("Hủy");
            btnHuy.addActionListener(e -> dispose());
            chan.add(btnHuy);

            noiDung.add(tieuDeLich, BorderLayout.NORTH);
            noiDung.add(pnlNgay, BorderLayout.CENTER);
            noiDung.add(chan, BorderLayout.SOUTH);
            setContentPane(noiDung);

            cmbThang.addActionListener(e -> capNhatLich());
            spnNam.addChangeListener(e -> capNhatLich());
            btnThangTruoc.addActionListener(e -> dichThang(-1));
            btnThangSau.addActionListener(e -> dichThang(1));

            capNhatLich();
            setResizable(false);
            pack();
            setSize(Math.max(getWidth(), 370), Math.max(getHeight(), 380));
            setMinimumSize(new Dimension(370, 380));
            setLocationRelativeTo(owner);
        }

        private JButton taoNutDieuHuong(String kyTu) {
            JButton btn = new JButton(kyTu);
            btn.setFont(UiTheme.font(21, Font.PLAIN));
            btn.setForeground(UiTheme.TEXT_PRIMARY);
            btn.setBackground(UiTheme.BG_SURFACE_ALT);
            btn.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return btn;
        }

        private void dichThang(int soThang) {
            YearMonth moi = layThangDangXem().plusMonths(soThang);
            cmbThang.setSelectedIndex(moi.getMonthValue() - 1);
            spnNam.setValue(moi.getYear());
            capNhatLich();
        }

        private YearMonth layThangDangXem() {
            return YearMonth.of((Integer) spnNam.getValue(), cmbThang.getSelectedIndex() + 1);
        }

        private void capNhatLich() {
            pnlNgay.removeAll();
            for (String thu : TEN_THU) {
                JLabel lblThu = new JLabel(thu, SwingConstants.CENTER);
                lblThu.setFont(UiTheme.font(12, Font.BOLD));
                lblThu.setForeground(UiTheme.TEXT_MUTED);
                pnlNgay.add(lblThu);
            }

            YearMonth thang = layThangDangXem();
            int lech = thang.atDay(1).getDayOfWeek().getValue() - 1;
            int soNgay = thang.lengthOfMonth();
            LocalDate homNay = LocalDate.now();

            for (int o = 0; o < 42; o++) {
                int ngayTrongThang = o - lech + 1;
                if (ngayTrongThang < 1 || ngayTrongThang > soNgay) {
                    pnlNgay.add(new JLabel(""));
                    continue;
                }

                LocalDate ngay = thang.atDay(ngayTrongThang);
                JButton btnNgay = new JButton(String.valueOf(ngayTrongThang));
                btnNgay.setFont(UiTheme.font(12, Font.PLAIN));
                btnNgay.setFocusPainted(false);
                btnNgay.setMargin(new Insets(3, 2, 3, 2));
                btnNgay.setPreferredSize(new Dimension(36, 32));
                btnNgay.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                btnNgay.setOpaque(true);
                btnNgay.setBackground(UiTheme.WHITE);
                btnNgay.setForeground(UiTheme.TEXT_PRIMARY);
                btnNgay.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1, true));
                if (ngay.equals(ngayBanDau)) {
                    btnNgay.setBackground(UiTheme.BG_ROW_SELECTED);
                    btnNgay.setForeground(UiTheme.ACCENT_BLUE);
                    btnNgay.setBorder(BorderFactory.createLineBorder(UiTheme.ACCENT_BLUE, 2, true));
                    btnNgay.setFont(UiTheme.font(12, Font.BOLD));
                } else if (ngay.equals(homNay)) {
                    btnNgay.setBorder(BorderFactory.createLineBorder(UiTheme.BRAND_EMERALD, 2, true));
                    btnNgay.setForeground(UiTheme.BRAND_EMERALD_DARK);
                    btnNgay.setFont(UiTheme.font(12, Font.BOLD));
                }
                btnNgay.addActionListener(e -> {
                    ngayDaChon = ngay;
                    dispose();
                });
                pnlNgay.add(btnNgay);
            }

            pnlNgay.revalidate();
            pnlNgay.repaint();
        }

        private LocalDate getNgayDaChon() {
            return ngayDaChon;
        }
    }

    private JPanel taoThanhTabVaNhom() {
        JPanel pnl = new JPanel(new BorderLayout());
        pnl.setOpaque(false);

        pnlTab.setOpaque(false);
        taoCacNutTab();
        pnl.add(pnlTab, BorderLayout.WEST);

        UiTheme.dinhDangComboBox(cmbNhom);
        cmbNhom.addActionListener(e -> capNhatHienThi());
        pnl.add(cmbNhom, BorderLayout.EAST);
        return pnl;
    }

    private void taoCacNutTab() {
        pnlTab.removeAll();
        for (String tenTab : DANH_SACH_TAB) {
            JButton btnTab = tenTab.equals(tabHienTai)
                    ? UiTheme.taoNutChinh(tenTab)
                    : UiTheme.taoNutPhu(tenTab);
            btnTab.addActionListener(e -> {
                tabHienTai = tenTab;
                taoCacNutTab();
                cmbNhom.setVisible("Doanh thu".equals(tabHienTai));
                capNhatHienThi();
            });
            pnlTab.add(btnTab);
        }
        pnlTab.revalidate();
        pnlTab.repaint();
    }

    private void apDungKhoangNhanh() {
        int chon = cmbKhoangNhanh.getSelectedIndex();
        LocalDate homNay = LocalDate.now();
        boolean tuyChon = (chon == 3);
        txtTuNgay.setEnabled(tuyChon);
        txtDenNgay.setEnabled(tuyChon);
        btnLichTuNgay.setEnabled(tuyChon);
        btnLichDenNgay.setEnabled(tuyChon);

        if (chon == 0) {
            txtTuNgay.setText(DINH_DANG_NGAY.format(homNay.minusDays(6)));
            txtDenNgay.setText(DINH_DANG_NGAY.format(homNay));
            cmbNhom.setSelectedIndex(0);
            lamMoiDuLieu();
        } else if (chon == 1) {
            txtTuNgay.setText(DINH_DANG_NGAY.format(homNay));
            txtDenNgay.setText(DINH_DANG_NGAY.format(homNay));
            cmbNhom.setSelectedIndex(0);
            lamMoiDuLieu();
        } else if (chon == 2) {
            txtTuNgay.setText(DINH_DANG_NGAY.format(homNay.withDayOfMonth(1)));
            txtDenNgay.setText(DINH_DANG_NGAY.format(homNay));
            cmbNhom.setSelectedIndex(0);
            lamMoiDuLieu();
        }
    }

    /** Tải lại dữ liệu từ SQL Server qua ThongKeBUS. */
    /** Tải dữ liệu thống kê và kiểm tra khoảng ngày hợp lệ. */
    public void lamMoiDuLieu() {

        LocalDate tu;
        LocalDate den;

        // Kiểm tra định dạng ngày
        try {
            tu = docNgay(txtTuNgay.getText().trim(), "Từ ngày");
            den = docNgay(txtDenNgay.getText().trim(), "Đến ngày");

        } catch (IllegalArgumentException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Ngày không hợp lệ",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        // Kiểm tra ngày bắt đầu không được lớn hơn ngày kết thúc
        if (tu.isAfter(den)) {

            JOptionPane.showMessageDialog(
                    this,
                    "Ngày bắt đầu không được lớn hơn ngày kết thúc!\n"
                    + "Vui lòng kiểm tra lại khoảng thời gian.",
                    "Lỗi chọn khoảng thời gian",
                    JOptionPane.ERROR_MESSAGE
            );

            txtTuNgay.requestFocusInWindow();
            txtTuNgay.selectAll();

            return;
        }

        // Nếu hợp lệ mới tải dữ liệu thống kê
        try {
            duLieu = thongKeBUS.taiDuLieu(
                    PhienDangNhap.maNVAnToan(),
                    tu,
                    den
            );

            capNhatHienThi();

        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private LocalDate docNgay(String chuoi, String tenTruong) {
        try {
            return LocalDate.parse(chuoi, DINH_DANG_NGAY);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(tenTruong + " phải đúng định dạng dd/MM/yyyy (VD: 01/12/2026).");
        }
    }

    private void capNhatHienThi() {
        String nhom = String.valueOf(cmbNhom.getSelectedItem());
        ThongKeDTO.BaoCao baoCao = thongKeBUS.tongHop(duLieu, tabHienTai, nhom);

        lblTieuDeBieuDo.setText(baoCao.getTieuDe());
        lblGhiChu.setText(baoCao.getGhiChu());

        pnlKpi.removeAll();
        Color[] mauKpi = layMauKpiTheoTab();
        List<ThongKeDTO.Kpi> kpis = baoCao.getDanhSachKpi();
        for (int i = 0; i < kpis.size(); i++) {
            ThongKeDTO.Kpi kpi = kpis.get(i);
            JLabel lblVal = UiTheme.taoNhan(kpi.getGiaTri(), 20, Font.BOLD, mauKpi[i % mauKpi.length]);
            pnlKpi.add(UiTheme.taoTheKpi(kpi.getTen(), lblVal, kpi.getMoTa(), mauKpi[i % mauKpi.length]));
        }
        pnlKpi.revalidate();
        pnlKpi.repaint();

        Color mauCot = layMauBieuDoTheoTab();
        pnlBieuDo.capNhat(baoCao.getBieuDo(), baoCao.isHienThiTien(), mauCot);

        mdlBang.setColumnIdentifiers(baoCao.getCot());
        mdlBang.setRowCount(0);
        for (String[] dong : baoCao.getDanhSachDong()) {
            mdlBang.addRow(dong);
        }
    }

    private Color[] layMauKpiTheoTab() {
        if ("Khách hàng".equals(tabHienTai)) {
            return new Color[]{UiTheme.ACCENT_BLUE, UiTheme.BRAND_EMERALD, UiTheme.WARN_AMBER, UiTheme.TEXT_PRIMARY};
        }
        if ("Đổi / trả".equals(tabHienTai)) {
            return new Color[]{UiTheme.WARN_AMBER, UiTheme.BRAND_EMERALD, UiTheme.TEXT_MUTED, UiTheme.DANGER_RED};
        }
        if ("Sản phẩm".equals(tabHienTai)) {
            return new Color[]{UiTheme.TEXT_PRIMARY, UiTheme.ACCENT_BLUE, UiTheme.BRAND_EMERALD, UiTheme.TEXT_MUTED};
        }
        return new Color[]{UiTheme.TEXT_PRIMARY, UiTheme.DANGER_RED, UiTheme.BRAND_EMERALD, UiTheme.ACCENT_BLUE};
    }

    private Color layMauBieuDoTheoTab() {
        if ("Đổi / trả".equals(tabHienTai)) {
            return UiTheme.DANGER_RED;
        }
        if ("Doanh thu".equals(tabHienTai)) {
            return UiTheme.BRAND_EMERALD;
        }
        return UiTheme.ACCENT_BLUE;
    }

    /** Biểu đồ cột hiển thị trực tiếp giá trị trên đầu mỗi cột (Studio Light Mode). */
    private static class BieuDoCotPanel extends JPanel {
        private Map<String, Long> duLieu = new LinkedHashMap<>();
        private boolean laTien = true;
        private Color mauCot = UiTheme.BRAND_EMERALD;

        BieuDoCotPanel() {
            setOpaque(true);
            setBackground(UiTheme.BG_SURFACE);
        }

        void capNhat(Map<String, Long> moi, boolean laTien, Color mauCot) {
            this.duLieu = new LinkedHashMap<>(moi);
            this.laTien = laTien;
            this.mauCot = mauCot;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int left = 64;
            int top = 26;
            int right = getWidth() - 20;
            int bottom = getHeight() - 32;
            if (right <= left || bottom <= top) {
                g2.dispose();
                return;
            }
            if (duLieu.isEmpty()) {
                g2.setColor(UiTheme.TEXT_MUTED);
                g2.setFont(UiTheme.font(13, Font.PLAIN));
                g2.drawString("Chưa có dữ liệu trong khoảng thời gian đã chọn.", left, (top + bottom) / 2);
                g2.dispose();
                return;
            }

            long maxVal = 1;
            for (Long v : duLieu.values()) {
                if (v != null && v > maxVal) {
                    maxVal = v;
                }
            }

            veLuoiNgang(g2, left, top, right, bottom, maxVal);
            veCacCot(g2, left, top, right, bottom, maxVal);
            g2.dispose();
        }

        private void veLuoiNgang(Graphics2D g2, int left, int top, int right, int bottom, long maxVal) {
            g2.setFont(UiTheme.font(11, Font.PLAIN));
            for (int i = 0; i <= 4; i++) {
                int y = bottom - (bottom - top) * i / 4;
                g2.setColor(UiTheme.BORDER);
                g2.drawLine(left, y, right, y);
                g2.setColor(UiTheme.TEXT_MUTED);
                long moc = maxVal * i / 4;
                g2.drawString(i == 0 ? "0" : dinhDangNgan(moc), 6, y + 4);
            }
        }

        private void veCacCot(Graphics2D g2, int left, int top, int right, int bottom, long maxVal) {
            int width = right - left;
            int soCot = duLieu.size();
            int doRongCot = Math.max(22, Math.min(54, (width / Math.max(soCot, 1)) - 16));
            int idx = 0;
            for (Map.Entry<String, Long> entry : duLieu.entrySet()) {
                int xTam = left + (int) ((idx + 0.5) * width / soCot);
                long val = entry.getValue() == null ? 0L : entry.getValue();
                int chieuCao = (int) ((bottom - top) * ((double) val / maxVal));
                int yDinh = bottom - chieuCao;

                if (chieuCao > 0) {
                    g2.setColor(mauCot);
                    g2.fillRoundRect(xTam - doRongCot / 2, yDinh, doRongCot, chieuCao, 6, 6);
                }

                // Hiển thị giá trị ngay trên đầu cột để nhìn vào là đọc được số liệu ngay
                g2.setFont(UiTheme.font(11, Font.BOLD));
                g2.setColor(UiTheme.TEXT_PRIMARY);
                String giaTriChu = dinhDangNgan(val);
                int wVal = g2.getFontMetrics().stringWidth(giaTriChu);
                g2.drawString(giaTriChu, xTam - wVal / 2, Math.max(top - 6, yDinh - 6));

                g2.setFont(UiTheme.font(11, Font.PLAIN));
                g2.setColor(UiTheme.TEXT_MUTED);
                String nhanX = entry.getKey();
                if (nhanX.length() > 14) {
                    nhanX = nhanX.substring(0, 12) + "..";
                }
                int wText = g2.getFontMetrics().stringWidth(nhanX);
                g2.drawString(nhanX, xTam - wText / 2, bottom + 18);
                idx++;
            }
        }

        private String dinhDangNgan(long val) {
            if (!laTien) {
                return String.valueOf(val);
            }
            if (val >= 1_000_000) {
                return String.format("%.1f tr", val / 1_000_000.0);
            }
            if (val >= 1_000) {
                return (val / 1_000) + "k";
            }
            return String.valueOf(val);
        }
    }
}
