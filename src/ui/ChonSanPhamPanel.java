package ui;

import bus.BanHangBUS;
import bus.SanPhamBUS;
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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.JTextComponent;
import ui.theme.UiTheme;

/**
 * Màn hình 1 của quy trình Bán hàng (Quét 2 lần rõ ràng, dễ kiểm soát):
 * 1. Quét Mã sản phẩm -> hiển thị ngay mã vừa quét trên thanh quét phía trên, thêm vào danh sách mua
 *    và tô sáng sản phẩm tương ứng trên danh mục.
 * 2. Nhấn vào dòng sản phẩm trong danh sách để quét Serial/IMEI:
 *    - Nếu SL > 1 và nhấn [+] -> xổ xuống từng sản phẩm (#1, #2, #3...) để chọn quét chi tiết từng cái.
 *    - Nếu không nhấn [+] mà chỉ nhấn vào dòng sản phẩm -> quét liên tiếp nhiều lần đến khi đủ số lượng Serial.
 */
public class ChonSanPhamPanel extends JPanel {

    private static final Color BG_DONG_CON = new Color(0xF1, 0xF5, 0xF9);

    /** Mô tả 1 dòng hiển thị trên bảng giỏ hàng (dòng sản phẩm cha hoặc dòng con xổ xuống của từng máy). */
    private static final class DongGioHienThi {
        final String maSP;
        final boolean laDongCon;
        final int viTriMay; // -1 nếu là dòng cha; 0..(SL-1) nếu là dòng con

        DongGioHienThi(String maSP, boolean laDongCon, int viTriMay) {
            this.maSP = maSP;
            this.laDongCon = laDongCon;
            this.viTriMay = viTriMay;
        }
    }

    private final GioHangDTO gioHang;
    private final List<SanPham> dsTatCaSanPham;
    private final Runnable khiTiepTuc;
    private final List<SanPham> dsSanPhamHienThi = new ArrayList<>();
    private final List<DongGioHienThi> dsDongGio = new ArrayList<>();
    private final Set<String> moRongDropdownSet = new HashSet<>();

    private static final String GOI_Y_O_QUET =
            "Quét bằng Camera (cáp USB iOS/Android, Webcam) hoặc nhập Mã SP / Serial...";

    // Thanh trạng thái quét, ô nhận mã & nút bật Camera quét QR trực tiếp
    private final JLabel lblTrangThaiQuet = UiTheme.taoNhan(
            "● Máy quét: Sẵn sàng (Camera USB / Máy quét)", 13, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JButton btnQuetCamera = UiTheme.taoNutChinh("Quét Camera");
    private final JTextField txtQuetMa = new JTextField() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(UiTheme.TEXT_SUBTLE);
                g2.setFont(UiTheme.font(13, Font.PLAIN));
                Insets ins = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(GOI_Y_O_QUET, ins.left + 2, y);
                g2.dispose();
            }
        }
    };
    private final JLabel lblSanPhamVuaThem = UiTheme.taoNhan(
            "Quét Mã SP để thêm vào danh sách · Nhấn chọn SP rồi quét Serial (F1 xem hướng dẫn)",
            13, Font.BOLD, UiTheme.TEXT_MUTED);

    // Khu vực danh mục sản phẩm bên trái
    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<Object> cmbDanhMuc = new JComboBox<>();
    private final JComboBox<String> cmbTinhTrang = new JComboBox<>(
            new String[]{"Tất cả tình trạng", "Đang bán", "Hết hàng"});
    private final JComboBox<String> cmbSapXep = new JComboBox<>(SanPhamBUS.TUY_CHON_SAP_XEP);
    private final DefaultTableModel mdlSanPham = UiTheme.taoModelBang(
            "Mã SP", "Tên sản phẩm", "Danh mục", "Giá niêm yết", "Có thể bán", "Trạng thái");
    private final JTable tblSanPham = new JTable(mdlSanPham);

    // Khu vực giỏ hàng bên phải (hỗ trợ xổ xuống từng sản phẩm khi SL > 1)
    private final DefaultTableModel mdlGioHang = new DefaultTableModel(
            new String[]{"Mã SP", "Tên sản phẩm", "SL", "Serial / IMEI", "Đơn giá", "Giảm giá", "Thành tiền"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 2 && row >= 0 && row < dsDongGio.size() && !dsDongGio.get(row).laDongCon;
        }
    };
    private final JTable tblGioHang = new JTable(mdlGioHang);
    private final JLabel lblTongTamTinh = UiTheme.taoNhan("0 đ", 18, Font.BOLD, UiTheme.ACCENT_BLUE);
    private final JButton btnTiepTuc = UiTheme.taoNutChinh("Tiếp tục →");

    // Bộ tự động nhận dạng mã quét trên thanh quét (hỗ trợ cả Camera, máy quét USB, dán Ctrl+V)
    private final Timer boHenGioTuDongQuet;
    private QuetCameraDialog dlgCamera;
    private long mocKyTuCuoiMs = 0L;
    private int demKyTuNhanh = 0;
    private boolean vuaDanChuoiQuet = false;
    private boolean dangCapNhatOQuet = false;
    private boolean daXuLyOQuet = false;
    private long mocXuLyCuoiMs = 0L;

    private final KeyEventDispatcher boBatMaToanManHinh = this::xuLyPhimToanManHinh;
    private boolean daDangKyBatPhim;
    private boolean dangCapNhatBang;

    // Trạng thái dòng đang được chọn để nhận mã Serial
    private String maSPDangChon;
    private Integer viTriMayDangChon; // null = chọn dòng cha (quét liên tiếp); >= 0 = chọn đúng máy con trong dropdown

    public ChonSanPhamPanel(GioHangDTO gioHang, List<SanPham> dsTatCaSanPham, Runnable khiTiepTuc) {
        this.gioHang = gioHang;
        this.dsTatCaSanPham = dsTatCaSanPham;
        this.khiTiepTuc = khiTiepTuc;

        boHenGioTuDongQuet = new Timer(220, e -> tuDongNhanDangTrenOQuet());
        boHenGioTuDongQuet.setRepeats(false);

        setLayout(new BorderLayout(0, 10));
        setBackground(UiTheme.BG_APP);

        cmbDanhMuc.addItem("Tất cả danh mục");
        for (DanhMucSP dm : DanhMucSP.values()) {
            cmbDanhMuc.addItem(dm);
        }
        taoGiaoDien();
        ganSuKienSuaSoLuong();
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
        dongCamera();
        super.removeNotify();
    }

    /** Bật / tắt cửa sổ Camera quét QR trực tiếp (cắm cáp USB iOS/Android qua Iriun/DroidCam hoặc Webcam). */
    private void batTatCamera() {
        if (dlgCamera != null && dlgCamera.isShowing()) {
            dongCamera();
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        dlgCamera = new QuetCameraDialog(owner, this::nhanMaQuetTrucTiep, this::capNhatTrangThaiCamera);
        dlgCamera.hienThiVaBatDau();
        btnQuetCamera.setText("Tắt Camera");
    }

    /** Đóng cửa sổ Camera (nếu đang mở) và giải phóng thiết bị. */
    public void dongCamera() {
        if (dlgCamera != null) {
            QuetCameraDialog cu = dlgCamera;
            dlgCamera = null;
            cu.dungCamera();
            cu.dispose();
        }
        capNhatTrangThaiCamera(null);
    }

    private void capNhatTrangThaiCamera(String tenCameraDangMo) {
        if (tenCameraDangMo != null && !tenCameraDangMo.isBlank()) {
            lblTrangThaiQuet.setText("● Camera đang quét: " + tenCameraDangMo);
            lblTrangThaiQuet.setForeground(UiTheme.BRAND_EMERALD_DARK);
            btnQuetCamera.setText("Tắt Camera");
        } else {
            lblTrangThaiQuet.setText("● Máy quét: Sẵn sàng (Camera USB / Máy quét)");
            lblTrangThaiQuet.setForeground(UiTheme.BRAND_EMERALD_DARK);
            btnQuetCamera.setText("Quét Camera");
        }
    }

    private void taoGiaoDien() {
        add(taoThanhQuetTinhGon(), BorderLayout.NORTH);

        JSplitPane spl = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, taoPanelTrai(), taoPanelPhai());
        spl.setResizeWeight(0.42);
        spl.setDividerSize(10);
        spl.setBorder(null);
        spl.setBackground(UiTheme.BG_APP);
        add(spl, BorderLayout.CENTER);
    }

    private JPanel taoThanhQuetTinhGon() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BRAND_EMERALD_SOFT, UiTheme.BRAND_EMERALD, 12);
        pnl.setLayout(new BorderLayout(14, 6));
        pnl.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel pnlTren = new JPanel(new BorderLayout(12, 0));
        pnlTren.setOpaque(false);
        pnlTren.add(lblTrangThaiQuet, BorderLayout.WEST);
        pnlTren.add(lblSanPhamVuaThem, BorderLayout.EAST);
        pnl.add(pnlTren, BorderLayout.NORTH);

        txtQuetMa.setFont(UiTheme.font(14, Font.BOLD));
        txtQuetMa.setForeground(UiTheme.TEXT_PRIMARY);
        txtQuetMa.setBackground(UiTheme.BG_INPUT);
        txtQuetMa.setPreferredSize(new Dimension(240, 38));
        txtQuetMa.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BRAND_EMERALD, 1, true),
                new EmptyBorder(6, 12, 6, 12)));
        txtQuetMa.setFocusTraversalKeysEnabled(false);
        txtQuetMa.setToolTipText("Quét bằng Camera (cáp USB iOS/Android, Webcam) hoặc nhập Mã SP / Serial — tự động nhận diện vào danh sách");

        txtQuetMa.addActionListener(e -> xuLyQuetTuONhap(false));
        txtQuetMa.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_TAB) {
                    e.consume();
                    xuLyQuetTuONhap(false);
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    xoaTrangOQuet();
                } else if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_V
                        && daXuLyOQuet && txtQuetMa.getSelectedText() == null) {
                    txtQuetMa.selectAll();
                }
            }

            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (c == '\n' || c == '\r') {
                    e.consume();
                    xuLyQuetTuONhap(false);
                    return;
                }
                // Nếu ô đang hiển thị mã của lần quét trước mà chưa bôi đen, tự xóa sạch để nhận mã mới
                if (c >= 32 && c != 127 && daXuLyOQuet && txtQuetMa.getSelectedText() == null) {
                    dangCapNhatOQuet = true;
                    try {
                        txtQuetMa.setText("");
                    } finally {
                        dangCapNhatOQuet = false;
                    }
                    daXuLyOQuet = false;
                }
            }
        });

        // DocumentListener bắt được 100% mọi cách điện thoại gửi chữ: gõ phím, SendInput Unicode, hoặc dán Ctrl+V
        txtQuetMa.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                if (dangCapNhatOQuet) {
                    return;
                }
                daXuLyOQuet = false;
                ghiNhanThayDoiOQuet(e.getLength());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                if (dangCapNhatOQuet) {
                    return;
                }
                daXuLyOQuet = false;
                if (txtQuetMa.getText().trim().isEmpty()) {
                    boHenGioTuDongQuet.stop();
                    demKyTuNhanh = 0;
                    vuaDanChuoiQuet = false;
                }
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });

        btnQuetCamera.setPreferredSize(new Dimension(132, 38));
        btnQuetCamera.setToolTipText("Mở Camera quét QR/Barcode trực tiếp (hỗ trợ iOS/Android cắm cáp USB qua Iriun/DroidCam và Webcam)");
        btnQuetCamera.addActionListener(e -> batTatCamera());

        JPanel pnlGiua = new JPanel(new BorderLayout(10, 0));
        pnlGiua.setOpaque(false);
        pnlGiua.add(txtQuetMa, BorderLayout.CENTER);
        pnlGiua.add(btnQuetCamera, BorderLayout.EAST);
        pnl.add(pnlGiua, BorderLayout.CENTER);
        return pnl;
    }

    private void ghiNhanThayDoiOQuet(int soKyTuVuaThem) {
        long bayGio = System.currentTimeMillis();
        if (soKyTuVuaThem >= 4) {
            // Điện thoại hoặc phần mềm gửi nguyên chuỗi 1 lúc (Clipboard Paste)
            vuaDanChuoiQuet = true;
            demKyTuNhanh = soKyTuVuaThem;
            boHenGioTuDongQuet.setInitialDelay(120);
            boHenGioTuDongQuet.restart();
            mocKyTuCuoiMs = bayGio;
            return;
        }
        if (bayGio - mocKyTuCuoiMs <= 350) {
            demKyTuNhanh += soKyTuVuaThem;
        } else {
            demKyTuNhanh = soKyTuVuaThem;
            vuaDanChuoiQuet = false;
        }
        mocKyTuCuoiMs = bayGio;
        if (txtQuetMa.getText().trim().length() >= 4) {
            boHenGioTuDongQuet.setInitialDelay(220);
            boHenGioTuDongQuet.restart();
        }
    }

    /**
     * Tự động nhận dạng chuỗi vừa xuất hiện trên thanh quét mà không cần đợi Enter:
     * - Khớp chính xác Mã SP / Model -> thêm ngay vào danh sách.
     * - Chuỗi Serial/IMEI được quét nhanh hoặc dán từ điện thoại -> gắn ngay vào dòng SP đang chọn.
     */
    private void tuDongNhanDangTrenOQuet() {
        if (dangCapNhatOQuet || daXuLyOQuet) {
            return;
        }
        String ma = txtQuetMa.getText().trim();
        if (ma.length() < 4) {
            return;
        }
        LoaiMaQuet loai = BanHangBUS.phanLoaiMaQuet(dsTatCaSanPham, ma);
        boolean laLuotQuet = vuaDanChuoiQuet || demKyTuNhanh >= 4;
        if (loai == LoaiMaQuet.MA_SAN_PHAM || (loai == LoaiMaQuet.SERIAL_IMEI && laLuotQuet)) {
            xuLyQuetTuONhap(true);
        }
    }

    private void xoaTrangOQuet() {
        boHenGioTuDongQuet.stop();
        demKyTuNhanh = 0;
        vuaDanChuoiQuet = false;
        daXuLyOQuet = false;
        dangCapNhatOQuet = true;
        try {
            txtQuetMa.setText("");
        } finally {
            dangCapNhatOQuet = false;
        }
    }

    private JPanel taoPanelTrai() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnl.setLayout(new BorderLayout(0, 10));
        pnl.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel pnlLoc = new JPanel(new BorderLayout(0, 8));
        pnlLoc.setOpaque(false);
        pnlLoc.add(UiTheme.taoNhan("Danh sách sản phẩm (quét Mã SP hoặc nhấp đúp để thêm)",
                14, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.NORTH);

        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setToolTipText("Tìm theo tên sản phẩm, mã SP hoặc model");
        UiTheme.khiThayDoiText(txtTimKiem, this::locSanPham);
        txtTimKiem.addActionListener(e -> {
            String nhap = txtTimKiem.getText().trim();
            SanPham spKhop = BanHangBUS.timSanPhamTheoMaQuet(dsTatCaSanPham, nhap);
            if (spKhop != null) {
                txtTimKiem.setText("");
                nhanMaQuetTrucTiep(spKhop.getMaSP());
            } else if (dsSanPhamHienThi.size() == 1 && themSanPhamThuCong(dsSanPhamHienThi.get(0))) {
                txtTimKiem.setText("");
                duaConTroVeOQuetMa();
            }
        });
        pnlLoc.add(txtTimKiem, BorderLayout.CENTER);

        JPanel pnlCombo = new JPanel(new GridLayout(1, 2, 8, 0));
        pnlCombo.setOpaque(false);
        UiTheme.dinhDangComboBox(cmbDanhMuc);
        UiTheme.dinhDangComboBox(cmbTinhTrang);
        UiTheme.dinhDangComboBox(cmbSapXep);
        cmbDanhMuc.addActionListener(e -> {
            locSanPham();
            duaConTroVeOQuetMa();
        });
        cmbTinhTrang.addActionListener(e -> {
            locSanPham();
            duaConTroVeOQuetMa();
        });
        cmbSapXep.addActionListener(e -> {
            locSanPham();
            duaConTroVeOQuetMa();
        });
        pnlCombo.add(cmbDanhMuc);
        pnlCombo.add(cmbTinhTrang);

        JPanel pnlSapXepVaTraCuu = new JPanel(new BorderLayout(8, 0));
        pnlSapXepVaTraCuu.setOpaque(false);
        pnlSapXepVaTraCuu.add(cmbSapXep, BorderLayout.CENTER);
        JButton btnTrangSP = UiTheme.taoNutPhu("Trang sản phẩm →");
        btnTrangSP.setToolTipText("Chuyển sang màn hình Sản phẩm để xem chi tiết / quản lý kho");
        btnTrangSP.addActionListener(e -> MainFrame.chuyenTrang(this, "Sản phẩm"));
        pnlSapXepVaTraCuu.add(btnTrangSP, BorderLayout.EAST);

        JPanel pnlLocDuoi = new JPanel(new BorderLayout(0, 6));
        pnlLocDuoi.setOpaque(false);
        pnlLocDuoi.add(pnlCombo, BorderLayout.NORTH);
        pnlLocDuoi.add(pnlSapXepVaTraCuu, BorderLayout.SOUTH);
        pnlLoc.add(pnlLocDuoi, BorderLayout.SOUTH);
        pnl.add(pnlLoc, BorderLayout.NORTH);

        cauHinhBangSanPham();
        pnl.add(UiTheme.bocScrollPane(tblSanPham), BorderLayout.CENTER);

        JButton btnThem = UiTheme.taoNutChinh("+ Thêm vào danh sách mua");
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
        tblSanPham.putClientProperty("JTable.autoStartsEdit", Boolean.FALSE);
        tblSanPham.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] doRong = {76, 195, 115, 114, 72, 92};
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
        pnlTieuDe.add(UiTheme.taoNhan(
                "Sản phẩm đã chọn (nhấn dòng để quét Serial liên tiếp · nhấn [+] mở dropdown từng máy)",
                13, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.WEST);
        pnl.add(pnlTieuDe, BorderLayout.NORTH);

        cauHinhBangGioHang();
        pnl.add(UiTheme.bocScrollPane(tblGioHang), BorderLayout.CENTER);

        JPanel pnlDuoi = new JPanel(new BorderLayout(0, 10));
        pnlDuoi.setOpaque(false);

        JPanel pnlNutGio = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutGio.setOpaque(false);
        JButton btnXoaSerial = UiTheme.taoNutPhu("Xóa Serial dòng chọn");
        JButton btnXoaMon = UiTheme.taoNutNguyHiem("Xóa sản phẩm");
        btnXoaSerial.addActionListener(e -> xoaSerialDongDangChon());
        btnXoaMon.addActionListener(e -> xoaMonDangChon());
        pnlNutGio.add(btnXoaSerial);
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
        tblGioHang.putClientProperty("JTable.autoStartsEdit", Boolean.FALSE);
        tblGioHang.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblGioHang.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tblGioHang.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] doRong = {88, 160, 42, 190, 98, 86, 104};

        DefaultTableCellRenderer boVeGio = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                setToolTipText(null);

                if (row < 0 || row >= dsDongGio.size()) {
                    return this;
                }
                DongGioHienThi info = dsDongGio.get(row);
                int sl = gioHang.laySoLuong(info.maSP);

                if (info.laDongCon) {
                    setBackground(isSelected ? UiTheme.BG_ROW_SELECTED : BG_DONG_CON);
                    String sn = gioHang.laySerialTaiViTri(info.maSP, info.viTriMay);
                    if (column == 1) {
                        setFont(UiTheme.font(12, Font.BOLD));
                        setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.TEXT_PRIMARY);
                    } else if (column == 3) {
                        if (!sn.isEmpty()) {
                            setText(sn);
                            setFont(UiTheme.font(12, Font.BOLD));
                            setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.BRAND_EMERALD_DARK);
                        } else if (isSelected) {
                            setText("Đang chọn — quét Serial #" + (info.viTriMay + 1) + "...");
                            setFont(UiTheme.font(12, Font.BOLD));
                            setForeground(UiTheme.ACCENT_BLUE);
                        } else {
                            setText("Nhấp vào đây để quét Serial");
                            setFont(UiTheme.font(12, Font.ITALIC));
                            setForeground(UiTheme.TEXT_MUTED);
                        }
                    } else if (column == 4 && !sn.isEmpty()) {
                        setText("× Xóa Serial");
                        setFont(UiTheme.font(12, Font.BOLD));
                        setForeground(UiTheme.DANGER_RED);
                    } else {
                        setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.TEXT_MUTED);
                    }
                    return this;
                }

                // Dòng sản phẩm cha
                setBackground(isSelected ? UiTheme.BG_ROW_SELECTED
                        : (row % 2 == 0 ? UiTheme.BG_SURFACE : UiTheme.BG_ROW_ALT));

                if (column == 0 && sl > 1) {
                    setFont(UiTheme.font(12, Font.BOLD));
                    setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.ACCENT_BLUE);
                    setToolTipText("Nhấp [+] / [-] để xổ xuống từng sản phẩm (#1.." + sl + ")");
                } else if (column == 3) {
                    hienThiCotSerialDongCha(info.maSP, sl, isSelected);
                } else {
                    setFont(UiTheme.font(13, column == 6 ? Font.BOLD : Font.PLAIN));
                    setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.TEXT_PRIMARY);
                }
                return this;
            }

            private void hienThiCotSerialDongCha(String maSP, int sl, boolean isSelected) {
                List<String> daQuet = BanHangBUS.tachDanhSachSerial(gioHang.laySerial(maSP));
                boolean dangMo = moRongDropdownSet.contains(maSP);
                String kyHieuMo = sl > 1 ? (dangMo ? "[-] " : "[+] ") : "";

                if (sl == 1) {
                    if (!daQuet.isEmpty()) {
                        setText(daQuet.get(0));
                        setFont(UiTheme.font(12, Font.BOLD));
                        setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.BRAND_EMERALD_DARK);
                    } else if (isSelected) {
                        setText("Đang chọn — quét Serial...");
                        setFont(UiTheme.font(12, Font.BOLD));
                        setForeground(UiTheme.ACCENT_BLUE);
                    } else {
                        setText("—");
                        setFont(UiTheme.font(12, Font.PLAIN));
                        setForeground(UiTheme.TEXT_MUTED);
                    }
                    return;
                }

                // SL > 1: hiển thị ký hiệu dropdown [+] / [-] + tiến độ + danh sách phân cách dấu phẩy
                if (!daQuet.isEmpty()) {
                    setText(kyHieuMo + "(" + daQuet.size() + "/" + sl + ") " + String.join(", ", daQuet));
                    setFont(UiTheme.font(12, Font.BOLD));
                    setForeground(isSelected ? UiTheme.TEXT_ROW_SELECTED : UiTheme.BRAND_EMERALD_DARK);
                    setToolTipText(taoTooltipSerial(maSP, sl));
                } else if (isSelected) {
                    setText(kyHieuMo + "Quét liên tiếp (0/" + sl + ")");
                    setFont(UiTheme.font(12, Font.BOLD));
                    setForeground(UiTheme.ACCENT_BLUE);
                    setToolTipText("Quét liên tiếp " + sl + " lần hoặc nhấp [+] để xổ xuống từng máy");
                } else {
                    setText(kyHieuMo + "Chi tiết từng máy (0/" + sl + ")");
                    setFont(UiTheme.font(12, Font.PLAIN));
                    setForeground(UiTheme.TEXT_MUTED);
                    setToolTipText("Nhấp vào dòng để quét liên tiếp hoặc nhấp [+] để xổ xuống từng sản phẩm");
                }
            }
        };

        for (int i = 0; i < doRong.length; i++) {
            tblGioHang.getColumnModel().getColumn(i).setPreferredWidth(doRong[i]);
            tblGioHang.getColumnModel().getColumn(i).setCellRenderer(boVeGio);
        }

        tblGioHang.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                int row = tblGioHang.rowAtPoint(e.getPoint());
                int col = tblGioHang.columnAtPoint(e.getPoint());
                if (row < 0 || row >= dsDongGio.size()) {
                    return;
                }
                xuLyClickDongGioHang(row, col, e.getClickCount());
            }
        });
    }

    private void xuLyClickDongGioHang(int row, int col, int soLanClick) {
        DongGioHienThi info = dsDongGio.get(row);
        if (col == 2 && !info.laDongCon) {
            return; // Nhường cho ô sửa số lượng trực tiếp
        }

        if (info.laDongCon) {
            if (col == 4 && !gioHang.laySerialTaiViTri(info.maSP, info.viTriMay).isEmpty()) {
                BanHangBUS.xoaSerialTaiViTri(gioHang, info.maSP, info.viTriMay);
                maSPDangChon = info.maSP;
                viTriMayDangChon = info.viTriMay;
                capNhatBangGioHang();
                khoiPhucChonDongGio();
                hienThiThongDiep("Đã xóa Serial của " + info.maSP + " (Máy #" + (info.viTriMay + 1) + ")", true);
                duaConTroVeOQuetMa();
                return;
            }
            maSPDangChon = info.maSP;
            viTriMayDangChon = info.viTriMay;
            tblGioHang.repaint();
            SanPham sp = timSanPhamTheoMa(info.maSP);
            String ten = sp == null ? info.maSP : sp.getTenSP();
            hienThiThongDiep("Đang chọn: " + ten + " — Sản phẩm #" + (info.viTriMay + 1) + " (hãy quét Serial/IMEI)", true);
            duaConTroVeOQuetMa();
            return;
        }

        // Dòng cha: nếu SL > 1 và nhấn vào nút [+] / [-] (cột 0 hoặc cột 3) hoặc double-click -> bật/tắt dropdown
        int sl = gioHang.laySoLuong(info.maSP);
        boolean nhanVaoDropdown = sl > 1 && (col == 0 || col == 3 || soLanClick == 2);
        maSPDangChon = info.maSP;
        viTriMayDangChon = null;

        if (nhanVaoDropdown) {
            if (moRongDropdownSet.contains(info.maSP)) {
                moRongDropdownSet.remove(info.maSP);
            } else {
                moRongDropdownSet.add(info.maSP);
            }
            capNhatBangGioHang();
            khoiPhucChonDongGio();
        } else {
            tblGioHang.repaint();
        }

        SanPham sp = timSanPhamTheoMa(info.maSP);
        String ten = sp == null ? info.maSP : sp.getTenSP();
        int daCo = BanHangBUS.demSoSerial(gioHang.laySerial(info.maSP));
        hienThiThongDiep("Đang chọn: " + ten + " — quét Serial (" + daCo + "/" + sl + ")", true);
        duaConTroVeOQuetMa();
    }

    private String taoTooltipSerial(String maSP, int sl) {
        List<String> slots = gioHang.layDanhSachSerialTungMay(maSP);
        StringBuilder html = new StringBuilder("<html><b>").append(maSP).append(" (SL: ").append(sl).append("):</b>");
        for (int i = 0; i < slots.size(); i++) {
            String sn = slots.get(i);
            html.append("<br>• Sản phẩm #").append(i + 1).append(": ")
                    .append(sn.isEmpty() ? "<i>Chưa quét</i>" : "<code>" + sn + "</code>");
        }
        return html.append("</html>").toString();
    }

    /** Chọn chính xác các máy cần loại bỏ nếu giảm SL sẽ làm mất Serial đã quét. */
    private boolean capNhatSoLuongAnToan(String maSP, int slMoi) {
        int slCu = gioHang.laySoLuong(maSP);
        if (slMoi >= slCu || !gioHang.canChonMayLoaiBo(maSP, slMoi)) {
            gioHang.datSoLuong(maSP, slMoi);
            return true;
        }

        // Không nhận thêm mã từ camera hoặc bộ hẹn giờ trong khi hộp thoại đang mở.
        boHenGioTuDongQuet.stop();
        dongCamera();
        List<String> slots = new ArrayList<>(gioHang.layDanhSachSerialTungMay(maSP));
        String[] nhan = new String[slots.size()];
        for (int i = 0; i < slots.size(); i++) {
            nhan[i] = "Máy #" + (i + 1) + " — "
                    + (slots.get(i).isBlank() ? "Chưa quét Serial" : slots.get(i));
        }
        JList<String> danhSach = new JList<>(nhan);
        danhSach.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        danhSach.setVisibleRowCount(Math.min(8, nhan.length));
        danhSach.setFont(UiTheme.font(13, Font.PLAIN));
        JScrollPane scroll = new JScrollPane(danhSach);
        scroll.setPreferredSize(new Dimension(440, Math.min(220, 28 * nhan.length + 8)));
        int canLoai = slCu - slMoi;
        SanPham sp = timSanPhamTheoMa(maSP);
        String ten = sp == null ? maSP : sp.getTenSP();

        while (true) {
            int chon = JOptionPane.showConfirmDialog(this,
                    new Object[]{ten + ": giảm từ " + slCu + " xuống " + slMoi + " máy.",
                        "Chọn đúng " + canLoai + " máy cần loại khỏi giỏ (Ctrl/Shift để chọn nhiều).",
                        "Serial của các máy được chọn sẽ bị xóa khỏi đơn.", scroll},
                    "Xác nhận thiết bị cần loại bỏ", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (chon != JOptionPane.OK_OPTION) {
                return false;
            }
            int[] viTri = danhSach.getSelectedIndices();
            if (viTri.length != canLoai) {
                UiTheme.hienThiCanhBao(this, "Bạn cần chọn đúng " + canLoai + " máy.");
                continue;
            }
            // Nếu giỏ đã thay đổi từ một sự kiện khác, không áp dụng lựa chọn cũ.
            if (gioHang.laySoLuong(maSP) != slCu
                    || !slots.equals(gioHang.layDanhSachSerialTungMay(maSP))) {
                UiTheme.hienThiCanhBao(this, "Giỏ hàng đã thay đổi. Vui lòng thực hiện lại.");
                return false;
            }
            List<Integer> dsLoai = new ArrayList<>();
            for (int i : viTri) {
                dsLoai.add(i);
            }
            gioHang.giamSoLuongTheoMay(maSP, slMoi, dsLoai);
            return true;
        }
    }

    private void ganSuKienSuaSoLuong() {
        mdlGioHang.addTableModelListener(e -> {
            if (dangCapNhatBang || e.getType() != TableModelEvent.UPDATE || e.getColumn() != 2) {
                return;
            }
            int row = e.getFirstRow();
            if (row < 0 || row >= dsDongGio.size() || dsDongGio.get(row).laDongCon) {
                return;
            }
            String maSP = dsDongGio.get(row).maSP;
            String giaTriNhap = String.valueOf(mdlGioHang.getValueAt(row, 2));
            try {
                int slMoi = BanHangBUS.kiemTraSoLuongNhap(timSanPhamTheoMa(maSP), giaTriNhap);
                int slCu = gioHang.laySoLuong(maSP);
                if (!capNhatSoLuongAnToan(maSP, slMoi)) {
                    hienThiThongDiep("Đã hủy thay đổi số lượng. Giữ nguyên giỏ hàng và Serial.", true);
                } else {
                    // Vị trí máy có thể dịch chuyển khi giảm SL, yêu cầu chọn lại máy trước khi quét.
                    if (slMoi < slCu && maSP.equalsIgnoreCase(maSPDangChon)) {
                        viTriMayDangChon = null;
                    }
                    if (slMoi <= 1) {
                        moRongDropdownSet.remove(maSP);
                        if (maSP.equalsIgnoreCase(maSPDangChon)) {
                            viTriMayDangChon = null;
                        }
                    } else if (maSP.equalsIgnoreCase(maSPDangChon)
                            && viTriMayDangChon != null && viTriMayDangChon >= slMoi) {
                        viTriMayDangChon = null;
                    }
                }
            } catch (IllegalArgumentException ex) {
                UiTheme.hienThiCanhBao(this, ex.getMessage());
            }
            SwingUtilities.invokeLater(() -> {
                capNhatBangGioHang();
                khoiPhucChonDongGio();
                duaConTroVeOQuetMa();
            });
        });
    }

    /**
     * Bắt mọi luồng phím từ điện thoại/máy quét ngay cả khi con trỏ vừa bấm bảng hoặc nút khác,
     * đảm bảo mã luôn đi thẳng vào thanh quét ở trên và không bị JTable nuốt phím Enter.
     */
    private boolean xuLyPhimToanManHinh(KeyEvent e) {
        if (!isShowing() || e.isControlDown() || e.isAltDown() || e.isMetaDown()) {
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

        if (e.getID() == KeyEvent.KEY_PRESSED
                && (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_TAB)) {
            if (!daXuLyOQuet && !txtQuetMa.getText().trim().isEmpty()) {
                e.consume();
                xuLyQuetTuONhap(false);
                return true;
            }
            return false;
        }

        if (e.getID() == KeyEvent.KEY_TYPED) {
            char c = e.getKeyChar();
            if (c >= 32 && c != 127) {
                txtQuetMa.requestFocusInWindow();
                String hienTai = daXuLyOQuet ? "" : txtQuetMa.getText();
                daXuLyOQuet = false;
                dangCapNhatOQuet = true;
                try {
                    txtQuetMa.setText(hienTai + c);
                    txtQuetMa.setCaretPosition(txtQuetMa.getText().length());
                } finally {
                    dangCapNhatOQuet = false;
                }
                ghiNhanThayDoiOQuet(1);
                return true;
            }
        }
        return false;
    }

    public void taiLaiHienThi() {
        moRongDropdownSet.retainAll(gioHang.getSoLuongMap().keySet());
        if (maSPDangChon != null && gioHang.laySoLuong(maSPDangChon) <= 0) {
            maSPDangChon = null;
            viTriMayDangChon = null;
        }
        locSanPham();
        capNhatBangGioHang();
        khoiPhucChonDongGio();
        duaConTroVeOQuetMa();
    }

    public void duaConTroVeOQuetMa() {
        SwingUtilities.invokeLater(() -> {
            if (!tblGioHang.isEditing()) {
                txtQuetMa.requestFocusInWindow();
                if (daXuLyOQuet && !txtQuetMa.getText().isEmpty()) {
                    txtQuetMa.selectAll();
                }
            }
        });
    }

    public void themSanPhamDangChonVaoGio() {
        int dong = tblSanPham.getSelectedRow();
        if (dong < 0 || dong >= dsSanPhamHienThi.size()) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một sản phẩm bên trái để thêm.");
            return;
        }
        themSanPhamThuCong(dsSanPhamHienThi.get(dong));
    }

    private void xoaSerialDongDangChon() {
        ketThucSuaO();
        if (maSPDangChon == null || gioHang.laySoLuong(maSPDangChon) <= 0) {
            UiTheme.hienThiThongBao(this, "Hãy nhấn chọn dòng sản phẩm hoặc dòng máy con cần xóa Serial.");
            return;
        }
        if (viTriMayDangChon != null) {
            BanHangBUS.xoaSerialTaiViTri(gioHang, maSPDangChon, viTriMayDangChon);
        } else {
            gioHang.datSerial(maSPDangChon, "");
        }
        capNhatBangGioHang();
        khoiPhucChonDongGio();
        duaConTroVeOQuetMa();
    }

    public void xoaMonDangChon() {
        ketThucSuaO();
        int dong = tblGioHang.getSelectedRow();
        if (dong < 0 || dong >= dsDongGio.size()) {
            return;
        }
        DongGioHienThi info = dsDongGio.get(dong);
        if (info.laDongCon) {
            BanHangBUS.xoaSerialTaiViTri(gioHang, info.maSP, info.viTriMay);
        } else {
            gioHang.xoaMon(info.maSP);
            moRongDropdownSet.remove(info.maSP);
            if (info.maSP.equalsIgnoreCase(maSPDangChon)) {
                maSPDangChon = null;
                viTriMayDangChon = null;
            }
        }
        capNhatBangGioHang();
        khoiPhucChonDongGio();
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
            }
        }
        SanPhamBUS.sapXepDanhSach(dsSanPhamHienThi, String.valueOf(cmbSapXep.getSelectedItem()));
        for (SanPham sp : dsSanPhamHienThi) {
            mdlSanPham.addRow(new Object[]{
                sp.getMaSP(), sp.getTenSP(), sp.getDanhMuc().getTenHienThi(),
                UiTheme.dinhDangTien(sp.getGiaNiemYet()), sp.getSoLuongCoTheBan(),
                sp.getTinhTrang().getTenHienThi()
            });
        }
    }

    /** Điểm nhận mã quét trực tiếp từ Camera hoặc thanh tìm kiếm. */
    public String nhanMaQuetTrucTiep(String maQuet) {
        String maSach = maQuet == null ? "" : maQuet.trim();
        if (maSach.isEmpty()) {
            return "";
        }
        hienThiMaTrenOQuet(maSach);
        String kq = thucThiMaQuet(maSach);
        duaConTroVeOQuetMa();
        return kq;
    }

    private void xuLyQuetTuONhap(boolean tuDong) {
        boHenGioTuDongQuet.stop();
        demKyTuNhanh = 0;
        vuaDanChuoiQuet = false;

        if (tuDong && daXuLyOQuet) {
            return;
        }
        // Chặn phím Enter đi kèm đến trễ ngay sau khi bộ tự động vừa xử lý cùng 1 lượt quét
        if (!tuDong && daXuLyOQuet && (System.currentTimeMillis() - mocXuLyCuoiMs) < 500L) {
            return;
        }

        String maQuet = txtQuetMa.getText().trim();
        if (maQuet.isEmpty()) {
            return;
        }
        hienThiMaTrenOQuet(maQuet);
        thucThiMaQuet(maQuet);
        duaConTroVeOQuetMa();
    }

    /** Giữ hiển thị mã vừa quét ngay trên thanh quét ở trên (bôi đen sẵn để lần quét sau tự thay thế). */
    private void hienThiMaTrenOQuet(String maQuet) {
        dangCapNhatOQuet = true;
        try {
            txtQuetMa.setText(maQuet);
            txtQuetMa.selectAll();
        } finally {
            dangCapNhatOQuet = false;
        }
        daXuLyOQuet = true;
        mocXuLyCuoiMs = System.currentTimeMillis();
    }

    private String thucThiMaQuet(String maQuet) {
        try {
            boolean dangChonOTrong = (maSPDangChon != null && viTriMayDangChon != null
                    && gioHang.laySerialTaiViTri(maSPDangChon, viTriMayDangChon).isEmpty());

            KetQuaQuetDTO kq = BanHangBUS.xuLyMaQuetHaiBuoc(
                    dsTatCaSanPham, gioHang, maQuet, maSPDangChon, viTriMayDangChon);

            if (kq.isThanhCong()) {
                if (kq.getLoaiMa() == LoaiMaQuet.MA_SAN_PHAM) {
                    maSPDangChon = null;
                    viTriMayDangChon = null;
                    hienThiNoiBatSanPhamBenTrai(kq.getMaSP());
                    capNhatBangGioHang();
                    tblGioHang.clearSelection();
                } else {
                    if (dangChonOTrong && moRongDropdownSet.contains(maSPDangChon)) {
                        viTriMayDangChon = timViTriMayTrongTiepTheo(maSPDangChon);
                    }
                    capNhatBangGioHang();
                    khoiPhucChonDongGio();
                }
                hienThiThongDiep(kq.getThongDiep(), true);
                Toolkit.getDefaultToolkit().beep();
            } else {
                hienThiThongDiep(kq.getThongDiep(), false);
                Toolkit.getDefaultToolkit().beep();
            }
            return kq.getThongDiep();
        } catch (IllegalArgumentException ex) {
            hienThiThongDiep(ex.getMessage(), false);
            Toolkit.getDefaultToolkit().beep();
            return ex.getMessage();
        }
    }

    /** Cuộn và tô sáng đúng sản phẩm vừa quét ngay trong bảng Danh sách sản phẩm bên trái. */
    private void hienThiNoiBatSanPhamBenTrai(String maSP) {
        if (maSP == null) {
            return;
        }
        int viTri = timViTriTrongDanhSachTrai(maSP);
        if (viTri < 0) {
            txtTimKiem.setText("");
            cmbDanhMuc.setSelectedIndex(0);
            cmbTinhTrang.setSelectedIndex(0);
            locSanPham();
            viTri = timViTriTrongDanhSachTrai(maSP);
        }
        if (viTri >= 0) {
            tblSanPham.setRowSelectionInterval(viTri, viTri);
            Rectangle rect = tblSanPham.getCellRect(viTri, 0, true);
            tblSanPham.scrollRectToVisible(rect);
        }
    }

    private int timViTriTrongDanhSachTrai(String maSP) {
        for (int i = 0; i < dsSanPhamHienThi.size(); i++) {
            if (maSP.equalsIgnoreCase(dsSanPhamHienThi.get(i).getMaSP())) {
                return i;
            }
        }
        return -1;
    }

    private Integer timViTriMayTrongTiepTheo(String maSP) {
        List<String> slots = gioHang.layDanhSachSerialTungMay(maSP);
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).isEmpty()) {
                return i;
            }
        }
        return null;
    }

    private void hienThiThongDiep(String thongDiep, boolean thanhCong) {
        lblSanPhamVuaThem.setText(thongDiep);
        lblSanPhamVuaThem.setForeground(thanhCong ? UiTheme.BRAND_EMERALD_DARK : UiTheme.DANGER_RED);
    }

    private boolean themSanPhamThuCong(SanPham sp) {
        int slMoi = gioHang.laySoLuong(sp.getMaSP()) + 1;
        try {
            BanHangBUS.kiemTraSoLuongHopLe(sp, slMoi);
            gioHang.datSoLuong(sp.getMaSP(), slMoi);
            maSPDangChon = null;
            viTriMayDangChon = null;
            capNhatBangGioHang();
            tblGioHang.clearSelection();
            hienThiThongDiep("Đã thêm: " + sp.getTenSP() + " (SL: " + slMoi + ")", true);
            return true;
        } catch (IllegalArgumentException ex) {
            UiTheme.hienThiCanhBao(this, sp.getTenSP() + ": " + ex.getMessage());
            return false;
        }
    }

    private void capNhatBangGioHang() {
        dangCapNhatBang = true;
        try {
            mdlGioHang.setRowCount(0);
            dsDongGio.clear();
            if (gioHang.isRong()) {
                lblTongTamTinh.setText("0 đ");
                btnTiepTuc.setEnabled(false);
                return;
            }
            BaoGiaDTO bg = BanHangBUS.tinhGia(dsTatCaSanPham, gioHang.getSoLuongMap(),
                    gioHang.getKhachHang(), "", false, LocalDateTime.now());
            for (BaoGiaDTO.DongBaoGia d : bg.getDanhSachDong()) {
                String maSP = d.getMaSP();
                int sl = d.getSoLuong();
                boolean dangMo = sl > 1 && moRongDropdownSet.contains(maSP);
                String hienThiMa = sl > 1 ? ((dangMo ? "[-] " : "[+] ") + maSP) : maSP;

                BigDecimal tongGiam = d.getGiamKhuyenMai().add(d.getGiamDiem());
                dsDongGio.add(new DongGioHienThi(maSP, false, -1));
                mdlGioHang.addRow(new Object[]{
                    hienThiMa, d.getTenSP(), sl, gioHang.laySerial(maSP),
                    UiTheme.dinhDangTien(d.getDonGia()), UiTheme.dinhDangTien(tongGiam),
                    UiTheme.dinhDangTien(d.getTienThucTra())
                });

                if (dangMo) {
                    List<String> slots = gioHang.layDanhSachSerialTungMay(maSP);
                    for (int i = 0; i < slots.size(); i++) {
                        dsDongGio.add(new DongGioHienThi(maSP, true, i));
                        mdlGioHang.addRow(new Object[]{
                            "", "   • Sản phẩm #" + (i + 1), "", slots.get(i),
                            slots.get(i).isEmpty() ? "" : "× Xóa Serial", "", ""
                        });
                    }
                }
            }
            lblTongTamTinh.setText(UiTheme.dinhDangTien(bg.getTienCanThanhToan()));
            btnTiepTuc.setEnabled(true);
        } catch (Exception ex) {
            UiTheme.hienThiCanhBao(this, ex.getMessage());
        } finally {
            dangCapNhatBang = false;
        }
    }

    private void khoiPhucChonDongGio() {
        if (maSPDangChon == null) {
            tblGioHang.clearSelection();
            return;
        }
        for (int i = 0; i < dsDongGio.size(); i++) {
            DongGioHienThi info = dsDongGio.get(i);
            if (!maSPDangChon.equalsIgnoreCase(info.maSP)) {
                continue;
            }
            if (viTriMayDangChon == null && !info.laDongCon) {
                tblGioHang.setRowSelectionInterval(i, i);
                return;
            }
            if (viTriMayDangChon != null && info.laDongCon && info.viTriMay == viTriMayDangChon) {
                tblGioHang.setRowSelectionInterval(i, i);
                return;
            }
        }
        tblGioHang.clearSelection();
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
