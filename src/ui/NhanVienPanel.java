package ui;

import bus.NhanVienBUS;
import entity.NhanVien;
import entity.TaiKhoan;
import enums.VaiTro;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;
import util.HoTroPhimTat;
import util.PhienDangNhap;

/**
 * Giao dien quan ly nhan vien va tai khoan (UC009 - Studio Light Mode).
 * Chi dung entity.NhanVien + entity.TaiKhoan qua NhanVienBUS.
 */
public class NhanVienPanel extends JPanel implements HoTroPhimTat {

    private final List<NhanVien> dsNhanVien = new ArrayList<>();
    private final List<NhanVien> dsDangHienThi = new ArrayList<>();
    private final NhanVienBUS nhanVienBUS;

    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<String> cmbVaiTro = new JComboBox<>(new String[]{
            "Tất cả chức vụ", "Nhân viên bán hàng", "Quản lý"
    });
    private final JComboBox<String> cmbTrangThai = new JComboBox<>(new String[]{
            "Mọi trạng thái", "Đang làm", "Đã khóa", "Đã nghỉ"
    });

    private final JLabel lblDangLam = new JLabel("0");
    private final JLabel lblTaiKhoan = new JLabel("0");
    private final JLabel lblNgung = new JLabel("0");
    private final JLabel lblSoDong = UiTheme.taoNhan("0 nhân viên", 12, Font.PLAIN, UiTheme.TEXT_SUBTLE);

    private final DefaultTableModel mdlNhanVien = UiTheme.taoModelBang(
            "Nhân viên", "Liên hệ", "Chức vụ", "Tài khoản", "Trạng thái", "Sửa", "Khóa / Mở");
    private final JTable tblNhanVien = new JTable(mdlNhanVien);

    public NhanVienPanel() {
        String maNV = PhienDangNhap.maNVAnToan();
        if (maNV != null && !PhienDangNhap.laQuanLy()) {
            throw new SecurityException("Chỉ Quản lý được mở màn hình Nhân viên.");
        }
        this.nhanVienBUS = new NhanVienBUS(maNV);
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG_APP);
        taoGiaoDien();
        lamMoiTuCSDL();
    }

    @Override
    public void phimThemMoi() {
        moForm(null);
    }

    @Override
    public void phimTimKiem() {
        txtTimKiem.requestFocusInWindow();
        txtTimKiem.selectAll();
    }

    @Override
    public void phimLamMoi() {
        lamMoiTuCSDL();
    }

    public void lamMoiTuCSDL() {
        try {
            dsNhanVien.clear();
            dsNhanVien.addAll(nhanVienBUS.layTatCa());
            locVaHienThi();
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void taoGiaoDien() {
        JPanel pnlTrang = new JPanel(new BorderLayout(0, 16));
        pnlTrang.setBorder(new EmptyBorder(24, 28, 24, 28));
        pnlTrang.setBackground(UiTheme.BG_APP);
        pnlTrang.add(taoPhanDauTrang(), BorderLayout.NORTH);
        pnlTrang.add(taoKhungDanhSach(), BorderLayout.CENTER);
        add(pnlTrang, BorderLayout.CENTER);
    }

    private JPanel taoPhanDauTrang() {
        JPanel pnlTren = new JPanel(new BorderLayout(0, 16));
        pnlTren.setOpaque(false);

        JPanel pnlTieuDe = new JPanel(new BorderLayout());
        pnlTieuDe.setOpaque(false);
        JPanel pnlChu = UiTheme.taoBoxDoc();
        pnlChu.add(UiTheme.taoNhan("Nhân viên & Tài khoản", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlChu.add(Box.createVerticalStrut(4));
        pnlChu.add(UiTheme.taoNhan("Quản lý hồ sơ, chức vụ, phân quyền và trạng thái truy cập hệ thống.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlTieuDe.add(pnlChu, BorderLayout.WEST);

        JPanel pnlNutTren = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutTren.setOpaque(false);
        JButton btnDatLaiMK = UiTheme.taoNutPhu("Đặt lại mật khẩu");
        btnDatLaiMK.setToolTipText("Đặt lại mật khẩu về mặc định 123456 cho nhân viên đang chọn");
        btnDatLaiMK.addActionListener(e -> datLaiMatKhauDangChon());
        JButton btnThem = UiTheme.taoNutChinh("+ Thêm nhân viên");
        btnThem.setToolTipText("Thêm nhân viên mới (Ctrl + N)");
        btnThem.addActionListener(e -> moForm(null));
        pnlNutTren.add(btnDatLaiMK);
        pnlNutTren.add(btnThem);
        pnlTieuDe.add(pnlNutTren, BorderLayout.EAST);
        pnlTren.add(pnlTieuDe, BorderLayout.NORTH);

        JPanel pnlThongKe = new JPanel(new GridLayout(1, 3, 14, 0));
        pnlThongKe.setOpaque(false);
        pnlThongKe.setPreferredSize(new Dimension(0, 110));
        pnlThongKe.add(UiTheme.taoTheKpi("Đang làm việc", lblDangLam, "Nhân viên còn làm việc", UiTheme.ACCENT_BLUE));
        pnlThongKe.add(UiTheme.taoTheKpi("Tài khoản hoạt động", lblTaiKhoan, "Được phép đăng nhập", UiTheme.BRAND_EMERALD));
        pnlThongKe.add(UiTheme.taoTheKpi("Đã nghỉ / Khóa", lblNgung, "Nhân viên nghỉ hoặc bị khóa", UiTheme.WARN_AMBER));
        pnlTren.add(pnlThongKe, BorderLayout.CENTER);
        return pnlTren;
    }

    private JPanel taoKhungDanhSach() {
        UiTheme.RoundedPanel pnlDanhSach = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlDanhSach.setLayout(new BorderLayout(0, 12));
        pnlDanhSach.setBorder(new EmptyBorder(16, 16, 12, 16));

        JPanel pnlBoLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlBoLoc.setOpaque(false);
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setPreferredSize(new Dimension(280, 36));
        txtTimKiem.putClientProperty("JTextField.placeholderText", "Tìm họ tên, mã, SĐT hoặc tài khoản...");
        txtTimKiem.setToolTipText("Tìm họ tên, mã, SĐT hoặc tài khoản (Ctrl + F)");
        UiTheme.dinhDangComboBox(cmbVaiTro);
        UiTheme.dinhDangComboBox(cmbTrangThai);
        cmbVaiTro.setPreferredSize(new Dimension(175, 36));
        cmbTrangThai.setPreferredSize(new Dimension(165, 36));
        pnlBoLoc.add(txtTimKiem);
        pnlBoLoc.add(cmbVaiTro);
        pnlBoLoc.add(cmbTrangThai);
        pnlDanhSach.add(pnlBoLoc, BorderLayout.NORTH);

        cauHinhBang();
        JScrollPane scrBang = UiTheme.bocScrollPane(tblNhanVien);
        pnlDanhSach.add(scrBang, BorderLayout.CENTER);

        JPanel pnlDuoi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        pnlDuoi.setOpaque(false);
        pnlDuoi.add(lblSoDong);
        pnlDanhSach.add(pnlDuoi, BorderLayout.SOUTH);

        UiTheme.khiThayDoiText(txtTimKiem, this::locVaHienThi);
        cmbVaiTro.addActionListener(e -> locVaHienThi());
        cmbTrangThai.addActionListener(e -> locVaHienThi());
        return pnlDanhSach;
    }

    private void cauHinhBang() {
        UiTheme.dinhDangBang(tblNhanVien);
        tblNhanVien.setRowHeight(56);
        tblNhanVien.setAutoCreateRowSorter(true);

        DefaultTableCellRenderer boVe = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 12, 0, 6));
                int modelCol = table.convertColumnIndexToModel(column);
                setHorizontalAlignment(modelCol >= 5 ? SwingConstants.CENTER : SwingConstants.LEFT);
                if (isSelected) {
                    setBackground(UiTheme.BG_ROW_SELECTED);
                    if (modelCol == 4) {
                        setFont(UiTheme.font(13, Font.BOLD));
                        if ("Đã khóa".equals(value)) {
                            setForeground(UiTheme.DANGER_RED);
                        } else if ("Đã nghỉ".equals(value)) {
                            setForeground(UiTheme.TEXT_MUTED);
                        } else {
                            setForeground(UiTheme.BRAND_EMERALD_DARK);
                        }
                    } else {
                        setForeground(UiTheme.TEXT_ROW_SELECTED);
                    }
                } else {
                    setBackground(row % 2 == 0 ? UiTheme.BG_SURFACE : UiTheme.BG_ROW_ALT);
                    if (modelCol == 2) {
                        setFont(UiTheme.font(13, Font.BOLD));
                        setForeground("Quản lý".equals(value) ? UiTheme.ACCENT_BLUE : UiTheme.BRAND_EMERALD_DARK);
                    } else if (modelCol == 5) {
                        setForeground(UiTheme.ACCENT_BLUE);
                    } else if (modelCol == 6) {
                        if ("Khóa".equals(value)) {
                            setForeground(UiTheme.DANGER_RED);
                        } else if ("Mở khóa".equals(value)) {
                            setForeground(UiTheme.BRAND_EMERALD_DARK);
                        } else {
                            setForeground(UiTheme.TEXT_MUTED);
                        }
                    } else if (modelCol == 4) {
                        setFont(UiTheme.font(13, Font.BOLD));
                        if ("Đã khóa".equals(value)) {
                            setForeground(UiTheme.DANGER_RED);
                        } else if ("Đang làm".equals(value)) {
                            setForeground(UiTheme.BRAND_EMERALD_DARK);
                        } else {
                            setForeground(UiTheme.TEXT_MUTED);
                        }
                    } else {
                        setForeground(UiTheme.TEXT_PRIMARY);
                    }
                }
                return this;
            }
        };
        for (int i = 0; i < tblNhanVien.getColumnCount(); i++) {
            tblNhanVien.getColumnModel().getColumn(i).setCellRenderer(boVe);
        }
        int[] doRong = {220, 175, 145, 135, 100, 65, 95};
        for (int i = 0; i < doRong.length; i++) {
            tblNhanVien.getColumnModel().getColumn(i).setPreferredWidth(doRong[i]);
        }

        tblNhanVien.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int dong = tblNhanVien.rowAtPoint(e.getPoint());
                int cot = tblNhanVien.columnAtPoint(e.getPoint());
                if (dong < 0 || (cot != 5 && cot != 6)) {
                    return;
                }
                NhanVien nv = dsDangHienThi.get(tblNhanVien.convertRowIndexToModel(dong));
                if (cot == 5) {
                    moForm(nv);
                } else {
                    doiKhoaTaiKhoan(nv);
                }
            }
        });
    }

    private void locVaHienThi() {
        String tuKhoa = txtTimKiem.getText().trim().toLowerCase(Locale.ROOT);
        String vaiTroLoc = String.valueOf(cmbVaiTro.getSelectedItem());
        String trangThaiLoc = String.valueOf(cmbTrangThai.getSelectedItem());

        dsDangHienThi.clear();
        mdlNhanVien.setRowCount(0);

        int soDangLam = 0;
        int soTaiKhoanMo = 0;
        int soNgung = 0;

        for (NhanVien nv : dsNhanVien) {
            TaiKhoan tk = nv.getTaiKhoan();
            boolean taiKhoanMo = (tk != null && tk.isDangHoatDong());
            String tenDangNhap = (tk == null || tk.getTenDangNhap() == null) ? "" : tk.getTenDangNhap();
            String tenVaiTro = (tk != null && tk.getVaiTro() == VaiTro.QUAN_LY)
                    ? "Quản lý" : "Nhân viên bán hàng";

            if (nv.isDangLamViec()) {
                soDangLam++;
            }
            if (nv.isDangLamViec() && taiKhoanMo) {
                soTaiKhoanMo++;
            }
            if (!nv.isDangLamViec() || !taiKhoanMo) {
                soNgung++;
            }

            String chuoiTim = (nv.getMaNV() + " " + nv.getHoTen() + " " + nv.getSdtNV()
                    + " " + tenDangNhap + " " + tenVaiTro).toLowerCase(Locale.ROOT);
            boolean khopVaiTro = vaiTroLoc.startsWith("Tất cả") || vaiTroLoc.equals(tenVaiTro);
            boolean khopTrangThai = "Mọi trạng thái".equals(trangThaiLoc)
                    || ("Đang làm".equals(trangThaiLoc) && nv.isDangLamViec() && taiKhoanMo)
                    || ("Đã khóa".equals(trangThaiLoc) && nv.isDangLamViec() && !taiKhoanMo)
                    || ("Đã nghỉ".equals(trangThaiLoc) && !nv.isDangLamViec());

            if (!chuoiTim.contains(tuKhoa) || !khopVaiTro || !khopTrangThai) {
                continue;
            }

            dsDangHienThi.add(nv);
            String cccdAn = (nv.getSoCCCD() != null && nv.getSoCCCD().length() >= 4)
                    ? "****" + nv.getSoCCCD().substring(nv.getSoCCCD().length() - 4) : "";
            String mauPhu = UiTheme.HEX_TEXT_SUBTLE;
            String mauTrangThaiTK = taiKhoanMo ? mauPhu : "#DC2626";
            String trangThaiHienThi = !nv.isDangLamViec()
                    ? "Đã nghỉ"
                    : (taiKhoanMo ? "Đang làm" : "Đã khóa");
            mdlNhanVien.addRow(new Object[]{
                    "<html><b>" + escapeHtml(nv.getHoTen()) + "</b><br><font color='" + mauPhu + "'>"
                            + nv.getMaNV() + "</font></html>",
                    "<html>" + nv.getSdtNV() + "<br><font color='" + mauPhu + "'>CCCD: " + cccdAn + "</font></html>",
                    tenVaiTro,
                    "<html>" + escapeHtml(tenDangNhap) + "<br><font color='" + mauTrangThaiTK + "'>"
                            + (taiKhoanMo ? "Đang mở" : "Đã khóa") + "</font></html>",
                    trangThaiHienThi,
                    "Sửa",
                    nv.isDangLamViec() ? (taiKhoanMo ? "Khóa" : "Mở khóa") : "—"
            });
        }

        lblDangLam.setText(String.valueOf(soDangLam));
        lblTaiKhoan.setText(String.valueOf(soTaiKhoanMo));
        lblNgung.setText(String.valueOf(soNgung));
        lblSoDong.setText(dsDangHienThi.size() + " nhân viên");
    }

    private void doiKhoaTaiKhoan(NhanVien nv) {
        if (!nv.isDangLamViec()) {
            UiTheme.hienThiThongBao(this, "Nhân viên đã nghỉ. Vui lòng cập nhật trạng thái làm việc trước.");
            return;
        }
        TaiKhoan tk = nv.getTaiKhoan();
        if (tk == null) {
            UiTheme.hienThiCanhBao(this, "Nhân viên chưa có tài khoản.");
            return;
        }
        boolean trangThaiCu = tk.isDangHoatDong();
        String hanhDong = trangThaiCu ? "Khóa" : "Mở khóa";
        int xacNhan = JOptionPane.showConfirmDialog(
                this,
                hanhDong + " tài khoản " + tk.getTenDangNhap() + "?\nHồ sơ và lịch sử giao dịch vẫn được giữ nguyên.",
                "Xác nhận",
                JOptionPane.YES_NO_OPTION);
        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (!nhanVienBUS.khoaMoTaiKhoan(nv.getMaNV(), !trangThaiCu)) {
                throw new IllegalArgumentException("Không tìm thấy tài khoản.");
            }
            lamMoiTuCSDL();
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void datLaiMatKhauDangChon() {
        int dong = tblNhanVien.getSelectedRow();
        if (dong < 0) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một nhân viên trong bảng để đặt lại mật khẩu.");
            return;
        }
        NhanVien nv = dsDangHienThi.get(tblNhanVien.convertRowIndexToModel(dong));
        TaiKhoan tk = nv.getTaiKhoan();
        if (tk == null) {
            UiTheme.hienThiCanhBao(this, "Nhân viên chưa có tài khoản.");
            return;
        }
        int xacNhan = JOptionPane.showConfirmDialog(
                this,
                "Đặt lại mật khẩu cho tài khoản " + tk.getTenDangNhap() + " (" + nv.getHoTen()
                        + ") về mặc định " + NhanVienBUS.MAT_KHAU_MAC_DINH + "?",
                "Xác nhận đặt lại mật khẩu",
                JOptionPane.YES_NO_OPTION);
        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (!nhanVienBUS.datLaiMatKhau(nv.getMaNV())) {
                throw new IllegalArgumentException("Không tìm thấy tài khoản nhân viên.");
            }
            UiTheme.hienThiThongBao(this, "Đã đặt lại mật khẩu cho " + nv.getHoTen()
                    + " về " + NhanVienBUS.MAT_KHAU_MAC_DINH + ".");
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void moForm(NhanVien nvCu) {
        NhanVienFormDialog.moForm(this, nhanVienBUS, nvCu, this::lamMoiTuCSDL);
    }

    private static String escapeHtml(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
