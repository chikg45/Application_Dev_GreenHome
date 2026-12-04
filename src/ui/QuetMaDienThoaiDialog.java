package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.SocketException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import ui.theme.UiTheme;
import util.DichVuQuetMaDienThoai;
import util.DichVuQuetMaDienThoai.BoXuLyMaQuet;
import util.DichVuQuetMaDienThoai.ThongTinMang;
import util.MaQRGhepNoi;

/**
 * Hộp thoại ghép nối và theo dõi quét mã sản phẩm bằng điện thoại qua mạng Wi-Fi / LAN (Studio Light Mode).
 * Tự động khởi động và giải phóng máy chủ HTTP cục bộ khi đóng hộp thoại.
 */
public final class QuetMaDienThoaiDialog {

    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JDialog hopThoai;
    private final JComboBox<ThongTinMang> cmbMang;
    private final JLabel lblMaQR = new JLabel("", SwingConstants.CENTER);
    private final JTextField txtLienKet = new JTextField(30);
    private final JLabel lblTrangThai = UiTheme.taoNhan("Đang chờ điện thoại kết nối…",
            13, Font.BOLD, UiTheme.ACCENT_BLUE);
    private final JButton btnAnHienQR = UiTheme.taoNutPhu("Ẩn mã QR");
    private final JPanel pnlKhungQR = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
    private final DefaultListModel<String> mdlNhatKy = new DefaultListModel<>();
    private final BoXuLyMaQuet boXuLy;

    private DichVuQuetMaDienThoai phien;
    private boolean daKetNoi;

    private QuetMaDienThoaiDialog(Component cha, BoXuLyMaQuet boXuLy, List<ThongTinMang> dsMang) {
        this.boXuLy = boXuLy;
        this.cmbMang = new JComboBox<>(dsMang.toArray(ThongTinMang[]::new));
        this.hopThoai = new JDialog(SwingUtilities.getWindowAncestor(cha),
                "Green Home - Quét mã bằng điện thoại", Dialog.ModalityType.APPLICATION_MODAL);
        hopThoai.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        hopThoai.setResizable(false);
        hopThoai.getRootPane().registerKeyboardAction(
                e -> hopThoai.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        xayDungGiaoDien();
        moPhienTheoMang(dsMang.get(0));
        hopThoai.pack();
        hopThoai.setLocationRelativeTo(cha);
    }

    /**
     * Mở hộp thoại quét mã bằng điện thoại (Wi-Fi/LAN) hoặc Webcam máy tính (127.0.0.1)
     * và tự giải phóng máy chủ khi đóng.
     */
    public static void mo(Component cha, BoXuLyMaQuet boXuLy) {
        try {
            List<ThongTinMang> dsMang = new ArrayList<>(DichVuQuetMaDienThoai.layDanhSachMangLan());
            if (InetAddress.getLoopbackAddress() instanceof Inet4Address ipCucBo) {
                dsMang.add(new ThongTinMang("Webcam máy tính / USB (Cục bộ)", ipCucBo));
            }
            if (dsMang.isEmpty()) {
                UiTheme.hienThiCanhBao(cha, "Không khởi tạo được giao diện mạng để mở máy quét.");
                return;
            }
            QuetMaDienThoaiDialog cuaSo = new QuetMaDienThoaiDialog(cha, boXuLy, dsMang);
            try {
                cuaSo.hopThoai.setVisible(true);
            } finally {
                cuaSo.dongPhien();
                cuaSo.hopThoai.dispose();
            }
        } catch (SocketException ex) {
            UiTheme.hienThiCanhBao(cha, "Không đọc được cấu hình mạng máy tính: " + ex.getMessage());
        }
    }

    private void xayDungGiaoDien() {
        JPanel goc = new JPanel(new BorderLayout(0, 12));
        goc.setBackground(UiTheme.BG_APP);
        goc.setBorder(new EmptyBorder(16, 18, 16, 18));

        goc.add(taoKhoiChonMang(), BorderLayout.NORTH);

        JPanel pnlGiua = new JPanel();
        pnlGiua.setOpaque(false);
        pnlGiua.setLayout(new BoxLayout(pnlGiua, BoxLayout.Y_AXIS));
        pnlGiua.add(taoKhoiMaQR());
        pnlGiua.add(Box.createVerticalStrut(10));
        pnlGiua.add(taoKhoiTrangThai());
        goc.add(pnlGiua, BorderLayout.CENTER);

        JPanel pnlChan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlChan.setOpaque(false);
        JButton btnWebcam = UiTheme.taoNutPhu("Mở Webcam máy tính");
        btnWebcam.setToolTipText("Mở trình duyệt trên máy tính (127.0.0.1) để quét trực tiếp bằng Webcam");
        btnWebcam.addActionListener(e -> moWebcamTrenMayTinh());
        JButton btnDong = UiTheme.taoNutChinh("Hoàn tất & về giỏ hàng");
        btnDong.addActionListener(e -> hopThoai.dispose());
        pnlChan.add(btnWebcam);
        pnlChan.add(btnDong);
        goc.add(pnlChan, BorderLayout.SOUTH);

        hopThoai.setContentPane(goc);
    }

    private JPanel taoKhoiChonMang() {
        UiTheme.RoundedPanel pnlMang = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlMang.setLayout(new BoxLayout(pnlMang, BoxLayout.Y_AXIS));
        pnlMang.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel lblTieuDeMang = UiTheme.taoNhanTrai("Chọn mạng Wi-Fi / LAN đang dùng chung với điện thoại",
                13, Font.BOLD, UiTheme.TEXT_PRIMARY);
        UiTheme.dinhDangComboBox(cmbMang);
        cmbMang.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbMang.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        cmbMang.addActionListener(e -> {
            ThongTinMang chon = (ThongTinMang) cmbMang.getSelectedItem();
            if (chon != null) {
                moPhienTheoMang(chon);
            }
        });
        JLabel lblGhiChu = UiTheme.taoNhanTrai(
                "Quét mã QR bên dưới bằng camera điện thoại (nếu Windows hỏi tường lửa hãy chọn Allow).",
                12, Font.PLAIN, UiTheme.TEXT_MUTED);

        pnlMang.add(lblTieuDeMang);
        pnlMang.add(Box.createVerticalStrut(6));
        pnlMang.add(cmbMang);
        pnlMang.add(Box.createVerticalStrut(6));
        pnlMang.add(lblGhiChu);
        return pnlMang;
    }

    private JPanel taoKhoiMaQR() {
        pnlKhungQR.setLayout(new BorderLayout(0, 10));
        pnlKhungQR.setBorder(new EmptyBorder(14, 14, 14, 14));
        pnlKhungQR.add(lblMaQR, BorderLayout.CENTER);

        JPanel pnlLink = new JPanel(new BorderLayout(8, 0));
        pnlLink.setOpaque(false);
        UiTheme.dinhDangInput(txtLienKet);
        txtLienKet.setEditable(false);
        txtLienKet.setHorizontalAlignment(SwingConstants.CENTER);
        txtLienKet.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                txtLienKet.selectAll();
            }
        });
        JButton btnSaoChep = UiTheme.taoNutPhu("Sao chép link");
        btnSaoChep.addActionListener(e -> saoChepLienKet());
        pnlLink.add(txtLienKet, BorderLayout.CENTER);
        pnlLink.add(btnSaoChep, BorderLayout.EAST);
        pnlKhungQR.add(pnlLink, BorderLayout.SOUTH);
        return pnlKhungQR;
    }

    private JPanel taoKhoiTrangThai() {
        UiTheme.RoundedPanel pnlTrangThai = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlTrangThai.setLayout(new BorderLayout(0, 8));
        pnlTrangThai.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel pnlDongTrangThai = new JPanel(new BorderLayout(8, 0));
        pnlDongTrangThai.setOpaque(false);
        lblTrangThai.putClientProperty("html.disable", Boolean.TRUE);
        btnAnHienQR.setVisible(false);
        btnAnHienQR.addActionListener(e -> chuyenDoiHienThiQR());
        pnlDongTrangThai.add(lblTrangThai, BorderLayout.CENTER);
        pnlDongTrangThai.add(btnAnHienQR, BorderLayout.EAST);
        pnlTrangThai.add(pnlDongTrangThai, BorderLayout.NORTH);

        JList<String> lstNhatKy = new JList<>(mdlNhatKy);
        UiTheme.dinhDangDanhSach(lstNhatKy);
        JScrollPane scrNhatKy = UiTheme.bocScrollPane(lstNhatKy);
        scrNhatKy.setPreferredSize(new Dimension(440, 110));
        pnlTrangThai.add(scrNhatKy, BorderLayout.CENTER);
        return pnlTrangThai;
    }

    private void moPhienTheoMang(ThongTinMang mang) {
        dongPhien();
        daKetNoi = false;
        pnlKhungQR.setVisible(true);
        btnAnHienQR.setVisible(false);
        btnAnHienQR.setText("Ẩn mã QR");
        try {
            phien = new DichVuQuetMaDienThoai(
                    mang.diaChiIP(),
                    boXuLy,
                    this::xuLyTrangThaiMoi,
                    hopThoai::dispose,
                    SwingUtilities::invokeLater);
            String url = phien.getDiaChi().toASCIIString();
            lblMaQR.setIcon(new ImageIcon(MaQRGhepNoi.ve(url, 6)));
            txtLienKet.setText(url);
            lblTrangThai.setForeground(UiTheme.ACCENT_BLUE);
            lblTrangThai.setText("Đang chờ điện thoại quét QR trên cùng mạng Wi-Fi / LAN…");
        } catch (IOException ex) {
            lblMaQR.setIcon(null);
            txtLienKet.setText("");
            lblTrangThai.setForeground(UiTheme.DANGER_RED);
            lblTrangThai.setText("Không mở được cổng kết nối: " + ex.getMessage());
        }
        hopThoai.pack();
    }

    private void xuLyTrangThaiMoi(String thongBao) {
        boolean lanDauKetNoi = !daKetNoi;
        daKetNoi = true;
        btnAnHienQR.setVisible(true);
        if (lanDauKetNoi) {
            pnlKhungQR.setVisible(false);
            btnAnHienQR.setText("Hiện mã QR");
            hopThoai.pack();
        }
        boolean laCanhBao = thongBao.startsWith("Chưa thêm") || thongBao.startsWith("Tem ");
        lblTrangThai.setForeground(laCanhBao ? UiTheme.WARN_AMBER_TEXT : UiTheme.BRAND_EMERALD_DARK);
        lblTrangThai.setText(thongBao);

        String dong = LocalTime.now().format(DINH_DANG_GIO) + " · " + thongBao;
        mdlNhatKy.add(0, dong);
        while (mdlNhatKy.size() > 30) {
            mdlNhatKy.removeElementAt(mdlNhatKy.size() - 1);
        }
    }

    private void chuyenDoiHienThiQR() {
        boolean dangHien = pnlKhungQR.isVisible();
        pnlKhungQR.setVisible(!dangHien);
        btnAnHienQR.setText(dangHien ? "Hiện mã QR" : "Ẩn mã QR");
        hopThoai.pack();
    }

    private void moWebcamTrenMayTinh() {
        for (int i = 0; i < cmbMang.getItemCount(); i++) {
            ThongTinMang m = cmbMang.getItemAt(i);
            if (m != null && m.diaChiIP().isLoopbackAddress()) {
                cmbMang.setSelectedIndex(i);
                break;
            }
        }
        if (phien == null) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(phien.getDiaChi());
                lblTrangThai.setForeground(UiTheme.BRAND_EMERALD_DARK);
                lblTrangThai.setText("Đã mở trang quét Webcam trên trình duyệt máy tính.");
            }
        } catch (Exception ex) {
            saoChepLienKet();
            lblTrangThai.setForeground(UiTheme.WARN_AMBER_TEXT);
            lblTrangThai.setText("Không tự mở được trình duyệt — đã sao chép link để bạn dán vào Chrome/Edge.");
        }
    }

    private void saoChepLienKet() {
        String url = txtLienKet.getText().trim();
        if (url.isEmpty()) {
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(url), null);
        lblTrangThai.setForeground(UiTheme.BRAND_EMERALD_DARK);
        lblTrangThai.setText("Đã sao chép liên kết ghép nối vào khay nhớ tạm.");
    }

    private void dongPhien() {
        if (phien != null) {
            phien.close();
            phien = null;
        }
    }
}
