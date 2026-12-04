package ui;

import bus.DangNhapBUS;
import entity.NhanVien;
import enums.VaiTro;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import ui.theme.UiTheme;
import util.PhienDangNhap;

/**
 * Màn hình Đăng nhập hệ thống Green Home (UC011 - Studio Light Mode).
 * Chỉ gọi tầng BUS (DangNhapBUS), không gọi DAO hay SQL trực tiếp.
 */
public class LoginFrame extends JFrame {

    private final DangNhapBUS dangNhapBUS = new DangNhapBUS();

    private JTextField txtTenDangNhap;
    private JPasswordField txtMatKhau;
    private JButton btnDangNhap;
    private JLabel lblTrangThaiKetNoi;
    private JButton btnKiemTraKetNoi;

    public LoginFrame() {
        setTitle("Green Home - Đăng nhập hệ thống");
        setSize(980, 580);
        setMinimumSize(new Dimension(840, 500));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        khoiTaoGiaoDien();
        ganSuKien();
        capNhatTrangThaiKetNoi();
    }

    private void khoiTaoGiaoDien() {
        JPanel pnlChinh = new JPanel(new GridLayout(1, 2));
        pnlChinh.add(taoPanelGioiThieu());
        pnlChinh.add(taoPanelDangNhap());
        setContentPane(pnlChinh);
    }

    private JPanel taoPanelGioiThieu() {
        JPanel pnlTrai = new JPanel(new BorderLayout());
        pnlTrai.setBackground(UiTheme.BRAND_EMERALD_SOFT);
        pnlTrai.setBorder(new EmptyBorder(32, 36, 32, 36));

        JPanel pnlBrand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlBrand.setOpaque(false);
        pnlBrand.add(new UiIcon.Avatar("G", UiTheme.BRAND_EMERALD, 36, 10));
        pnlBrand.add(UiTheme.taoNhan("GREEN HOME", 18, Font.BOLD, UiTheme.BRAND_EMERALD_DARK));
        pnlTrai.add(pnlBrand, BorderLayout.NORTH);

        JLabel lblTieuDe = new JLabel("<html>Phần mềm bán hàng<br>Siêu thị Điện máy Green Home</html>");
        lblTieuDe.setFont(UiTheme.font(26, Font.BOLD));
        lblTieuDe.setForeground(UiTheme.TEXT_PRIMARY);

        JPanel pnlGiua = new JPanel(new GridBagLayout());
        pnlGiua.setOpaque(false);
        pnlGiua.add(lblTieuDe);
        pnlTrai.add(pnlGiua, BorderLayout.CENTER);

        return pnlTrai;
    }

    private JPanel taoPanelDangNhap() {
        JPanel pnlPhai = new JPanel(new GridBagLayout());
        pnlPhai.setBackground(UiTheme.BG_APP);
        pnlPhai.setBorder(new MatteBorder(0, 1, 0, 0, UiTheme.BORDER));

        UiTheme.RoundedPanel pnlCard = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 16);
        pnlCard.setLayout(new BoxLayout(pnlCard, BoxLayout.Y_AXIS));
        pnlCard.setBorder(new EmptyBorder(32, 34, 30, 34));
        pnlCard.setPreferredSize(new Dimension(430, 410));

        JLabel lblTieuDe = UiTheme.taoNhan("Đăng nhập", 26, Font.BOLD, UiTheme.TEXT_PRIMARY);
        lblTieuDe.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtTenDangNhap = new JTextField();
        txtMatKhau = new JPasswordField();
        dinhDangONhap(txtTenDangNhap);
        dinhDangONhap(txtMatKhau);

        btnDangNhap = UiTheme.taoNutChinh("Đăng nhập");
        btnDangNhap.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnDangNhap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btnDangNhap.setPreferredSize(new Dimension(340, 44));

        pnlCard.add(lblTieuDe);
        pnlCard.add(Box.createVerticalStrut(26));
        pnlCard.add(taoNhanTruong("Tên đăng nhập"));
        pnlCard.add(Box.createVerticalStrut(8));
        pnlCard.add(txtTenDangNhap);
        pnlCard.add(Box.createVerticalStrut(18));
        pnlCard.add(taoNhanTruong("Mật khẩu"));
        pnlCard.add(Box.createVerticalStrut(8));
        pnlCard.add(txtMatKhau);
        pnlCard.add(Box.createVerticalStrut(24));
        pnlCard.add(btnDangNhap);
        pnlCard.add(Box.createVerticalStrut(18));
        pnlCard.add(taoDongTrangThaiKetNoi());

        pnlPhai.add(pnlCard);
        getRootPane().setDefaultButton(btnDangNhap);
        return pnlPhai;
    }

    private JPanel taoDongTrangThaiKetNoi() {
        JPanel pnlKetNoi = new JPanel(new BorderLayout(8, 0));
        pnlKetNoi.setOpaque(false);
        pnlKetNoi.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlKetNoi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        lblTrangThaiKetNoi = UiTheme.taoNhan("● Đang kiểm tra SQL Server...", 12, Font.BOLD, UiTheme.TEXT_MUTED);
        btnKiemTraKetNoi = UiTheme.taoNutPhu("Kiểm tra lại");
        btnKiemTraKetNoi.setPreferredSize(new Dimension(112, 32));

        pnlKetNoi.add(lblTrangThaiKetNoi, BorderLayout.CENTER);
        pnlKetNoi.add(btnKiemTraKetNoi, BorderLayout.EAST);
        return pnlKetNoi;
    }

    private JLabel taoNhanTruong(String text) {
        JLabel lbl = UiTheme.taoNhan(text, 13, Font.BOLD, UiTheme.TEXT_MUTED);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private void dinhDangONhap(JTextField txt) {
        UiTheme.dinhDangInput(txt);
        txt.setAlignmentX(Component.LEFT_ALIGNMENT);
        txt.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txt.setPreferredSize(new Dimension(340, 44));
    }

    private void ganSuKien() {
        btnDangNhap.addActionListener(e -> xuLyDangNhap());
        btnKiemTraKetNoi.addActionListener(e -> capNhatTrangThaiKetNoi());
    }

    /** Kiểm tra kết nối SQL Server qua BUS; khóa nút Đăng nhập nếu chưa kết nối. */
    private void capNhatTrangThaiKetNoi() {
        boolean daKetNoi = dangNhapBUS.kiemTraKetNoi();
        if (daKetNoi) {
            lblTrangThaiKetNoi.setText("● Đã kết nối SQL Server");
            lblTrangThaiKetNoi.setForeground(UiTheme.BRAND_EMERALD_DARK);
        } else {
            lblTrangThaiKetNoi.setText("● Chưa kết nối SQL Server");
            lblTrangThaiKetNoi.setForeground(UiTheme.DANGER_RED);
        }
        btnDangNhap.setEnabled(daKetNoi);
    }

    private void xuLyDangNhap() {
        String tenDangNhap = txtTenDangNhap.getText().trim();
        char[] matKhau = txtMatKhau.getPassword();
        try {
            if (tenDangNhap.isEmpty() || matKhau.length == 0) {
                UiTheme.hienThiCanhBao(this, "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
                return;
            }
            NhanVien nv = dangNhapBUS.dangNhap(tenDangNhap, matKhau);
            PhienDangNhap.batDau(nv);
            boolean laQuanLy = (nv.getTaiKhoan().getVaiTro() == VaiTro.QUAN_LY);
            new MainFrame(nv.getHoTen(), laQuanLy).setVisible(true);
            dispose();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        } finally {
            Arrays.fill(matKhau, '\0');
            txtMatKhau.setText("");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
