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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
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
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;
import util.HoTroPhimTat;
import util.PhienDangNhap;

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

    private final DefaultTableModel mdlKhuyenMai = UiTheme.taoModelBang(
            "Mã KM", "Tên chương trình", "Phạm vi / Mã riêng", "Điều kiện", "Mức giảm", "Bắt đầu", "Kết thúc", "Trạng thái");
    private final JTable tblKhuyenMai = new JTable(mdlKhuyenMai);
    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<String> cmbPhamVi = new JComboBox<>(new String[]{
            "Tất cả phạm vi", "Khuyến mãi chung", "Khuyến mãi riêng"
    });
    private final JComboBox<String> cmbTrangThai = new JComboBox<>(new String[]{
            "Tất cả trạng thái", "Đang diễn ra", "Sắp diễn ra", "Sắp kết thúc", "Đã kết thúc"
    });
    private final JComboBox<String> cmbSapXep = new JComboBox<>(new String[]{
            "Thời gian: Mới nhất",
            "Thời gian: Trễ nhất (cũ nhất)",
            "Hạn kết thúc: Sớm nhất",
            "Hạn kết thúc: Trễ nhất",
            "Mức giảm: Cao → thấp",
            "Mức giảm: Thấp → cao"
    });
    private final UiTheme.BoLocNgay boLocNgay = new UiTheme.BoLocNgay();
    private final JLabel lblTongKM = new JLabel("0");
    private final JLabel lblDangDienRa = new JLabel("0");
    private final JLabel lblSapKetThuc = new JLabel("0");
    private final JLabel lblDaKetThuc = new JLabel("0");

    public KhuyenMaiPanel(boolean laQuanLy) {
        this.laQuanLy = laQuanLy;
        this.khuyenMaiBUS = new KhuyenMaiBUS(PhienDangNhap.maNVAnToan());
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

        pnlNoiDung.add(taoPhanDauTrang());
        pnlNoiDung.add(Box.createVerticalStrut(18));
        pnlNoiDung.add(taoHangKpi());
        pnlNoiDung.add(Box.createVerticalStrut(18));

        UiTheme.RoundedPanel pnlBang = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlBang.setLayout(new BorderLayout(0, 14));
        pnlBang.setBorder(new EmptyBorder(18, 18, 18, 18));
        pnlBang.add(taoThanhLocBang(), BorderLayout.NORTH);

        cauHinhBang();
        JScrollPane scrBang = UiTheme.bocScrollPane(tblKhuyenMai);
        scrBang.setPreferredSize(new Dimension(760, 370));
        pnlBang.add(scrBang, BorderLayout.CENTER);
        pnlBang.add(taoThanhHanhDongDuoi(), BorderLayout.SOUTH);

        pnlBang.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlNoiDung.add(pnlBang);

        JScrollPane scrTrang = new JScrollPane(pnlNoiDung);
        scrTrang.setBorder(null);
        scrTrang.getViewport().setBackground(UiTheme.BG_APP);
        scrTrang.getVerticalScrollBar().setUnitIncrement(18);
        add(scrTrang, BorderLayout.CENTER);
    }

    private JPanel taoPhanDauTrang() {
        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setOpaque(false);
        JPanel pnlTieuDe = UiTheme.taoBoxDoc();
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
        return pnlDau;
    }

    private JPanel taoHangKpi() {
        JPanel pnlThongKe = new JPanel(new GridLayout(1, 4, 14, 0));
        pnlThongKe.setOpaque(false);
        pnlThongKe.add(UiTheme.taoTheKpi("Tổng chương trình", lblTongKM, "Tất cả khuyến mãi", UiTheme.ACCENT_BLUE));
        pnlThongKe.add(UiTheme.taoTheKpi("Đang diễn ra", lblDangDienRa, "Đang có hiệu lực", UiTheme.BRAND_EMERALD));
        pnlThongKe.add(UiTheme.taoTheKpi("Sắp kết thúc", lblSapKetThuc, "Còn <= 3 ngày", UiTheme.WARN_AMBER));
        pnlThongKe.add(UiTheme.taoTheKpi("Đã kết thúc", lblDaKetThuc, "Hết thời hạn áp dụng", UiTheme.DANGER_RED));
        pnlThongKe.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlThongKe.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));
        return pnlThongKe;
    }

    private JPanel taoThanhLocBang() {
        JPanel pnlThanhLoc = new JPanel(new BorderLayout(0, 10));
        pnlThanhLoc.setOpaque(false);

        JPanel pnlNhanBang = UiTheme.taoBoxDoc();
        pnlNhanBang.add(UiTheme.taoNhan("Danh sách khuyến mãi", 15, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlNhanBang.add(Box.createVerticalStrut(4));
        pnlNhanBang.add(UiTheme.taoNhan("Tìm kiếm, lọc theo phạm vi / trạng thái và sắp xếp theo thời gian hoặc mức giảm.",
                12, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlThanhLoc.add(pnlNhanBang, BorderLayout.NORTH);

        JPanel pnlHangLoc = new JPanel(new BorderLayout(10, 0));
        pnlHangLoc.setOpaque(false);
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.putClientProperty("JTextField.placeholderText",
                laQuanLy ? "Tìm mã KM, tên hoặc mã riêng..." : "Tìm mã / tên khuyến mãi...");

        JPanel pnlBoLoc = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlBoLoc.setOpaque(false);
        UiTheme.dinhDangComboBox(cmbPhamVi);
        cmbPhamVi.setPreferredSize(new Dimension(155, 36));
        UiTheme.dinhDangComboBox(cmbTrangThai);
        cmbTrangThai.setPreferredSize(new Dimension(155, 36));
        UiTheme.dinhDangComboBox(cmbSapXep);
        cmbSapXep.setPreferredSize(new Dimension(215, 36));
        pnlBoLoc.add(cmbPhamVi);
        pnlBoLoc.add(cmbTrangThai);
        pnlBoLoc.add(cmbSapXep);

        pnlHangLoc.add(txtTimKiem, BorderLayout.CENTER);
        pnlHangLoc.add(pnlBoLoc, BorderLayout.EAST);
        pnlThanhLoc.add(pnlHangLoc, BorderLayout.CENTER);
        pnlThanhLoc.add(boLocNgay, BorderLayout.SOUTH);
        return pnlThanhLoc;
    }

    private JPanel taoThanhHanhDongDuoi() {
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
        return pnlHanhDong;
    }

    private void cauHinhBang() {
        UiTheme.dinhDangBang(tblKhuyenMai);
        tblKhuyenMai.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] doRong = {115, 170, 140, 150, 95, 145, 145, 110};
        DefaultTableCellRenderer boVe = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 10, 0, 8));
                if (isSelected) {
                    setBackground(UiTheme.BG_ROW_SELECTED);
                    setForeground(UiTheme.TEXT_ROW_SELECTED);
                } else {
                    setBackground(row % 2 == 0 ? UiTheme.BG_SURFACE : UiTheme.BG_ROW_ALT);
                    setForeground(UiTheme.TEXT_PRIMARY);
                    if (column == 2 && value != null && value.toString().startsWith("Riêng")) {
                        setForeground(UiTheme.ACCENT_BLUE);
                    } else if (column == 7) {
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
        UiTheme.khiThayDoiText(txtTimKiem, this::locDuLieu);
        cmbPhamVi.addActionListener(e -> locDuLieu());
        cmbTrangThai.addActionListener(e -> locDuLieu());
        cmbSapXep.addActionListener(e -> locDuLieu());
        boLocNgay.khiThayDoi(this::locDuLieu);
    }

    public void taiDuLieu() {
        try {
            dsKhuyenMai = khuyenMaiBUS.layTatCa();
            List<LocalDate> dsNgay = new ArrayList<>();
            for (KhuyenMai km : dsKhuyenMai) {
                if (km.getNgayBatDau() != null) dsNgay.add(km.getNgayBatDau().toLocalDate());
                if (km.getNgayKetThuc() != null) dsNgay.add(km.getNgayKetThuc().toLocalDate());
            }
            boLocNgay.capNhatDanhSachNam(dsNgay);
            locDuLieu();
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void locDuLieu() {
        mdlKhuyenMai.setRowCount(0);
        String tuKhoa = txtTimKiem.getText().trim().toLowerCase(Locale.ROOT);
        String phamViLoc = String.valueOf(cmbPhamVi.getSelectedItem());
        String trangThaiLoc = String.valueOf(cmbTrangThai.getSelectedItem());

        int dangDienRa = 0;
        int sapKetThuc = 0;
        int daKetThuc = 0;
        List<KhuyenMai> dsLoc = new ArrayList<>();
        for (KhuyenMai km : dsKhuyenMai) {
            String trangThai = khuyenMaiBUS.layTrangThai(km);
            if ("Đang diễn ra".equals(trangThai)) dangDienRa++;
            else if ("Sắp kết thúc".equals(trangThai)) sapKetThuc++;
            else if ("Đã kết thúc".equals(trangThai)) daKetThuc++;

            LocalDate tuNgay = km.getNgayBatDau() == null ? null : km.getNgayBatDau().toLocalDate();
            LocalDate denNgay = km.getNgayKetThuc() == null ? null : km.getNgayKetThuc().toLocalDate();
            if (khopBoLoc(km, trangThai, tuKhoa, phamViLoc, trangThaiLoc)
                    && boLocNgay.khopKhoang(tuNgay, denNgay)) {
                dsLoc.add(km);
            }
        }
        sapXepKhuyenMai(dsLoc, String.valueOf(cmbSapXep.getSelectedItem()));
        for (KhuyenMai km : dsLoc) {
            themDongKhuyenMai(km, khuyenMaiBUS.layTrangThai(km));
        }
        lblTongKM.setText(String.valueOf(dsKhuyenMai.size()));
        lblDangDienRa.setText(String.valueOf(dangDienRa));
        lblSapKetThuc.setText(String.valueOf(sapKetThuc));
        lblDaKetThuc.setText(String.valueOf(daKetThuc));
    }

    private static void sapXepKhuyenMai(List<KhuyenMai> ds, String kieu) {
        Comparator<KhuyenMai> cmpMoiNhat = Comparator.comparing(
                KhuyenMai::getNgayBatDau, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(KhuyenMai::getNgayKetThuc, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(KhuyenMai::getMaKM, Comparator.reverseOrder());
        Comparator<KhuyenMai> cmp = switch (kieu) {
            case "Thời gian: Trễ nhất (cũ nhất)" -> Comparator.comparing(
                    KhuyenMai::getNgayBatDau, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(KhuyenMai::getNgayKetThuc, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(KhuyenMai::getMaKM);
            case "Hạn kết thúc: Sớm nhất" -> Comparator.comparing(
                    KhuyenMai::getNgayKetThuc, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(KhuyenMai::getMaKM);
            case "Hạn kết thúc: Trễ nhất" -> Comparator.comparing(
                    KhuyenMai::getNgayKetThuc, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(KhuyenMai::getMaKM, Comparator.reverseOrder());
            case "Mức giảm: Cao → thấp" -> Comparator.comparingInt((KhuyenMai km) -> km.getLoaiGiam() == LoaiGiam.PHAN_TRAM ? 0 : 1)
                    .thenComparing(Comparator.comparingDouble(KhuyenMaiPanel::layGiaTriGiam).reversed())
                    .thenComparing(cmpMoiNhat);
            case "Mức giảm: Thấp → cao" -> Comparator.comparingInt((KhuyenMai km) -> km.getLoaiGiam() == LoaiGiam.PHAN_TRAM ? 0 : 1)
                    .thenComparingDouble(KhuyenMaiPanel::layGiaTriGiam)
                    .thenComparing(cmpMoiNhat);
            default -> cmpMoiNhat;
        };
        ds.sort(cmp);
    }

    private static double layGiaTriGiam(KhuyenMai km) {
        return km.getLoaiGiam() == LoaiGiam.PHAN_TRAM ? km.getPhanTramGiam() : km.getSoTienGiam();
    }

    private boolean khopBoLoc(KhuyenMai km, String trangThai, String tuKhoa,
                              String phamViLoc, String trangThaiLoc) {
        boolean khopMaCode = laQuanLy && km.getMaCode() != null
                && km.getMaCode().toLowerCase(Locale.ROOT).contains(tuKhoa);
        boolean khopTuKhoa = km.getMaKM().toLowerCase(Locale.ROOT).contains(tuKhoa)
                || km.getTenKM().toLowerCase(Locale.ROOT).contains(tuKhoa)
                || khopMaCode;
        if (!khopTuKhoa) return false;
        if ("Khuyến mãi chung".equals(phamViLoc) && km.isCanNhapMa()) return false;
        if ("Khuyến mãi riêng".equals(phamViLoc) && !km.isCanNhapMa()) return false;
        return "Tất cả trạng thái".equals(trangThaiLoc) || trangThai.equals(trangThaiLoc);
    }

    private void themDongKhuyenMai(KhuyenMai km, String trangThai) {
        String giaTri = (km.getLoaiGiam() == LoaiGiam.PHAN_TRAM)
                ? String.format(Locale.forLanguageTag("vi-VN"), "%,.1f%%", km.getPhanTramGiam())
                : UiTheme.dinhDangTien(km.getSoTienGiam());
        String phamViText = !km.isCanNhapMa()
                ? "Chung (tự động)"
                : (laQuanLy ? "Riêng: " + km.getMaCode() : "Riêng (cần mã KH)");
        mdlKhuyenMai.addRow(new Object[]{
                km.getMaKM(), km.getTenKM(), phamViText, km.tomTatDieuKien(), giaTri,
                km.getNgayBatDau().format(DINH_DANG_NGAY),
                km.getNgayKetThuc().format(DINH_DANG_NGAY), trangThai
        });
    }

    private KhuyenMai layDangChon() {
        int dong = tblKhuyenMai.getSelectedRow();
        if (dong < 0) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một chương trình khuyến mãi.");
            return null;
        }
        String maKM = mdlKhuyenMai.getValueAt(tblKhuyenMai.convertRowIndexToModel(dong), 0).toString();
        for (KhuyenMai km : dsKhuyenMai) {
            if (maKM.equals(km.getMaKM())) {
                return km;
            }
        }
        return null;
    }

    private void xemChiTietDangChon() {
        KhuyenMai km = layDangChon();
        if (km != null) {
            KhuyenMaiFormDialog.xemChiTiet(this, khuyenMaiBUS, km, laQuanLy);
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

    private static void canFullWidth(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
    }
}
