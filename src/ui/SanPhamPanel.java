package ui;

import bus.SanPhamBUS;
import bus.ThuongHieuBUS;
import entity.SanPham;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.TinhTrangSP;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;
import util.HoTroPhimTat;
import util.PhienDangNhap;
import util.QuanLyHoanTac;

/**
 * Giao dien quan ly san pham (UC002 - Studio Light Mode).
 * Quan ly danh muc thuong hieu duoc tach rieng tai ThuongHieuPanel.
 */
public class SanPhamPanel extends JPanel implements HoTroPhimTat {

    private final boolean laQuanLy;
    private boolean daCanhBaoTonTrongPhien = false;
    private final SanPhamBUS sanPhamBUS;
    private final ThuongHieuBUS thuongHieuBUS;

    private final List<SanPham> dsTatCa = new ArrayList<>();
    private final List<SanPham> dsDangHienThi = new ArrayList<>();
    private final List<ThuongHieu> dsThuongHieu = new ArrayList<>();

    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<Object> cmbDanhMuc = new JComboBox<>();
    private final JComboBox<Object> cmbTrangThai = new JComboBox<>();
    private final JComboBox<Object> cmbThuongHieu = new JComboBox<>();
    private final JComboBox<String> cmbSapXep = new JComboBox<>(SanPhamBUS.TUY_CHON_SAP_XEP);
    private final JCheckBox chkChiXemSapHet = new JCheckBox("Chỉ sắp hết hàng");

    private final JLabel lblThongBao = UiTheme.taoNhan("Sẵn sàng.", 12, Font.PLAIN, UiTheme.TEXT_MUTED);
    private final JLabel lblTong = new JLabel("0");
    private final JLabel lblCoTheBan = new JLabel("0");
    private final JLabel lblSapHet = new JLabel("0");
    private final JLabel lblNgungBan = new JLabel("0");

    private final JButton btnThem = UiTheme.taoNutChinh("+ Thêm sản phẩm");
    private final JButton btnSua = UiTheme.taoNutPhu("Sửa");
    private final JButton btnXoa = UiTheme.taoNutNguyHiem("Xóa");
    private final JButton btnDoiTrangThai = UiTheme.taoNutPhu("Ngừng / Mở bán");
    private final JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");
    private final JButton btnThuongHieu = UiTheme.taoNutPhu("Thương hiệu →");
    private final JButton btnExcelMenu = UiTheme.taoNutPhu("Nhập Excel");

    private final DefaultTableModel mdlSanPham = UiTheme.taoModelBang(
            "Mã SP", "Tên sản phẩm", "Danh mục", "Thương hiệu", "Giá niêm yết",
            "Tồn", "Lỗi", "Có thể bán", "Trạng thái");
    private final JTable tblSanPham = new JTable(mdlSanPham);

    public SanPhamPanel(boolean laQuanLy) {
        this.laQuanLy = laQuanLy;
        String maNV = PhienDangNhap.maNVAnToan();
        this.sanPhamBUS = new SanPhamBUS(maNV);
        this.thuongHieuBUS = new ThuongHieuBUS(maNV);

        setBackground(UiTheme.BG_APP);
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        taoGiaoDien();

        if (!laQuanLy) {
            btnThem.setVisible(false);
            btnSua.setVisible(false);
            btnXoa.setVisible(false);
            btnDoiTrangThai.setVisible(false);
            btnThuongHieu.setVisible(false);
            btnExcelMenu.setVisible(false);
        }
        taiDuLieu();
    }

    @Override public void phimThemMoi() { if (laQuanLy) moFormSanPham(null); }
    @Override public void phimTimKiem() { txtTimKiem.requestFocusInWindow(); txtTimKiem.selectAll(); }
    @Override public void phimLamMoi() { taiDuLieu(); }

    /** Hien thi popup canh bao san pham het hang / sap het hang (chi Quan ly, 1 lan moi phien). */
    public void hienThiCanhBaoTonKhoPopup() {
        if (!laQuanLy || daCanhBaoTonTrongPhien) {
            return;
        }
        List<SanPham> dsHetHang = new ArrayList<>();
        List<SanPham> dsSapHet = new ArrayList<>();
        for (SanPham sp : dsTatCa) {
            if (sp.getTinhTrang() == TinhTrangSP.NgungBan) {
                continue;
            }
            if (sp.getSoLuongCoTheBan() <= 0) {
                dsHetHang.add(sp);
            } else if (SanPhamBUS.sapHetHang(sp)) {
                dsSapHet.add(sp);
            }
        }
        if (dsHetHang.isEmpty() && dsSapHet.isEmpty()) {
            return;
        }
        daCanhBaoTonTrongPhien = true;
        StringBuilder sb = new StringBuilder();
        sb.append("Cảnh báo tồn kho hiện tại:\n");
        if (!dsHetHang.isEmpty()) {
            sb.append("• Đã hết hàng: ").append(dsHetHang.size()).append(" sản phẩm\n");
        }
        if (!dsSapHet.isEmpty()) {
            sb.append("• Sắp hết hàng: ").append(dsSapHet.size()).append(" sản phẩm\n");
        }
        sb.append("\nDanh sách cần nhập thêm:");
        int dem = 0;
        for (SanPham sp : dsHetHang) {
            if (dem >= 6) break;
            sb.append("\n  - [HẾT] ").append(sp.getMaSP()).append(" · ").append(sp.getTenSP())
                    .append(" (có thể bán: 0)");
            dem++;
        }
        for (SanPham sp : dsSapHet) {
            if (dem >= 8) break;
            sb.append("\n  - [SẮP HẾT] ").append(sp.getMaSP()).append(" · ").append(sp.getTenSP())
                    .append(" (còn: ").append(sp.getSoLuongCoTheBan())
                    .append(" / tối thiểu: ").append(SanPhamBUS.nguongCanhBao(sp)).append(")");
            dem++;
        }
        int tong = dsHetHang.size() + dsSapHet.size();
        if (tong > dem) {
            sb.append("\n  ... và ").append(tong - dem).append(" sản phẩm khác.");
        }
        UiTheme.hienThiCanhBao(this, sb.toString());
    }
    @Override public void phimXoa() { if (laQuanLy && laySanPhamDangChon() != null) xoaSanPham(); }

    @Override
    public void phimHoanTac() {
        if (!laQuanLy || !QuanLyHoanTac.getInstance().coTheHoanTac()) {
            return;
        }
        try {
            String moTa = QuanLyHoanTac.getInstance().hoanTac();
            if (moTa != null) {
                UiTheme.hienThiThongBao(this, "Đã hoàn tác: " + moTa);
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void taoGiaoDien() {
        add(taoPhanDauTrang(), BorderLayout.NORTH);

        UiTheme.RoundedPanel pnlGiua = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlGiua.setLayout(new BorderLayout(0, 12));
        pnlGiua.setBorder(new EmptyBorder(16, 16, 16, 16));
        pnlGiua.add(taoThanhLoc(), BorderLayout.NORTH);

        cauHinhBang();
        pnlGiua.add(UiTheme.bocScrollPane(tblSanPham), BorderLayout.CENTER);
        add(pnlGiua, BorderLayout.CENTER);

        JPanel pnlDuoi = new JPanel(new BorderLayout(12, 0));
        pnlDuoi.setOpaque(false);
        pnlDuoi.add(lblThongBao, BorderLayout.WEST);

        JPanel pnlNutDuoi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutDuoi.setOpaque(false);
        pnlNutDuoi.add(btnDoiTrangThai);
        pnlNutDuoi.add(btnSua);
        pnlNutDuoi.add(btnXoa);
        pnlDuoi.add(pnlNutDuoi, BorderLayout.EAST);
        add(pnlDuoi, BorderLayout.SOUTH);

        ganSuKien();
        capNhatTrangThaiNut();
    }

    private JPanel taoPhanDauTrang() {
        JPanel pnlDau = new JPanel(new BorderLayout(12, 8));
        pnlDau.setOpaque(false);
        JPanel pnlTieuDe = new JPanel(new GridLayout(2, 1, 0, 4));
        pnlTieuDe.setOpaque(false);
        pnlTieuDe.add(UiTheme.taoNhan("Quản lý sản phẩm", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlTieuDe.add(UiTheme.taoNhan("Quản lý danh mục điện máy, giá niêm yết (đã VAT) và tồn kho thực tế.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlDau.add(pnlTieuDe, BorderLayout.WEST);

        JPanel pnlNutTren = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutTren.setOpaque(false);
        btnThem.setToolTipText("Thêm sản phẩm mới (Ctrl + N)");
        btnLamMoi.setToolTipText("Làm mới dữ liệu (F5)");
        btnSua.setToolTipText("Sửa thông tin sản phẩm đang chọn (Hoàn tác bằng Ctrl + Z)");
        btnXoa.setToolTipText("Xóa sản phẩm đang chọn (Delete) · Hoàn tác bằng Ctrl + Z");
        btnDoiTrangThai.setToolTipText("Ngừng bán hoặc mở bán lại sản phẩm (Hoàn tác bằng Ctrl + Z)");
        btnThuongHieu.setToolTipText("Chuyển sang màn hình Thương hiệu để thêm / sửa thương hiệu");
        btnThuongHieu.addActionListener(e -> MainFrame.chuyenTrang(this, "Thương hiệu"));
        btnExcelMenu.setToolTipText("Nhập sản phẩm mới, cộng thêm tồn kho hoặc tải file Excel mẫu (.xlsx)");
        pnlNutTren.add(btnLamMoi);
        pnlNutTren.add(btnThuongHieu);
        pnlNutTren.add(btnExcelMenu);
        pnlNutTren.add(btnThem);
        pnlDau.add(pnlNutTren, BorderLayout.EAST);

        JPanel pnlThongKe = new JPanel(new GridLayout(1, 4, 14, 0));
        pnlThongKe.setOpaque(false);
        pnlThongKe.add(UiTheme.taoTheKpi("Tổng sản phẩm", lblTong, "Tất cả mặt hàng", UiTheme.ACCENT_BLUE));
        pnlThongKe.add(UiTheme.taoTheKpi("Tổng có thể bán", lblCoTheBan, "Tồn kho trừ hàng lỗi", UiTheme.BRAND_EMERALD));
        pnlThongKe.add(UiTheme.taoTheKpi("Cần nhập thêm", lblSapHet, "Sắp hết hoặc đã hết hàng", UiTheme.WARN_AMBER));
        pnlThongKe.add(UiTheme.taoTheKpi("Ngừng kinh doanh", lblNgungBan, "Không bán mới", UiTheme.DANGER_RED));

        JPanel pnlTren = new JPanel(new BorderLayout(0, 16));
        pnlTren.setOpaque(false);
        pnlTren.add(pnlDau, BorderLayout.NORTH);
        pnlTren.add(pnlThongKe, BorderLayout.CENTER);
        return pnlTren;
    }

    private JPanel taoThanhLoc() {
        JPanel pnlLoc = new JPanel(new BorderLayout(0, 8));
        pnlLoc.setOpaque(false);
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.putClientProperty("JTextField.placeholderText", "Tìm mã, tên hoặc model...");
        txtTimKiem.setToolTipText("Tìm mã, tên hoặc model (Ctrl + F)");
        UiTheme.dinhDangComboBox(cmbDanhMuc);
        UiTheme.dinhDangComboBox(cmbThuongHieu);
        UiTheme.dinhDangComboBox(cmbTrangThai);
        UiTheme.dinhDangComboBox(cmbSapXep);
        UiTheme.dinhDangCheckBox(chkChiXemSapHet);
        chkChiXemSapHet.setForeground(UiTheme.WARN_AMBER_TEXT);
        chkChiXemSapHet.setFont(UiTheme.font(12, Font.BOLD));
        chkChiXemSapHet.setToolTipText("Chỉ hiển thị sản phẩm có thể bán <= tồn tối thiểu.");

        cmbDanhMuc.addItem("Tất cả danh mục");
        for (DanhMucSP dm : DanhMucSP.values()) cmbDanhMuc.addItem(dm);
        cmbThuongHieu.addItem("Mọi thương hiệu");
        cmbTrangThai.addItem("Mọi trạng thái");
        for (TinhTrangSP tt : TinhTrangSP.values()) cmbTrangThai.addItem(tt);

        JPanel pnlHangTren = new JPanel(new BorderLayout(10, 0));
        pnlHangTren.setOpaque(false);
        pnlHangTren.add(txtTimKiem, BorderLayout.CENTER);
        pnlHangTren.add(chkChiXemSapHet, BorderLayout.EAST);

        JPanel pnlHangDuoi = new JPanel(new GridLayout(1, 4, 10, 0));
        pnlHangDuoi.setOpaque(false);
        pnlHangDuoi.add(cmbDanhMuc);
        pnlHangDuoi.add(cmbThuongHieu);
        pnlHangDuoi.add(cmbTrangThai);
        pnlHangDuoi.add(cmbSapXep);

        pnlLoc.add(pnlHangTren, BorderLayout.NORTH);
        pnlLoc.add(pnlHangDuoi, BorderLayout.SOUTH);
        return pnlLoc;
    }

    private void cauHinhBang() {
        UiTheme.dinhDangBang(tblSanPham);
        tblSanPham.setAutoCreateRowSorter(true);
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
                    int modelRow = table.convertRowIndexToModel(row);
                    SanPham spDong = (modelRow >= 0 && modelRow < dsDangHienThi.size())
                            ? dsDangHienThi.get(modelRow) : null;
                    if (column == 7 && spDong != null && spDong.getTinhTrang() != TinhTrangSP.NgungBan) {
                        if (spDong.getSoLuongCoTheBan() == 0) {
                            setForeground(UiTheme.DANGER_RED);
                            setFont(UiTheme.font(13, Font.BOLD));
                        } else if (SanPhamBUS.sapHetHang(spDong)) {
                            setForeground(UiTheme.WARN_AMBER_TEXT);
                            setFont(UiTheme.font(13, Font.BOLD));
                        }
                    } else if (column == 8 && value instanceof TinhTrangSP tt) {
                        setFont(UiTheme.font(13, Font.BOLD));
                        if (tt == TinhTrangSP.DangBan) {
                            setForeground(spDong != null && SanPhamBUS.sapHetHang(spDong)
                                    ? UiTheme.WARN_AMBER_TEXT : UiTheme.BRAND_EMERALD_DARK);
                        } else if (tt == TinhTrangSP.HetHang) {
                            setForeground(UiTheme.DANGER_RED);
                        } else {
                            setForeground(UiTheme.TEXT_MUTED);
                        }
                    }
                }
                return this;
            }
        };
        for (int col = 0; col < tblSanPham.getColumnCount(); col++) {
            tblSanPham.getColumnModel().getColumn(col).setCellRenderer(boVe);
        }
    }

    private void ganSuKien() {
        UiTheme.khiThayDoiText(txtTimKiem, this::apDungBoLoc);
        cmbDanhMuc.addActionListener(e -> apDungBoLoc());
        cmbThuongHieu.addActionListener(e -> apDungBoLoc());
        cmbTrangThai.addActionListener(e -> apDungBoLoc());
        cmbSapXep.addActionListener(e -> {
            if (tblSanPham.getRowSorter() != null) {
                tblSanPham.getRowSorter().setSortKeys(null);
            }
            apDungBoLoc();
        });
        chkChiXemSapHet.addActionListener(e -> apDungBoLoc());

        tblSanPham.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) capNhatTrangThaiNut();
        });
        tblSanPham.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    SanPham sp = laySanPhamDangChon();
                    if (sp != null) SanPhamFormDialog.moChiTiet(SanPhamPanel.this, sp);
                }
            }
        });

        btnLamMoi.addActionListener(e -> taiDuLieu());
        btnThem.addActionListener(e -> moFormSanPham(null));
        btnSua.addActionListener(e -> {
            SanPham sp = laySanPhamDangChon();
            if (sp != null) moFormSanPham(sp);
        });
        btnXoa.addActionListener(e -> xoaSanPham());
        btnDoiTrangThai.addActionListener(e -> doiTrangThaiSanPham());
        btnExcelMenu.addActionListener(e -> {
            if (duocPhepQuanLy()) moMenuExcel();
        });
    }

    private void moMenuExcel() {
        JPopupMenu popup = new JPopupMenu();
        popup.setBackground(UiTheme.BG_SURFACE);
        popup.setBorder(new LineBorder(UiTheme.BORDER_INPUT, 1, true));

        JMenuItem miNhapMoi = taoMucMenu("Nhập sản phẩm mới (.xlsx)");
        miNhapMoi.addActionListener(e -> SanPhamFormDialog.nhapExcel(this, sanPhamBUS, this::taiDuLieu));

        JMenuItem miCongTon = taoMucMenu("Cộng thêm tồn kho (.xlsx)");
        miCongTon.addActionListener(e -> SanPhamFormDialog.congTonExcel(this, sanPhamBUS, this::taiDuLieu));

        JMenu mnuTaiMau = new JMenu("Tải file Excel mẫu");
        dinhDangMucMenu(mnuTaiMau);
        JMenuItem miMauNhapMoi = taoMucMenu("Mẫu nhập sản phẩm mới (.xlsx)");
        miMauNhapMoi.addActionListener(e -> SanPhamFormDialog.taiMauExcel(this, sanPhamBUS));
        JMenuItem miMauCongTon = taoMucMenu("Mẫu cộng thêm tồn kho (.xlsx)");
        miMauCongTon.addActionListener(e -> SanPhamFormDialog.taiMauExcelCongTon(this, sanPhamBUS));
        mnuTaiMau.add(miMauNhapMoi);
        mnuTaiMau.add(miMauCongTon);

        popup.add(miNhapMoi);
        popup.add(miCongTon);
        popup.addSeparator();
        popup.add(mnuTaiMau);
        popup.show(btnExcelMenu, 0, btnExcelMenu.getHeight() + 4);
    }

    private static JMenuItem taoMucMenu(String tieuDe) {
        JMenuItem item = new JMenuItem(tieuDe);
        dinhDangMucMenu(item);
        return item;
    }

    private static void dinhDangMucMenu(JMenuItem item) {
        item.setFont(UiTheme.font(13, Font.PLAIN));
        item.setBackground(UiTheme.BG_SURFACE);
        item.setForeground(UiTheme.TEXT_PRIMARY);
        item.setBorder(new EmptyBorder(7, 14, 7, 14));
    }

    public void taiDuLieu() {
        try {
            dsTatCa.clear();
            dsTatCa.addAll(sanPhamBUS.layTatCa());
            dsThuongHieu.clear();
            dsThuongHieu.addAll(thuongHieuBUS.layTatCa());

            Object dangChonTH = cmbThuongHieu.getSelectedItem();
            String maChonTH = (dangChonTH instanceof ThuongHieu th) ? th.getMaThuongHieu() : null;
            cmbThuongHieu.removeAllItems();
            cmbThuongHieu.addItem("Mọi thương hiệu");
            for (ThuongHieu th : dsThuongHieu) {
                cmbThuongHieu.addItem(th);
                if (Objects.equals(th.getMaThuongHieu(), maChonTH)) cmbThuongHieu.setSelectedItem(th);
            }

            apDungBoLoc();
            int soSapHet = 0;
            int soHetHang = 0;
            for (SanPham sp : dsTatCa) {
                if (SanPhamBUS.sapHetHang(sp)) soSapHet++;
                if (sp.getTinhTrang() == TinhTrangSP.HetHang) soHetHang++;
            }
            lblThongBao.setText("Đã tải " + dsTatCa.size()
                    + " sản phẩm | Sắp hết: " + soSapHet + " | Hết hàng: " + soHetHang);
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
            lblThongBao.setText("Không tải được dữ liệu sản phẩm.");
        }
    }

    private void apDungBoLoc() {
        String tuKhoa = txtTimKiem.getText().trim().toLowerCase(Locale.ROOT);
        Object dmChon = cmbDanhMuc.getSelectedItem();
        Object ttChon = cmbTrangThai.getSelectedItem();
        Object thChon = cmbThuongHieu.getSelectedItem();

        dsDangHienThi.clear();
        mdlSanPham.setRowCount(0);

        for (SanPham sp : dsTatCa) {
            String chuoiTim = (sp.getMaSP() + " " + sp.getTenSP() + " " + sp.getModel()).toLowerCase(Locale.ROOT);
            if (!tuKhoa.isEmpty() && !chuoiTim.contains(tuKhoa)) continue;
            if (dmChon instanceof DanhMucSP && sp.getDanhMuc() != dmChon) continue;
            if (ttChon instanceof TinhTrangSP && sp.getTinhTrang() != ttChon) continue;
            if (thChon instanceof ThuongHieu th
                    && !th.getMaThuongHieu().equals(sp.getThuongHieu().getMaThuongHieu())) continue;
            if (chkChiXemSapHet.isSelected() && !SanPhamBUS.sapHetHang(sp)) continue;

            dsDangHienThi.add(sp);
        }
        SanPhamBUS.sapXepDanhSach(dsDangHienThi, String.valueOf(cmbSapXep.getSelectedItem()));
        for (SanPham sp : dsDangHienThi) {
            mdlSanPham.addRow(new Object[]{
                    sp.getMaSP(), sp.getTenSP(), sp.getDanhMuc(), sp.getThuongHieu().getTenThuongHieu(),
                    UiTheme.dinhDangTien(sp.getGiaNiemYet()), sp.getSoLuongTon(),
                    sp.getSoLuongLoi(), sp.getSoLuongCoTheBan(), sp.getTinhTrang()
            });
        }

        int tongCoTheBan = 0;
        int tongCanNhap = 0;
        int tongNgungBan = 0;
        for (SanPham sp : dsTatCa) {
            if (sp.getTinhTrang() == TinhTrangSP.DangBan) tongCoTheBan += sp.getSoLuongCoTheBan();
            if (sp.getTinhTrang() != TinhTrangSP.NgungBan
                    && (SanPhamBUS.sapHetHang(sp) || sp.getTinhTrang() == TinhTrangSP.HetHang)) {
                tongCanNhap++;
            }
            if (sp.getTinhTrang() == TinhTrangSP.NgungBan) tongNgungBan++;
        }
        lblTong.setText(String.valueOf(dsTatCa.size()));
        lblCoTheBan.setText(String.valueOf(tongCoTheBan));
        lblSapHet.setText(String.valueOf(tongCanNhap));
        lblNgungBan.setText(String.valueOf(tongNgungBan));
        capNhatTrangThaiNut();
    }

    private SanPham laySanPhamDangChon() {
        int dong = tblSanPham.getSelectedRow();
        if (dong < 0) return null;
        int chiSo = tblSanPham.convertRowIndexToModel(dong);
        return (chiSo >= 0 && chiSo < dsDangHienThi.size()) ? dsDangHienThi.get(chiSo) : null;
    }

    private void capNhatTrangThaiNut() {
        boolean duocSua = duocPhepQuanLy() && laySanPhamDangChon() != null;
        btnSua.setEnabled(duocSua);
        btnXoa.setEnabled(duocSua);
        btnDoiTrangThai.setEnabled(duocSua);
    }

    private boolean duocPhepQuanLy() {
        return laQuanLy && PhienDangNhap.maNVAnToan() != null;
    }

    private void moFormSanPham(SanPham spCu) {
        if (!duocPhepQuanLy()) return;
        SanPham banSaoTruocSua = (spCu != null) ? new SanPham(spCu) : null;
        SanPhamFormDialog.moForm(this, sanPhamBUS, spCu, dsThuongHieu, () -> {
            if (banSaoTruocSua != null) {
                QuanLyHoanTac.getInstance().ghiNhan(
                        "Sửa sản phẩm " + banSaoTruocSua.getMaSP() + " (" + banSaoTruocSua.getTenSP() + ")",
                        () -> {
                            sanPhamBUS.capNhatSanPham(new SanPham(banSaoTruocSua));
                            taiDuLieu();
                        });
            }
            taiDuLieu();
        });
    }

    private void xoaSanPham() {
        SanPham sp = laySanPhamDangChon();
        if (sp == null) return;
        int xacNhan = JOptionPane.showConfirmDialog(this,
                "Xóa sản phẩm " + sp.getMaSP() + "?\nSản phẩm đã phát sinh hóa đơn/đơn hàng sẽ không thể xóa.",
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (xacNhan != JOptionPane.YES_OPTION) return;
        SanPham banSaoDaXoa = new SanPham(sp);
        try {
            if (sanPhamBUS.xoaSanPham(sp.getMaSP())) {
                QuanLyHoanTac.getInstance().ghiNhan(
                        "Xóa sản phẩm " + banSaoDaXoa.getMaSP() + " (" + banSaoDaXoa.getTenSP() + ")",
                        () -> {
                            sanPhamBUS.themSanPham(new SanPham(banSaoDaXoa));
                            taiDuLieu();
                        });
                UiTheme.hienThiThongBao(this,
                        "Đã xóa sản phẩm " + banSaoDaXoa.getMaSP() + " (Nhấn Ctrl + Z để hoàn tác).");
                taiDuLieu();
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void doiTrangThaiSanPham() {
        SanPham sp = laySanPhamDangChon();
        if (sp == null) return;
        TinhTrangSP trangThaiMoi = (sp.getTinhTrang() == TinhTrangSP.NgungBan)
                ? TinhTrangSP.DangBan : TinhTrangSP.NgungBan;
        int xacNhan = JOptionPane.showConfirmDialog(this,
                "Đổi trạng thái " + sp.getMaSP() + " thành " + trangThaiMoi + "?",
                "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (xacNhan != JOptionPane.YES_OPTION) return;
        SanPham banSaoTruocDoi = new SanPham(sp);
        try {
            if (sanPhamBUS.doiTinhTrang(sp.getMaSP(), trangThaiMoi)) {
                QuanLyHoanTac.getInstance().ghiNhan(
                        "Đổi trạng thái " + banSaoTruocDoi.getMaSP() + " (" + banSaoTruocDoi.getTinhTrang() + " → " + trangThaiMoi + ")",
                        () -> {
                            sanPhamBUS.capNhatSanPham(new SanPham(banSaoTruocDoi));
                            taiDuLieu();
                        });
                UiTheme.hienThiThongBao(this,
                        "Đã cập nhật trạng thái sản phẩm (Nhấn Ctrl + Z để hoàn tác).");
                taiDuLieu();
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    /** Đặt lại toàn bộ bộ lọc về mặc định (hiện tất cả sản phẩm). */
    public void datLaiBoLocMacDinh() {
        txtTimKiem.setText("");
        cmbDanhMuc.setSelectedIndex(0);
        cmbThuongHieu.setSelectedIndex(0);
        cmbTrangThai.setSelectedIndex(0);
        chkChiXemSapHet.setSelected(false);
        apDungBoLoc();
    }

    /** Lọc nhanh chỉ hiển thị sản phẩm đã hết hàng. */
    public void locChiHetHang() {
        txtTimKiem.setText("");
        cmbDanhMuc.setSelectedIndex(0);
        cmbThuongHieu.setSelectedIndex(0);
        chkChiXemSapHet.setSelected(false);
        cmbTrangThai.setSelectedItem(TinhTrangSP.HetHang);
        apDungBoLoc();
    }

    /** Lọc nhanh chỉ hiển thị sản phẩm sắp hết hàng. */
    public void locChiSapHetHang() {
        txtTimKiem.setText("");
        cmbDanhMuc.setSelectedIndex(0);
        cmbThuongHieu.setSelectedIndex(0);
        cmbTrangThai.setSelectedIndex(0);
        chkChiXemSapHet.setSelected(true);
        apDungBoLoc();
    }
}