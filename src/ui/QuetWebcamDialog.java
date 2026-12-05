package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.net.URI;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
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
import util.DichVuQuetWebcam;
import util.DichVuQuetWebcam.BoXuLyMaQuet;

/**
 * Hộp thoại theo dõi phiên quét Mã sản phẩm & Serial/IMEI bằng Webcam laptop (Studio Light Mode).
 * Tự động mở trình duyệt 127.0.0.1 bật Webcam ngay và tự giải phóng cổng khi đóng.
 */
public final class QuetWebcamDialog {

    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Window cuaSoCha;
    private final JDialog hopThoai;
    private final JTextField txtLienKet = new JTextField(30);
    private final JLabel lblTrangThai = UiTheme.taoNhan("Đang mở Webcam laptop…", 13, Font.BOLD, UiTheme.ACCENT_BLUE);
    private final DefaultListModel<String> mdlNhatKy = new DefaultListModel<>();
    private final String cheDoMacDinh;
    private DichVuQuetWebcam phien;

    private QuetWebcamDialog(Component cha, String tieuDe, BoXuLyMaQuet boXuLy, String cheDoMacDinh) throws IOException {
        this.cuaSoCha = SwingUtilities.getWindowAncestor(cha);
        this.cheDoMacDinh = cheDoMacDinh;
        this.hopThoai = new JDialog(cuaSoCha, tieuDe, Dialog.ModalityType.APPLICATION_MODAL);
        hopThoai.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        hopThoai.setResizable(false);
        hopThoai.getRootPane().registerKeyboardAction(
                e -> hopThoai.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        this.phien = new DichVuQuetWebcam(boXuLy, this::xuLyTrangThaiMoi, hopThoai::dispose, SwingUtilities::invokeLater);
        xayDungGiaoDien();
        txtLienKet.setText(taoLienKetPhien());
        hopThoai.pack();
        hopThoai.setLocationRelativeTo(cha);
        SwingUtilities.invokeLater(this::moTrinhDuyetWebcam);
    }

    /** Mở Webcam laptop ở chế độ Tự động (quét được cả Mã SP lẫn Serial/IMEI). */
    public static void mo(Component cha, BoXuLyMaQuet boXuLy) {
        moNoiBo(cha, "Green Home - Quét Mã SP & Serial/IMEI bằng Webcam", boXuLy, "auto");
    }

    /** Mở Webcam laptop trực tiếp ở chế độ quét Serial/IMEI cho sản phẩm đang chọn. */
    public static void moQuetSerial(Component cha, String maSP, BoXuLyMaQuet boXuLy) {
        String tieuDe = "Green Home - Quét Serial / IMEI" + (maSP == null || maSP.isBlank() ? "" : " · " + maSP);
        moNoiBo(cha, tieuDe, boXuLy, "serial");
    }

    private static void moNoiBo(Component cha, String tieuDe, BoXuLyMaQuet boXuLy, String cheDoMacDinh) {
        try {
            QuetWebcamDialog cuaSo = new QuetWebcamDialog(cha, tieuDe, boXuLy, cheDoMacDinh);
            try {
                cuaSo.hopThoai.setVisible(true);
            } finally {
                cuaSo.dongPhien();
                cuaSo.hopThoai.dispose();
                if (cuaSo.cuaSoCha != null && cuaSo.cuaSoCha.isShowing()) {
                    SwingUtilities.invokeLater(() -> {
                        cuaSo.cuaSoCha.toFront();
                        cuaSo.cuaSoCha.requestFocus();
                    });
                }
            }
        } catch (IOException ex) {
            UiTheme.hienThiCanhBao(cha, "Không khởi tạo được phiên quét Webcam: " + ex.getMessage());
        }
    }

    private void xayDungGiaoDien() {
        JPanel goc = new JPanel(new BorderLayout(0, 12));
        goc.setBackground(UiTheme.BG_APP);
        goc.setBorder(new EmptyBorder(16, 18, 16, 18));

        UiTheme.RoundedPanel pnlTren = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlTren.setLayout(new BorderLayout(0, 8));
        pnlTren.setBorder(new EmptyBorder(12, 14, 12, 14));
        String moTa = "serial".equals(cheDoMacDinh)
                ? "Webcam laptop đang mở ở chế độ Serial / IMEI. Đóng tab trình duyệt hoặc bấm nút bên dưới để tắt."
                : "Webcam laptop tự bật để quét cả Mã sản phẩm & Serial/IMEI. Đóng tab trình duyệt để quay lại giỏ.";
        pnlTren.add(UiTheme.taoNhanTrai(moTa, 12, Font.PLAIN, UiTheme.TEXT_MUTED), BorderLayout.NORTH);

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
        pnlTren.add(pnlLink, BorderLayout.SOUTH);
        goc.add(pnlTren, BorderLayout.NORTH);

        UiTheme.RoundedPanel pnlNhatKy = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlNhatKy.setLayout(new BorderLayout(0, 8));
        pnlNhatKy.setBorder(new EmptyBorder(12, 14, 12, 14));
        lblTrangThai.putClientProperty("html.disable", Boolean.TRUE);
        pnlNhatKy.add(lblTrangThai, BorderLayout.NORTH);

        JList<String> lstNhatKy = new JList<>(mdlNhatKy);
        UiTheme.dinhDangDanhSach(lstNhatKy);
        JScrollPane scrNhatKy = UiTheme.bocScrollPane(lstNhatKy);
        scrNhatKy.setPreferredSize(new Dimension(470, 165));
        pnlNhatKy.add(scrNhatKy, BorderLayout.CENTER);
        goc.add(pnlNhatKy, BorderLayout.CENTER);

        JPanel pnlChan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlChan.setOpaque(false);
        JButton btnMoLai = UiTheme.taoNutPhu("Mở lại Webcam");
        btnMoLai.addActionListener(e -> moTrinhDuyetWebcam());
        JButton btnDong = UiTheme.taoNutChinh("Tắt Webcam & về giỏ hàng");
        btnDong.addActionListener(e -> hopThoai.dispose());
        pnlChan.add(btnMoLai);
        pnlChan.add(btnDong);
        goc.add(pnlChan, BorderLayout.SOUTH);

        hopThoai.setContentPane(goc);
    }

    private String taoLienKetPhien() {
        String goc = phien.getDiaChi().toASCIIString();
        return "auto".equals(cheDoMacDinh) ? goc : (goc + "?mode=" + cheDoMacDinh);
    }

    private void xuLyTrangThaiMoi(String thongBao) {
        boolean laCanhBao = thongBao.startsWith("Chưa thêm") || thongBao.startsWith("Tem ")
                || thongBao.startsWith("Mã ");
        lblTrangThai.setForeground(laCanhBao ? UiTheme.WARN_AMBER_TEXT : UiTheme.BRAND_EMERALD_DARK);
        lblTrangThai.setText(thongBao);
        mdlNhatKy.add(0, LocalTime.now().format(DINH_DANG_GIO) + " · " + thongBao);
        while (mdlNhatKy.size() > 30) {
            mdlNhatKy.removeElementAt(mdlNhatKy.size() - 1);
        }
    }

    private void moTrinhDuyetWebcam() {
        if (phien == null) {
            return;
        }
        String url = taoLienKetPhien();
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
                lblTrangThai.setForeground(UiTheme.BRAND_EMERALD_DARK);
                lblTrangThai.setText("Đã mở Webcam trên trình duyệt (chọn Allow nếu trình duyệt hỏi quyền camera).");
                return;
            }
        } catch (Exception ignored) {
            // Dự phòng sao chép link bên dưới
        }
        saoChepLienKet();
        lblTrangThai.setForeground(UiTheme.WARN_AMBER_TEXT);
        lblTrangThai.setText("Không tự mở được trình duyệt — đã sao chép link để dán vào Chrome / Edge.");
    }

    private void saoChepLienKet() {
        String url = txtLienKet.getText().trim();
        if (!url.isEmpty()) {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(url), null);
            lblTrangThai.setForeground(UiTheme.BRAND_EMERALD_DARK);
            lblTrangThai.setText("Đã sao chép liên kết Webcam vào khay nhớ tạm.");
        }
    }

    private void dongPhien() {
        if (phien != null) {
            phien.close();
            phien = null;
        }
    }
}
