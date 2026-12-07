package ui;

import bus.ThuongHieuBUS;
import entity.ThuongHieu;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;
import util.HoTroPhimTat;
import util.PhienDangNhap;

/**
 * Màn hình riêng cho chức năng Quản lý Thương hiệu sản phẩm (Studio Light Mode).
 * Chỉ gọi ThuongHieuBUS và sử dụng trực tiếp entity.ThuongHieu.
 */
public class ThuongHieuPanel extends JPanel implements HoTroPhimTat {

    private final ThuongHieuBUS thuongHieuBUS;
    private final List<ThuongHieu> dsTatCa = new ArrayList<>();
    private final List<ThuongHieu> dsDangHienThi = new ArrayList<>();

    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<String> cmbSapXep = new JComboBox<>(new String[]{
        "Tên: A → Z",
        "Tên: Z → A",
        "Mã thương hiệu: A → Z"
    });
    private final JLabel lblTong = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.ACCENT_BLUE);

    private final DefaultTableModel mdlThuongHieu = UiTheme.taoModelBang(
            "Mã thương hiệu", "Tên thương hiệu", "Mô tả");
    private final JTable tblThuongHieu = new JTable(mdlThuongHieu);

    public ThuongHieuPanel() {
        this.thuongHieuBUS = new ThuongHieuBUS(PhienDangNhap.maNVAnToan());
        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.BG_APP);
        setBorder(new EmptyBorder(22, 26, 22, 26));
        taoGiaoDien();
        lamMoiTuCSDL();
    }

    @Override
    public void phimThemMoi() {
        moFormThuongHieu(null);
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

    @Override
    public void phimXoa() {
        xoaThuongHieuDangChon();
    }

    private void taoGiaoDien() {
        JPanel pnlDau = new JPanel(new BorderLayout(0, 14));
        pnlDau.setOpaque(false);

        JPanel pnlTieuDe = new JPanel(new BorderLayout());
        pnlTieuDe.setOpaque(false);
        JPanel pnlChu = UiTheme.taoBoxDoc();
        pnlChu.add(UiTheme.taoNhan("Quản lý thương hiệu", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlChu.add(UiTheme.taoNhan("Thêm, cập nhật và quản lý danh mục hãng sản xuất điện máy.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlTieuDe.add(pnlChu, BorderLayout.WEST);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnThem = UiTheme.taoNutChinh("+ Thêm thương hiệu");
        btnThem.setToolTipText("Thêm thương hiệu mới (Ctrl + N)");
        JButton btnSua = UiTheme.taoNutPhu("Sửa");
        JButton btnXoa = UiTheme.taoNutNguyHiem("Xóa");
        btnXoa.setToolTipText("Xóa thương hiệu đang chọn (Delete)");
        JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");
        btnLamMoi.setToolTipText("Làm mới danh sách thương hiệu (F5)");
        btnThem.addActionListener(e -> moFormThuongHieu(null));
        btnSua.addActionListener(e -> suaThuongHieuDangChon());
        btnXoa.addActionListener(e -> xoaThuongHieuDangChon());
        btnLamMoi.addActionListener(e -> lamMoiTuCSDL());
        pnlNut.add(btnThem);
        pnlNut.add(btnSua);
        pnlNut.add(btnXoa);
        pnlNut.add(btnLamMoi);
        pnlTieuDe.add(pnlNut, BorderLayout.EAST);
        pnlDau.add(pnlTieuDe, BorderLayout.NORTH);

        pnlDau.add(UiTheme.taoTheKpi("Tổng số thương hiệu", lblTong, "Các hãng điện máy đang kinh doanh", UiTheme.ACCENT_BLUE),
                BorderLayout.CENTER);
        add(pnlDau, BorderLayout.NORTH);

        UiTheme.RoundedPanel pnlBang = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlBang.setLayout(new BorderLayout(0, 12));
        pnlBang.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel pnlTim = new JPanel(new BorderLayout(10, 0));
        pnlTim.setOpaque(false);
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setToolTipText("Tìm theo mã hoặc tên thương hiệu (Ctrl + F)");
        UiTheme.khiThayDoiText(txtTimKiem, this::locBang);
        cmbSapXep.addActionListener(e -> locBang());
        pnlTim.add(UiTheme.taoNhan("Tìm kiếm:", 13, Font.BOLD, UiTheme.TEXT_MUTED), BorderLayout.WEST);
        pnlTim.add(txtTimKiem, BorderLayout.CENTER);
        pnlTim.add(UiTheme.taoCumSapXep(cmbSapXep, 195), BorderLayout.EAST);
        pnlBang.add(pnlTim, BorderLayout.NORTH);

        UiTheme.dinhDangBang(tblThuongHieu);
        pnlBang.add(UiTheme.bocScrollPane(tblThuongHieu), BorderLayout.CENTER);
        add(pnlBang, BorderLayout.CENTER);
    }

    /** Tải lại danh sách thương hiệu từ CSDL qua ThuongHieuBUS. */
    public void lamMoiTuCSDL() {
        try {
            dsTatCa.clear();
            dsTatCa.addAll(thuongHieuBUS.layTatCa());
            lblTong.setText(String.valueOf(dsTatCa.size()));
            locBang();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void locBang() {
        String tuKhoa = txtTimKiem.getText().trim().toLowerCase();
        mdlThuongHieu.setRowCount(0);
        dsDangHienThi.clear();
        for (ThuongHieu th : dsTatCa) {
            String ma = th.getMaThuongHieu().toLowerCase();
            String ten = th.getTenThuongHieu().toLowerCase();
            if (tuKhoa.isEmpty() || ma.contains(tuKhoa) || ten.contains(tuKhoa)) {
                dsDangHienThi.add(th);
            }
        }
        sapXepThuongHieu(dsDangHienThi, String.valueOf(cmbSapXep.getSelectedItem()));
        for (ThuongHieu th : dsDangHienThi) {
            mdlThuongHieu.addRow(new Object[]{
                th.getMaThuongHieu(),
                th.getTenThuongHieu(),
                th.getMoTaThuongHieu() == null ? "" : th.getMoTaThuongHieu()
            });
        }
    }

    private static void sapXepThuongHieu(List<ThuongHieu> ds, String kieu) {
        Comparator<ThuongHieu> cmpMa = Comparator.comparing(
                ThuongHieu::getMaThuongHieu, String.CASE_INSENSITIVE_ORDER);
        Comparator<ThuongHieu> cmpTenAZ = (a, b) -> {
            int kq = UiTheme.soSanhChuoiVN(a.getTenThuongHieu(), b.getTenThuongHieu());
            return kq != 0 ? kq : cmpMa.compare(a, b);
        };
        Comparator<ThuongHieu> cmp = switch (kieu) {
            case "Tên: Z → A" -> cmpTenAZ.reversed();
            case "Mã thương hiệu: A → Z" -> cmpMa;
            default -> cmpTenAZ;
        };
        ds.sort(cmp);
    }

    private ThuongHieu layDangChon() {
        int dong = tblThuongHieu.getSelectedRow();
        if (dong < 0 || dong >= dsDangHienThi.size()) {
            return null;
        }
        return dsDangHienThi.get(dong);
    }

    private void suaThuongHieuDangChon() {
        ThuongHieu th = layDangChon();
        if (th == null) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn thương hiệu cần sửa.");
            return;
        }
        moFormThuongHieu(th);
    }

    private void xoaThuongHieuDangChon() {
        ThuongHieu th = layDangChon();
        if (th == null) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn thương hiệu cần xóa.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Xóa thương hiệu " + th.getMaThuongHieu() + " - " + th.getTenThuongHieu() + "?",
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (thuongHieuBUS.xoaThuongHieu(th.getMaThuongHieu())) {
                UiTheme.hienThiThongBao(this, "Đã xóa thương hiệu " + th.getMaThuongHieu() + ".");
                lamMoiTuCSDL();
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void moFormThuongHieu(ThuongHieu thCu) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, thCu == null ? "Thêm thương hiệu" : "Sửa thương hiệu",
                Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(420, 320);
        dlg.setLocationRelativeTo(this);

        JPanel pnlForm = new JPanel();
        pnlForm.setLayout(new BoxLayout(pnlForm, BoxLayout.Y_AXIS));
        pnlForm.setBackground(UiTheme.BG_SURFACE);
        pnlForm.setBorder(new EmptyBorder(18, 22, 18, 22));

        JTextField txtMa = new JTextField(thCu == null ? "" : thCu.getMaThuongHieu());
        JTextField txtTen = new JTextField(thCu == null ? "" : thCu.getTenThuongHieu());
        JTextField txtMoTa = new JTextField(thCu == null || thCu.getMoTaThuongHieu() == null ? "" : thCu.getMoTaThuongHieu());
        UiTheme.dinhDangInput(txtMa);
        UiTheme.dinhDangInput(txtTen);
        UiTheme.dinhDangInput(txtMoTa);
        txtMa.setEditable(thCu == null);
        if (thCu != null) {
            txtMa.setFocusable(false);
            txtMa.setBackground(UiTheme.BG_SURFACE_ALT);
        }

        JLabel lblMa = UiTheme.taoNhan("Mã thương hiệu (VD: TH001) *", 12, Font.BOLD, UiTheme.TEXT_MUTED);
        JLabel lblTen = UiTheme.taoNhan("Tên thương hiệu *", 12, Font.BOLD, UiTheme.TEXT_MUTED);
        final boolean[] daThuLuu = {false};

        Runnable kiemTra = () -> {
            String ma = txtMa.getText().trim();
            UiTheme.datTrangThaiLoi(txtMa, lblMa, "Mã thương hiệu (VD: TH001) *",
                    !ma.matches("TH[0-9]{3}") ? "Dạng TH + 3 số (VD: TH001)" : null);
            String ten = txtTen.getText().trim();
            UiTheme.datTrangThaiLoi(txtTen, lblTen, "Tên thương hiệu *",
                    ten.length() < 2 || ten.length() > 50 ? "Từ 2-50 ký tự" : null);
        };
        UiTheme.khiThayDoiText(txtMa, () -> { if (daThuLuu[0]) kiemTra.run(); });
        UiTheme.khiThayDoiText(txtTen, () -> { if (daThuLuu[0]) kiemTra.run(); });

        pnlForm.add(lblMa);
        pnlForm.add(Box.createVerticalStrut(6));
        pnlForm.add(txtMa);
        pnlForm.add(Box.createVerticalStrut(12));
        pnlForm.add(lblTen);
        pnlForm.add(Box.createVerticalStrut(6));
        pnlForm.add(txtTen);
        pnlForm.add(Box.createVerticalStrut(12));
        pnlForm.add(UiTheme.taoNhan("Mô tả", 12, Font.BOLD, UiTheme.TEXT_MUTED));
        pnlForm.add(Box.createVerticalStrut(6));
        pnlForm.add(txtMoTa);
        pnlForm.add(Box.createVerticalStrut(18));

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnHuy = UiTheme.taoNutPhu("Hủy");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> {
            daThuLuu[0] = true;
            kiemTra.run();
            if (Boolean.TRUE.equals(txtMa.getClientProperty("greenhome.hasError"))
                    || Boolean.TRUE.equals(txtTen.getClientProperty("greenhome.hasError"))) {
                return;
            }
            try {
                ThuongHieu moi = new ThuongHieu(txtMa.getText().trim(), txtTen.getText().trim());
                moi.setMoTaThuongHieu(txtMoTa.getText().trim());
                boolean ok = (thCu == null)
                        ? thuongHieuBUS.themThuongHieu(moi)
                        : thuongHieuBUS.capNhatThuongHieu(moi);
                if (ok) {
                    dlg.dispose();
                    UiTheme.hienThiThongBao(this,
                            thCu == null ? "Thêm thương hiệu thành công." : "Cập nhật thương hiệu thành công.");
                    lamMoiTuCSDL();
                }
            } catch (RuntimeException ex) {
                UiTheme.hienThiLoi(dlg, ex);
            }
        });
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnlForm.add(pnlNut);

        dlg.getRootPane().setDefaultButton(btnLuu);
        dlg.setContentPane(pnlForm);
        dlg.setVisible(true);
    }
}
