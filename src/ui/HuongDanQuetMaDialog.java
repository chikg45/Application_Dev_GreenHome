package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import ui.theme.UiTheme;

/**
 * Hộp thoại hướng dẫn nhanh cách dùng điện thoại (iOS / Android) làm máy quét mã vạch & Serial/IMEI
 * thông qua ứng dụng Barcode to PC (hoặc súng quét mã vạch USB/Bluetooth chuẩn HID).
 */
public final class HuongDanQuetMaDialog {

    private HuongDanQuetMaDialog() {
    }

    public static void hienThi(Component parent) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(owner, "Hướng dẫn dùng điện thoại (iOS / Android) làm máy quét",
                Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(680, 490);
        dlg.setResizable(false);
        dlg.setLocationRelativeTo(parent);

        JPanel goc = new JPanel(new BorderLayout(0, 12));
        goc.setBackground(UiTheme.BG_APP);
        goc.setBorder(new EmptyBorder(16, 20, 16, 20));

        UiTheme.RoundedPanel pnlCard = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlCard.setLayout(new BorderLayout(0, 10));
        pnlCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        pnlCard.add(UiTheme.taoNhan("Kết nối điện thoại iOS / Android làm máy quét không dây (3 bước)",
                15, Font.BOLD, UiTheme.BRAND_EMERALD_DARK), BorderLayout.NORTH);

        JTextArea txa = new JTextArea(noiDungHuongDan());
        txa.setEditable(false);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        UiTheme.dinhDangTextArea(txa);
        txa.setCaretPosition(0);
        pnlCard.add(UiTheme.bocScrollPane(txa), BorderLayout.CENTER);
        goc.add(pnlCard, BorderLayout.CENTER);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnDong = UiTheme.taoNutChinh("Đã hiểu (Esc)");
        btnDong.setPreferredSize(new Dimension(135, 36));
        btnDong.addActionListener(e -> dlg.dispose());
        pnlNut.add(btnDong);
        goc.add(pnlNut, BorderLayout.SOUTH);

        dlg.getRootPane().setDefaultButton(btnDong);
        dlg.getRootPane().registerKeyboardAction(e -> dlg.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dlg.setContentPane(goc);
        dlg.setVisible(true);
    }

    private static String noiDungHuongDan() {
        return """
                ỨNG DỤNG KHUYÊN DÙNG (chạy mượt cả iOS & Android):
                • Tên app trên iPhone (App Store) & Android (Google Play): "Barcode to PC: Wi-Fi scanner"
                • Phần mềm nhận trên Windows: tải miễn phí tại https://barcodetopc.com/
                • Phương án dự phòng: "WiScanner" (App Store & Google Play) hoặc bất kỳ súng bắn mã vạch USB/Bluetooth nào.

                3 BƯỚC KẾT NỐI TRONG 60 GIÂY:
                1. Bật chung mạng Wi-Fi cho Laptop và Điện thoại.
                   (Mẹo quan trọng khi bảo vệ tại trường: nếu Wi-Fi trường chặn kết nối nội bộ, hãy bật 4G Phát Wi-Fi / Điểm truy cập cá nhân trên điện thoại rồi cho Laptop kết nối vào!)
                2. Mở "Barcode to PC server" trên Windows → mở app "Barcode to PC" trên điện thoại → quét mã QR ghép nối hiện trên màn hình Laptop.
                3. TẮT GÕ TIẾNG VIỆT (chuyển UniKey / EVKey sang chữ E - English) trên Laptop để không bị biến đổi chữ cái trong mã Serial.
                4. Đặt con trỏ vào ô Quét mã trên Green Home (nhấn Ctrl + F) rồi đưa điện thoại quét ô QR Code (hoặc vạch 1D Code 128B) trong database/Ma_vach/Bang_Ma_Quet_GreenHome.html — mã tự bắn + Enter ngay!

                CÁCH QUÉT CẢ MÃ SẢN PHẨM & SERIAL / IMEI:
                • Chế độ "Tự động (Mã SP + Serial)" (mặc định):
                  - Bước A: Quét mã vạch sản phẩm (VD: SP0001 hoặc Model A3090) → tự động +1 vào giỏ hàng.
                  - Bước B: Quét tiếp mã Serial / IMEI (VD: 352981110126013 hoặc SN-I53520-2601) → tự động gắn vào sản phẩm vừa thêm trong giỏ!
                • Chế độ "Chỉ quét Mã SP": mọi mã quét đều tìm sản phẩm để thêm vào giỏ.
                • Chế độ "Chỉ quét Serial / IMEI": mọi mã quét (kể cả Serial ngắn đặc thù) đều gắn làm Serial cho dòng đang chọn trong giỏ hàng.

                BỘ MÃ VẠCH TEST SẴN:
                • Mở file database/Ma_vach/Bang_Ma_Quet_GreenHome.html hoặc database/Ma_vach/Ma_vach_va_Serial_A4.pdf để quét thử 50 sản phẩm & 50 Serial/IMEI mẫu.
                """;
    }
}
