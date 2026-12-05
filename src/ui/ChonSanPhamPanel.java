package ui;

import bus.BanHangBUS;
import dto.BaoGiaDTO;
import dto.GioHangDTO;
import dto.KetQuaQuetDTO;
import entity.SanPham;
import enums.DanhMucSP;
import enums.LoaiMaQuet;
import enums.TinhTrangSP;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.JTextComponent;
import ui.theme.UiTheme;

/**
 * Màn hình 1 của quy trình Bán hàng:
 * - Thanh Quét Mã Tự Động toàn màn hình (không cần chọn chế độ, tự nhận diện Mã SP vs Serial/IMEI,
 *   tự bắt ký tự máy quét ngay cả khi con trỏ đang ở bảng/nút và tự xử lý cả khi thiếu Enter).
 * - Hỗ trợ mua nhiều sản phẩm cùng loại khác Serial/IMEI rõ ràng ngay trên bảng giỏ hàng.
 */
public class ChonSanPhamPanel extends JPanel {

    private static final Color BLUE_SOFT = new Color(0xDB, 0xEA, 0xFE);
    private static final Color RED_SOFT = new Color(0xFE, 0xE2, 0xE2);

    private final GioHangDTO gioHang;
    private final List<SanPham> dsTatCaSanPham;
    private final Runnable khiTiepTuc;
    private final List<SanPham> dsSanPhamHienThi = new ArrayList<>();

    // Khu vực quét mã tự động (luôn sẵn sàng)
    private final JLabel lblDenSanSang = UiTheme.taoNhan(
            "● Máy quét tự động: Sẵn sàng", 13, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JTextField txtQuetMa = new JTextField();
    private final JLabel lblNhanDien = new JLabel("TỰ ĐỘNG", SwingConstants.CENTER);
    private final JLabel lblTrangThaiQuet = UiTheme.taoNhan(
            "Quét QR/Barcode Mã SP để +1 vào giỏ · Quét Serial/IMEI để tự gắn vào máy đang thiếu (nhớ chuyển UniKey về E).",
            12, Font.PLAIN, UiTheme.TEXT_MUTED);

    // Khu vực tìm kiếm & lọc sản phẩm thủ công
    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<Object> cmbDanhMuc = new JComboBox<>();
    private final JComboBox<String> cmbTinhTrang = new JComboBox<>(
            new String[]{"Tất cả tình trạng", "Đang bán", "Hết hàng"});
    private final DefaultTableModel mdlSanPham = UiTheme.taoModelBang(
            "Mã SP", "Tên sản phẩm", "Danh mục", "Giá niêm yết", "Có thể bán", "Trạng thái");
    private final JTable tblSanPham = new JTable(mdlSanPham);

    // Bảng giỏ hàng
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

    // Tự động xử lý khi máy quét bắn nhanh mà quên gửi Enter/Tab
    private final Timer boHenGioTuDongQuet;
    private long mocPhimCuoiMs = 0L;
    private int demPhimNhanh = 0;

    // Bắt mã toàn màn hình Bán hàng khi con trỏ vô tình rời khỏi ô quét
    private final KeyEventDispatcher boBatMaToanManHinh = this::xuLyPhimToanManHinh;
    private boolean daDangKyBatPhim;

    private boolean dangCapNhatBang;
    private String maSPGanNhat;

    public ChonSanPhamPanel(GioHangDTO gioHang, List<SanPham> dsTatCaSanPham, Runnable khiTiepTuc) {
        this.gioHang = gioHang;
        this.dsTatCaSanPham = dsTatCaSanPham;
        this.khiTiepTuc = khiTiepTuc;

        boHenGioTuDongQuet = new Timer(300, e -> {
            if (demPhimNhanh >= 4 && txtQuetMa.getText().trim().length() >= 4) {
                xuLyQuetMaVach();
            }
            demPhimNhanh = 0;
        });
        boHenGioTuDongQuet.setRepeats(false);

        setLayout(new BorderLayout(0, 10));
        setBackground(UiTheme.BG_APP);

        cmbDanhMuc.addItem("Tất cả danh mục");
        for (DanhMucSP dm : DanhMucSP.values()) {
            cmbDanhMuc.addItem(dm);
        }
        taoGiaoDien();
        ganSuKienBangGioHang();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!daDangKyBatPhim) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(boBatMaToanManHinh);
            daDangKyBatPhim = true;
        }
    }

    @Override
    public void removeNotify() {
        if (daDangKyBatPhim) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(boBatMaToanManHinh);
            daDangKyBatPhim = false;
        }
        boHenGioTuDongQuet.stop();
        super.removeNotify();
    }

    private void taoGiaoDien() {
        add(taoThanhQuetTuDong(), BorderLayout.NORTH);

        JSplitPane spl = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, taoPanelTrai(), taoPanelPhai());
        spl.setResizeWeight(0.48);
        spl.setDividerSize(10);
        spl.setBorder(null);
        spl.setBackground(UiTheme.BG_APP);
        add(spl, BorderLayout.CENTER);
    }

    /** Thanh Quét Mã Tự Động nổi bật ở trên cùng: không cần chọn chế độ, tự nhận diện Mã SP & Serial/IMEI. */
    private JPanel taoThanhQuetTuDong() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BRAND_EMERALD_SOFT, UiTheme.BRAND_EMERALD, 12);
        pnl.setLayout(new BorderLayout(0, 8));
        pnl.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel pnlDau = new JPanel(new BorderLayout(10, 0));
        pnlDau.setOpaque(false);

        JPanel pnlTraiDau = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlTraiDau.setOpaque(false);
        pnlTraiDau.add(lblDenSanSang);
        pnlTraiDau.add(UiTheme.taoNhan(
                "Mua 2 máy cùng loại khác Serial: quét Mã SP 2 lần (hoặc Mã SP → Serial #1 → Mã SP → Serial #2)",
                12, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlDau.add(pnlTraiDau, BorderLayout.WEST);

        JButton btnHuongDanQuet = UiTheme.taoNutPhu("Kết nối ĐT quét mã");
        btnHuongDanQuet.setToolTipText("Hướng dẫn dùng điện thoại iOS / Android (Barcode to PC) làm máy quét");
        btnHuongDanQuet.addActionListener(e -> {
            HuongDanQuetMaDialog.hienThi(this);
            duaConTroVeOQuetMa();
        });
        pnlDau.add(btnHuongDanQuet, BorderLayout.EAST);
        pnl.add(pnlDau, BorderLayout.NORTH);

        // Hàng chính: Ô quét tự động + Nhãn nhận diện loại mã
        txtQuetMa.setFont(UiTheme.font(14, Font.BOLD));
        txtQuetMa.setForeground(UiTheme.TEXT_PRIMARY);
        txtQuetMa.setBackground(UiTheme.BG_INPUT);
        txtQuetMa.setPreferredSize(new Dimension(240, 40));
        txtQuetMa.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BRAND_EMERALD, 2, true),
                new EmptyBorder(6, 12, 6, 12)));
        txtQuetMa.setFocusTraversalKeysEnabled(false);
        txtQuetMa.setToolTipText("Đưa máy quét / điện thoại Barcode to PC bắn mã vào đây (tự nhận diện Mã SP và Serial/IMEI)");

        txtQuetMa.addActionListener(e -> xuLyQuetMaVach());
        txtQuetMa.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                lblDenSanSang.setText("● Máy quét tự động: Sẵn sàng");
                lblDenSanSang.setForeground(UiTheme.BRAND_EMERALD_DARK);
                txtQuetMa.setBorder(new CompoundBorder(
                        new LineBorder(UiTheme.BRAND_EMERALD, 2, true),
                        new EmptyBorder(6, 12, 6, 12)));
            }

            @Override
            public void focusLost(FocusEvent e) {
                lblDenSanSang.setText("○ Đang tạm rời ô quét (quét bằng máy vẫn tự bắt)");
                lblDenSanSang.setForeground(UiTheme.TEXT_MUTED);
                txtQuetMa.setBorder(new CompoundBorder(
                        new LineBorder(UiTheme.BORDER_INPUT, 1, true),
                        new EmptyBorder(7, 13, 7, 13)));
            }
        });
        txtQuetMa.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_TAB) {
                    e.consume();
                    xuLyQuetMaVach();
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    txtQuetMa.setText("");
                    demPhimNhanh = 0;
                    boHenGioTuDongQuet.stop();
                }
            }

            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (c >= 32 && c != 127) {
                    ghiNhanNhipPhimQuet();
                }
            }
        });

        lblNhanDien.setOpaque(true);
        lblNhanDien.setFont(UiTheme.font(12, Font.BOLD));
        lblNhanDien.setPreferredSize(new Dimension(142, 40));
        datNhanNhanDien("TỰ ĐỘNG", UiTheme.BG_SURFACE, UiTheme.TEXT_MUTED, UiTheme.BORDER_INPUT);

        JPanel pnlOQuet = new JPanel(new BorderLayout(10, 0));
        pnlOQuet.setOpaque(false);
        pnlOQuet.add(txtQuetMa, BorderLayout.CENTER);
        pnlOQuet.add(lblNhanDien, BorderLayout.EAST);
        pnl.add(pnlOQuet, BorderLayout.CENTER);

        pnl.add(lblTrangThaiQuet, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel taoPanelTrai() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnl.setLayout(new BorderLayout(0, 10));
        pnl.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel pnlLoc = new JPanel(new BorderLayout(0, 8));
        pnlLoc.setOpaque(false);
        pnlLoc.add(UiTheme.taoNhan("Danh mục sản phẩm (nhấp đúp để thêm thủ công)",
                14, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.NORTH);

        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setToolTipText("Gõ tên sản phẩm, mã SP hoặc model để lọc danh sách bên dưới");
        UiTheme.khiThayDoiText(txtTimKiem, this::locSanPham);
        txtTimKiem.addActionListener(e -> {
            if (dsSanPhamHienThi.size() == 1 && themMotSanPham(dsSanPhamHienThi.get(0))) {
                txtTimKiem.setText("");
                duaConTroVeOQuetMa();
            }
        });
        pnlLoc.add(txtTimKiem, BorderLayout.CENTER);

        JPanel pnlCombo = new JPanel(new GridLayout(1, 2, 8, 0));
        pnlCombo.setOpaque(false);
        UiTheme.dinhDangComboBox(cmbDanhMuc);
        UiTheme.dinhDangComboBox(cmbTinhTrang);
        cmbDanhMuc.addActionListener(e -> {
            locSanPham();
            duaConTroVeOQuetMa();
        });
        cmbTinhTrang.addActionListener(e -> {
            locSanPham();
            duaConTroVeOQuetMa();
        });
        pnlCombo.add(cmbDanhMuc);
        pnlCombo.add(cmbTinhTrang);
        pnlLoc.add(pnlCombo, BorderLayout.SOUTH);
        pnl.add(pnlLoc, BorderLayout.NORTH);

        cauHinhBangSanPham();
        pnl.add(UiTheme.bocScrollPane(tblSanPham), BorderLayout.CENTER);

        JButton btnThem = UiTheme.taoNutChinh("+ Thêm vào giỏ hàng");
        btnThem.addActionListener(e -> {
            themSanPhamDangChonVaoGio();
            duaConTroVeOQuetMa();
        });
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnThem);
        pnl.add(pnlNut, BorderLayout.SOUTH);
        return pnl;
    }

    private void cauHinhBangSanPham() {
        UiTheme.dinhDangBang(tblSanPham);
        tblSanPham.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] doRong = {80, 210, 122, 122, 80, 96};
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
                    duaConTroVeOQuetMa();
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
        pnlTieuDe.add(UiTheme.taoNhan("Giỏ hàng hiện tại (nhấp cột SL để sửa · nhấp đúp để quản lý Serial)",
                14, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.WEST);
        pnl.add(pnlTieuDe, BorderLayout.NORTH);

        cauHinhBangGioHang();
        pnl.add(UiTheme.bocScrollPane(tblGioHang), BorderLayout.CENTER);

        JPanel pnlDuoi = new JPanel(new BorderLayout(0, 10));
        pnlDuoi.setOpaque(false);

        JPanel pnlNutGio = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutGio.setOpaque(false);
        JButton btnSerial = UiTheme.taoNutXanhLa("Quản lý Serial / IMEI");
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
        int[] doRong = {74, 175, 50, 185, 112, 100, 118};
        for (int i = 0; i < doRong.length; i++) {
            tblGioHang.getColumnModel().getColumn(i).setPreferredWidth(doRong[i]);
        }

        // Bộ vẽ riêng cho cột Serial/IMEI: hiện rõ tiến độ (0/2, 1/2, ✓ 2/2) + tooltip từng máy
        tblGioHang.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 8, 0, 8));

                String maSP = String.valueOf(table.getValueAt(row, 0));
                int sl = gioHang.laySoLuong(maSP);
                String chuoiSerial = gioHang.laySerial(maSP);
                List<String> dsSerial = BanHangBUS.tachDanhSachSerial(chuoiSerial);
                int daCo = dsSerial.size();

                if (daCo == 0) {
                    setText("Chờ quét (0/" + sl + ")");
                    setFont(UiTheme.font(12, Font.ITALIC));
                    setToolTipText("Quét mã Serial/IMEI của " + maSP + " để tự gắn vào đây");
                    setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.WARN_AMBER_TEXT);
                } else if (daCo < sl) {
                    setText("[" + daCo + "/" + sl + "] " + chuoiSerial);
                    setFont(UiTheme.font(12, Font.BOLD));
                    setToolTipText(taoTooltipSerial(maSP, sl, dsSerial));
                    setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.ACCENT_BLUE);
                } else {
                    setText("✓ [" + daCo + "/" + sl + "] " + chuoiSerial);
                    setFont(UiTheme.font(12, Font.BOLD));
                    setToolTipText(taoTooltipSerial(maSP, sl, dsSerial));
                    setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.BRAND_EMERALD_DARK);
                }
                setBackground(isSelected ? UiTheme.BG_ROW_SELECTED
                        : (row % 2 == 0 ? UiTheme.BG_SURFACE : UiTheme.BG_ROW_ALT));
                return this;
            }
        });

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

    private String taoTooltipSerial(String maSP, int sl, List<String> dsSerial) {
        StringBuilder html = new StringBuilder("<html><b>").append(maSP)
                .append(" — Serial/IMEI (").append(dsSerial.size()).append("/").append(sl).append("):</b>");
        for (int i = 0; i < dsSerial.size(); i++) {
            html.append("<br>Máy ").append(i + 1).append(": <code>").append(dsSerial.get(i)).append("</code>");
        }
        if (dsSerial.size() < sl) {
            html.append("<br><i>Còn thiếu ").append(sl - dsSerial.size()).append(" Serial/IMEI</i>");
        }
        return html.append("</html>").toString();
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
            SwingUtilities.invokeLater(() -> {
                capNhatBangGioHang();
                chonDongGioHang(maSP);
                duaConTroVeOQuetMa();
            });
        });
    }

    /**
     * Tự động bắt chuỗi máy quét ngay cả khi con trỏ vô tình đang nằm ở bảng/nút.
     * Chỉ nhường quyền gõ khi nhân viên đang chủ động nhập ở ô Tìm kiếm hoặc sửa cột SL.
     */
    private boolean xuLyPhimToanManHinh(KeyEvent e) {
        if (e.getID() != KeyEvent.KEY_TYPED || !isShowing()) {
            return false;
        }
        if (e.isControlDown() || e.isAltDown() || e.isMetaDown()) {
            return false;
        }
        Window cuaSoCuaPanel = SwingUtilities.getWindowAncestor(this);
        Window cuaSoDangMo = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (cuaSoCuaPanel == null || cuaSoCuaPanel != cuaSoDangMo) {
            return false;
        }
        Component dangFocus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (dangFocus == txtQuetMa || dangFocus == txtTimKiem || dangFocus instanceof JTextComponent) {
            return false;
        }
        char c = e.getKeyChar();
        if (c >= 32 && c != 127) {
            txtQuetMa.requestFocusInWindow();
            txtQuetMa.setText(txtQuetMa.getText() + c);
            txtQuetMa.setCaretPosition(txtQuetMa.getText().length());
            ghiNhanNhipPhimQuet();
            return true;
        }
        return false;
    }

    /** Đo tốc độ gõ phím để tự động xác nhận mã khi máy quét bắn nhanh mà quên gửi Enter. */
    private void ghiNhanNhipPhimQuet() {
        long bayGio = System.currentTimeMillis();
        if (bayGio - mocPhimCuoiMs <= 75) {
            demPhimNhanh++;
        } else {
            demPhimNhanh = 1;
        }
        mocPhimCuoiMs = bayGio;
        if (demPhimNhanh >= 4) {
            boHenGioTuDongQuet.restart();
        }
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
        String tuKhoa = txtTimKiem.getText().trim().toLowerCase();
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
        boHenGioTuDongQuet.stop();
        demPhimNhanh = 0;

        String maQuet = txtQuetMa.getText().trim();
        if (maQuet.isEmpty()) {
            return;
        }
        try {
            KetQuaQuetDTO kq = BanHangBUS.xuLyMaQuetTuDong(
                    dsTatCaSanPham, gioHang, maQuet, maSPDangChonTrongGio(), maSPGanNhat);
            capNhatNhanNhanDien(kq.getLoaiMa(), kq.isThanhCong());
            if (kq.isThanhCong()) {
                maSPGanNhat = kq.getMaSP();
                capNhatBangGioHang();
                chonDongGioHang(kq.getMaSP());
                txtQuetMa.setText("");
                capNhatTrangThaiQuet(kq.getThongDiep(), true, kq.getLoaiMa());
                Toolkit.getDefaultToolkit().beep();
            } else {
                txtQuetMa.setText("");
                capNhatTrangThaiQuet(kq.getThongDiep(), false, kq.getLoaiMa());
                Toolkit.getDefaultToolkit().beep();
            }
        } catch (IllegalArgumentException ex) {
            datNhanNhanDien("CẢNH BÁO", RED_SOFT, UiTheme.DANGER_RED, UiTheme.DANGER_RED);
            txtQuetMa.setText("");
            capNhatTrangThaiQuet(ex.getMessage(), false, LoaiMaQuet.KHONG_HOP_LE);
            Toolkit.getDefaultToolkit().beep();
        }
        duaConTroVeOQuetMa();
    }

    private void capNhatNhanNhanDien(LoaiMaQuet loai, boolean thanhCong) {
        if (loai == LoaiMaQuet.MA_SAN_PHAM) {
            datNhanNhanDien("✓ MÃ SẢN PHẨM", UiTheme.BRAND_EMERALD_SOFT, UiTheme.BRAND_EMERALD_DARK, UiTheme.BRAND_EMERALD);
        } else if (loai == LoaiMaQuet.SERIAL_IMEI) {
            if (thanhCong) {
                datNhanNhanDien("✓ SERIAL / IMEI", BLUE_SOFT, UiTheme.TEXT_ROW_SELECTED, UiTheme.ACCENT_BLUE);
            } else {
                datNhanNhanDien("⚠ SERIAL / IMEI", UiTheme.WARN_AMBER_SOFT, UiTheme.WARN_AMBER_TEXT, UiTheme.WARN_AMBER);
            }
        } else {
            datNhanNhanDien("✗ KHÔNG RÕ MÃ", RED_SOFT, UiTheme.DANGER_RED, UiTheme.DANGER_RED);
        }
    }

    private void datNhanNhanDien(String chu, Color nen, Color mauChu, Color vien) {
        lblNhanDien.setText(chu);
        lblNhanDien.setBackground(nen);
        lblNhanDien.setForeground(mauChu);
        lblNhanDien.setBorder(new CompoundBorder(new LineBorder(vien, 1, true), new EmptyBorder(4, 10, 4, 10)));
    }

    private void capNhatTrangThaiQuet(String thongDiep, boolean thanhCong, LoaiMaQuet loai) {
        lblTrangThaiQuet.setText((thanhCong ? "✓ " : "⚠ ") + thongDiep);
        if (!thanhCong) {
            lblTrangThaiQuet.setForeground(UiTheme.DANGER_RED);
        } else if (loai == LoaiMaQuet.SERIAL_IMEI) {
            lblTrangThaiQuet.setForeground(UiTheme.ACCENT_BLUE);
        } else {
            lblTrangThaiQuet.setForeground(UiTheme.BRAND_EMERALD_DARK);
        }
    }

    private boolean themMotSanPham(SanPham sp) {
        int slMoi = gioHang.laySoLuong(sp.getMaSP()) + 1;
        try {
            BanHangBUS.kiemTraSoLuongHopLe(sp, slMoi);
            gioHang.datSoLuong(sp.getMaSP(), slMoi);
            maSPGanNhat = sp.getMaSP();
            capNhatBangGioHang();
            chonDongGioHang(sp.getMaSP());
            int soSerial = BanHangBUS.demSoSerial(gioHang.laySerial(sp.getMaSP()));
            datNhanNhanDien("✓ MÃ SẢN PHẨM", UiTheme.BRAND_EMERALD_SOFT, UiTheme.BRAND_EMERALD_DARK, UiTheme.BRAND_EMERALD);
            capNhatTrangThaiQuet("Đã thêm " + sp.getMaSP() + " · " + sp.getTenSP()
                    + " (SL: " + slMoi + ") — chờ quét Serial/IMEI (" + soSerial + "/" + slMoi + ").",
                    true, LoaiMaQuet.MA_SAN_PHAM);
            return true;
        } catch (IllegalArgumentException ex) {
            UiTheme.hienThiCanhBao(this, sp.getTenSP() + ": " + ex.getMessage());
            return false;
        }
    }

    /** Hộp thoại quản lý từng mã Serial/IMEI cho sản phẩm (rất tiện khi mua 2+ máy cùng loại khác Serial). */
    private void nhapSerialDangChon() {
        ketThucSuaO();
        int dong = tblGioHang.getSelectedRow();
        if (dong < 0) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một dòng trong giỏ hàng để quản lý Serial/IMEI.");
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
                "Quản lý Serial / IMEI · " + maSP, Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(540, 360);
        dlg.setResizable(false);
        dlg.setLocationRelativeTo(this);

        JPanel pnl = new JPanel(new BorderLayout(0, 12));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel pnlTren = UiTheme.taoBoxDoc();
        pnlTren.add(UiTheme.taoNhanTrai(tenSP + " (" + maSP + " · SL mua: " + soLuongMua + " máy)",
                14, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlTren.add(Box.createVerticalStrut(4));
        JLabel lblTienDo = UiTheme.taoNhanTrai("", 12, Font.BOLD, UiTheme.ACCENT_BLUE);
        pnlTren.add(lblTienDo);
        pnl.add(pnlTren, BorderLayout.NORTH);

        JTextField txtQuetNhanh = new JTextField();
        UiTheme.dinhDangInput(txtQuetNhanh);
        txtQuetNhanh.setFocusTraversalKeysEnabled(false);
        txtQuetNhanh.setToolTipText("Quét mã Serial/IMEI bằng điện thoại (Barcode to PC) hoặc gõ rồi nhấn Enter");

        DefaultListModel<String> mdlSerial = new DefaultListModel<>();
        JList<String> lstSerial = new JList<>(mdlSerial);
        lstSerial.setFont(UiTheme.font(13, Font.PLAIN));
        lstSerial.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lstSerial.setFixedCellHeight(28);

        Runnable taiLaiDanhSach = () -> {
            mdlSerial.clear();
            List<String> ds = BanHangBUS.tachDanhSachSerial(gioHang.laySerial(maSP));
            for (int i = 0; i < ds.size(); i++) {
                mdlSerial.addElement("Máy " + (i + 1) + ": " + ds.get(i));
            }
            lblTienDo.setText("Đã ghi nhận " + ds.size() + "/" + soLuongMua + " Serial/IMEI"
                    + (ds.size() < soLuongMua ? " — hãy quét tiếp Serial cho máy #" + (ds.size() + 1) : " — Đã đủ!"));
            lblTienDo.setForeground(ds.size() >= soLuongMua ? UiTheme.BRAND_EMERALD_DARK : UiTheme.ACCENT_BLUE);
            capNhatBangGioHang();
            chonDongGioHang(maSP);
        };
        taiLaiDanhSach.run();

        Runnable quetThemSerial = () -> {
            String ma = txtQuetNhanh.getText().trim();
            if (ma.isEmpty()) {
                return;
            }
            try {
                String tb = BanHangBUS.ganSerialVaoGio(gioHang, sp, ma);
                txtQuetNhanh.setText("");
                taiLaiDanhSach.run();
                capNhatNhanNhanDien(LoaiMaQuet.SERIAL_IMEI, true);
                capNhatTrangThaiQuet(tb, true, LoaiMaQuet.SERIAL_IMEI);
                Toolkit.getDefaultToolkit().beep();
                if (BanHangBUS.demSoSerial(gioHang.laySerial(maSP)) >= soLuongMua) {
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
        txtQuetNhanh.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_TAB) {
                    e.consume();
                    quetThemSerial.run();
                }
            }
        });

        JPanel pnlGiua = new JPanel(new BorderLayout(0, 8));
        pnlGiua.setOpaque(false);

        JPanel pnlNhap = UiTheme.taoBoxDoc();
        pnlNhap.add(UiTheme.taoNhanTrai("Quét hoặc nhập thêm 1 Serial/IMEI (+ Enter):",
                12, Font.BOLD, UiTheme.BRAND_EMERALD_DARK));
        pnlNhap.add(Box.createVerticalStrut(4));
        pnlNhap.add(txtQuetNhanh);
        pnlGiua.add(pnlNhap, BorderLayout.NORTH);

        JScrollPane scr = new JScrollPane(lstSerial);
        scr.setBorder(new LineBorder(UiTheme.BORDER_INPUT, 1, true));
        pnlGiua.add(scr, BorderLayout.CENTER);
        pnl.add(pnlGiua, BorderLayout.CENTER);

        JPanel pnlNut = new JPanel(new BorderLayout(8, 0));
        pnlNut.setOpaque(false);
        JButton btnXoaSerial = UiTheme.taoNutNguyHiem("Xóa Serial đã chọn");
        btnXoaSerial.addActionListener(e -> {
            int idx = lstSerial.getSelectedIndex();
            List<String> ds = BanHangBUS.tachDanhSachSerial(gioHang.laySerial(maSP));
            if (idx >= 0 && idx < ds.size()) {
                BanHangBUS.xoaMotSerial(gioHang, maSP, ds.get(idx));
                taiLaiDanhSach.run();
                txtQuetNhanh.requestFocusInWindow();
            }
        });
        JButton btnDong = UiTheme.taoNutChinh("Xong");
        btnDong.addActionListener(e -> dlg.dispose());
        pnlNut.add(btnXoaSerial, BorderLayout.WEST);
        pnlNut.add(btnDong, BorderLayout.EAST);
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
