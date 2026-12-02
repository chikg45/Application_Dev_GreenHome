package ui;

import bus.KhuyenMaiBUS;
import entity.KhuyenMai;
import enums.LoaiGiam;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;
import util.HoTroPhimTat;

/**
 * Giao dien quan ly chuong trinh khuyen mai (UC006 - Studio Light Mode).
 * Chi giao tiep qua KhuyenMaiBUS, khong goi DAO hoac SQL truc tiep.
 */
public class KhuyenMaiPanel extends JPanel implements HoTroPhimTat {

    private static final DateTimeFormatter DINH_DANG_NGAY =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final KhuyenMaiBUS khuyenMaiBUS;
    private final boolean laQuanLy;
    private List<KhuyenMai> dsKhuyenMai = new ArrayList<>();

    private final DefaultTableModel mdlKhuyenMai = new DefaultTableModel(
            new String[]{"Mã KM", "Tên chương trình", "Loại", "Giá trị", "Bắt đầu", "Kết thúc", "Trạng thái"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblKhuyenMai = new JTable(mdlKhuyenMai);
    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<String> cmbTrangThai = new JComboBox<>(new String[]{
            "Tất cả trạng thái", "Đang diễn ra", "Sắp diễn ra", "Sắp kết thúc", "Đã kết thúc"
    });
    private final JLabel lblTongKM = new JLabel("0");
    private final JLabel lblDangDienRa = new JLabel("0");
    private final JLabel lblSapKetThuc = new JLabel("0");
    private final JLabel lblDaKetThuc = new JLabel("0");

    public KhuyenMaiPanel(boolean laQuanLy) {
        this.laQuanLy = laQuanLy;
        this.khuyenMaiBUS = new KhuyenMaiBUS();
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG_APP);
        taoGiaoDien();
        ganSuKien();
        taiDuLieu();
    }

    @Override
    public void phimThemMoi() {
        if (laQuanLy) {
            moHopThoaiLuu(null);
        }
    }

    @Override
    public void phimTimKiem() {
        txtTimKiem.requestFocusInWindow();
        txtTimKiem.selectAll();
    }

    @Override
    public void phimLamMoi() {
        taiDuLieu();
    }

    @Override
    public void phimXoa() {
        if (laQuanLy) {
            xoaDangChon();
        }
    }

    private void taoGiaoDien() {
        JPanel pnlNoiDung = new JPanel();
        pnlNoiDung.setOpaque(false);
        pnlNoiDung.setLayout(new BoxLayout(pnlNoiDung, BoxLayout.Y_AXIS));
        pnlNoiDung.setBorder(new EmptyBorder(24, 28, 25, 28));

        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setOpaque(false);
        JPanel pnlTieuDe = taoBoxDoc();
        pnlTieuDe.add(UiTheme.taoNhan("Quản lý khuyến mãi", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlTieuDe.add(Box.createVerticalStrut(4));
        pnlTieuDe.add(UiTheme.taoNhan("Quản lý chương trình ưu đãi, mức giảm và sản phẩm áp dụng.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlDau.add(pnlTieuDe, BorderLayout.WEST);

        if (laQuanLy) {
            JButton btnThem = UiTheme.taoNutChinh("+ Thêm khuyến mãi");
            btnThem.addActionListener(e -> moHopThoaiLuu(null));
            pnlDau.add(btnThem, BorderLayout.EAST);
        }
        canFullWidth(pnlDau);
        pnlNoiDung.add(pnlDau);
        pnlNoiDung.add(Box.createVerticalStrut(18));

        JPanel pnlThongKe = new JPanel(new GridLayout(1, 4, 14, 0));
        pnlThongKe.setOpaque(false);
        pnlThongKe.add(UiTheme.taoTheKpi("Tổng chương trình", lblTongKM, "Tất cả khuyến mãi", UiTheme.ACCENT_BLUE));
        pnlThongKe.add(UiTheme.taoTheKpi("Đang diễn ra", lblDangDienRa, "Đang có hiệu lực", UiTheme.BRAND_EMERALD));
        pnlThongKe.add(UiTheme.taoTheKpi("Sắp kết thúc", lblSapKetThuc, "Còn <= 3 ngày", UiTheme.WARN_AMBER));
        pnlThongKe.add(UiTheme.taoTheKpi("Đã kết thúc", lblDaKetThuc, "Hết thời hạn áp dụng", UiTheme.DANGER_RED));
        pnlThongKe.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlThongKe.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));
        pnlNoiDung.add(pnlThongKe);
        pnlNoiDung.add(Box.createVerticalStrut(18));

        UiTheme.RoundedPanel pnlBang = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlBang.setLayout(new BorderLayout(0, 14));
        pnlBang.setBorder(new EmptyBorder(18, 18, 18, 18));

        JPanel pnlThanhLoc = new JPanel(new BorderLayout(12, 0));
        pnlThanhLoc.setOpaque(false);

        JPanel pnlNhanBang = taoBoxDoc();
        pnlNhanBang.add(UiTheme.taoNhan("Danh sách khuyến mãi", 15, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlNhanBang.add(Box.createVerticalStrut(4));
        pnlNhanBang.add(UiTheme.taoNhan("Tìm kiếm, lọc theo trạng thái và xem chi tiết chương trình.",
                12, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlThanhLoc.add(pnlNhanBang, BorderLayout.WEST);

        JPanel pnlBoLoc = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlBoLoc.setOpaque(false);
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setPreferredSize(new Dimension(230, 36));
        txtTimKiem.putClientProperty("JTextField.placeholderText", "Tìm mã / tên khuyến mãi...");
        UiTheme.dinhDangComboBox(cmbTrangThai);
        cmbTrangThai.setPreferredSize(new Dimension(175, 36));
        pnlBoLoc.add(txtTimKiem);
        pnlBoLoc.add(cmbTrangThai);
        pnlThanhLoc.add(pnlBoLoc, BorderLayout.EAST);
        pnlBang.add(pnlThanhLoc, BorderLayout.NORTH);

        cauHinhBang();
        JScrollPane scrBang = UiTheme.bocScrollPane(tblKhuyenMai);
        scrBang.setPreferredSize(new Dimension(760, 370));
        pnlBang.add(scrBang, BorderLayout.CENTER);

        JPanel pnlHanhDong = new JPanel(new BorderLayout());
        pnlHanhDong.setOpaque(false);
        pnlHanhDong.add(UiTheme.taoNhan("Chọn một dòng để xem chi tiết hoặc chỉnh sửa.",
                12, Font.PLAIN, UiTheme.TEXT_SUBTLE), BorderLayout.WEST);

        JPanel pnlNutPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutPhai.setOpaque(false);
        JButton btnXemChiTiet = UiTheme.taoNutPhu("Xem chi tiết");
        btnXemChiTiet.addActionListener(e -> xemChiTietDangChon());
        pnlNutPhai.add(btnXemChiTiet);

        if (laQuanLy) {
            JButton btnSua = UiTheme.taoNutChinh("Sửa");
            JButton btnXoa = UiTheme.taoNutNguyHiem("Xóa");
            btnSua.addActionListener(e -> {
                KhuyenMai km = layDangChon();
                if (km != null) {
                    moHopThoaiLuu(km);
                }
            });
            btnXoa.addActionListener(e -> xoaDangChon());
            pnlNutPhai.add(btnSua);
            pnlNutPhai.add(btnXoa);
        }
        pnlHanhDong.add(pnlNutPhai, BorderLayout.EAST);
        pnlBang.add(pnlHanhDong, BorderLayout.SOUTH);

        pnlBang.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlNoiDung.add(pnlBang);

        JScrollPane scrTrang = new JScrollPane(pnlNoiDung);
        scrTrang.setBorder(null);
        scrTrang.getViewport().setBackground(UiTheme.BG_APP);
        scrTrang.getVerticalScrollBar().setUnitIncrement(18);
        add(scrTrang, BorderLayout.CENTER);
    }

    private void cauHinhBang() {
        UiTheme.dinhDangBang(tblKhuyenMai);
        tblKhuyenMai.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] doRong = {105, 220, 100, 120, 145, 145, 125};
        DefaultTableCellRenderer boVe = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 12, 0, 8));
                if (isSelected) {
                    setBackground(UiTheme.BG_ROW_SELECTED);
                    setForeground(UiTheme.TEXT_ROW_SELECTED);
                } else {
                    setBackground(row % 2 == 0 ? UiTheme.BG_SURFACE : UiTheme.BG_ROW_ALT);
                    setForeground(UiTheme.TEXT_PRIMARY);
                    if (column == 6) {
                        if ("Đang diễn ra".equals(value)) {
                            setForeground(UiTheme.BRAND_EMERALD_DARK);
                        } else if ("Sắp diễn ra".equals(value) || "Sắp kết thúc".equals(value)) {
                            setForeground(UiTheme.WARN_AMBER_TEXT);
                        } else if ("Đã kết thúc".equals(value)) {
                            setForeground(UiTheme.DANGER_RED);
                        }
                    }
                }
                return this;
            }
        };
        for (int i = 0; i < doRong.length; i++) {
            tblKhuyenMai.getColumnModel().getColumn(i).setPreferredWidth(doRong[i]);
            tblKhuyenMai.getColumnModel().getColumn(i).setCellRenderer(boVe);
        }
    }

    private void ganSuKien() {
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locDuLieu(); }
            @Override public void removeUpdate(DocumentEvent e) { locDuLieu(); }
            @Override public void changedUpdate(DocumentEvent e) { locDuLieu(); }
        });
        cmbTrangThai.addActionListener(e -> locDuLieu());
    }

    public void taiDuLieu() {
        try {
            dsKhuyenMai = khuyenMaiBUS.layTatCa();
            locDuLieu();
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void locDuLieu() {
        mdlKhuyenMai.setRowCount(0);
        String tuKhoa = txtTimKiem.getText().trim().toLowerCase(Locale.ROOT);
        String trangThaiLoc = String.valueOf(cmbTrangThai.getSelectedItem());

        int tong = 0;
        int dangDienRa = 0;
        int sapKetThuc = 0;
        int daKetThuc = 0;

        for (KhuyenMai km : dsKhuyenMai) {
            String trangThai = khuyenMaiBUS.layTrangThai(km);
            tong++;
            if ("Đang diễn ra".equals(trangThai)) {
                dangDienRa++;
            } else if ("Sắp kết thúc".equals(trangThai)) {
                sapKetThuc++;
            } else if ("Đã kết thúc".equals(trangThai)) {
                daKetThuc++;
            }

            boolean khopTuKhoa = km.getMaKM().toLowerCase(Locale.ROOT).contains(tuKhoa)
                    || km.getTenKM().toLowerCase(Locale.ROOT).contains(tuKhoa);
            if (!khopTuKhoa) {
                continue;
            }
            if (!"Tất cả trạng thái".equals(trangThaiLoc) && !trangThai.equals(trangThaiLoc)) {
                continue;
            }

            boolean laPhanTram = km.getLoaiGiam() == LoaiGiam.PHAN_TRAM;
            String giaTri = laPhanTram
                    ? String.format(Locale.forLanguageTag("vi-VN"), "%,.1f%%", km.getPhanTramGiam())
                    : UiTheme.dinhDangTien(km.getSoTienGiam());

            mdlKhuyenMai.addRow(new Object[]{
                    km.getMaKM(),
                    km.getTenKM(),
                    laPhanTram ? "Phần trăm" : "Số tiền",
                    giaTri,
                    km.getNgayBatDau().format(DINH_DANG_NGAY),
                    km.getNgayKetThuc().format(DINH_DANG_NGAY),
                    trangThai
            });
        }

        lblTongKM.setText(String.valueOf(tong));
        lblDangDienRa.setText(String.valueOf(dangDienRa));
        lblSapKetThuc.setText(String.valueOf(sapKetThuc));
        lblDaKetThuc.setText(String.valueOf(daKetThuc));
    }

    private KhuyenMai layDangChon() {
        int dong = tblKhuyenMai.getSelectedRow();
        if (dong < 0) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một chương trình khuyến mãi.");
            return null;
        }
        String maKM = mdlKhuyenMai.getValueAt(tblKhuyenMai.convertRowIndexToModel(dong), 0).toString();
        try {
            return khuyenMaiBUS.timTheoMa(maKM);
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
            return null;
        }
    }

    private void xemChiTietDangChon() {
        KhuyenMai km = layDangChon();
        if (km != null) {
            KhuyenMaiFormDialog.xemChiTiet(this, khuyenMaiBUS, km);
        }
    }

    private void xoaDangChon() {
        KhuyenMai km = layDangChon();
        if (km == null) {
            return;
        }
        int xacNhan = JOptionPane.showConfirmDialog(
                this,
                "Xóa khuyến mãi " + km.getMaKM() + "?",
                "Xác nhận xóa",
                JOptionPane.YES_NO_OPTION);
        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (khuyenMaiBUS.xoa(km.getMaKM())) {
                taiDuLieu();
            } else {
                UiTheme.hienThiThongBao(this, "Không tìm thấy khuyến mãi cần xóa.");
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void moHopThoaiLuu(KhuyenMai kmCu) {
        KhuyenMaiFormDialog.moHopThoaiLuu(this, khuyenMaiBUS, kmCu, this::taiDuLieu);
    }

    private static JPanel taoBoxDoc() {
        JPanel pnl = new JPanel();
        pnl.setOpaque(false);
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        return pnl;
    }

    private static void canFullWidth(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
    }
}
