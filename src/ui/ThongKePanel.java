package ui;

import bus.ThongKeBUS;
import dto.BaoCaoThongKeDTO;
import dto.DuLieuThongKeDTO;
import dto.KpiDTO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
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
import util.PhienDangNhap;

/**
 * Màn hình Báo cáo & Thống kê (UC003, BC-01..BC-04 - Studio Light Mode).
 * Thiết kế gọn gàng, trực quan; chỉ gọi ThongKeBUS và dùng DTO.
 */
public class ThongKePanel extends JPanel implements HoTroPhimTat {

    private static final DateTimeFormatter DINH_DANG_NGAY =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final String[] DANH_SACH_TAB = {"Doanh thu", "Sản phẩm", "Khách hàng", "Đổi / trả"};

    private final ThongKeBUS thongKeBUS;
    private DuLieuThongKeDTO duLieu = new DuLieuThongKeDTO(List.of(), List.of());
    private String tabHienTai = "Doanh thu";

    private final JComboBox<String> cmbKhoangNhanh = new JComboBox<>(
            new String[]{"7 ngày gần nhất", "Hôm nay", "Tháng này", "Tùy chọn ngày"});
    private final JTextField txtTuNgay = new JTextField(9);
    private final JTextField txtDenNgay = new JTextField(9);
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

        cmbKhoangNhanh.addActionListener(e -> apDungKhoangNhanh());
        btnXem.addActionListener(e -> lamMoiDuLieu());

        pnl.add(UiTheme.taoNhan("Thời gian:", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(cmbKhoangNhanh);
        pnl.add(UiTheme.taoNhan("Từ:", 13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnl.add(txtTuNgay);
        pnl.add(UiTheme.taoNhan("Đến:", 13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnl.add(txtDenNgay);
        pnl.add(btnXem);
        return pnl;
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
    public void lamMoiDuLieu() {
        try {
            LocalDate tu = docNgay(txtTuNgay.getText().trim(), "Từ ngày");
            LocalDate den = docNgay(txtDenNgay.getText().trim(), "Đến ngày");
            if (tu.isAfter(den)) {
                throw new IllegalArgumentException("Từ ngày không được lớn hơn Đến ngày.");
            }
            duLieu = thongKeBUS.taiDuLieu(PhienDangNhap.maNVAnToan(), tu, den);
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
        BaoCaoThongKeDTO baoCao = thongKeBUS.tongHop(duLieu, tabHienTai, nhom);

        lblTieuDeBieuDo.setText(baoCao.getTieuDe());
        lblGhiChu.setText(baoCao.getGhiChu());

        pnlKpi.removeAll();
        Color[] mauKpi = layMauKpiTheoTab();
        List<KpiDTO> kpis = baoCao.getDanhSachKpi();
        for (int i = 0; i < kpis.size(); i++) {
            KpiDTO kpi = kpis.get(i);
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
