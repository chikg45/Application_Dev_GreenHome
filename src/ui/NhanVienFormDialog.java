package ui;

import bus.NhanVienBUS;
import entity.NhanVien;
import entity.TaiKhoan;
import enums.VaiTro;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import ui.theme.UiTheme;

/**
 * Hop thoai Them moi va Cap nhat Nhan vien & Tai khoan (Studio Light Mode).
 */
public final class NhanVienFormDialog {

    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter
            .ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private NhanVienFormDialog() {
    }

    /** Mo hop thoai them moi hoac cap nhat nhan vien. */
    public static void moForm(Component parent, NhanVienBUS nhanVienBUS,
                              NhanVien nvCu, Runnable khiThanhCong) {
        boolean dangSua = (nvCu != null);
        TaiKhoan tkCu = (nvCu != null) ? nvCu.getTaiKhoan() : null;

        Window cuaSoCha = SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(cuaSoCha, dangSua ? "Cập nhật nhân viên" : "Thêm nhân viên",
                Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(770, 680);
        dlg.setMinimumSize(new Dimension(640, 560));
        dlg.setLocationRelativeTo(cuaSoCha);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JTextField txtHoTen = taoInput(dangSua ? nvCu.getHoTen() : "");
        JTextField txtSdt = taoInput(dangSua ? nvCu.getSdtNV() : "");
        JTextField txtCccd = taoInput(dangSua ? nvCu.getSoCCCD() : "");
        JTextField txtNgaySinh = taoInput(dangSua ? DINH_DANG_NGAY.format(nvCu.getNgaySinh()) : "");
        JTextField txtNgayVaoLam = taoInput(dangSua
                ? DINH_DANG_NGAY.format(nvCu.getNgayVaoLam()) : DINH_DANG_NGAY.format(LocalDate.now()));
        JComboBox<String> cmbChonVaiTro = taoComboVaiTro(dangSua, tkCu);
        JTextField txtTenDangNhap = taoInput(dangSua && tkCu != null ? tkCu.getTenDangNhap() : "");
        JTextField txtDiaChi = taoInput(dangSua && nvCu.getDiaChi() != null ? nvCu.getDiaChi() : "");

        JCheckBox chkDangLam = taoCheckBox("Nhân viên đang làm việc", !dangSua || nvCu.isDangLamViec());
        JCheckBox chkTruyCap = taoCheckBox("Cho phép truy cập tài khoản",
                !dangSua || (tkCu != null && tkCu.isDangHoatDong()));
        chkTruyCap.setEnabled(chkDangLam.isSelected());
        chkDangLam.addActionListener(e -> {
            if (!chkDangLam.isSelected()) {
                chkTruyCap.setSelected(false);
            }
            chkTruyCap.setEnabled(chkDangLam.isSelected());
        });

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(UiTheme.BG_SURFACE);
        pnlGoc.add(taoPhanDauForm(nvCu), BorderLayout.NORTH);
        pnlGoc.add(taoThanForm(txtHoTen, txtSdt, txtCccd, txtNgaySinh, txtNgayVaoLam,
                cmbChonVaiTro, txtTenDangNhap, txtDiaChi, chkDangLam, chkTruyCap), BorderLayout.CENTER);
        pnlGoc.add(taoChanForm(dlg, () -> luuNhanVien(
                dlg, nhanVienBUS, nvCu, khiThanhCong,
                txtHoTen, txtSdt, txtCccd, txtNgaySinh, txtNgayVaoLam,
                cmbChonVaiTro, txtTenDangNhap, txtDiaChi, chkDangLam, chkTruyCap)), BorderLayout.SOUTH);

        dlg.setContentPane(pnlGoc);
        dlg.setVisible(true);
    }

    private static JComboBox<String> taoComboVaiTro(boolean dangSua, TaiKhoan tkCu) {
        JComboBox<String> cmb = new JComboBox<>(new String[]{"Nhân viên bán hàng", "Quản lý"});
        UiTheme.dinhDangComboBox(cmb);
        if (dangSua && tkCu != null && tkCu.getVaiTro() == VaiTro.QUAN_LY) {
            cmb.setSelectedItem("Quản lý");
        }
        return cmb;
    }

    private static JPanel taoPhanDauForm(NhanVien nvCu) {
        boolean dangSua = (nvCu != null);
        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setBackground(UiTheme.BG_SURFACE);
        pnlDau.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(18, 24, 18, 24)));
        JPanel pnlTieuDe = UiTheme.taoBoxDoc();
        pnlTieuDe.add(UiTheme.taoNhan(dangSua ? "Cập nhật nhân viên" : "Thêm nhân viên",
                20, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlTieuDe.add(Box.createVerticalStrut(4));
        pnlTieuDe.add(UiTheme.taoNhan(
                dangSua ? "Mã hồ sơ: " + nvCu.getMaNV() : "Tạo hồ sơ nhân viên và tài khoản truy cập.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlDau.add(pnlTieuDe, BorderLayout.WEST);
        return pnlDau;
    }

    private static JScrollPane taoThanForm(JTextField txtHoTen, JTextField txtSdt, JTextField txtCccd,
                                           JTextField txtNgaySinh, JTextField txtNgayVaoLam,
                                           JComboBox<String> cmbChonVaiTro, JTextField txtTenDangNhap,
                                           JTextField txtDiaChi, JCheckBox chkDangLam, JCheckBox chkTruyCap) {
        JPanel pnlTruong = new JPanel(new GridLayout(4, 2, 16, 14));
        pnlTruong.setOpaque(false);
        pnlTruong.add(taoTruong("Họ tên *", txtHoTen));
        pnlTruong.add(taoTruong("Số điện thoại *", txtSdt));
        pnlTruong.add(taoTruong("CCCD (12 số) *", txtCccd));
        pnlTruong.add(taoTruong("Ngày sinh * (dd/MM/yyyy)", txtNgaySinh));
        pnlTruong.add(taoTruong("Ngày vào làm * (dd/MM/yyyy)", txtNgayVaoLam));
        pnlTruong.add(taoTruong("Chức vụ *", cmbChonVaiTro));
        pnlTruong.add(taoTruong("Tên đăng nhập *", txtTenDangNhap));
        pnlTruong.add(taoTruong("Địa chỉ", txtDiaChi));

        JPanel pnlCheck = new JPanel(new GridLayout(1, 2, 14, 0));
        pnlCheck.setOpaque(false);
        pnlCheck.add(chkDangLam);
        pnlCheck.add(chkTruyCap);
        pnlCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlCheck.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JPanel pnlChuY = UiTheme.taoOThongBao(
                "Tài khoản mới được cấp mật khẩu mặc định 123456 (đã băm an toàn trong CSDL).");
        pnlChuY.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlChuY.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));

        JPanel pnlDuoiForm = UiTheme.taoBoxDoc();
        pnlDuoiForm.add(pnlCheck);
        pnlDuoiForm.add(Box.createVerticalStrut(14));
        pnlDuoiForm.add(pnlChuY);

        JPanel pnlGiua = new JPanel(new BorderLayout(0, 16));
        pnlGiua.setBackground(UiTheme.BG_SURFACE);
        pnlGiua.setBorder(new EmptyBorder(22, 24, 22, 24));
        pnlGiua.add(pnlTruong, BorderLayout.NORTH);
        pnlGiua.add(pnlDuoiForm, BorderLayout.CENTER);

        JScrollPane scrForm = new JScrollPane(pnlGiua);
        scrForm.setBorder(null);
        scrForm.getViewport().setBackground(UiTheme.BG_SURFACE);
        return scrForm;
    }

    private static JPanel taoChanForm(JDialog dlg, Runnable khiLuu) {
        JPanel pnlChan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        pnlChan.setBackground(UiTheme.BG_SURFACE_ALT);
        pnlChan.setBorder(new MatteBorder(1, 0, 0, 0, UiTheme.BORDER));
        JButton btnHuy = UiTheme.taoNutPhu("Quay lại");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu thông tin");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> khiLuu.run());
        pnlChan.add(btnHuy);
        pnlChan.add(btnLuu);
        return pnlChan;
    }

    private static void luuNhanVien(
            JDialog dlg, NhanVienBUS nhanVienBUS, NhanVien nvCu, Runnable khiThanhCong,
            JTextField txtHoTen, JTextField txtSdt, JTextField txtCccd,
            JTextField txtNgaySinh, JTextField txtNgayVaoLam,
            JComboBox<String> cmbChonVaiTro, JTextField txtTenDangNhap,
            JTextField txtDiaChi, JCheckBox chkDangLam, JCheckBox chkTruyCap) {

        String hoTen = txtHoTen.getText().trim();
        String sdt = txtSdt.getText().trim();
        String cccd = txtCccd.getText().trim();
        String tenDangNhap = txtTenDangNhap.getText().trim().toLowerCase(Locale.ROOT);

        if (hoTen.isEmpty() || !sdt.matches("0\\d{9}") || !cccd.matches("\\d{12}")) {
            UiTheme.hienThiCanhBao(dlg, "Nhập họ tên, SĐT 10 chữ số (bắt đầu bằng 0) và CCCD 12 chữ số hợp lệ.");
            return;
        }
        if (!tenDangNhap.matches("[a-z0-9_]{4,30}")) {
            UiTheme.hienThiCanhBao(dlg, "Tên đăng nhập cần 4-30 ký tự (chữ thường, số hoặc gạch dưới).");
            return;
        }

        LocalDate ngaySinh;
        LocalDate ngayVaoLam;
        try {
            ngaySinh = LocalDate.parse(txtNgaySinh.getText().trim(), DINH_DANG_NGAY);
            ngayVaoLam = LocalDate.parse(txtNgayVaoLam.getText().trim(), DINH_DANG_NGAY);
        } catch (DateTimeParseException ex) {
            UiTheme.hienThiCanhBao(dlg, "Ngày phải đúng định dạng dd/MM/yyyy.");
            return;
        }
        if (!ngaySinh.isBefore(ngayVaoLam) || ngaySinh.isAfter(LocalDate.now())) {
            UiTheme.hienThiCanhBao(dlg, "Ngày sinh phải trước ngày vào làm và không ở tương lai.");
            return;
        }

        try {
            NhanVien duLieu = new NhanVien();
            NhanVien banLuuCu = null;
            if (nvCu != null) {
                duLieu.setMaNV(nvCu.getMaNV());
                banLuuCu = nhanVienBUS.timTheoMa(nvCu.getMaNV());
            }
            duLieu.setHoTen(hoTen);
            duLieu.setSdtNV(sdt);
            duLieu.setSoCCCD(cccd);
            duLieu.setNgaySinh(ngaySinh);
            duLieu.setNgayVaoLam(ngayVaoLam);
            duLieu.setDiaChi(txtDiaChi.getText().trim());
            duLieu.setDangLamViec(chkDangLam.isSelected());

            TaiKhoan tk = new TaiKhoan();
            if (nvCu != null) {
                if (banLuuCu == null || banLuuCu.getTaiKhoan() == null) {
                    throw new IllegalArgumentException("Không tìm thấy tài khoản cần sửa.");
                }
                tk.setMaTK(banLuuCu.getTaiKhoan().getMaTK());
            }
            tk.setTenDangNhap(tenDangNhap);
            tk.setVaiTro("Quản lý".equals(cmbChonVaiTro.getSelectedItem())
                    ? VaiTro.QUAN_LY : VaiTro.NHAN_VIEN_BAN_HANG);
            tk.setDangHoatDong(chkDangLam.isSelected() && chkTruyCap.isSelected());
            duLieu.setTaiKhoan(tk);

            if (nvCu == null) {
                nhanVienBUS.themNhanVien(duLieu);
            } else if (!nhanVienBUS.capNhatNhanVien(duLieu)) {
                throw new IllegalArgumentException("Không tìm thấy hồ sơ cần cập nhật.");
            }
            if (khiThanhCong != null) {
                khiThanhCong.run();
            }
            dlg.dispose();
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(dlg, ex);
        }
    }

    private static JTextField taoInput(String giaTri) {
        JTextField txt = new JTextField(giaTri == null ? "" : giaTri);
        UiTheme.dinhDangInput(txt);
        return txt;
    }

    private static JPanel taoTruong(String nhan, JComponent comp) {
        JPanel pnl = new JPanel(new BorderLayout(0, 6));
        pnl.setOpaque(false);
        pnl.add(UiTheme.taoNhan(nhan, 12, Font.BOLD, UiTheme.TEXT_MUTED), BorderLayout.NORTH);
        pnl.add(comp, BorderLayout.CENTER);
        return pnl;
    }

    private static JCheckBox taoCheckBox(String nhan, boolean daChon) {
        JCheckBox chk = new JCheckBox(nhan, daChon);
        UiTheme.dinhDangCheckBox(chk);
        chk.setFont(UiTheme.font(12, Font.PLAIN));
        return chk;
    }
}
