package ui;

import bus.BanHangBUS;
import dto.BaoGiaDTO;
import dto.GioHangDTO;
import entity.KhachHang;
import enums.PhuongThucThanhToan;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import javax.imageio.ImageIO;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import ui.theme.UiTheme;
import util.PhienDangNhap;

/**
 * Màn hình 3 của quy trình Bán hàng: Chọn hình thức thanh toán, nhập tiền thực tế và xuất hóa đơn.
 */
public class ThanhToanPanel extends JPanel {

    private final BanHangBUS banHangBUS;
    private final GioHangDTO gioHang;
    private final Runnable khiQuayLai;
    private final java.util.function.Consumer<String> khiThanhToanXong;

    private BaoGiaDTO baoGiaChot;
    private String maHDMoi;
    private String khoaQRDangHienThi;
    private String khoaQRCanTai;
    private boolean dangDinhDangTien;
    private boolean dangThanhToan;

    private final JLabel lblMaHD = UiTheme.taoNhan("—", 14, Font.BOLD, UiTheme.ACCENT_BLUE);
    private final JLabel lblKhachHang = UiTheme.taoNhan("—", 14, Font.BOLD, UiTheme.TEXT_PRIMARY);
    private final JLabel lblSoMon = UiTheme.taoNhan("0", 14, Font.PLAIN, UiTheme.TEXT_PRIMARY);
    private final JLabel lblTongHang = UiTheme.taoNhan("0 đ", 14, Font.PLAIN, UiTheme.TEXT_PRIMARY);
    private final JLabel lblMaKM = UiTheme.taoNhan("Không áp dụng", 13, Font.BOLD, UiTheme.TEXT_MUTED);
    private final JLabel lblGiamKM = UiTheme.taoNhan("0 đ", 14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JLabel lblTruDiem = UiTheme.taoNhan("0 đ (0 điểm)", 14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JLabel lblPhaiTra = UiTheme.taoNhan("0 đ", 24, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JLabel lblDiemCong = UiTheme.taoNhan("0 điểm (Khách vãng lai)", 13, Font.BOLD, UiTheme.TEXT_MUTED);

    private final JRadioButton radTienMat = new JRadioButton("Tiền mặt", true);
    private final JRadioButton radChuyenKhoan = new JRadioButton("Chuyển khoản");

    private final JPanel pnlTienMat = new JPanel();
    private final JTextField txtTienKhachDua = new JTextField();
    private final JLabel lblTienThoi = UiTheme.taoNhanTrai("Tiền thối: 0 đ", 15, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);

    private final JPanel pnlChuyenKhoan = new JPanel();
    private final JTextField txtTienChuyenKhoan = new JTextField();
    private final JLabel lblNoiDungCK = UiTheme.taoNhanTrai("Nội dung CK: —", 12, Font.PLAIN, UiTheme.TEXT_MUTED);
    private final JLabel lblAnhQR = new JLabel("Chọn Chuyển khoản để tải mã VietQR", SwingConstants.CENTER);
    private final JCheckBox chkDaNhanCK = new JCheckBox("Tôi đã kiểm tra tiền thực tế đã vào tài khoản cửa hàng");

    private final JButton btnXacNhan = UiTheme.taoNutXanhLa("Xác nhận thanh toán");

    public ThanhToanPanel(BanHangBUS banHangBUS, GioHangDTO gioHang,
                        Runnable khiQuayLai, java.util.function.Consumer<String> khiThanhToanXong) {
        this.banHangBUS = banHangBUS;
        this.gioHang = gioHang;
        this.khiQuayLai = khiQuayLai;
        this.khiThanhToanXong = khiThanhToanXong;

        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.BG_APP);
        taoGiaoDien();
        btnXacNhan.setEnabled(false);
    }

    private void taoGiaoDien() {
        JPanel pnlGiua = new JPanel(new GridLayout(1, 2, 16, 0));
        pnlGiua.setOpaque(false);
        pnlGiua.add(taoTheTomTatChiDoc());
        pnlGiua.add(taoTheHinhThucThanhToan());
        add(pnlGiua, BorderLayout.CENTER);
        add(taoThanhDieuHuong(), BorderLayout.SOUTH);
    }

    private JPanel taoTheTomTatChiDoc() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBorder(new EmptyBorder(20, 22, 20, 22));

        pnl.add(UiTheme.taoNhanTrai("Tóm tắt hóa đơn (chỉ đọc)", 16, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnl.add(Box.createVerticalStrut(16));

        UiTheme.RoundedPanel pnlBox = new UiTheme.RoundedPanel(UiTheme.BG_ROW_ALT, UiTheme.BORDER, 10);
        pnlBox.setLayout(new BoxLayout(pnlBox, BoxLayout.Y_AXIS));
        pnlBox.setBorder(new EmptyBorder(16, 18, 16, 18));
        pnlBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlBox.add(taoDong("Mã hóa đơn:", lblMaHD));
        pnlBox.add(Box.createVerticalStrut(10));
        pnlBox.add(taoDong("Khách hàng:", lblKhachHang));
        pnlBox.add(Box.createVerticalStrut(10));
        pnlBox.add(taoDong("Số lượng sản phẩm:", lblSoMon));
        pnlBox.add(Box.createVerticalStrut(10));
        pnlBox.add(taoDong("Tổng tiền hàng:", lblTongHang));
        pnlBox.add(Box.createVerticalStrut(10));
        pnlBox.add(taoDong("Mã khuyến mãi áp dụng:", lblMaKM));
        pnlBox.add(Box.createVerticalStrut(10));
        pnlBox.add(taoDong("Giảm giá khuyến mãi:", lblGiamKM));
        pnlBox.add(Box.createVerticalStrut(10));
        pnlBox.add(taoDong("Trừ điểm tích lũy:", lblTruDiem));
        pnlBox.add(Box.createVerticalStrut(14));
        pnlBox.add(UiTheme.taoDuongKe());
        pnlBox.add(Box.createVerticalStrut(14));
        pnlBox.add(taoDong("Tổng phải trả:", lblPhaiTra));
        pnlBox.add(Box.createVerticalStrut(10));
        pnlBox.add(taoDong("Điểm tích lũy cộng thêm:", lblDiemCong));
        pnl.add(pnlBox);
        pnl.add(Box.createVerticalGlue());
        return pnl;
    }

    private JPanel taoTheHinhThucThanhToan() {
        UiTheme.RoundedPanel pnlKhung = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlKhung.setLayout(new BorderLayout());

        JPanel pnl = new JPanel();
        pnl.setOpaque(false);
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBorder(new EmptyBorder(18, 22, 18, 22));

        pnl.add(UiTheme.taoNhanTrai("Hình thức thanh toán", 16, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnl.add(Box.createVerticalStrut(10));

        ButtonGroup grp = new ButtonGroup();
        grp.add(radTienMat);
        grp.add(radChuyenKhoan);
        dinhDangRadio(radTienMat);
        dinhDangRadio(radChuyenKhoan);

        JPanel pnlChonPT = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        pnlChonPT.setOpaque(false);
        pnlChonPT.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlChonPT.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        pnlChonPT.add(radTienMat);
        pnlChonPT.add(radChuyenKhoan);
        pnl.add(pnlChonPT);
        pnl.add(Box.createVerticalStrut(12));

        cauHinhKhuTienMat();
        cauHinhKhuChuyenKhoan();
        pnl.add(pnlTienMat);
        pnl.add(pnlChuyenKhoan);
        pnl.add(Box.createVerticalGlue());

        radTienMat.addActionListener(e -> {
            // Đổi sang tiền mặt thì hủy xác nhận chuyển khoản cũ, tránh tái sử dụng xác nhận sai phương thức.
            chkDaNhanCK.setSelected(false);
            capNhatKhuVucPhuongThuc();
        });
        radChuyenKhoan.addActionListener(e -> capNhatKhuVucPhuongThuc());

        JScrollPane sp = new JScrollPane(pnl);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        pnlKhung.add(sp, BorderLayout.CENTER);
        return pnlKhung;
    }

    private void cauHinhKhuTienMat() {
        pnlTienMat.setOpaque(false);
        pnlTienMat.setLayout(new BoxLayout(pnlTienMat, BoxLayout.Y_AXIS));
        pnlTienMat.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.dinhDangInput(txtTienKhachDua);
        txtTienKhachDua.setFont(UiTheme.font(16, Font.BOLD));
        txtTienKhachDua.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtTienKhachDua.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtTienKhachDua.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (!Character.isDigit(c) && c != KeyEvent.VK_BACK_SPACE && c != KeyEvent.VK_DELETE) {
                    e.consume();
                }
            }
        });
        UiTheme.khiThayDoiText(txtTienKhachDua, this::xuLyKhiSuaTienKhachDua);

        // Dãy nút bấm chọn mệnh giá nhanh & thao tác nhanh
        JPanel pnlMenhGia = new JPanel(new GridLayout(2, 3, 8, 8));
        pnlMenhGia.setOpaque(false);
        pnlMenhGia.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlMenhGia.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        pnlMenhGia.add(taoNutMenhGia("+50k", 50_000L));
        pnlMenhGia.add(taoNutMenhGia("+100k", 100_000L));
        pnlMenhGia.add(taoNutMenhGia("+200k", 200_000L));
        pnlMenhGia.add(taoNutMenhGia("+500k", 500_000L));
        pnlMenhGia.add(taoNutMenhGia("+1 triệu", 1_000_000L));
        pnlMenhGia.add(taoNutMenhGia("+5 triệu", 5_000_000L));

        JPanel pnlTienIch = new JPanel(new GridLayout(1, 2, 8, 0));
        pnlTienIch.setOpaque(false);
        pnlTienIch.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTienIch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        JButton btnDungSoTien = UiTheme.taoNutPhu("Khách đưa đúng tiền");
        btnDungSoTien.setToolTipText("Điền nhanh số tiền phải trả khi khách đưa đúng số tiền này.");
        JButton btnXoa0 = UiTheme.taoNutPhu("Đặt về 0");
        btnDungSoTien.addActionListener(e -> {
            if (baoGiaChot != null) {
                datSoTienKhachDua(baoGiaChot.getTienCanThanhToan().setScale(0, RoundingMode.HALF_UP).longValue());
            }
        });
        btnXoa0.addActionListener(e -> {
            datSoTienKhachDua(0L);
            txtTienKhachDua.requestFocusInWindow();
        });
        pnlTienIch.add(btnDungSoTien);
        pnlTienIch.add(btnXoa0);

        txtTienKhachDua.setToolTipText("Nhập số tiền mặt thực tế khách đã giao. Ô này để trống mặc định để tránh xác nhận nhầm.");
        pnlTienMat.add(UiTheme.taoNhanTrai("Tiền mặt khách thực trả (VNĐ):",
                13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnlTienMat.add(Box.createVerticalStrut(6));
        pnlTienMat.add(txtTienKhachDua);
        pnlTienMat.add(Box.createVerticalStrut(10));
        pnlTienMat.add(UiTheme.taoNhanTrai("Chọn nhanh mệnh giá tiền khách đưa:", 12, Font.BOLD, UiTheme.TEXT_MUTED));
        pnlTienMat.add(Box.createVerticalStrut(6));
        pnlTienMat.add(pnlMenhGia);
        pnlTienMat.add(Box.createVerticalStrut(8));
        pnlTienMat.add(pnlTienIch);
        pnlTienMat.add(Box.createVerticalStrut(14));
        pnlTienMat.add(lblTienThoi);
    }

    private JButton taoNutMenhGia(String nhan, long menhGiaCongThem) {
        JButton btn = UiTheme.taoNutPhu(nhan);
        btn.setFont(UiTheme.font(13, Font.BOLD));
        btn.setForeground(UiTheme.BRAND_EMERALD_DARK);
        btn.addActionListener(e -> {
            long hienTai = docSoTienNguyen(txtTienKhachDua.getText());
            // Nếu ô đang giữ mặc định đúng bằng tiền phải trả thì bấm mệnh giá đầu tiên sẽ tính mới từ 0 hoặc cộng dồn thông minh:
            // Cộng thẳng mệnh giá vào số hiện tại (nhân viên muốn nhập từ đầu chỉ cần bấm [Đặt về 0] rồi bấm +500k, +200k...)
            long moi = Math.min(999_999_999_999L, hienTai + menhGiaCongThem);
            datSoTienKhachDua(moi);
        });
        return btn;
    }

    private void datSoTienKhachDua(long soTien) {
        dangDinhDangTien = true;
        try {
            txtTienKhachDua.setText(dinhDangHangNghin(Math.max(0L, soTien)));
            txtTienKhachDua.setCaretPosition(txtTienKhachDua.getText().length());
        } finally {
            dangDinhDangTien = false;
        }
        capNhatTienThoi();
    }

    private void xuLyKhiSuaTienKhachDua() {
        if (dangDinhDangTien) {
            return;
        }
        String goc = txtTienKhachDua.getText();
        int caretGoc = txtTienKhachDua.getCaretPosition();
        int soChuSoTruocCaret = 0;
        for (int i = 0; i < Math.min(caretGoc, goc.length()); i++) {
            if (Character.isDigit(goc.charAt(i))) {
                soChuSoTruocCaret++;
            }
        }
        String chiSo = goc.replaceAll("\\D", "");
        if (chiSo.length() > 12) {
            chiSo = chiSo.substring(0, 12);
        }
        String daDinhDang = chiSo.isEmpty() ? "" : dinhDangHangNghin(Long.parseLong(chiSo));
        if (!daDinhDang.equals(goc)) {
            final String textMoi = daDinhDang;
            final int mucChuSo = soChuSoTruocCaret;
            SwingUtilities.invokeLater(() -> {
                dangDinhDangTien = true;
                try {
                    txtTienKhachDua.setText(textMoi);
                    int caretMoi = timViTriConTroTheoChuSo(textMoi, mucChuSo);
                    txtTienKhachDua.setCaretPosition(Math.min(caretMoi, textMoi.length()));
                } finally {
                    dangDinhDangTien = false;
                }
                capNhatTienThoi();
            });
        } else {
            capNhatTienThoi();
        }
    }

    private static int timViTriConTroTheoChuSo(String chuoi, int soChuSo) {
        if (soChuSo <= 0) {
            return 0;
        }
        int dem = 0;
        for (int i = 0; i < chuoi.length(); i++) {
            if (Character.isDigit(chuoi.charAt(i))) {
                dem++;
                if (dem == soChuSo) {
                    return i + 1;
                }
            }
        }
        return chuoi.length();
    }

    private static long docSoTienNguyen(String chuoi) {
        if (chuoi == null) {
            return 0L;
        }
        String chiSo = chuoi.replaceAll("\\D", "");
        if (chiSo.isEmpty()) {
            return 0L;
        }
        if (chiSo.length() > 12) {
            chiSo = chiSo.substring(0, 12);
        }
        return Long.parseLong(chiSo);
    }

    private static String dinhDangHangNghin(long so) {
        String s = Long.toString(Math.max(0L, so));
        StringBuilder sb = new StringBuilder();
        int dem = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            if (dem > 0 && dem % 3 == 0) {
                sb.append('.');
            }
            sb.append(s.charAt(i));
            dem++;
        }
        return sb.reverse().toString();
    }

    private void cauHinhKhuChuyenKhoan() {
        pnlChuyenKhoan.setOpaque(false);
        pnlChuyenKhoan.setLayout(new BoxLayout(pnlChuyenKhoan, BoxLayout.Y_AXIS));
        pnlChuyenKhoan.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlChuyenKhoan.setVisible(false);

        UiTheme.dinhDangInput(txtTienChuyenKhoan);
        txtTienChuyenKhoan.setEditable(false);
        txtTienChuyenKhoan.setBackground(UiTheme.BG_ROW_ALT);
        txtTienChuyenKhoan.setToolTipText("Số tiền chuyển khoản được khóa khớp đúng tổng tiền cần thanh toán và mã VietQR");
        txtTienChuyenKhoan.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtTienChuyenKhoan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        UiTheme.RoundedPanel pnlKhungQR = new UiTheme.RoundedPanel(UiTheme.BG_ROW_ALT, UiTheme.BORDER, 10);
        pnlKhungQR.setLayout(new BoxLayout(pnlKhungQR, BoxLayout.Y_AXIS));
        pnlKhungQR.setBorder(new EmptyBorder(10, 14, 10, 14));
        pnlKhungQR.setAlignmentX(Component.LEFT_ALIGNMENT);

        String thongTinTK = "Ngân hàng: " + BanHangBUS.VIETQR_TEN_NGAN_HANG
                + "  ·  STK: " + BanHangBUS.VIETQR_SO_TAI_KHOAN
                + "  ·  Người nhận: " + BanHangBUS.VIETQR_CHU_TAI_KHOAN;
        pnlKhungQR.add(UiTheme.taoNhanTrai(thongTinTK, 12, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlKhungQR.add(Box.createVerticalStrut(3));
        pnlKhungQR.add(lblNoiDungCK);
        pnlKhungQR.add(Box.createVerticalStrut(8));

        lblAnhQR.setFont(UiTheme.font(12, Font.PLAIN));
        lblAnhQR.setForeground(UiTheme.TEXT_MUTED);
        lblAnhQR.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblAnhQR.setPreferredSize(new Dimension(300, 356));
        JPanel pnlAnhGiua = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        pnlAnhGiua.setOpaque(false);
        pnlAnhGiua.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlAnhGiua.add(lblAnhQR);
        pnlKhungQR.add(pnlAnhGiua);
        pnlKhungQR.add(Box.createVerticalStrut(8));

        JButton btnTaiLaiQR = UiTheme.taoNutPhu("Tải lại mã QR");
        btnTaiLaiQR.addActionListener(e -> {
            khoaQRDangHienThi = null;
            khoaQRCanTai = null;
            taiMaVietQR();
        });
        JButton btnPhongToQR = UiTheme.taoNutPhu("Phóng to mã QR");
        btnPhongToQR.addActionListener(e -> moHopThoaiPhongToQR());

        JPanel pnlNutQR = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlNutQR.setOpaque(false);
        pnlNutQR.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlNutQR.add(btnTaiLaiQR);
        pnlNutQR.add(btnPhongToQR);
        pnlKhungQR.add(pnlNutQR);

        UiTheme.dinhDangCheckBox(chkDaNhanCK);
        chkDaNhanCK.setAlignmentX(Component.LEFT_ALIGNMENT);
        chkDaNhanCK.setToolTipText("Chỉ tích sau khi kiểm tra giao dịch đã ghi có trong tài khoản ngân hàng của cửa hàng.");
        chkDaNhanCK.addActionListener(e -> capNhatTrangThaiNutXacNhan());

        pnlChuyenKhoan.add(UiTheme.taoNhanTrai("Số tiền chuyển khoản (VNĐ):", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnlChuyenKhoan.add(Box.createVerticalStrut(6));
        pnlChuyenKhoan.add(txtTienChuyenKhoan);
        pnlChuyenKhoan.add(Box.createVerticalStrut(10));
        pnlChuyenKhoan.add(pnlKhungQR);
        pnlChuyenKhoan.add(Box.createVerticalStrut(8));
        pnlChuyenKhoan.add(UiTheme.taoNhanTrai(
                "Lưu ý: Mã QR chỉ tạo thông tin thanh toán, không xác nhận cửa hàng đã nhận được tiền.",
                12, Font.BOLD, UiTheme.WARN_AMBER_TEXT));
        pnlChuyenKhoan.add(Box.createVerticalStrut(8));
        pnlChuyenKhoan.add(chkDaNhanCK);
    }

    private JPanel taoThanhDieuHuong() {
        JPanel pnl = new JPanel(new BorderLayout());
        pnl.setOpaque(false);
        JButton btnQuayLai = UiTheme.taoNutPhu("← Quay lại");
        btnQuayLai.setPreferredSize(new Dimension(130, 40));
        btnXacNhan.setPreferredSize(new Dimension(210, 42));
        btnQuayLai.addActionListener(e -> {
            if (khiQuayLai != null) {
                khiQuayLai.run();
            }
        });
        btnXacNhan.addActionListener(e -> xacNhanThanhToan());
        pnl.add(btnQuayLai, BorderLayout.WEST);
        pnl.add(btnXacNhan, BorderLayout.EAST);
        return pnl;
    }

    private static void dinhDangRadio(JRadioButton rad) {
        rad.setOpaque(false);
        rad.setFont(UiTheme.font(14, Font.BOLD));
        rad.setForeground(UiTheme.TEXT_PRIMARY);
        rad.setFocusPainted(false);
    }

    private static JPanel taoDong(String nhan, JLabel giaTri) {
        JPanel pnl = new JPanel(new BorderLayout());
        pnl.setOpaque(false);
        pnl.add(UiTheme.taoNhan(nhan, 14, Font.PLAIN, UiTheme.TEXT_MUTED), BorderLayout.WEST);
        pnl.add(giaTri, BorderLayout.EAST);
        return pnl;
    }

    /** Chốt báo giá mới nhất từ CSDL mỗi khi bước sang Màn hình 3. */
    public boolean taiBaoGiaChot() {
        try {
            banHangBUS.kiemTraSerialTruocThanhToan(gioHang.getSoLuongMap(), gioHang.getSerialMap());
            KhachHang kh = gioHang.getKhachHang();
            if (kh == null) {
                kh = banHangBUS.layKhachVangLai();
                gioHang.setKhachHang(kh);
            }
            baoGiaChot = banHangBUS.baoGia(gioHang.getSoLuongMap(), kh.getMaKH(),
                    gioHang.getMaKhuyenMai(), gioHang.isDungDiem());
            if (maHDMoi == null) {
                maHDMoi = banHangBUS.phatSinhMaHoaDon();
            }
            capNhatThongTinTomTat(kh);
            khoaQRDangHienThi = null;
            khoaQRCanTai = null;
            lblAnhQR.setIcon(null);
            lblAnhQR.setText("Chọn Chuyển khoản để tải mã VietQR");
            lblNoiDungCK.setText("Nội dung CK: " + BanHangBUS.taoMoTaChuyenKhoan(maHDMoi));

            radTienMat.setSelected(true);
            // Không giả định khách đã giao đủ tiền mặt: để trống để nhân viên nhập số tiền thực nhận.
            txtTienKhachDua.setText("");
            txtTienChuyenKhoan.setText(dinhDangHangNghin(
                    baoGiaChot.getTienCanThanhToan().setScale(0, RoundingMode.HALF_UP).longValue()));
            dangThanhToan = false;
            btnXacNhan.setText("Xác nhận thanh toán");
            chkDaNhanCK.setSelected(false);

            capNhatKhuVucPhuongThuc();
            return true;
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
            return false;
        }
    }

    /** Xóa mã hóa đơn tạm khi hủy đơn hoặc hoàn tất thanh toán. */
    public void xoaMaHoaDonTam() {
        this.maHDMoi = null;
        this.baoGiaChot = null;
        this.khoaQRDangHienThi = null;
        this.khoaQRCanTai = null;
        this.dangThanhToan = false;
        btnXacNhan.setText("Xác nhận thanh toán");
        btnXacNhan.setEnabled(false);
        lblAnhQR.setIcon(null);
    }

    private void capNhatThongTinTomTat(KhachHang kh) {
        lblMaHD.setText(maHDMoi);
        String tenKH = kh.laKhachVangLai()
                ? "Khách vãng lai (" + KhachHang.MA_KHACH_VANG_LAI + ")"
                : kh.getTenKH() + " — " + kh.getSdtKH();
        lblKhachHang.setText(tenKH);
        lblSoMon.setText(gioHang.tongSoLuongSanPham() + " sản phẩm (" + gioHang.getSoLuongMap().size() + " dòng)");
        lblTongHang.setText(UiTheme.dinhDangTien(baoGiaChot.getTongTienHang()));

        String tomTatKM = BanHangBUS.tomTatKhuyenMaiApDung(baoGiaChot);
        boolean coKM = !"Không áp dụng".equals(tomTatKM);
        lblMaKM.setText(tomTatKM);
        lblMaKM.setToolTipText(BanHangBUS.moTaTrangThaiKhuyenMai(baoGiaChot));
        lblMaKM.setForeground(coKM ? UiTheme.ACCENT_BLUE : UiTheme.TEXT_MUTED);

        BigDecimal giamKM = baoGiaChot.getTongGiamKhuyenMai();
        lblGiamKM.setText(giamKM.signum() > 0 ? "-" + UiTheme.dinhDangTien(giamKM) : "0 đ");

        int diemDung = baoGiaChot.getDiemSuDung();
        if (diemDung > 0) {
            BigDecimal tienGiamDiem = BigDecimal.valueOf((long) diemDung * KhachHang.GIA_TRI_MOT_DIEM);
            lblTruDiem.setText("-" + UiTheme.dinhDangTien(tienGiamDiem) + " (" + diemDung + " điểm)");
        } else {
            lblTruDiem.setText("0 đ (0 điểm)");
        }
        lblPhaiTra.setText(UiTheme.dinhDangTien(baoGiaChot.getTienCanThanhToan()));

        lblDiemCong.setText(BanHangBUS.tomTatDiemTichLuy(baoGiaChot));
        lblDiemCong.setForeground(kh.laKhachVangLai() ? UiTheme.TEXT_MUTED : UiTheme.BRAND_EMERALD_DARK);
    }

    private void capNhatKhuVucPhuongThuc() {
        boolean laTienMat = radTienMat.isSelected();
        pnlTienMat.setVisible(laTienMat);
        pnlChuyenKhoan.setVisible(!laTienMat);
        if (laTienMat) {
            capNhatTienThoi();
        } else {
            capNhatTrangThaiNutXacNhan();
            taiMaVietQR();
        }
        revalidate();
        repaint();
    }

    /** Tải ảnh VietQR thật trên luồng nền để không làm đứng giao diện khi mạng chậm. */
    private void taiMaVietQR() {
        if (baoGiaChot == null || maHDMoi == null) {
            return;
        }
        BigDecimal soTien = baoGiaChot.getTienCanThanhToan();
        String khoaMoi = maHDMoi + "|" + soTien.setScale(0, RoundingMode.HALF_UP).toPlainString();
        if (khoaMoi.equals(khoaQRDangHienThi) && lblAnhQR.getIcon() != null) {
            return;
        }
        if (khoaMoi.equals(khoaQRCanTai)) {
            return;
        }
        khoaQRCanTai = khoaMoi;
        lblNoiDungCK.setText("Nội dung CK: " + BanHangBUS.taoMoTaChuyenKhoan(maHDMoi));
        lblAnhQR.setIcon(null);
        lblAnhQR.setText("Đang tải mã VietQR...");

        String maHoaDon = maHDMoi;
        Thread luongTai = new Thread(() -> {
            ImageIcon anhQR = null;
            String loi = null;
            try {
                anhQR = taiIconVietQR(maHoaDon, soTien, 300);
            } catch (Exception ex) {
                loi = "Không tải được mã VietQR (kiểm tra mạng và bấm Tải lại).";
            }
            final ImageIcon ketQuaAnh = anhQR;
            final String ketQuaLoi = loi;
            SwingUtilities.invokeLater(() -> {
                if (!khoaMoi.equals(khoaQRCanTai)) {
                    return;
                }
                khoaQRCanTai = null;
                if (ketQuaAnh != null) {
                    lblAnhQR.setIcon(ketQuaAnh);
                    lblAnhQR.setText(null);
                    lblAnhQR.setPreferredSize(new Dimension(ketQuaAnh.getIconWidth(), ketQuaAnh.getIconHeight()));
                    lblAnhQR.revalidate();
                    khoaQRDangHienThi = khoaMoi;
                } else {
                    lblAnhQR.setIcon(null);
                    lblAnhQR.setText(ketQuaLoi != null ? ketQuaLoi : "Không tải được mã VietQR.");
                }
            });
        }, "VietQR-Loader");
        luongTai.setDaemon(true);
        luongTai.start();
    }

    private static ImageIcon taiIconVietQR(String maHD, BigDecimal soTien, int chieuRong) throws Exception {
        byte[] pngBytes = BanHangBUS.taiAnhPngVietQR(maHD, soTien);
        BufferedImage anhGoc = ImageIO.read(new ByteArrayInputStream(pngBytes));
        if (anhGoc == null) {
            throw new IllegalStateException("Không đọc được ảnh PNG từ API VietQR.");
        }
        int chieuCao = (int) Math.round((double) anhGoc.getHeight() * chieuRong / anhGoc.getWidth());
        BufferedImage anhThu = new BufferedImage(chieuRong, chieuCao, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = anhThu.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(anhGoc, 0, 0, chieuRong, chieuCao, null);
        g2.dispose();
        return new ImageIcon(anhThu);
    }

    private void moHopThoaiPhongToQR() {
        if (baoGiaChot == null || maHDMoi == null) {
            return;
        }
        String maHoaDon = maHDMoi;
        BigDecimal soTien = baoGiaChot.getTienCanThanhToan();
        String noiDungCK = BanHangBUS.taoMoTaChuyenKhoan(maHoaDon);

        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Mã VietQR thanh toán — " + maHoaDon, Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel pnl = new JPanel(new BorderLayout(0, 10));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(16, 20, 16, 20));
        pnl.add(UiTheme.taoNhan(
                "Quét bằng ứng dụng ngân hàng · " + BanHangBUS.VIETQR_TEN_NGAN_HANG
                + " · " + BanHangBUS.VIETQR_SO_TAI_KHOAN + " (" + BanHangBUS.VIETQR_CHU_TAI_KHOAN + ")",
                13, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.NORTH);

        JLabel lblLon = new JLabel("Đang tải mã VietQR...", SwingConstants.CENTER);
        lblLon.setPreferredSize(new Dimension(440, 522));
        pnl.add(lblLon, BorderLayout.CENTER);

        JPanel pnlChan = new JPanel(new BorderLayout());
        pnlChan.setOpaque(false);
        pnlChan.add(UiTheme.taoNhan("Nội dung CK: " + noiDungCK, 12, Font.BOLD, UiTheme.BRAND_EMERALD_DARK),
                BorderLayout.WEST);
        JButton btnDong = UiTheme.taoNutPhu("Đóng");
        btnDong.addActionListener(e -> dlg.dispose());
        pnlChan.add(btnDong, BorderLayout.EAST);
        pnl.add(pnlChan, BorderLayout.SOUTH);

        Thread t = new Thread(() -> {
            ImageIcon anhLon = null;
            try {
                anhLon = taiIconVietQR(maHoaDon, soTien, 440);
            } catch (Exception ignored) {
                // Giữ thông báo lỗi nhẹ nếu mất mạng.
            }
            final ImageIcon ketQua = anhLon;
            SwingUtilities.invokeLater(() -> {
                if (ketQua != null) {
                    lblLon.setIcon(ketQua);
                    lblLon.setText(null);
                    lblLon.setPreferredSize(new Dimension(ketQua.getIconWidth(), ketQua.getIconHeight()));
                    dlg.pack();
                    dlg.setLocationRelativeTo(this);
                } else {
                    lblLon.setText("Không tải được mã VietQR (kiểm tra kết nối mạng).");
                }
            });
        }, "VietQR-Zoom");
        t.setDaemon(true);
        t.start();

        dlg.setContentPane(pnl);
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void capNhatTienThoi() {
        if (baoGiaChot == null || !radTienMat.isSelected()) {
            return;
        }
        String text = BanHangBUS.lamSachChuoiTien(txtTienKhachDua.getText());
        if (text.isEmpty() || !text.matches("\\d+(\\.\\d{1,2})?")) {
            lblTienThoi.setText("Vui lòng nhập số tiền khách đưa.");
            lblTienThoi.setForeground(UiTheme.WARN_AMBER_TEXT);
            capNhatTrangThaiNutXacNhan();
            return;
        }
        BigDecimal khachDua = new BigDecimal(text);
        BigDecimal thoi = BanHangBUS.tinhTienThoi(khachDua, baoGiaChot.getTienCanThanhToan());
        if (thoi.signum() >= 0) {
            lblTienThoi.setText("Tiền thối: " + UiTheme.dinhDangTien(thoi));
            lblTienThoi.setForeground(UiTheme.BRAND_EMERALD_DARK);
            capNhatTrangThaiNutXacNhan();
        } else {
            lblTienThoi.setText("Còn thiếu: " + UiTheme.dinhDangTien(thoi.abs()));
            lblTienThoi.setForeground(UiTheme.DANGER_RED);
            capNhatTrangThaiNutXacNhan();
        }
    }

    /** Đồng bộ trạng thái nút thanh toán với số tiền và xác nhận nhận tiền thực tế. */
    private void capNhatTrangThaiNutXacNhan() {
        if (dangThanhToan || baoGiaChot == null) {
            btnXacNhan.setEnabled(false);
            return;
        }
        PhuongThucThanhToan phuongThuc = radTienMat.isSelected()
                ? PhuongThucThanhToan.TIEN_MAT : PhuongThucThanhToan.CHUYEN_KHOAN;
        String chuoiTien = radTienMat.isSelected()
                ? txtTienKhachDua.getText() : txtTienChuyenKhoan.getText();
        btnXacNhan.setEnabled(BanHangBUS.coTheXacNhanThanhToan(
                phuongThuc, chuoiTien, baoGiaChot.getTienCanThanhToan(), chkDaNhanCK.isSelected()));
    }

    public void xacNhanThanhToan() {
        if (dangThanhToan || baoGiaChot == null || maHDMoi == null) {
            return;
        }
        dangThanhToan = true;
        btnXacNhan.setEnabled(false);
        btnXacNhan.setText("Đang xử lý...");
        try {
            PhuongThucThanhToan phuongThuc = radTienMat.isSelected()
                    ? PhuongThucThanhToan.TIEN_MAT : PhuongThucThanhToan.CHUYEN_KHOAN;
            String chuoiTien = radTienMat.isSelected()
                    ? txtTienKhachDua.getText() : txtTienChuyenKhoan.getText();
            BigDecimal tienNhan = BanHangBUS.kiemTraTienThanhToan(
                    phuongThuc, chuoiTien, baoGiaChot.getTienCanThanhToan());
            String maNV = PhienDangNhap.hienTai().getMaNV();
            String maHDDaLuu = banHangBUS.thanhToan(maHDMoi, maNV, gioHang.getSoLuongMap(),
                    baoGiaChot, phuongThuc, tienNhan, chkDaNhanCK.isSelected(), gioHang.getSerialMap());
            dangThanhToan = false;
            xoaMaHoaDonTam();
            if (khiThanhToanXong != null) {
                khiThanhToanXong.accept(maHDDaLuu);
            }
        } catch (Exception ex) {
            dangThanhToan = false;
            btnXacNhan.setText("Xác nhận thanh toán");
            if (radTienMat.isSelected()) {
                capNhatTienThoi();
            } else {
                capNhatTrangThaiNutXacNhan();
            }
            UiTheme.hienThiLoi(this, ex);
        }
    }
}
