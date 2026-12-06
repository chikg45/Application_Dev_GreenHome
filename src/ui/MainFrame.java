package ui;

import bus.DangNhapBUS;
import bus.ThongKeBUS;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.Box;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRootPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.text.JTextComponent;
import ui.theme.UiTheme;
import util.HoTroPhimTat;
import util.PhienDangNhap;
import util.QuanLyHoanTac;

/**
 * Khung cua so chinh cua he thong Green Home (Studio Light Mode).
 * Gom Sidebar ben trai, Header bar phia tren, CardLayout noi dung va phim tat toan cuc.
 */
public class MainFrame extends JFrame {

    private static final Map<String, String> ICON_MENU = Map.ofEntries(
            Map.entry("Tổng quan", "grid"),
            Map.entry("Bán hàng", "cart"),
            Map.entry("Hóa đơn", "clipboard"),
            Map.entry("Khách hàng", "users"),
            Map.entry("Sản phẩm", "box"),
            Map.entry("Thương hiệu", "tag"),
            Map.entry("Khuyến mãi", "tag"),
            Map.entry("Đổi / trả", "return"),
            Map.entry("Lịch làm việc", "calendar"),
            Map.entry("Thống kê", "chart"),
            Map.entry("Nhân viên", "users"));

    private final String tenNguoiDung;
    private final boolean laQuanLy;
    private final ThongKeBUS thongKeBUS = new ThongKeBUS();

    private final CardLayout crdLayout = new CardLayout();
    private final JPanel pnlCard = new JPanel(crdLayout);
    private final Map<String, JButton> btnMenuMap = new LinkedHashMap<>();
    private final Map<String, JPanel> pnlTrangMap = new LinkedHashMap<>();
    private final Set<String> trangDaMo = new HashSet<>();
    private final JLabel lblTieuDeTrang = UiTheme.taoNhanTrai("Tổng quan", 18, Font.BOLD, UiTheme.TEXT_PRIMARY);
    private TongQuanPanel pnlTongQuan;
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO =
            DateTimeFormatter.ofPattern("HH:mm:ss  ·  dd/MM/yyyy");
    private final JLabel lblNgayGio = UiTheme.taoNhan(
            LocalDateTime.now().format(DINH_DANG_NGAY_GIO), 13, Font.BOLD, UiTheme.TEXT_MUTED);
    private final Timer boDemNgayGio;
    // Lịch sử chuyển trang chủ động; không ghi các luồng nghiệp vụ tạm thời.
    private final Deque<String> lichSuTrang = new ArrayDeque<>();
    private final JButton btnQuayVeTrang = UiTheme.taoNutPhu("← Quay lại");

    public MainFrame(String tenNguoiDung, boolean laQuanLy) {
        this.tenNguoiDung = tenNguoiDung;
        this.laQuanLy = laQuanLy;

        setTitle("Green Home - Quản lý bán hàng");
        setSize(1360, 860);
        setMinimumSize(new Dimension(1000, 650));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(UiTheme.BG_APP);
        pnlGoc.add(taoSidebar(), BorderLayout.WEST);
        pnlGoc.add(taoKhuVucChinh(), BorderLayout.CENTER);
        setContentPane(pnlGoc);

        dangKyPhimTatToanCuc();
        boDemNgayGio = new Timer(1000, e -> lblNgayGio.setText(LocalDateTime.now().format(DINH_DANG_NGAY_GIO)));
        boDemNgayGio.start();
        showPage("Tổng quan");
    }

    @Override
    public void dispose() {
        boDemNgayGio.stop();
        dongCameraBanHangNeuMo();
        super.dispose();
    }

    private void dongCameraBanHangNeuMo() {
        JPanel page = pnlTrangMap.get("Bán hàng");
        if (page instanceof BanHangPanel bh) {
            bh.dongCameraNeuDangMo();
        }
    }

    private void dangKyPhimTatToanCuc() {
        JRootPane root = getRootPane();
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();

        dangKyPhim(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), "F1",
                () -> HuongDanDialog.hienThi(MainFrame.this, lblTieuDeTrang.getText()));
        dangKyPhim(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK), "NEW",
                () -> goiHanhDongTabHienTai("THEM_MOI"));
        dangKyPhim(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "FIND",
                () -> goiHanhDongTabHienTai("TIM_KIEM"));
        dangKyPhim(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "REFRESH",
                () -> goiHanhDongTabHienTai("LAM_MOI"));
        dangKyPhim(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "DEL", () -> {
            if (!(KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() instanceof JTextComponent)) {
                goiHanhDongTabHienTai("XOA_MUC");
            }
        });
        dangKyPhim(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "UNDO", () -> {
            if (!(KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() instanceof JTextComponent)) {
                goiHanhDongTabHienTai("HOAN_TAC");
            }
        });
        dangKyPhim(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK), "SAVE",
                () -> goiHanhDongTabHienTai("LUU_THANH_TOAN"));
        dangKyPhim(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0), "F9",
                () -> goiHanhDongTabHienTai("LUU_THANH_TOAN"));

        int thuTu = 1;
        for (String tab : btnMenuMap.keySet()) {
            if (thuTu > 9) {
                break;
            }
            final int soPhim = thuTu;
            dangKyPhim(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_0 + soPhim, InputEvent.CTRL_DOWN_MASK),
                    "TAB_" + soPhim, () -> showPage(tab));
            JButton btn = btnMenuMap.get(tab);
            if (btn != null) {
                btn.setToolTipText(tab + " (Ctrl + " + soPhim + ")");
            }
            thuTu++;
        }
    }

    private void dangKyPhim(InputMap im, ActionMap am, KeyStroke ks, String ten, Runnable hanhDong) {
        im.put(ks, ten);
        am.put(ten, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { hanhDong.run(); }
        });
    }

    private void goiHanhDongTabHienTai(String hanhDong) {
        String tab = lblTieuDeTrang.getText();
        JPanel page = pnlTrangMap.get(tab);
        if (page == null) return;
        if (page instanceof HoTroPhimTat ht) {
            switch (hanhDong) {
                case "THEM_MOI" -> ht.phimThemMoi();
                case "TIM_KIEM" -> ht.phimTimKiem();
                case "LAM_MOI" -> ht.phimLamMoi();
                case "XOA_MUC" -> ht.phimXoa();
                case "HOAN_TAC" -> ht.phimHoanTac();
                case "LUU_THANH_TOAN" -> ht.phimLuuHoacThanhToan();
            }
            return;
        }
        if ("LAM_MOI".equals(hanhDong) && "Tổng quan".equals(tab) && pnlTongQuan != null) {
            pnlTongQuan.taiDuLieuTongQuan();
        } else if ("TIM_KIEM".equals(hanhDong)) {
            JTextField txt = timTextFieldDauTien(page);
            if (txt != null) { txt.requestFocusInWindow(); txt.selectAll(); }
        }
    }

    private JTextField timTextFieldDauTien(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JTextField txt && txt.isVisible() && txt.isEditable()) return txt;
            if (c instanceof Container child) {
                JTextField found = timTextFieldDauTien(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private JPanel taoSidebar() {
        JPanel pnlSidebar = new JPanel(new BorderLayout());
        pnlSidebar.setBackground(UiTheme.BG_SIDEBAR);
        pnlSidebar.setPreferredSize(new Dimension(226, 0));
        pnlSidebar.setBorder(new MatteBorder(0, 0, 0, 1, UiTheme.BORDER));

        JPanel pnlThuongHieu = new JPanel(new BorderLayout(10, 0));
        pnlThuongHieu.setOpaque(false);
        pnlThuongHieu.setBorder(new EmptyBorder(20, 16, 18, 14));
        pnlThuongHieu.add(new UiIcon.Avatar("G", UiTheme.BRAND_EMERALD, 36, 10), BorderLayout.WEST);

        JPanel pnlTenShop = UiTheme.taoBoxDoc();
        pnlTenShop.add(UiTheme.taoNhanTrai("GREEN HOME", 14, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlTenShop.add(Box.createVerticalStrut(2));
        pnlTenShop.add(UiTheme.taoNhanTrai("ĐIỆN MÁY CHO MỌI NHÀ", 10, Font.BOLD, UiTheme.BRAND_EMERALD));
        pnlThuongHieu.add(pnlTenShop, BorderLayout.CENTER);
        pnlSidebar.add(pnlThuongHieu, BorderLayout.NORTH);

        JPanel pnlDieuHuong = UiTheme.taoBoxDoc();
        pnlDieuHuong.setBorder(new EmptyBorder(10, 10, 10, 10));
        pnlDieuHuong.add(UiTheme.taoNhanTrai("  NGHIỆP VỤ CỬA HÀNG", 11, Font.BOLD, UiTheme.TEXT_SUBTLE));
        pnlDieuHuong.add(Box.createVerticalStrut(12));

        String[] mucs = {"Tổng quan", "Bán hàng", "Hóa đơn", "Khách hàng", "Sản phẩm", "Khuyến mãi", "Đổi / trả", "Lịch làm việc"};
        for (String m : mucs) themMucMenu(pnlDieuHuong, m);
        if (laQuanLy) {
            themMucMenu(pnlDieuHuong, "Thương hiệu");
            themMucMenu(pnlDieuHuong, "Thống kê");
            themMucMenu(pnlDieuHuong, "Nhân viên");
        }
        pnlDieuHuong.add(Box.createVerticalGlue());
        pnlSidebar.add(pnlDieuHuong, BorderLayout.CENTER);

        JPanel pnlFooter = UiTheme.taoBoxDoc();
        pnlFooter.setBorder(new EmptyBorder(8, 12, 16, 12));
        pnlFooter.add(UiTheme.taoFooterGuideButton("Hướng dẫn & Phím tắt (F1)",
                new UiIcon("help", UiTheme.GUIDE_BTN_TEXT, 15),
                () -> HuongDanDialog.hienThi(MainFrame.this, lblTieuDeTrang.getText())));
        pnlFooter.add(Box.createVerticalStrut(12));
        JSeparator sep = UiTheme.taoDuongKe();
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlFooter.add(sep);
        pnlFooter.add(Box.createVerticalStrut(12));

        JPanel pnlTaiKhoan = new JPanel(new BorderLayout(10, 0));
        pnlTaiKhoan.setOpaque(false);
        pnlTaiKhoan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        pnlTaiKhoan.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTaiKhoan.add(new UiIcon.Avatar(layChuCaiDau(tenNguoiDung), UiTheme.ACCENT_BLUE, 34, 10), BorderLayout.WEST);

        JPanel pnlChuTK = UiTheme.taoBoxDoc();
        JLabel lblTenTK = UiTheme.taoNhanTrai(tenNguoiDung, 12, Font.BOLD, UiTheme.TEXT_PRIMARY);
        lblTenTK.setToolTipText(tenNguoiDung);
        pnlChuTK.add(lblTenTK);
        pnlChuTK.add(Box.createVerticalStrut(2));
        pnlChuTK.add(UiTheme.taoNhanTrai(laQuanLy ? "Quản lý" : "Nhân viên bán hàng", 11, Font.PLAIN, UiTheme.TEXT_SUBTLE));
        pnlTaiKhoan.add(pnlChuTK, BorderLayout.CENTER);
        pnlTaiKhoan.add(taoNutIconDangXuat(16), BorderLayout.EAST);
        pnlFooter.add(pnlTaiKhoan);
        pnlFooter.add(Box.createVerticalStrut(10));

        JButton btnDoiMatKhau = UiTheme.taoNutPhu("Đổi mật khẩu");
        btnDoiMatKhau.setFont(UiTheme.font(12, Font.BOLD));
        btnDoiMatKhau.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnDoiMatKhau.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        btnDoiMatKhau.setPreferredSize(new Dimension(202, 32));
        btnDoiMatKhau.setToolTipText("Đổi mật khẩu đăng nhập của tài khoản hiện tại");
        btnDoiMatKhau.addActionListener(e -> moHopThoaiDoiMatKhau());
        pnlFooter.add(btnDoiMatKhau);
        pnlSidebar.add(pnlFooter, BorderLayout.SOUTH);
        return pnlSidebar;
    }

    private void themMucMenu(JPanel pnlDieuHuong, String ten) {
        String icon = ICON_MENU.getOrDefault(ten, "users");
        JButton btn = new JButton(ten, new UiIcon(icon, UiTheme.TEXT_SUBTLE, 17));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setIconTextGap(12);
        btn.setFont(UiTheme.font(13, Font.PLAIN));
        btn.setForeground(UiTheme.TEXT_MUTED);
        btn.setBackground(UiTheme.BG_SIDEBAR);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(0, 14, 0, 8));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setPreferredSize(new Dimension(202, 38));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> showPage(ten));
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (!ten.equals(lblTieuDeTrang.getText())) btn.setBackground(UiTheme.SIDEBAR_HOVER_BG);
            }
            @Override public void mouseExited(MouseEvent e) {
                if (!ten.equals(lblTieuDeTrang.getText())) btn.setBackground(UiTheme.BG_SIDEBAR);
            }
        });

        pnlDieuHuong.add(btn);
        pnlDieuHuong.add(Box.createVerticalStrut(3));
        btnMenuMap.put(ten, btn);

        JPanel pnlBanDau = "Tổng quan".equals(ten) ? taoTrangTongQuan() : new JPanel();
        if ("Tổng quan".equals(ten)) {
            if (pnlBanDau instanceof TongQuanPanel tq) pnlTongQuan = tq;
            trangDaMo.add(ten);
        } else {
            pnlBanDau.setBackground(UiTheme.BG_APP);
        }
        pnlTrangMap.put(ten, pnlBanDau);
        pnlCard.add(pnlBanDau, ten);
    }

    private TongQuanPanel taoTrangTongQuan() {
        return new TongQuanPanel(tenNguoiDung, laQuanLy, thongKeBUS,
                () -> { if (btnMenuMap.containsKey("Bán hàng")) showPage("Bán hàng"); },
                () -> { if (btnMenuMap.containsKey("Hóa đơn")) showPage("Hóa đơn"); },
                () -> { if (btnMenuMap.containsKey("Thống kê")) showPage("Thống kê"); },
                () -> showPage("Đổi / trả"),
                () -> showPage("Lịch làm việc"),
                () -> moSanPhamLocNhanh("SAP_HET"),
                () -> moSanPhamLocNhanh("HET_HANG"),
                () -> moSanPhamLocNhanh("TAT_CA"));
    }

    private void moSanPhamLocNhanh(String cheDo) {
        showPage("Sản phẩm");
        JPanel page = pnlTrangMap.get("Sản phẩm");
        if (page instanceof SanPhamPanel sp) {
            if ("HET_HANG".equals(cheDo)) {
                sp.locChiHetHang();
            } else if ("SAP_HET".equals(cheDo)) {
                sp.locChiSapHetHang();
            } else {
                sp.datLaiBoLocMacDinh();
            }
        }
    }

    private JPanel taoKhuVucChinh() {
        JPanel pnlChinh = new JPanel(new BorderLayout());
        pnlChinh.setBackground(UiTheme.BG_APP);

        JPanel pnlHeader = new JPanel(new BorderLayout());
        pnlHeader.setBackground(UiTheme.BG_SIDEBAR);
        pnlHeader.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER), new EmptyBorder(10, 24, 10, 24)));
        pnlHeader.setPreferredSize(new Dimension(0, 66));

        JPanel pnlHeaderTrai = UiTheme.taoBoxDoc();
        pnlHeaderTrai.add(UiTheme.taoNhanTrai("Green Home  /  " + (laQuanLy ? "Quản lý" : "Nhân viên bán hàng"),
                11, Font.PLAIN, UiTheme.TEXT_SUBTLE));
        pnlHeaderTrai.add(Box.createVerticalStrut(3));
        pnlHeaderTrai.add(lblTieuDeTrang);
        pnlHeader.add(pnlHeaderTrai, BorderLayout.WEST);

        JPanel pnlHeaderPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        pnlHeaderPhai.setOpaque(false);
        btnQuayVeTrang.setVisible(false);
        btnQuayVeTrang.addActionListener(e -> quayVeTrangTruoc());
        pnlHeaderPhai.add(btnQuayVeTrang);
        pnlHeaderPhai.add(lblNgayGio);
        pnlHeader.add(pnlHeaderPhai, BorderLayout.EAST);

        pnlChinh.add(pnlHeader, BorderLayout.NORTH);
        pnlCard.setBackground(UiTheme.BG_APP);
        pnlChinh.add(pnlCard, BorderLayout.CENTER);
        return pnlChinh;
    }

    private JButton taoNutIconDangXuat(int kichThuoc) {
        JButton btn = new JButton(new UiIcon("logout", UiTheme.TEXT_MUTED, kichThuoc));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setBorder(new EmptyBorder(6, 7, 6, 7));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setToolTipText("Đăng xuất");
        btn.addActionListener(e -> dangXuat());
        return btn;
    }

    private JPanel taoTrang(String ten) {
        return switch (ten) {
            case "Tổng quan" -> taoTrangTongQuan();
            case "Bán hàng" -> new BanHangPanel();
            case "Hóa đơn" -> new HoaDonPanel();
            case "Khách hàng" -> new KhachHangPanel();
            case "Sản phẩm" -> new SanPhamPanel(laQuanLy);
            case "Thương hiệu" -> new ThuongHieuPanel();
            case "Khuyến mãi" -> new KhuyenMaiPanel(laQuanLy);
            case "Đổi / trả" -> new DoiTraPanel(laQuanLy);
            case "Lịch làm việc" -> new LichLamViecPanel(laQuanLy, tenNguoiDung);
            case "Thống kê" -> new ThongKePanel(thongKeBUS);
            case "Nhân viên" -> new NhanVienPanel();
            default -> new JPanel();
        };
    }

    /** Chuyển trang từ menu hoặc nút tra cứu, giữ lại trang trước để quay về. */
    private void showPage(String name) {
        String truoc = lblTieuDeTrang.getText();
        if (hienThiTrang(name) && !truoc.equals(name)) {
            lichSuTrang.push(truoc);
            if (lichSuTrang.size() > 30) {
                lichSuTrang.removeLast();
            }
        }
        capNhatNutQuayLai();
    }

    private void capNhatNutQuayLai() {
        btnQuayVeTrang.setVisible(!lichSuTrang.isEmpty());
        if (!lichSuTrang.isEmpty()) {
            btnQuayVeTrang.setText("← " + lichSuTrang.peek());
        }
    }

    private void quayVeTrangTruoc() {
        if (!lichSuTrang.isEmpty() && hienThiTrang(lichSuTrang.peek())) {
            lichSuTrang.pop();
        }
        capNhatNutQuayLai();
    }

    /** Chuyển sang màn hình sở hữu chức năng khác (có nút quay lại trên thanh Header). */
    public static void chuyenTrang(Component nguon, String dich) {
        MainFrame frame = layMainFrame(nguon);
        if (frame != null) {
            frame.showPage(dich);
        } else {
            UiTheme.hienThiThongBao(nguon, "Không tìm thấy cửa sổ Green Home.");
        }
    }

    private static MainFrame layMainFrame(Component nguon) {
        java.awt.Window w = nguon instanceof java.awt.Window win ? win : SwingUtilities.getWindowAncestor(nguon);
        while (w != null && !(w instanceof MainFrame)) {
            w = w.getOwner();
        }
        return w instanceof MainFrame frame ? frame : null;
    }

    /**
     * Mở đúng màn hình sở hữu nghiệp vụ, thực hiện thao tác tại đó rồi tự quay về trang cũ (kể cả khi hủy).
     * Không tạo lại panel cũ nên giỏ hàng, bước bán hàng và bộ lọc đang dùng được giữ nguyên.
     */
    public static <T> T thucHienTaiTrang(Component nguon, String dich, Function<JPanel, T> thaoTac) {
        MainFrame frame = layMainFrame(nguon);
        if (frame == null) {
            UiTheme.hienThiThongBao(nguon, "Không tìm thấy cửa sổ Green Home.");
            return null;
        }
        String truoc = frame.lblTieuDeTrang.getText();
        if (!frame.hienThiTrang(dich)) {
            return null;
        }
        try {
            return thaoTac.apply(frame.pnlTrangMap.get(dich));
        } finally {
            if (!truoc.equals(dich)) {
                frame.hienThiTrang(truoc);
            }
            frame.capNhatNutQuayLai();
        }
    }

    private boolean hienThiTrang(String name) {
        if (!btnMenuMap.containsKey(name)) {
            UiTheme.hienThiThongBao(this, "Trang " + name + " chưa có trong menu của vai trò này.");
            return false;
        }
        boolean vuaChuyenTab = !name.equals(lblTieuDeTrang.getText());
        if (vuaChuyenTab && !"Bán hàng".equals(name)) {
            dongCameraBanHangNeuMo();
        }
        boolean lanDauMo = !trangDaMo.contains(name);
        if (lanDauMo) {
            try {
                JPanel panel = taoTrang(name);
                pnlCard.remove(pnlTrangMap.get(name));
                pnlCard.add(panel, name);
                pnlTrangMap.put(name, panel);
                trangDaMo.add(name);
            } catch (RuntimeException ex) {
                UiTheme.hienThiLoi(this, ex);
                return false;
            }
        } else if (vuaChuyenTab) {
            try {
                // Chỉ tải lại dữ liệu khi quay lại tab đã mở trước đó (tránh truy vấn 2 lần lúc mới mở)
                JPanel page = pnlTrangMap.get(name);
                if (page instanceof TongQuanPanel tq) tq.taiDuLieuTongQuan();
                else if (page instanceof BanHangPanel bh) bh.lamMoiDuLieu();
                else if (page instanceof HoaDonPanel hd) hd.lamMoiTuCSDL();
                else if (page instanceof ThuongHieuPanel th) th.lamMoiTuCSDL();
                else if (page instanceof NhanVienPanel nv) nv.lamMoiTuCSDL();
                else if (page instanceof LichLamViecPanel lich) lich.lamMoiTuCSDL();
                else if (page instanceof KhachHangPanel kh) kh.lamMoiTuCSDL();
                else if (page instanceof DoiTraPanel dt) dt.lamMoiTuCSDL();
                else if (page instanceof SanPhamPanel sp) sp.taiDuLieu();
                else if (page instanceof KhuyenMaiPanel km) km.taiDuLieu();
                else if (page instanceof ThongKePanel tk) tk.lamMoiDuLieu();
            } catch (RuntimeException ex) {
                UiTheme.hienThiLoi(this, ex);
            }
        }

        crdLayout.show(pnlCard, name);
        lblTieuDeTrang.setText(name);
        capNhatTrangThaiMenu(name);
        if (vuaChuyenTab && pnlTrangMap.get(name) instanceof SanPhamPanel sp) {
            SwingUtilities.invokeLater(sp::hienThiCanhBaoTonKhoPopup);
        }
        return true;
    }

    private void capNhatTrangThaiMenu(String trangDangChon) {
        for (Map.Entry<String, JButton> entry : btnMenuMap.entrySet()) {
            boolean selected = entry.getKey().equals(trangDangChon);
            JButton btn = entry.getValue();
            btn.setBackground(selected ? UiTheme.SIDEBAR_ACTIVE_BG : UiTheme.BG_SIDEBAR);
            btn.setForeground(selected ? UiTheme.SIDEBAR_ACTIVE_TEXT : UiTheme.TEXT_MUTED);
            btn.setFont(UiTheme.font(13, selected ? Font.BOLD : Font.PLAIN));
            btn.setBorder(selected
                    ? new CompoundBorder(new MatteBorder(0, 3, 0, 0, UiTheme.SIDEBAR_ACTIVE_ACCENT),
                            new EmptyBorder(0, 11, 0, 8))
                    : new EmptyBorder(0, 14, 0, 8));
            btn.setIcon(new UiIcon(ICON_MENU.getOrDefault(entry.getKey(), "users"),
                    selected ? UiTheme.SIDEBAR_ACTIVE_ACCENT : UiTheme.TEXT_SUBTLE, 17));
        }
    }

    private void moHopThoaiDoiMatKhau() {
        JDialog dlg = new JDialog(this, "Đổi mật khẩu tài khoản", JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(400, 310);
        dlg.setLocationRelativeTo(this);

        JPanel pnl = UiTheme.taoBoxDoc();
        pnl.setOpaque(true);
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(18, 22, 16, 22));

        JPasswordField txtCu = new JPasswordField();
        JPasswordField txtMoi = new JPasswordField();
        JPasswordField txtXacNhan = new JPasswordField();
        UiTheme.dinhDangInput(txtCu);
        UiTheme.dinhDangInput(txtMoi);
        UiTheme.dinhDangInput(txtXacNhan);

        themTruongMatKhau(pnl, "Mật khẩu hiện tại *", txtCu);
        themTruongMatKhau(pnl, "Mật khẩu mới (ít nhất 6 ký tự) *", txtMoi);
        themTruongMatKhau(pnl, "Nhập lại mật khẩu mới *", txtXacNhan);
        pnl.add(Box.createVerticalStrut(8));

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        pnlNut.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton btnHuy = UiTheme.taoNutPhu("Hủy");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu mật khẩu");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> xuLyDoiMatKhau(dlg, txtCu, txtMoi, txtXacNhan));
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnl.add(pnlNut);

        dlg.setContentPane(pnl);
        dlg.getRootPane().setDefaultButton(btnLuu);
        dlg.setVisible(true);
    }

    private void themTruongMatKhau(JPanel pnl, String nhan, JPasswordField truong) {
        truong.setAlignmentX(Component.LEFT_ALIGNMENT);
        truong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        pnl.add(UiTheme.taoNhanTrai(nhan, 12, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(4));
        pnl.add(truong);
        pnl.add(Box.createVerticalStrut(10));
    }

    private void xuLyDoiMatKhau(JDialog dlg, JPasswordField txtCu,
                                JPasswordField txtMoi, JPasswordField txtXacNhan) {
        char[] cu = txtCu.getPassword();
        char[] moi = txtMoi.getPassword();
        char[] xacNhan = txtXacNhan.getPassword();
        try {
            String maNV = PhienDangNhap.hienTai().getMaNV();
            new DangNhapBUS().doiMatKhau(maNV, cu, moi, xacNhan);
            UiTheme.hienThiThongBao(dlg, "Đổi mật khẩu thành công!");
            dlg.dispose();
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(dlg, ex);
        } finally {
            Arrays.fill(cu, '\0');
            Arrays.fill(moi, '\0');
            Arrays.fill(xacNhan, '\0');
        }
    }

    private void dangXuat() {
        int result = JOptionPane.showConfirmDialog(this, "Bạn có muốn đăng xuất không?",
                "Xác nhận đăng xuất", JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            QuanLyHoanTac.getInstance().xoaTatCa();
            new DangNhapBUS().dangXuat();
            PhienDangNhap.ketThuc();
            new LoginFrame().setVisible(true);
            dispose();
        }
    }

    private static String layChuCaiDau(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        return parts[parts.length - 1].substring(0, 1).toUpperCase();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}