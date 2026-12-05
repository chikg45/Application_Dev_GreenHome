package ui;

import bus.BanHangBUS;
import dto.BaoGiaDTO;
import dto.DongBaoGiaDTO;
import dto.GioHang;
import entity.SanPham;
import enums.DanhMucSP;
import enums.TinhTrangSP;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
 * Màn hình 1 của quy trình Bán hàng: Quét mã vạch, chọn sản phẩm và nhập SL trực tiếp trên giỏ hàng.
 */
public class PnlChonSanPham extends JPanel {

    private final GioHang gioHang;
    private final List<SanPham> dsTatCaSanPham;
    private final Runnable khiTiepTuc;
    private final List<SanPham> dsSanPhamHienThi = new ArrayList<>();
    private final Map<String, String> banDoTemPhien = new HashMap<>();

    private final JTextField txtQuetMa = new JTextField();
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

    public PnlChonSanPham(GioHang gioHang, List<SanPham> dsTatCaSanPham, Runnable khiTiepTuc) {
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

        JPanel pnlLoc = new JPanel(new BorderLayout(8, 8));
        pnlLoc.setOpaque(false);
        pnlLoc.add(UiTheme.taoNhan("Quét mã vạch (Enter thêm ngay) hoặc tìm sản phẩm",
                14, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.NORTH);
        UiTheme.dinhDangInput(txtQuetMa);
        txtQuetMa.setToolTipText("Quét mã SP / Model + Enter để thêm ngay vào giỏ, hoặc gõ tên để lọc (Ctrl + F)");
        UiTheme.khiThayDoiText(txtQuetMa, this::locSanPham);
        txtQuetMa.addActionListener(e -> xuLyQuetMaVach());

        JPanel pnlOQuet = new JPanel(new BorderLayout(8, 0));
        pnlOQuet.setOpaque(false);
        pnlOQuet.add(txtQuetMa, BorderLayout.CENTER);
        JButton btnQuetDienThoai = UiTheme.taoNutXanhLa("Quét ĐT / Camera");
        btnQuetDienThoai.setToolTipText("Quét mã vạch / mã QR bằng điện thoại qua Wi-Fi hoặc Webcam máy tính");
        btnQuetDienThoai.addActionListener(e -> moQuetBangDienThoai());
        pnlOQuet.add(btnQuetDienThoai, BorderLayout.EAST);
        pnlLoc.add(pnlOQuet, BorderLayout.CENTER);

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
        pnlTieuDe.add(UiTheme.taoNhan("Giỏ hàng hiện tại (nhấp trực tiếp cột SL để sửa số lượng)",
                14, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.WEST);
        pnl.add(pnlTieuDe, BorderLayout.NORTH);

        cauHinhBangGioHang();
        pnl.add(UiTheme.bocScrollPane(tblGioHang), BorderLayout.CENTER);

        JPanel pnlDuoi = new JPanel(new BorderLayout(0, 10));
        pnlDuoi.setOpaque(false);

        JPanel pnlNutGio = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutGio.setOpaque(false);
        JButton btnSerial = UiTheme.taoNutPhu("Serial / IMEI");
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
        // Ghi nhận ngay số lượng vừa gõ khi người dùng bấm ra ngoài ô
        tblGioHang.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tblGioHang.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] doRong = {76, 185, 56, 118, 115, 105, 120};
        for (int i = 0; i < doRong.length; i++) {
            tblGioHang.getColumnModel().getColumn(i).setPreferredWidth(doRong[i]);
        }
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
            SanPham sp = timSanPhamTheoMa(maSP);
            try {
                int slMoi = BanHangBUS.kiemTraSoLuongNhap(sp, giaTriNhap);
                gioHang.datSoLuong(maSP, slMoi);
            } catch (IllegalArgumentException ex) {
                UiTheme.hienThiCanhBao(this, ex.getMessage());
            }
            // Vẽ lại bảng để cập nhật tiền mới hoặc hoàn về số lượng cũ nếu sai
            SwingUtilities.invokeLater(this::capNhatBangGioHang);
        });
    }

    /** Làm mới danh sách sản phẩm, bảng giỏ hàng và giữ focus ô quét mã vạch. */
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
        SanPham spKhop = BanHangBUS.timSanPhamTheoMaQuet(dsTatCaSanPham, maQuet, banDoTemPhien);
        if (spKhop == null && dsSanPhamHienThi.size() == 1) {
            spKhop = dsSanPhamHienThi.get(0);
        }
        if (spKhop == null || spKhop.getTinhTrang() == TinhTrangSP.NgungBan) {
            UiTheme.hienThiCanhBao(this, "Không tìm thấy sản phẩm mã: " + maQuet);
            duaConTroVeOQuetMa();
            return;
        }
        if (themMotSanPham(spKhop)) {
            txtQuetMa.setText("");
            duaConTroVeOQuetMa();
        }
    }

    private void moQuetBangDienThoai() {
        ketThucSuaO();
        QuetMaDienThoaiDialog.mo(this, this::xuLyMaTuDienThoai);
        duaConTroVeOQuetMa();
    }

    private String xuLyMaTuDienThoai(String maQuet, String ganVoiMaSP) {
        String maChuan = maQuet == null ? "" : maQuet.trim();
        SanPham sp = BanHangBUS.timSanPhamTheoMaQuet(dsTatCaSanPham, maChuan, banDoTemPhien);
        boolean canLuuTemTam = false;
        if (sp == null) {
            if (ganVoiMaSP == null || ganVoiMaSP.isBlank()) {
                StringBuilder ds = new StringBuilder("UNKNOWN\n");
                for (SanPham item : dsTatCaSanPham) {
                    if (item.kiemTraCoTheBan()) {
                        ds.append(maHoaUrl(item.getMaSP())).append('\t')
                                .append(maHoaUrl(item.getTenSP())).append('\t')
                                .append(maHoaUrl(item.getModel() == null ? "" : item.getModel()))
                                .append('\n');
                    }
                }
                return ds.toString();
            }
            sp = timSanPhamTheoMa(ganVoiMaSP.trim());
            if (sp == null) {
                throw new IllegalArgumentException("Không tìm thấy sản phẩm mã " + ganVoiMaSP + ".");
            }
            canLuuTemTam = true;
        }
        if (sp.getTinhTrang() == TinhTrangSP.NgungBan) {
            throw new IllegalArgumentException(sp.getTenSP() + " đã ngừng bán.");
        }
        int slMoi = gioHang.laySoLuong(sp.getMaSP()) + 1;
        BanHangBUS.kiemTraSoLuongNhap(sp, String.valueOf(slMoi));
        if (canLuuTemTam) {
            banDoTemPhien.put(maChuan.toUpperCase(Locale.ROOT), sp.getMaSP());
        }
        gioHang.datSoLuong(sp.getMaSP(), slMoi);
        capNhatBangGioHang();
        return sp.getMaSP() + " · " + sp.getTenSP() + " · SL trong giỏ: " + slMoi;
    }

    private static String maHoaUrl(String chuoi) {
        return URLEncoder.encode(chuoi, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private boolean themMotSanPham(SanPham sp) {
        int slMoi = gioHang.laySoLuong(sp.getMaSP()) + 1;
        try {
            BanHangBUS.kiemTraSoLuongNhap(sp, String.valueOf(slMoi));
            gioHang.datSoLuong(sp.getMaSP(), slMoi);
            capNhatBangGioHang();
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
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một dòng trong giỏ hàng để nhập hoặc quét Serial/IMEI.");
            return;
        }
        String maSP = String.valueOf(mdlGioHang.getValueAt(dong, 0));
        String tenSP = String.valueOf(mdlGioHang.getValueAt(dong, 1));
        String hienTai = gioHang.laySerial(maSP);

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Nhập / Quét Serial - IMEI", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(480, 210);
        dlg.setResizable(false);
        dlg.setLocationRelativeTo(this);

        JPanel pnl = new JPanel(new BorderLayout(0, 12));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel pnlTren = UiTheme.taoBoxDoc();
        pnlTren.add(UiTheme.taoNhanTrai(tenSP + " (" + maSP + ")", 14, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlTren.add(Box.createVerticalStrut(4));
        pnlTren.add(UiTheme.taoNhanTrai(
                "Quét bằng máy quét cầm tay, quét điện thoại / camera hoặc nhập tay (tối đa 100 ký tự):",
                12, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnl.add(pnlTren, BorderLayout.NORTH);

        JTextField txtSerial = new JTextField(hienTai);
        UiTheme.dinhDangInput(txtSerial);
        JButton btnQuetDT = UiTheme.taoNutPhu("Quét ĐT / Camera");
        btnQuetDT.setToolTipText("Quét mã Serial/IMEI bằng điện thoại hoặc webcam");
        btnQuetDT.addActionListener(e -> QuetMaDienThoaiDialog.mo(dlg, (maQuet, gan) -> {
            String ma = maQuet == null ? "" : maQuet.trim();
            if (ma.isEmpty()) {
                throw new IllegalArgumentException("Không đọc được mã Serial/IMEI.");
            }
            if (ma.length() > 100) {
                throw new IllegalArgumentException("Serial/IMEI vượt quá 100 ký tự.");
            }
            SwingUtilities.invokeLater(() -> {
                txtSerial.setText(ma);
                txtSerial.requestFocusInWindow();
                txtSerial.selectAll();
            });
            return "Serial/IMEI: " + ma;
        }));

        JPanel pnlNhap = new JPanel(new BorderLayout(8, 0));
        pnlNhap.setOpaque(false);
        pnlNhap.add(txtSerial, BorderLayout.CENTER);
        pnlNhap.add(btnQuetDT, BorderLayout.EAST);
        pnl.add(pnlNhap, BorderLayout.CENTER);

        Runnable luu = () -> {
            String moi = txtSerial.getText().trim();
            if (moi.length() > 100) {
                UiTheme.hienThiCanhBao(dlg, "Serial / IMEI tối đa 100 ký tự.");
                return;
            }
            gioHang.datSerial(maSP, moi);
            capNhatBangGioHang();
            dlg.dispose();
        };
        txtSerial.addActionListener(e -> luu.run());

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnHuy = UiTheme.taoNutPhu("Hủy");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu Serial/IMEI");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> luu.run());
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnl.add(pnlNut, BorderLayout.SOUTH);

        dlg.setContentPane(pnl);
        SwingUtilities.invokeLater(() -> {
            txtSerial.requestFocusInWindow();
            txtSerial.selectAll();
        });
        dlg.setVisible(true);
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
            for (DongBaoGiaDTO d : bg.getDanhSachDong()) {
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
