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
import javax.swing.JLabel;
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
        dlg.setSize(770, 610);
        dlg.setMinimumSize(new Dimension(640, 520));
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

        UiTheme.chiChoNhapChu(txtHoTen, 50);
        UiTheme.chiChoNhapSo(txtSdt, 10);
        UiTheme.chiChoNhapSo(txtCccd, 12);

        JLabel lblHoTen = taoNhanTruong("Họ tên *");
        JLabel lblSdt = taoNhanTruong("Số điện thoại *");
        JLabel lblCccd = taoNhanTruong("CCCD (12 số) *");
        JLabel lblNgaySinh = taoNhanTruong("Ngày sinh * (dd/MM/yyyy)");
        JLabel lblNgayVaoLam = taoNhanTruong("Ngày vào làm * (dd/MM/yyyy)");
        JLabel lblTenDangNhap = taoNhanTruong("Tên đăng nhập *");

        UiTheme.khiThayDoiText(txtHoTen, () -> kiemTraHoTen(txtHoTen, lblHoTen));
        UiTheme.khiThayDoiText(txtSdt, () -> kiemTraSdt(txtSdt, lblSdt));
        UiTheme.khiThayDoiText(txtCccd, () -> kiemTraCccd(txtCccd, lblCccd));
        UiTheme.khiThayDoiText(txtNgaySinh, () -> kiemTraNgay(txtNgaySinh, lblNgaySinh, txtNgayVaoLam, lblNgayVaoLam));
        UiTheme.khiThayDoiText(txtNgayVaoLam, () -> kiemTraNgay(txtNgaySinh, lblNgaySinh, txtNgayVaoLam, lblNgayVaoLam));
        UiTheme.khiThayDoiText(txtTenDangNhap, () -> kiemTraTenDangNhap(txtTenDangNhap, lblTenDangNhap));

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
        pnlGoc.add(taoThanForm(
                txtHoTen, lblHoTen, txtSdt, lblSdt, txtCccd, lblCccd,
                txtNgaySinh, lblNgaySinh, txtNgayVaoLam, lblNgayVaoLam,
                cmbChonVaiTro, txtTenDangNhap, lblTenDangNhap,
                txtDiaChi, chkDangLam, chkTruyCap), BorderLayout.CENTER);
        pnlGoc.add(taoChanForm(dlg, () -> {
            if (!kiemTraTatCaTruong(
                    txtHoTen, lblHoTen, txtSdt, lblSdt, txtCccd, lblCccd,
                    txtNgaySinh, lblNgaySinh, txtNgayVaoLam, lblNgayVaoLam,
                    txtTenDangNhap, lblTenDangNhap)) {
                return;
            }
            luuNhanVien(dlg, nhanVienBUS, nvCu, khiThanhCong,
                    txtHoTen, txtSdt, txtCccd, txtNgaySinh, txtNgayVaoLam,
                    cmbChonVaiTro, txtTenDangNhap, txtDiaChi, chkDangLam, chkTruyCap);
        }), BorderLayout.SOUTH);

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

    private static JScrollPane taoThanForm(JTextField txtHoTen, JLabel lblHoTen,
                                           JTextField txtSdt, JLabel lblSdt,
                                           JTextField txtCccd, JLabel lblCccd,
                                           JTextField txtNgaySinh, JLabel lblNgaySinh,
                                           JTextField txtNgayVaoLam, JLabel lblNgayVaoLam,
                                           JComboBox<String> cmbChonVaiTro,
                                           JTextField txtTenDangNhap, JLabel lblTenDangNhap,
                                           JTextField txtDiaChi, JCheckBox chkDangLam, JCheckBox chkTruyCap) {
        JPanel pnlTruong = new JPanel(new GridLayout(4, 2, 16, 14));
        pnlTruong.setOpaque(false);
        pnlTruong.add(taoTruong(lblHoTen, txtHoTen));
        pnlTruong.add(taoTruong(lblSdt, txtSdt));
        pnlTruong.add(taoTruong(lblCccd, txtCccd));
        pnlTruong.add(taoTruong(lblNgaySinh, txtNgaySinh));
        pnlTruong.add(taoTruong(lblNgayVaoLam, txtNgayVaoLam));
        pnlTruong.add(taoTruong(taoNhanTruong("Chức vụ *"), cmbChonVaiTro));
        pnlTruong.add(taoTruong(lblTenDangNhap, txtTenDangNhap));
        pnlTruong.add(taoTruong(taoNhanTruong("Địa chỉ"), txtDiaChi));

        JPanel pnlCheck = new JPanel(new GridLayout(1, 2, 14, 0));
        pnlCheck.setOpaque(false);
        pnlCheck.add(chkDangLam);
        pnlCheck.add(chkTruyCap);
        pnlCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlCheck.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JPanel pnlGiua = new JPanel(new BorderLayout(0, 16));
        pnlGiua.setBackground(UiTheme.BG_SURFACE);
        pnlGiua.setBorder(new EmptyBorder(22, 24, 22, 24));
        pnlGiua.add(pnlTruong, BorderLayout.NORTH);
        pnlGiua.add(pnlCheck, BorderLayout.CENTER);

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

    private static boolean kiemTraHoTen(JTextField txtHoTen, JLabel lblHoTen) {
        String hoTen = txtHoTen.getText().trim();
        String loiTen = hoTen.isEmpty() ? "Nhập họ tên"
                : (!hoTen.matches("[\\p{L} ]{2,50}") ? "Chỉ gồm chữ, 2-50 ký tự" : null);
        UiTheme.datTrangThaiLoi(txtHoTen, lblHoTen, "Họ tên *", loiTen);
        return loiTen == null;
    }

    private static boolean kiemTraSdt(JTextField txtSdt, JLabel lblSdt) {
        String sdt = txtSdt.getText().trim();
        String loiSdt = !sdt.matches("0\\d{9}") ? "10 số, bắt đầu bằng 0" : null;
        UiTheme.datTrangThaiLoi(txtSdt, lblSdt, "Số điện thoại *", loiSdt);
        return loiSdt == null;
    }

    private static boolean kiemTraCccd(JTextField txtCccd, JLabel lblCccd) {
        String cccd = txtCccd.getText().trim();
        String loiCccd = !cccd.matches("\\d{12}") ? "Đúng 12 chữ số" : null;
        UiTheme.datTrangThaiLoi(txtCccd, lblCccd, "CCCD (12 số) *", loiCccd);
        return loiCccd == null;
    }

    private static boolean kiemTraTenDangNhap(JTextField txtTenDangNhap, JLabel lblTenDangNhap) {
        String tenDN = txtTenDangNhap.getText().trim().toLowerCase(Locale.ROOT);
        String loiDN = tenDN.isEmpty() ? "Nhập tên đăng nhập"
                : (!tenDN.matches("[a-z0-9_]{4,30}") ? "4-30 ký tự: a-z, 0-9, _" : null);
        UiTheme.datTrangThaiLoi(txtTenDangNhap, lblTenDangNhap, "Tên đăng nhập *", loiDN);
        return loiDN == null;
    }

    private static boolean kiemTraNgay(JTextField txtNgaySinh, JLabel lblNgaySinh,
                                       JTextField txtNgayVaoLam, JLabel lblNgayVaoLam) {
        LocalDate ngaySinh = null;
        String loiNS = null;
        String nsText = txtNgaySinh.getText().trim();
        if (nsText.isEmpty()) {
            loiNS = "Nhập dd/MM/yyyy";
        } else {
            try {
                ngaySinh = LocalDate.parse(nsText, DINH_DANG_NGAY);
                if (ngaySinh.isAfter(LocalDate.now())) {
                    loiNS = "Không ở tương lai";
                } else if (ngaySinh.plusYears(18).isAfter(LocalDate.now())) {
                    loiNS = "Phải từ 18 tuổi";
                }
            } catch (DateTimeParseException ex) {
                loiNS = "Sai định dạng dd/MM/yyyy";
            }
        }

        LocalDate ngayVaoLam = null;
        String loiNVL = null;
        String nvlText = txtNgayVaoLam.getText().trim();
        if (nvlText.isEmpty()) {
            loiNVL = "Nhập dd/MM/yyyy";
        } else {
            try {
                ngayVaoLam = LocalDate.parse(nvlText, DINH_DANG_NGAY);
                if (ngayVaoLam.isAfter(LocalDate.now())) {
                    loiNVL = "Không ở tương lai";
                }
            } catch (DateTimeParseException ex) {
                loiNVL = "Sai định dạng dd/MM/yyyy";
            }
        }

        if (loiNS == null && ngaySinh != null && ngayVaoLam != null && !ngaySinh.isBefore(ngayVaoLam)) {
            loiNS = "Phải trước ngày vào làm";
        }
        UiTheme.datTrangThaiLoi(txtNgaySinh, lblNgaySinh, "Ngày sinh * (dd/MM/yyyy)", loiNS);
        UiTheme.datTrangThaiLoi(txtNgayVaoLam, lblNgayVaoLam, "Ngày vào làm * (dd/MM/yyyy)", loiNVL);
        return loiNS == null && loiNVL == null;
    }

    private static boolean kiemTraTatCaTruong(
            JTextField txtHoTen, JLabel lblHoTen,
            JTextField txtSdt, JLabel lblSdt,
            JTextField txtCccd, JLabel lblCccd,
            JTextField txtNgaySinh, JLabel lblNgaySinh,
            JTextField txtNgayVaoLam, JLabel lblNgayVaoLam,
            JTextField txtTenDangNhap, JLabel lblTenDangNhap) {
        boolean hopLe = true;
        if (!kiemTraHoTen(txtHoTen, lblHoTen)) hopLe = false;
        if (!kiemTraSdt(txtSdt, lblSdt)) hopLe = false;
        if (!kiemTraCccd(txtCccd, lblCccd)) hopLe = false;
        if (!kiemTraTenDangNhap(txtTenDangNhap, lblTenDangNhap)) hopLe = false;
        if (!kiemTraNgay(txtNgaySinh, lblNgaySinh, txtNgayVaoLam, lblNgayVaoLam)) hopLe = false;
        return hopLe;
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
        LocalDate ngaySinh = LocalDate.parse(txtNgaySinh.getText().trim(), DINH_DANG_NGAY);
        LocalDate ngayVaoLam = LocalDate.parse(txtNgayVaoLam.getText().trim(), DINH_DANG_NGAY);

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

    private static JPanel taoTruong(JLabel lblNhan, JComponent comp) {
        JPanel pnl = new JPanel(new BorderLayout(0, 6));
        pnl.setOpaque(false);
        pnl.add(lblNhan, BorderLayout.NORTH);
        pnl.add(comp, BorderLayout.CENTER);
        return pnl;
    }

    private static JLabel taoNhanTruong(String nhan) {
        return UiTheme.taoNhan(nhan, 12, Font.BOLD, UiTheme.TEXT_MUTED);
    }

    private static JCheckBox taoCheckBox(String nhan, boolean daChon) {
        JCheckBox chk = new JCheckBox(nhan, daChon);
        UiTheme.dinhDangCheckBox(chk);
        chk.setFont(UiTheme.font(12, Font.PLAIN));
        return chk;
    }
}
