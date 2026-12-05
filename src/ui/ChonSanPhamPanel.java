package ui;

import bus.BanHangBUS;
import dto.BaoGiaDTO;
import dto.GioHangDTO;
import dto.KetQuaQuetDTO;
import entity.SanPham;
import enums.CheDoQuet;
import enums.DanhMucSP;
import enums.TinhTrangSP;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;

/**
 * Màn hình 1 của quy trình Bán hàng: Quét Mã sản phẩm & Serial/IMEI (bằng điện thoại Barcode to PC
 * hoặc máy quét USB/Bluetooth, hoặc nhập tay), chọn sản phẩm và chỉnh số lượng trực tiếp trên giỏ hàng.
 */
public class ChonSanPhamPanel extends JPanel {

    private final GioHangDTO gioHang;
    private final List<SanPham> dsTatCaSanPham;
    private final Runnable khiTiepTuc;
    private final List<SanPham> dsSanPhamHienThi = new ArrayList<>();

    private final JComboBox<CheDoQuet> cmbCheDoQuet = new JComboBox<>(CheDoQuet.values());
    private final JTextField txtQuetMa = new JTextField();
    private final JLabel lblTrangThaiQuet = UiTheme.taoNhan(
            "Sẵn sàng quét (chuyển UniKey về E) — quét QR/Barcode Mã SP hoặc Serial/IMEI (+ Enter/Tab).",
            12, Font.PLAIN, UiTheme.TEXT_MUTED);
    private final JComboBox<Object> cmbDanhMuc = new JComboBox<>();
    private final JComboBox<String> cmbTinhTrang = new JComboBox<>(
            new String[]{"Tất cả tình trạng", "Đang bán", "Hết hàng"});
    private final DefaultTableModel mdlSanPham = UiTheme.taoModelBang(
            "Mã SP", "Tên sản phẩm", "Danh mục", "Giá niêm yết", "Có thể bán", "Trạng thái");
    private final JTable tblSanPham = new JTable(mdlSanPham);

    private final DefaultTableModel mdlGioHang = new DefaultTableModel(
            new String[]{"Mã SP", "Tên sản phẩm", "SL", "Serial / IMEI", "Đơn giá", "Giảm giá", "Thành tiền"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 2; // Chỉ cho nhập trực tiếp cột SL
        }
    };
    private final JTable tblGioHang = new JTable(mdlGioHang);
    private final JLabel lblTongTamTinh = UiTheme.taoNhan("0 đ", 18, Font.BOLD, UiTheme.ACCENT_BLUE);
    private final JButton btnTiepTuc = UiTheme.taoNutChinh("Tiếp tục →");

    private boolean dangCapNhatBang;
    private String maSPGanNhat;

    public ChonSanPhamPanel(GioHangDTO gioHang, List<SanPham> dsTatCaSanPham, Runnable khiTiepTuc) {
        this.gioHang = gioHang;
        this.dsTatCaSanPham = dsTatCaSanPham;
        this.khiTiepTuc = khiTiepTuc;

        setLayout(new BorderLayout(0, 10));
        setBackground(UiTheme.BG_APP);

        cmbDanhMuc.addItem("Tất cả danh mục");
        for (DanhMucSP dm : DanhMucSP.values()) {
            cmbDanhMuc.addItem(dm);
        }
        taoGiaoDien();
        ganSuKienBangGioHang();
    }

    private void taoGiaoDien() {
        JSplitPane spl = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, taoPanelTrai(), taoPanelPhai());
        spl.setResizeWeight(0.50);
        spl.setDividerSize(10);
        spl.setBorder(null);
        spl.setBackground(UiTheme.BG_APP);
        add(spl, BorderLayout.CENTER);
    }

    private JPanel taoPanelTrai() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnl.setLayout(new BorderLayout(0, 10));
        pnl.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel pnlLoc = new JPanel(new BorderLayout(0, 8));
        pnlLoc.setOpaque(false);

        JPanel pnlTieuDeQuet = new JPanel(new BorderLayout(8, 0));
        pnlTieuDeQuet.setOpaque(false);
        pnlTieuDeQuet.add(UiTheme.taoNhan("Quét Mã SP / Serial-IMEI (Enter) hoặc tìm sản phẩm",
                14, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.WEST);
        JButton btnHuongDanQuet = UiTheme.taoNutPhu("Kết nối ĐT quét mã");
        btnHuongDanQuet.setToolTipText("Hướng dẫn dùng điện thoại iOS / Android (Barcode to PC) làm máy quét");
        btnHuongDanQuet.addActionListener(e -> {
            HuongDanQuetMaDialog.hienThi(this);
            duaConTroVeOQuetMa();
        });
        pnlTieuDeQuet.add(btnHuongDanQuet, BorderLayout.EAST);
        pnlLoc.add(pnlTieuDeQuet, BorderLayout.NORTH);

        UiTheme.dinhDangComboBox(cmbCheDoQuet);
        cmbCheDoQuet.setPreferredSize(new Dimension(190, 36));
        cmbCheDoQuet.setToolTipText("Chọn chế độ quét: Tự động nhận cả Mã SP & Serial, Chỉ Mã SP hoặc Chỉ Serial");
        cmbCheDoQuet.addActionListener(e -> duaConTroVeOQuetMa());

        UiTheme.dinhDangInput(txtQuetMa);
        txtQuetMa.setFocusTraversalKeysEnabled(false);
        txtQuetMa.setToolTipText("Quét QR/Barcode bằng ĐT (Barcode to PC) hoặc máy quét USB rồi nhấn Enter/Tab (Ctrl + F)");
        UiTheme.khiThayDoiText(txtQuetMa, this::locSanPham);
        txtQuetMa.addActionListener(e -> xuLyQuetMaVach());
        txtQuetMa.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_TAB) {
                    e.consume();
                    xuLyQuetMaVach();
                }
            }
        });

        JPanel pnlOQuet = new JPanel(new BorderLayout(8, 0));
        pnlOQuet.setOpaque(false);
        pnlOQuet.add(cmbCheDoQuet, BorderLayout.WEST);
        pnlOQuet.add(txtQuetMa, BorderLayout.CENTER);

        JPanel pnlGiuaLoc = new JPanel(new BorderLayout(0, 6));
        pnlGiuaLoc.setOpaque(false);
        pnlGiuaLoc.add(pnlOQuet, BorderLayout.NORTH);
        pnlGiuaLoc.add(lblTrangThaiQuet, BorderLayout.CENTER);
        pnlLoc.add(pnlGiuaLoc, BorderLayout.CENTER);

        JPanel pnlCombo = new JPanel(new GridLayout(1, 2, 8, 0));
        pnlCombo.setOpaque(false);
        UiTheme.dinhDangComboBox(cmbDanhMuc);
        UiTheme.dinhDangComboBox(cmbTinhTrang);
        cmbDanhMuc.addActionListener(e -> locSanPham());
        cmbTinhTrang.addActionListener(e -> locSanPham());
        pnlCombo.add(cmbDanhMuc);
        pnlCombo.add(cmbTinhTrang);
        pnlLoc.add(pnlCombo, BorderLayout.SOUTH);
        pnl.add(pnlLoc, BorderLayout.NORTH);

        cauHinhBangSanPham();
        pnl.add(UiTheme.bocScrollPane(tblSanPham), BorderLayout.CENTER);

        JButton btnThem = UiTheme.taoNutChinh("+ Thêm vào giỏ hàng");
        btnThem.addActionListener(e -> themSanPhamDangChonVaoGio());
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnThem);
        pnl.add(pnlNut, BorderLayout.SOUTH);
        return pnl;
    }

    private void cauHinhBangSanPham() {
        UiTheme.dinhDangBang(tblSanPham);
        tblSanPham.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] doRong = {82, 210, 122, 125, 80, 96};
        DefaultTableCellRenderer boVe = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                if (isSelected) {
                    setBackground(UiTheme.BG_ROW_SELECTED);
                    setForeground(UiTheme.TEXT_ROW_SELECTED);
                } else {
                    setBackground(row % 2 == 0 ? UiTheme.BG_SURFACE : UiTheme.BG_ROW_ALT);
                    setForeground(column == 5
                            ? ("Đang bán".equals(value) ? UiTheme.BRAND_EMERALD_DARK : UiTheme.WARN_AMBER_TEXT)
                            : UiTheme.TEXT_PRIMARY);
                }
                return this;
            }
        };
        for (int i = 0; i < doRong.length; i++) {
            tblSanPham.getColumnModel().getColumn(i).setPreferredWidth(doRong[i]);
            tblSanPham.getColumnModel().getColumn(i).setCellRenderer(boVe);
        }
        tblSanPham.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    themSanPhamDangChonVaoGio();
                }
            }
        });
    }

    private JPanel taoPanelPhai() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnl.setLayout(new BorderLayout(0, 10));
        pnl.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel pnlTieuDe = new JPanel(new BorderLayout());
        pnlTieuDe.setOpaque(false);
        pnlTieuDe.add(UiTheme.taoNhan("Giỏ hàng hiện tại (nhấp cột SL sửa SL · nhấp đúp quét/sửa Serial)",
                14, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.WEST);
        pnl.add(pnlTieuDe, BorderLayout.NORTH);

        cauHinhBangGioHang();
        pnl.add(UiTheme.bocScrollPane(tblGioHang), BorderLayout.CENTER);

        JPanel pnlDuoi = new JPanel(new BorderLayout(0, 10));
        pnlDuoi.setOpaque(false);

        JPanel pnlNutGio = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutGio.setOpaque(false);
        JButton btnSerial = UiTheme.taoNutXanhLa("Quét / Nhập Serial");
        JButton btnXoaMon = UiTheme.taoNutNguyHiem("Xóa món");
        btnSerial.addActionListener(e -> nhapSerialDangChon());
        btnXoaMon.addActionListener(e -> xoaMonDangChon());
        pnlNutGio.add(btnSerial);
        pnlNutGio.add(btnXoaMon);
        pnlDuoi.add(pnlNutGio, BorderLayout.NORTH);

        UiTheme.RoundedPanel pnlChan = new UiTheme.RoundedPanel(UiTheme.BG_ROW_ALT, UiTheme.BORDER, 10);
        pnlChan.setLayout(new BorderLayout(12, 0));
        pnlChan.setBorder(new EmptyBorder(10, 14, 10, 14));
        JPanel pnlTong = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pnlTong.setOpaque(false);
        pnlTong.add(UiTheme.taoNhan("Tạm tính:", 14, Font.BOLD, UiTheme.TEXT_MUTED));
        pnlTong.add(lblTongTamTinh);
        pnlChan.add(pnlTong, BorderLayout.WEST);

        btnTiepTuc.setPreferredSize(new Dimension(140, 38));
        btnTiepTuc.setEnabled(false);
        btnTiepTuc.addActionListener(e -> {
            ketThucSuaO();
            if (!gioHang.isRong() && khiTiepTuc != null) {
                khiTiepTuc.run();
            }
        });
        pnlChan.add(btnTiepTuc, BorderLayout.EAST);
        pnlDuoi.add(pnlChan, BorderLayout.SOUTH);

        pnl.add(pnlDuoi, BorderLayout.SOUTH);
        return pnl;
    }

    private void cauHinhBangGioHang() {
        UiTheme.dinhDangBang(tblGioHang);
        tblGioHang.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tblGioHang.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] doRong = {76, 185, 56, 140, 115, 105, 120};
        for (int i = 0; i < doRong.length; i++) {
            tblGioHang.getColumnModel().getColumn(i).setPreferredWidth(doRong[i]);
        }
        tblGioHang.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !dangCapNhatBang) {
                String chon = maSPDangChonTrongGio();
                if (chon != null) {
                    maSPGanNhat = chon;
                }
            }
        });
        tblGioHang.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblGioHang.getSelectedColumn() != 2) {
                    nhapSerialDangChon();
                }
            }
        });
    }

    private void ganSuKienBangGioHang() {
        mdlGioHang.addTableModelListener(e -> {
            if (dangCapNhatBang || e.getType() != TableModelEvent.UPDATE || e.getColumn() != 2) {
                return;
            }
            int row = e.getFirstRow();
            if (row < 0 || row >= mdlGioHang.getRowCount()) {
                return;
            }
            String maSP = String.valueOf(mdlGioHang.getValueAt(row, 0));
            String giaTriNhap = String.valueOf(mdlGioHang.getValueAt(row, 2));
            try {
                int slMoi = BanHangBUS.kiemTraSoLuongNhap(timSanPhamTheoMa(maSP), giaTriNhap);
                gioHang.datSoLuong(maSP, slMoi);
                BanHangBUS.dongBoSerialTheoSoLuong(gioHang, maSP, slMoi);
                maSPGanNhat = maSP;
            } catch (IllegalArgumentException ex) {
                UiTheme.hienThiCanhBao(this, ex.getMessage());
            }
            SwingUtilities.invokeLater(this::capNhatBangGioHang);
        });
    }

    /** Làm mới danh sách sản phẩm, bảng giỏ hàng và giữ focus ô quét mã. */
    public void taiLaiHienThi() {
        locSanPham();
        capNhatBangGioHang();
        duaConTroVeOQuetMa();
    }

    public void duaConTroVeOQuetMa() {
        SwingUtilities.invokeLater(() -> {
            txtQuetMa.requestFocusInWindow();
            txtQuetMa.selectAll();
        });
    }

    public void themSanPhamDangChonVaoGio() {
        int dong = tblSanPham.getSelectedRow();
        if (dong < 0 || dong >= dsSanPhamHienThi.size()) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một sản phẩm bên trái để thêm vào giỏ.");
            return;
        }
        themMotSanPham(dsSanPhamHienThi.get(dong));
    }

    public void xoaMonDangChon() {
        ketThucSuaO();
        int dong = tblGioHang.getSelectedRow();
        if (dong < 0) {
            return;
        }
        String maSP = String.valueOf(mdlGioHang.getValueAt(dong, 0));
        gioHang.xoaMon(maSP);
        if (maSP.equalsIgnoreCase(maSPGanNhat)) {
            maSPGanNhat = null;
        }
        capNhatBangGioHang();
        duaConTroVeOQuetMa();
    }

    private void locSanPham() {
        String tuKhoa = txtQuetMa.getText().trim().toLowerCase();
        Object dmChon = cmbDanhMuc.getSelectedItem();
        String ttChon = String.valueOf(cmbTinhTrang.getSelectedItem());
        mdlSanPham.setRowCount(0);
        dsSanPhamHienThi.clear();
        for (SanPham sp : dsTatCaSanPham) {
            if (sp.getTinhTrang() == TinhTrangSP.NgungBan) {
                continue;
            }
            boolean khopTK = tuKhoa.isEmpty() || sp.getMaSP().toLowerCase().contains(tuKhoa)
                    || sp.getTenSP().toLowerCase().contains(tuKhoa)
                    || (sp.getModel() != null && sp.getModel().toLowerCase().contains(tuKhoa));
            boolean khopDM = !(dmChon instanceof DanhMucSP) || sp.getDanhMuc() == dmChon;
            boolean khopTT = "Tất cả tình trạng".equals(ttChon)
                    || ("Đang bán".equals(ttChon) && sp.getTinhTrang() == TinhTrangSP.DangBan)
                    || ("Hết hàng".equals(ttChon) && sp.getTinhTrang() == TinhTrangSP.HetHang);
            if (khopTK && khopDM && khopTT) {
                dsSanPhamHienThi.add(sp);
                mdlSanPham.addRow(new Object[]{
                    sp.getMaSP(), sp.getTenSP(), sp.getDanhMuc().getTenHienThi(),
                    UiTheme.dinhDangTien(sp.getGiaNiemYet()), sp.getSoLuongCoTheBan(),
                    sp.getTinhTrang().getTenHienThi()
                });
            }
        }
    }

    private void xuLyQuetMaVach() {
        String maQuet = txtQuetMa.getText().trim();
        if (maQuet.isEmpty()) {
            return;
        }
        CheDoQuet cheDo = (CheDoQuet) cmbCheDoQuet.getSelectedItem();
        try {
            KetQuaQuetDTO kq = BanHangBUS.xuLyMaQuet(
                    dsTatCaSanPham, gioHang, maQuet, cheDo, maSPDangChonTrongGio(), maSPGanNhat);
            if (kq.isThanhCong()) {
                maSPGanNhat = kq.getMaSP();
                capNhatBangGioHang();
                chonDongGioHang(kq.getMaSP());
                txtQuetMa.setText("");
                capNhatTrangThaiQuet(kq.getThongDiep(), true);
                Toolkit.getDefaultToolkit().beep();
                duaConTroVeOQuetMa();
                return;
            }
            if (cheDo != CheDoQuet.CHI_SERIAL && dsSanPhamHienThi.size() == 1
                    && themMotSanPham(dsSanPhamHienThi.get(0))) {
                txtQuetMa.setText("");
                duaConTroVeOQuetMa();
                return;
            }
            capNhatTrangThaiQuet(kq.getThongDiep(), false);
            UiTheme.hienThiCanhBao(this, kq.getThongDiep());
        } catch (IllegalArgumentException ex) {
            capNhatTrangThaiQuet(ex.getMessage(), false);
            UiTheme.hienThiCanhBao(this, ex.getMessage());
        }
        duaConTroVeOQuetMa();
    }

    private void capNhatTrangThaiQuet(String thongDiep, boolean thanhCong) {
        lblTrangThaiQuet.setText((thanhCong ? "✓ " : "⚠ ") + thongDiep);
        lblTrangThaiQuet.setForeground(thanhCong ? UiTheme.BRAND_EMERALD_DARK : UiTheme.WARN_AMBER_TEXT);
    }

    private boolean themMotSanPham(SanPham sp) {
        int slMoi = gioHang.laySoLuong(sp.getMaSP()) + 1;
        try {
            BanHangBUS.kiemTraSoLuongHopLe(sp, slMoi);
            gioHang.datSoLuong(sp.getMaSP(), slMoi);
            maSPGanNhat = sp.getMaSP();
            capNhatBangGioHang();
            chonDongGioHang(sp.getMaSP());
            capNhatTrangThaiQuet("Đã thêm " + sp.getMaSP() + " · " + sp.getTenSP() + " (SL: " + slMoi + ").", true);
            return true;
        } catch (IllegalArgumentException ex) {
            UiTheme.hienThiCanhBao(this, sp.getTenSP() + ": " + ex.getMessage());
            return false;
        }
    }

    private void nhapSerialDangChon() {
        ketThucSuaO();
        int dong = tblGioHang.getSelectedRow();
        if (dong < 0) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một dòng trong giỏ hàng để quét hoặc nhập Serial/IMEI.");
            return;
        }
        String maSP = String.valueOf(mdlGioHang.getValueAt(dong, 0));
        String tenSP = String.valueOf(mdlGioHang.getValueAt(dong, 1));
        SanPham sp = timSanPhamTheoMa(maSP);
        if (sp == null) {
            return;
        }
        int soLuongMua = gioHang.laySoLuong(maSP);

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Quét / Nhập Serial - IMEI · " + maSP, Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(520, 260);
        dlg.setResizable(false);
        dlg.setLocationRelativeTo(this);

        JPanel pnl = new JPanel(new BorderLayout(0, 12));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel pnlTren = UiTheme.taoBoxDoc();
        pnlTren.add(UiTheme.taoNhanTrai(tenSP + " (" + maSP + " · SL mua: " + soLuongMua + ")",
                14, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlTren.add(Box.createVerticalStrut(4));
        pnlTren.add(UiTheme.taoNhanTrai(
                "Bắn trực tiếp mã Serial/IMEI bằng điện thoại (Barcode to PC) vào ô dưới rồi nhấn Enter:",
                12, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnl.add(pnlTren, BorderLayout.NORTH);

        JTextField txtQuetNhanh = new JTextField();
        UiTheme.dinhDangInput(txtQuetNhanh);
        txtQuetNhanh.setToolTipText("Quét 1 mã Serial/IMEI + Enter để gán nhanh vào sản phẩm này");

        JTextField txtDanhSachSerial = new JTextField(gioHang.laySerial(maSP));
        UiTheme.dinhDangInput(txtDanhSachSerial);
        JLabel lblDem = UiTheme.taoNhanTrai(
                "Danh sách Serial/IMEI đã ghi nhận (" + BanHangBUS.demSoSerial(gioHang.laySerial(maSP))
                + "/" + soLuongMua + "):", 12, Font.BOLD, UiTheme.ACCENT_BLUE);

        Runnable quetThemSerial = () -> {
            String ma = txtQuetNhanh.getText().trim();
            if (ma.isEmpty()) {
                return;
            }
            try {
                String tb = BanHangBUS.ganSerialVaoGio(gioHang, sp, ma);
                String dsMoi = gioHang.laySerial(maSP);
                txtDanhSachSerial.setText(dsMoi);
                lblDem.setText("Danh sách Serial/IMEI đã ghi nhận (" + BanHangBUS.demSoSerial(dsMoi)
                        + "/" + soLuongMua + "):");
                txtQuetNhanh.setText("");
                capNhatBangGioHang();
                chonDongGioHang(maSP);
                capNhatTrangThaiQuet(tb, true);
                Toolkit.getDefaultToolkit().beep();
                if (BanHangBUS.demSoSerial(dsMoi) >= soLuongMua) {
                    dlg.dispose();
                } else {
                    txtQuetNhanh.requestFocusInWindow();
                }
            } catch (IllegalArgumentException ex) {
                UiTheme.hienThiCanhBao(dlg, ex.getMessage());
                txtQuetNhanh.selectAll();
                txtQuetNhanh.requestFocusInWindow();
            }
        };
        txtQuetNhanh.addActionListener(e -> quetThemSerial.run());

        JPanel pnlGiua = UiTheme.taoBoxDoc();
        pnlGiua.add(UiTheme.taoNhanTrai("Quét nhanh từng mã Serial/IMEI (+ Enter):", 12, Font.BOLD, UiTheme.BRAND_EMERALD_DARK));
        pnlGiua.add(Box.createVerticalStrut(4));
        pnlGiua.add(txtQuetNhanh);
        pnlGiua.add(Box.createVerticalStrut(10));
        pnlGiua.add(lblDem);
        pnlGiua.add(Box.createVerticalStrut(4));
        pnlGiua.add(txtDanhSachSerial);
        pnl.add(pnlGiua, BorderLayout.CENTER);

        Runnable luuThuCong = () -> {
            try {
                BanHangBUS.capNhatSerialThuCong(gioHang, maSP, txtDanhSachSerial.getText());
                maSPGanNhat = maSP;
                capNhatBangGioHang();
                chonDongGioHang(maSP);
                dlg.dispose();
            } catch (IllegalArgumentException ex) {
                UiTheme.hienThiCanhBao(dlg, ex.getMessage());
            }
        };
        txtDanhSachSerial.addActionListener(e -> luuThuCong.run());

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnHuy = UiTheme.taoNutPhu("Đóng");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu Serial/IMEI");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> luuThuCong.run());
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnl.add(pnlNut, BorderLayout.SOUTH);

        dlg.setContentPane(pnl);
        SwingUtilities.invokeLater(txtQuetNhanh::requestFocusInWindow);
        dlg.setVisible(true);
        duaConTroVeOQuetMa();
    }

    private void capNhatBangGioHang() {
        dangCapNhatBang = true;
        try {
            mdlGioHang.setRowCount(0);
            if (gioHang.isRong()) {
                lblTongTamTinh.setText("0 đ");
                btnTiepTuc.setEnabled(false);
                return;
            }
            BaoGiaDTO bg = BanHangBUS.tinhGia(dsTatCaSanPham, gioHang.getSoLuongMap(),
                    gioHang.getKhachHang(), "", false, LocalDateTime.now());
            for (BaoGiaDTO.DongBaoGia d : bg.getDanhSachDong()) {
                BigDecimal tongGiam = d.getGiamKhuyenMai().add(d.getGiamDiem());
                mdlGioHang.addRow(new Object[]{
                    d.getMaSP(), d.getTenSP(), d.getSoLuong(), gioHang.laySerial(d.getMaSP()),
                    UiTheme.dinhDangTien(d.getDonGia()), UiTheme.dinhDangTien(tongGiam),
                    UiTheme.dinhDangTien(d.getTienThucTra())
                });
            }
            lblTongTamTinh.setText(UiTheme.dinhDangTien(bg.getTienCanThanhToan()));
            btnTiepTuc.setEnabled(true);
        } catch (Exception ex) {
            UiTheme.hienThiCanhBao(this, ex.getMessage());
        } finally {
            dangCapNhatBang = false;
        }
    }

    private String maSPDangChonTrongGio() {
        int dong = tblGioHang.getSelectedRow();
        return (dong < 0 || dong >= mdlGioHang.getRowCount()) ? null : String.valueOf(mdlGioHang.getValueAt(dong, 0));
    }

    private void chonDongGioHang(String maSP) {
        if (maSP == null) {
            return;
        }
        for (int i = 0; i < mdlGioHang.getRowCount(); i++) {
            if (maSP.equalsIgnoreCase(String.valueOf(mdlGioHang.getValueAt(i, 0)))) {
                tblGioHang.setRowSelectionInterval(i, i);
                return;
            }
        }
    }

    private SanPham timSanPhamTheoMa(String maSP) {
        for (SanPham sp : dsTatCaSanPham) {
            if (sp.getMaSP().equalsIgnoreCase(maSP)) {
                return sp;
            }
        }
        return null;
    }

    private void ketThucSuaO() {
        if (tblGioHang.isEditing() && tblGioHang.getCellEditor() != null) {
            tblGioHang.getCellEditor().stopCellEditing();
        }
    }
}
