package ui;

import bus.BanHangBUS;
import dto.BaoGiaDTO;
import dto.GioHangDTO;
import entity.KhachHang;
import enums.PhuongThucThanhToan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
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

    private final JLabel lblMaHD = UiTheme.taoNhan("—", 14, Font.BOLD, UiTheme.ACCENT_BLUE);
    private final JLabel lblKhachHang = UiTheme.taoNhan("—", 14, Font.BOLD, UiTheme.TEXT_PRIMARY);
    private final JLabel lblSoMon = UiTheme.taoNhan("0", 14, Font.PLAIN, UiTheme.TEXT_PRIMARY);
    private final JLabel lblTongHang = UiTheme.taoNhan("0 đ", 14, Font.PLAIN, UiTheme.TEXT_PRIMARY);
    private final JLabel lblGiamKM = UiTheme.taoNhan("0 đ", 14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JLabel lblTruDiem = UiTheme.taoNhan("0 đ", 14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JLabel lblPhaiTra = UiTheme.taoNhan("0 đ", 24, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);

    private final JRadioButton radTienMat = new JRadioButton("Tiền mặt", true);
    private final JRadioButton radChuyenKhoan = new JRadioButton("Chuyển khoản");

    private final JPanel pnlTienMat = new JPanel();
    private final JTextField txtTienKhachDua = new JTextField();
    private final JLabel lblTienThoi = UiTheme.taoNhanTrai("Tiền thối: 0 đ", 15, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);

    private final JPanel pnlChuyenKhoan = new JPanel();
    private final JTextField txtTienChuyenKhoan = new JTextField();
    private final JLabel lblNoiDungCK = UiTheme.taoNhanTrai("Nội dung CK: —", 12, Font.PLAIN, UiTheme.TEXT_MUTED);
    private final JLabel lblAnhQR = new JLabel("Chọn Chuyển khoản để tải mã VietQR", SwingConstants.CENTER);
    private final JCheckBox chkDaNhanCK = new JCheckBox("Đã kiểm tra tiền chuyển khoản vào tài khoản cửa hàng (TT-03)");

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
        pnlBox.add(taoDong("Giảm giá khuyến mãi:", lblGiamKM));
        pnlBox.add(Box.createVerticalStrut(10));
        pnlBox.add(taoDong("Trừ điểm tích lũy:", lblTruDiem));
        pnlBox.add(Box.createVerticalStrut(14));
        pnlBox.add(UiTheme.taoDuongKe());
        pnlBox.add(Box.createVerticalStrut(14));
        pnlBox.add(taoDong("Tổng phải trả:", lblPhaiTra));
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

        radTienMat.addActionListener(e -> capNhatKhuVucPhuongThuc());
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
        txtTienKhachDua.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtTienKhachDua.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        // Chỉ cho nhập chữ số (chặn ký tự chữ)
        txtTienKhachDua.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (!Character.isDigit(c) && c != KeyEvent.VK_BACK_SPACE && c != KeyEvent.VK_DELETE) {
                    e.consume();
                }
            }
        });
        UiTheme.khiThayDoiText(txtTienKhachDua, this::capNhatTienThoi);

        pnlTienMat.add(UiTheme.taoNhanTrai("Tiền khách đưa (VNĐ):", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnlTienMat.add(Box.createVerticalStrut(6));
        pnlTienMat.add(txtTienKhachDua);
        pnlTienMat.add(Box.createVerticalStrut(12));
        pnlTienMat.add(lblTienThoi);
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
                + "  ·  STK: " + BanHangBUS.VIETQR_SO_TAI_KHOAN;
        pnlKhungQR.add(UiTheme.taoNhanTrai(thongTinTK, 12, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlKhungQR.add(Box.createVerticalStrut(3));
        pnlKhungQR.add(lblNoiDungCK);
        pnlKhungQR.add(Box.createVerticalStrut(8));

        lblAnhQR.setFont(UiTheme.font(12, Font.PLAIN));
        lblAnhQR.setForeground(UiTheme.TEXT_MUTED);
        lblAnhQR.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblAnhQR.setPreferredSize(new Dimension(220, 260));
        JPanel pnlAnhGiua = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        pnlAnhGiua.setOpaque(false);
        pnlAnhGiua.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlAnhGiua.add(lblAnhQR);
        pnlKhungQR.add(pnlAnhGiua);
        pnlKhungQR.add(Box.createVerticalStrut(6));

        JButton btnTaiLaiQR = UiTheme.taoNutPhu("Tải lại mã QR");
        btnTaiLaiQR.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnTaiLaiQR.addActionListener(e -> {
            khoaQRDangHienThi = null;
            khoaQRCanTai = null;
            taiMaVietQR();
        });
        pnlKhungQR.add(btnTaiLaiQR);

        UiTheme.dinhDangCheckBox(chkDaNhanCK);
        chkDaNhanCK.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlChuyenKhoan.add(UiTheme.taoNhanTrai("Số tiền chuyển khoản (VNĐ):", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnlChuyenKhoan.add(Box.createVerticalStrut(6));
        pnlChuyenKhoan.add(txtTienChuyenKhoan);
        pnlChuyenKhoan.add(Box.createVerticalStrut(10));
        pnlChuyenKhoan.add(pnlKhungQR);
        pnlChuyenKhoan.add(Box.createVerticalStrut(10));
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
            String soTienChuan = baoGiaChot.getTienCanThanhToan().setScale(0, RoundingMode.HALF_UP).toPlainString();
            txtTienKhachDua.setText(soTienChuan);
            txtTienChuyenKhoan.setText(soTienChuan);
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

        BigDecimal giamKM = baoGiaChot.getTongGiamKhuyenMai();
        lblGiamKM.setText(giamKM.signum() > 0 ? "-" + UiTheme.dinhDangTien(giamKM) : "0 đ");

        int diemDung = baoGiaChot.getDiemSuDung();
        if (diemDung > 0) {
            BigDecimal tienGiamDiem = BigDecimal.valueOf(diemDung * 1000L);
            lblTruDiem.setText("-" + UiTheme.dinhDangTien(tienGiamDiem) + " (" + diemDung + " điểm)");
        } else {
            lblTruDiem.setText("0 đ");
        }
        lblPhaiTra.setText(UiTheme.dinhDangTien(baoGiaChot.getTienCanThanhToan()));
    }

    private void capNhatKhuVucPhuongThuc() {
        boolean laTienMat = radTienMat.isSelected();
        pnlTienMat.setVisible(laTienMat);
        pnlChuyenKhoan.setVisible(!laTienMat);
        if (laTienMat) {
            capNhatTienThoi();
        } else {
            btnXacNhan.setEnabled(true);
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

        String urlQR = BanHangBUS.taoUrlVietQR(maHDMoi, soTien);
        Thread luongTai = new Thread(() -> {
            ImageIcon anhQR = null;
            String thongBaoLoi = null;
            try {
                anhQR = taiAnhTuVietQR(urlQR);
                if (anhQR == null) {
                    thongBaoLoi = "Không đọc được ảnh VietQR.";
                }
            } catch (Exception ex) {
                thongBaoLoi = "Không tải được mã VietQR (kiểm tra mạng).";
            }
            final ImageIcon ketQuaAnh = anhQR;
            final String ketQuaLoi = thongBaoLoi;
            SwingUtilities.invokeLater(() -> {
                if (!khoaMoi.equals(khoaQRCanTai)) {
                    return;
                }
                khoaQRCanTai = null;
                if (ketQuaAnh != null) {
                    lblAnhQR.setIcon(ketQuaAnh);
                    lblAnhQR.setText(null);
                    khoaQRDangHienThi = khoaMoi;
                } else {
                    lblAnhQR.setIcon(null);
                    lblAnhQR.setText(ketQuaLoi);
                }
            });
        }, "VietQR-Loader");
        luongTai.setDaemon(true);
        luongTai.start();
    }

    public static ImageIcon taiAnhTuVietQR(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
        conn.setConnectTimeout(4000);
        conn.setReadTimeout(5000);
        conn.setRequestProperty("User-Agent", "GreenHomePOS/1.0");
        if (conn.getResponseCode() != 200) {
            return null;
        }
        byte[] duLieu;
        try (InputStream in = conn.getInputStream()) {
            duLieu = in.readAllBytes();
        } finally {
            conn.disconnect();
        }
        BufferedImage anhGoc = giaiMaAnhVietQR(duLieu);
        if (anhGoc == null) {
            return null;
        }
        return thuNhoAnh(anhGoc, 220);
    }

    /**
     * VietQR Quick Link trả về file SVG gồm: ảnh khung nền PNG base64, phần mã QR dạng SVG path
     * (<g transform="translate(...) scale(...)"><path d="M...h...v...h-...z"/>), logo giữa và 3 dòng chữ.
     * Ghép đầy đủ các lớp này bằng Graphics2D chuẩn JDK 17 để tạo ảnh mã QR quét được thật.
     */
    private static BufferedImage giaiMaAnhVietQR(byte[] duLieu) throws Exception {
        if (duLieu == null || duLieu.length == 0) {
            return null;
        }
        String dau = new String(duLieu, 0, Math.min(duLieu.length, 64), StandardCharsets.UTF_8).trim();
        if (!dau.startsWith("<")) {
            return ImageIO.read(new ByteArrayInputStream(duLieu));
        }

        String svg = new String(duLieu, StandardCharsets.UTF_8);
        BufferedImage nen = docAnhBase64TrongSvg(svg, "data:image/png;base64,");
        int rong = (nen != null) ? nen.getWidth() : 540;
        int cao = (nen != null) ? nen.getHeight() : 640;

        BufferedImage ketQua = new BufferedImage(rong, cao, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = ketQua.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, rong, cao);
        if (nen != null) {
            g2.drawImage(nen, 0, 0, null);
        }
        veMaQRTuSvg(g2, svg);
        veChuDuoiQR(g2, svg);
        g2.dispose();
        return ketQua;
    }

    private static BufferedImage docAnhBase64TrongSvg(String svg, String moc) throws Exception {
        int batDau = svg.indexOf(moc);
        if (batDau < 0) {
            return null;
        }
        int viTriBase64 = batDau + moc.length();
        int ketThuc = svg.indexOf('"', viTriBase64);
        if (ketThuc < 0) {
            return null;
        }
        byte[] bytes = Base64.getDecoder().decode(svg.substring(viTriBase64, ketThuc));
        return ImageIO.read(new ByteArrayInputStream(bytes));
    }

    private static void veMaQRTuSvg(Graphics2D g2, String svg) throws Exception {
        Matcher mTransform = Pattern.compile(
                "translate\\(([0-9.]+)[\\s,]+([0-9.]+)\\)\\s*scale\\(([0-9.]+)\\)").matcher(svg);
        Matcher mPath = Pattern.compile("<path[^>]*d=\"([^\"]+)\"").matcher(svg);
        if (!mTransform.find() || !mPath.find()) {
            return;
        }
        double tx = Double.parseDouble(mTransform.group(1));
        double ty = Double.parseDouble(mTransform.group(2));
        double scale = Double.parseDouble(mTransform.group(3));

        AffineTransform goc = g2.getTransform();
        g2.translate(tx, ty);
        g2.scale(scale, scale);

        // Vẽ từng ô vuông đen của mã QR từ lệnh M x y h w v h
        g2.setColor(Color.BLACK);
        Matcher mO = Pattern.compile("M([0-9.]+)\\s+([0-9.]+)h([0-9.]+)v([0-9.]+)").matcher(mPath.group(1));
        while (mO.find()) {
            double x = Double.parseDouble(mO.group(1));
            double y = Double.parseDouble(mO.group(2));
            double w = Double.parseDouble(mO.group(3));
            double h = Double.parseDouble(mO.group(4));
            g2.fill(new Rectangle2D.Double(x, y, w, h));
        }

        // Vẽ logo VietQR nhỏ ở tâm giữa mã QR theo tọa độ pixel thật để sắc nét
        g2.setTransform(goc);
        Matcher mLogo = Pattern.compile(
                "id=\"vietqr-logo\"[^>]*x=\"([0-9.]+)\"[^>]*y=\"([0-9.]+)\"[^>]*width=\"([0-9.]+)\"[^>]*height=\"([0-9.]+)\"")
                .matcher(svg);
        BufferedImage logo = docAnhBase64TrongSvg(svg, "data:image/jpeg;base64,");
        if (mLogo.find() && logo != null) {
            int lx = (int) Math.round(tx + Double.parseDouble(mLogo.group(1)) * scale);
            int ly = (int) Math.round(ty + Double.parseDouble(mLogo.group(2)) * scale);
            int lw = (int) Math.round(Double.parseDouble(mLogo.group(3)) * scale);
            int lh = (int) Math.round(Double.parseDouble(mLogo.group(4)) * scale);
            g2.setColor(Color.WHITE);
            g2.fillRect(lx, ly, lw, lh);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(logo, lx, ly, lw, lh, null);
        }
    }

    private static void veChuDuoiQR(Graphics2D g2, String svg) {
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Matcher mText = Pattern.compile(
                "<text[^>]*x=\"([0-9.]+)\"[^>]*y=\"([0-9.]+)\"[^>]*>([^<]+)</text>").matcher(svg);
        int dong = 0;
        while (mText.find()) {
            int x = (int) Math.round(Double.parseDouble(mText.group(1)));
            int y = (int) Math.round(Double.parseDouble(mText.group(2)));
            String noiDung = mText.group(3).trim();
            g2.setFont(UiTheme.font(16, dong == 0 ? Font.BOLD : Font.PLAIN));
            g2.setColor(UiTheme.TEXT_PRIMARY);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(noiDung, x - fm.stringWidth(noiDung) / 2, y);
            dong++;
        }
    }

    private static ImageIcon thuNhoAnh(BufferedImage anhGoc, int chieuRong) {
        int chieuCao = (int) Math.round((double) anhGoc.getHeight() * chieuRong / anhGoc.getWidth());
        BufferedImage anhNho = new BufferedImage(chieuRong, chieuCao, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = anhNho.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(anhGoc, 0, 0, chieuRong, chieuCao, null);
        g2.dispose();
        return new ImageIcon(anhNho);
    }

    private void capNhatTienThoi() {
        if (baoGiaChot == null || !radTienMat.isSelected()) {
            return;
        }
        String text = txtTienKhachDua.getText().trim().replace(",", "").replace(" ", "");
        if (text.isEmpty() || !text.matches("\\d+(\\.\\d{1,2})?")) {
            lblTienThoi.setText("Vui lòng nhập số tiền khách đưa hợp lệ.");
            lblTienThoi.setForeground(UiTheme.WARN_AMBER_TEXT);
            btnXacNhan.setEnabled(false);
            return;
        }
        BigDecimal khachDua = new BigDecimal(text);
        BigDecimal thoi = khachDua.subtract(baoGiaChot.getTienCanThanhToan());
        if (thoi.signum() >= 0) {
            lblTienThoi.setText("Tiền thối: " + UiTheme.dinhDangTien(thoi));
            lblTienThoi.setForeground(UiTheme.BRAND_EMERALD_DARK);
            btnXacNhan.setEnabled(true);
        } else {
            lblTienThoi.setText("Còn thiếu: " + UiTheme.dinhDangTien(thoi.abs()));
            lblTienThoi.setForeground(UiTheme.DANGER_RED);
            btnXacNhan.setEnabled(false);
        }
    }

    public void xacNhanThanhToan() {
        if (baoGiaChot == null || maHDMoi == null) {
            return;
        }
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
            xoaMaHoaDonTam();
            if (khiThanhToanXong != null) {
                khiThanhToanXong.accept(maHDDaLuu);
            }
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }
}
