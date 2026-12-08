package ui;

import com.github.sarxos.webcam.Webcam;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import ui.theme.UiTheme;
import util.MayQuetCamera;

/**
 * Cửa sổ Camera quét QR / Barcode nổi (non-modal) ngay trong Green Home.
 * Hỗ trợ cả điện thoại iOS/Android cắm cáp USB (Iriun Webcam / DroidCam / Camo) và Webcam laptop.
 * Vì không khóa cửa sổ chính, thu ngân có thể vừa mở Camera vừa nhấn chọn dòng SP / mở [+] để quét Serial.
 */
public class QuetCameraDialog extends JDialog {

    private static final long THOI_GIAN_CHONG_TRUNG_MS = 1800L;
    private static final long CHU_KY_GIAI_MA_MS = 60L;
    private static final long THOI_GIAN_NHAY_VIEN_MS = 450L;

    private final Function<String, String> khiQuetDuocMa;
    private final Consumer<String> khiDoiTrangThai;

    private final JComboBox<String> cmbCamera = new JComboBox<>();
    private final JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");
    private final JLabel lblKetQua = UiTheme.taoNhan(
            "Đưa mã QR / mã vạch vào khung xanh để quét tự động...",
            12, Font.BOLD, UiTheme.TEXT_MUTED);
    private final KhungHienThiCamera pnlCamera = new KhungHienThiCamera();

    private final List<Webcam> dsCamera = new ArrayList<>();
    private final AtomicInteger maPhien = new AtomicInteger(0);
    private volatile Webcam cameraDangMo;
    private volatile String maVuaQuet = "";
    private volatile long mocQuetCuoiMs = 0L;
    private boolean dangNapCombo = false;

    public QuetCameraDialog(Window owner, Function<String, String> khiQuetDuocMa,
            Consumer<String> khiDoiTrangThai) {
        super(owner, "Quét mã bằng Camera (USB iOS/Android & Webcam)", ModalityType.MODELESS);
        this.khiQuetDuocMa = khiQuetDuocMa;
        this.khiDoiTrangThai = khiDoiTrangThai;

        setSize(450, 415);
        setMinimumSize(new Dimension(380, 350));
        setAlwaysOnTop(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        taoGiaoDien();
        dinhViGocPhai(owner);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dungCamera();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                dungCamera();
            }
        });
    }

    private void dinhViGocPhai(Window owner) {
        if (owner != null && owner.isShowing()) {
            int x = owner.getX() + Math.max(20, owner.getWidth() - getWidth() - 28);
            int y = owner.getY() + Math.max(40, owner.getHeight() - getHeight() - 42);
            setLocation(x, y);
        } else {
            setLocationRelativeTo(owner);
        }
    }

    private void taoGiaoDien() {
        JPanel pnlGoc = new JPanel(new BorderLayout(0, 10));
        pnlGoc.setBackground(UiTheme.BG_APP);
        pnlGoc.setBorder(new EmptyBorder(12, 14, 12, 14));

        // Thanh chọn thiết bị Camera (ưu tiên Iriun / DroidCam / Camo)
        JPanel pnlTren = new JPanel(new BorderLayout(8, 0));
        pnlTren.setOpaque(false);
        UiTheme.dinhDangComboBox(cmbCamera);
        cmbCamera.addActionListener(e -> {
            if (!dangNapCombo) {
                int idx = cmbCamera.getSelectedIndex();
                if (idx >= 0 && idx < dsCamera.size()) {
                    moCameraAsync(dsCamera.get(idx));
                }
            }
        });
        btnLamMoi.setToolTipText("Quét lại danh sách camera sau khi cắm cáp USB điện thoại");
        btnLamMoi.addActionListener(e -> taiDanhSachCamera(true));

        pnlTren.add(UiTheme.taoNhan("Camera:", 13, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.WEST);
        pnlTren.add(cmbCamera, BorderLayout.CENTER);
        pnlTren.add(btnLamMoi, BorderLayout.EAST);
        pnlGoc.add(pnlTren, BorderLayout.NORTH);

        pnlGoc.add(pnlCamera, BorderLayout.CENTER);

        // Thanh phản hồi kết quả quét & nút đóng
        JPanel pnlDuoi = new JPanel(new BorderLayout(8, 0));
        pnlDuoi.setOpaque(false);
        pnlDuoi.add(lblKetQua, BorderLayout.CENTER);

        JButton btnDong = UiTheme.taoNutPhu("Đóng");
        btnDong.addActionListener(e -> dispose());
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnDong);
        pnlDuoi.add(pnlNut, BorderLayout.EAST);
        pnlGoc.add(pnlDuoi, BorderLayout.SOUTH);

        setContentPane(pnlGoc);
    }

    /** Mở cửa sổ và tự động bật camera ưu tiên (điện thoại USB hoặc webcam laptop). */
    public void hienThiVaBatDau() {
        setVisible(true);
        toFront();
        taiDanhSachCamera(false);
    }

    /** Dừng hoàn toàn luồng quét và giải phóng phần cứng camera. */
    public void dungCamera() {
        maPhien.incrementAndGet();
        dongCameraHienTai();
        baoTrangThai(null);
    }

    private void taiDanhSachCamera(boolean quetMoi) {
        int phien = maPhien.incrementAndGet();
        dongCameraHienTai();
        btnLamMoi.setEnabled(false);
        pnlCamera.datThongBao("Đang tìm thiết bị Camera...");
        datThongDiep("Đang tìm Camera (điện thoại USB / Webcam)...", UiTheme.TEXT_MUTED);

        Thread t = new Thread(() -> {
            List<Webcam> timThay = quetMoi
                    ? MayQuetCamera.lamMoiDanhSachCamera()
                    : MayQuetCamera.layDanhSachCamera();
            if (phien != maPhien.get()) {
                return;
            }
            SwingUtilities.invokeLater(() -> {
                btnLamMoi.setEnabled(true);
                if (phien != maPhien.get() || !isDisplayable()) {
                    return;
                }
                dsCamera.clear();
                dsCamera.addAll(timThay);

                dangNapCombo = true;
                try {
                    cmbCamera.removeAllItems();
                    for (Webcam w : dsCamera) {
                        cmbCamera.addItem(w.getName());
                    }
                    int chon = MayQuetCamera.timViTriCameraUuTien(dsCamera);
                    if (chon >= 0) {
                        cmbCamera.setSelectedIndex(chon);
                    }
                } finally {
                    dangNapCombo = false;
                }

                if (dsCamera.isEmpty()) {
                    pnlCamera.datThongBao("Không tìm thấy Camera nào.\nHãy cắm cáp USB (Iriun / DroidCam) rồi bấm Làm mới.");
                    datThongDiep("Chưa phát hiện thiết bị Camera.", UiTheme.DANGER_RED);
                    baoTrangThai(null);
                } else {
                    moCameraAsync(dsCamera.get(Math.max(0, cmbCamera.getSelectedIndex())));
                }
            });
        }, "GreenHome-CameraDiscovery");
        t.setDaemon(true);
        t.start();
    }

    private void moCameraAsync(Webcam camMoi) {
        int phien = maPhien.incrementAndGet();
        dongCameraHienTai();
        maVuaQuet = "";
        mocQuetCuoiMs = 0L;

        pnlCamera.datThongBao("Đang mở " + camMoi.getName() + "...");
        datThongDiep("Đang kết nối " + camMoi.getName() + "...", UiTheme.TEXT_MUTED);

        Thread t = new Thread(() -> vongLapQuetCamera(camMoi, phien), "GreenHome-CameraScanner");
        t.setDaemon(true);
        t.start();
    }

    private void vongLapQuetCamera(Webcam cam, int phien) {
        try {
            if (!cam.isOpen()) {
                Dimension kichThuoc = MayQuetCamera.chonDoPhanGiaiToiUu(cam);
                cam.setViewSize(kichThuoc);
                cam.open(true);
            }
            if (phien != maPhien.get()) {
                dongAnToan(cam);
                return;
            }
            cameraDangMo = cam;
            baoTrangThai(cam.getName());
            datThongDiep("Đang quét tự động — đưa mã QR vào khung xanh", UiTheme.BRAND_EMERALD_DARK);

            long lanGiaiMaCuoi = 0L;
            while (phien == maPhien.get() && cam.isOpen()) {
                BufferedImage frame = cam.getImage();
                if (frame != null) {
                    pnlCamera.capNhatKhungHinh(frame);
                    long bayGio = System.currentTimeMillis();
                    if (bayGio - lanGiaiMaCuoi >= CHU_KY_GIAI_MA_MS) {
                        lanGiaiMaCuoi = bayGio;
                        String ma = MayQuetCamera.giaiMaHinhAnh(frame);
                        if (ma != null) {
                            xuLyMaGiaiMaDuoc(ma);
                        }
                    }
                }
                Thread.sleep(35L);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Throwable ex) {
            if (phien == maPhien.get()) {
                pnlCamera.datThongBao("Không mở được " + cam.getName()
                        + "\n(Kiểm tra ứng dụng khác có đang dùng camera không)");
                datThongDiep("Lỗi mở camera: " + ex.getMessage(), UiTheme.DANGER_RED);
                baoTrangThai(null);
            }
        } finally {
            dongAnToan(cam);
            if (cameraDangMo == cam) {
                cameraDangMo = null;
            }
        }
    }

    private void xuLyMaGiaiMaDuoc(String ma) {
        long bayGio = System.currentTimeMillis();
        if (ma.equalsIgnoreCase(maVuaQuet) && (bayGio - mocQuetCuoiMs) < THOI_GIAN_CHONG_TRUNG_MS) {
            return;
        }
        maVuaQuet = ma;
        mocQuetCuoiMs = bayGio;
        pnlCamera.danhDauVuaQuet();

        SwingUtilities.invokeLater(() -> {
            if (khiQuetDuocMa == null) {
                return;
            }
            String thongDiep = khiQuetDuocMa.apply(ma);
            if (thongDiep == null || thongDiep.isBlank()) {
                datThongDiep("Đã quét: " + ma, UiTheme.BRAND_EMERALD_DARK);
            } else {
                boolean laLoi = thongDiep.startsWith("Không") || thongDiep.startsWith("Hãy")
                        || thongDiep.startsWith("Sản phẩm") || thongDiep.startsWith("Serial")
                        || thongDiep.startsWith("Đã đủ") || thongDiep.startsWith("Vượt")
                         || thongDiep.startsWith("Tem") || thongDiep.startsWith("Mã")
                         || thongDiep.startsWith("Nhập") || thongDiep.startsWith("Số lượng");
                datThongDiep(ma + " — " + thongDiep, laLoi ? UiTheme.DANGER_RED : UiTheme.BRAND_EMERALD_DARK);
            }
        });
    }

    private void dongCameraHienTai() {
        Webcam cu = cameraDangMo;
        cameraDangMo = null;
        dongAnToan(cu);
    }

    private static void dongAnToan(Webcam cam) {
        if (cam != null) {
            try {
                if (cam.isOpen()) {
                    cam.close();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private void datThongDiep(String noiDung, Color mau) {
        SwingUtilities.invokeLater(() -> {
            lblKetQua.setText(noiDung);
            lblKetQua.setForeground(mau);
        });
    }

    private void baoTrangThai(String tenCamera) {
        if (khiDoiTrangThai != null) {
            SwingUtilities.invokeLater(() -> khiDoiTrangThai.accept(tenCamera));
        }
    }

    /** Khung hiển thị hình ảnh camera giữ đúng tỷ lệ kèm khung ngắm xanh lá ở trung tâm. */
    private static final class KhungHienThiCamera extends JPanel {
        private volatile BufferedImage khungHinh;
        private volatile String thongBao = "Đang khởi tạo Camera...";
        private volatile long mocNhayVienMs = 0L;

        KhungHienThiCamera() {
            setBackground(new Color(0x0F, 0x17, 0x2A));
            setPreferredSize(new Dimension(420, 290));
        }

        void capNhatKhungHinh(BufferedImage anh) {
            this.khungHinh = anh;
            this.thongBao = null;
            repaint();
        }

        void datThongBao(String tb) {
            this.khungHinh = null;
            this.thongBao = tb;
            repaint();
        }

        void danhDauVuaQuet() {
            this.mocNhayVienMs = System.currentTimeMillis();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = getWidth();
            int h = getHeight();
            BufferedImage anh = khungHinh;
            if (anh != null) {
                double tyLe = Math.min((double) w / anh.getWidth(), (double) h / anh.getHeight());
                int dw = (int) Math.round(anh.getWidth() * tyLe);
                int dh = (int) Math.round(anh.getHeight() * tyLe);
                int dx = (w - dw) / 2;
                int dy = (h - dh) / 2;
                g2.drawImage(anh, dx, dy, dw, dh, null);
                veKhungNgam(g2, dx, dy, dw, dh);
            } else {
                g2.setColor(new Color(0xCB, 0xD5, 0xE1));
                g2.setFont(UiTheme.font(13, Font.PLAIN));
                String tb = thongBao == null ? "" : thongBao;
                String[] dong = tb.split("\n");
                FontMetrics fm = g2.getFontMetrics();
                int tongCao = dong.length * fm.getHeight();
                int y = (h - tongCao) / 2 + fm.getAscent();
                for (String d : dong) {
                    int x = (w - fm.stringWidth(d)) / 2;
                    g2.drawString(d, Math.max(12, x), y);
                    y += fm.getHeight();
                }
            }
            g2.dispose();
        }

        private void veKhungNgam(Graphics2D g2, int dx, int dy, int dw, int dh) {
            boolean dangNhay = (System.currentTimeMillis() - mocNhayVienMs) <= THOI_GIAN_NHAY_VIEN_MS;
            int kichThuoc = (int) (Math.min(dw, dh) * 0.62);
            int x = dx + (dw - kichThuoc) / 2;
            int y = dy + (dh - kichThuoc) / 2;
            int goc = 22;

            g2.setColor(dangNhay ? new Color(0x22, 0xC5, 0x5E) : new Color(0x10, 0xB9, 0x81, 220));
            g2.setStroke(new BasicStroke(dangNhay ? 4f : 2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // 4 góc khung ngắm QR gọn đẹp
            g2.drawLine(x, y, x + goc, y);
            g2.drawLine(x, y, x, y + goc);

            g2.drawLine(x + kichThuoc - goc, y, x + kichThuoc, y);
            g2.drawLine(x + kichThuoc, y, x + kichThuoc, y + goc);

            g2.drawLine(x, y + kichThuoc - goc, x, y + kichThuoc);
            g2.drawLine(x, y + kichThuoc, x + goc, y + kichThuoc);

            g2.drawLine(x + kichThuoc - goc, y + kichThuoc, x + kichThuoc, y + kichThuoc);
            g2.drawLine(x + kichThuoc, y + kichThuoc - goc, x + kichThuoc, y + kichThuoc);
        }
    }
}
