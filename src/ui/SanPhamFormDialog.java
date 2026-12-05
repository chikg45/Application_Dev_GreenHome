package ui;

import bus.SanPhamBUS;
import entity.SanPham;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.TinhTrangSP;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import ui.theme.UiTheme;

/**
 * Hop thoai Them / Sua / Xem chi tiet san pham va Canh bao ton kho (Studio Light Mode).
 */
public final class SanPhamFormDialog {

    private SanPhamFormDialog() {
    }

    /** Mo hop thoai them moi hoac cap nhat san pham. */
    public static void moForm(Component parent, SanPhamBUS sanPhamBUS, SanPham spCu,
                              List<ThuongHieu> dsThuongHieu, Runnable khiThanhCong) {
        if (dsThuongHieu == null || dsThuongHieu.isEmpty()) {
            UiTheme.hienThiThongBao(parent, "Cần có thương hiệu trước khi thêm sản phẩm.");
            return;
        }

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent),
                spCu == null ? "Thêm sản phẩm" : "Cập nhật sản phẩm",
                Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(720, 720);
        dlg.setLocationRelativeTo(parent);

        FormSanPham f = new FormSanPham(spCu, dsThuongHieu);
        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(UiTheme.BG_SURFACE);
        pnlGoc.add(taoPhanDauForm(spCu), BorderLayout.NORTH);
        pnlGoc.add(xayDungThanForm(f), BorderLayout.CENTER);
        pnlGoc.add(taoThanhNutForm(parent, dlg, sanPhamBUS, spCu, f, khiThanhCong), BorderLayout.SOUTH);

        dlg.setContentPane(pnlGoc);
        dlg.setVisible(true);
    }

    private static JPanel taoPhanDauForm(SanPham spCu) {
        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setBackground(UiTheme.BG_SURFACE);
        pnlDau.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(16, 22, 16, 22)));
        pnlDau.add(UiTheme.taoNhan(
                spCu == null ? "Thêm sản phẩm mới" : "Cập nhật sản phẩm " + spCu.getMaSP(),
                18, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.WEST);
        return pnlDau;
    }

    private static JScrollPane xayDungThanForm(FormSanPham f) {
        JPanel pnlTruong = new JPanel(new GridLayout(0, 2, 14, 12));
        pnlTruong.setBackground(UiTheme.BG_SURFACE);
        pnlTruong.setBorder(new EmptyBorder(18, 22, 16, 22));
        pnlTruong.add(taoCot("Mã sản phẩm *", f.txtMa));
        pnlTruong.add(taoCot("Tên sản phẩm *", f.txtTen));
        pnlTruong.add(taoCot("Danh mục *", f.cmbDM));
        pnlTruong.add(taoCot("Thương hiệu *", f.cmbTH));
        pnlTruong.add(taoCot("Model", f.txtModel));
        pnlTruong.add(taoCot("Đơn vị tính *", f.txtDvt));
        pnlTruong.add(taoCot("Giá niêm yết (đã VAT) *", f.txtGia));
        pnlTruong.add(taoCot("Số lượng tồn", f.txtTon));
        pnlTruong.add(taoCot("Số lượng lỗi", f.txtLoi));
        pnlTruong.add(taoCot("Tồn tối thiểu", f.txtToiThieu));
        pnlTruong.add(taoCot("Trạng thái kinh doanh", f.chkNgungBan));
        pnlTruong.add(taoCot("Tình trạng hiện tại (tự động)", f.txtTinhTrangHienTai));
        pnlTruong.add(taoCot("Thông số kỹ thuật", UiTheme.bocScrollPane(f.txaThongSo)));
        pnlTruong.add(taoCot("Mô tả", UiTheme.bocScrollPane(f.txaMoTa)));

        JScrollPane scrForm = new JScrollPane(pnlTruong);
        scrForm.setBorder(null);
        scrForm.getViewport().setBackground(UiTheme.BG_SURFACE);
        return scrForm;
    }

    private static JPanel taoThanhNutForm(Component parent, JDialog dlg, SanPhamBUS sanPhamBUS,
                                          SanPham spCu, FormSanPham f, Runnable khiThanhCong) {
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        pnlNut.setBackground(UiTheme.BG_SURFACE_ALT);
        pnlNut.setBorder(new MatteBorder(1, 0, 0, 0, UiTheme.BORDER));
        JButton btnHuy = UiTheme.taoNutPhu("Hủy");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu thông tin");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> xuLyLuuSanPham(parent, dlg, sanPhamBUS, spCu, f, khiThanhCong));
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        return pnlNut;
    }

    private static void xuLyLuuSanPham(Component parent, JDialog dlg, SanPhamBUS sanPhamBUS,
                                       SanPham spCu, FormSanPham f, Runnable khiThanhCong) {
        try {
            double giaNiemYet = docSoThucDuong(f.txtGia.getText(), "Giá niêm yết");
            int soLuongTon = docSoNguyenKhongAm(f.txtTon.getText(), "Số lượng tồn");
            int soLuongLoi = docSoNguyenKhongAm(f.txtLoi.getText(), "Số lượng lỗi");
            int tonToiThieu = docSoNguyenKhongAm(f.txtToiThieu.getText(), "Tồn tối thiểu");

            SanPham spMoi = new SanPham(
                    f.txtMa.getText().trim(),
                    f.txtTen.getText().trim(),
                    (DanhMucSP) f.cmbDM.getSelectedItem(),
                    (ThuongHieu) f.cmbTH.getSelectedItem(),
                    f.txaThongSo.getText().trim(),
                    giaNiemYet,
                    f.txtModel.getText().trim(),
                    f.txtDvt.getText().trim(),
                    f.txaMoTa.getText().trim(),
                    f.chkNgungBan.isSelected() ? TinhTrangSP.NgungBan : TinhTrangSP.DangBan,
                    soLuongTon,
                    soLuongLoi,
                    tonToiThieu
            );
            boolean thanhCong = (spCu == null)
                    ? sanPhamBUS.themSanPham(spMoi)
                    : sanPhamBUS.capNhatSanPham(spMoi);
            if (thanhCong) {
                dlg.dispose();
                UiTheme.hienThiThongBao(parent,
                        spCu == null ? "Thêm sản phẩm thành công." : "Cập nhật sản phẩm thành công.");
                if (khiThanhCong != null) {
                    khiThanhCong.run();
                }
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(dlg, ex);
        }
    }

    private static final class FormSanPham {
        final JTextField txtMa;
        final JTextField txtTen;
        final JComboBox<DanhMucSP> cmbDM;
        final JComboBox<ThuongHieu> cmbTH;
        final JTextField txtModel;
        final JTextField txtDvt;
        final JTextField txtGia;
        final JTextField txtTon;
        final JTextField txtLoi;
        final JTextField txtToiThieu;
        final JCheckBox chkNgungBan;
        final JTextField txtTinhTrangHienTai;
        final JTextArea txaThongSo;
        final JTextArea txaMoTa;

        FormSanPham(SanPham spCu, List<ThuongHieu> dsThuongHieu) {
            txtMa = taoO(spCu == null ? "" : spCu.getMaSP());
            txtMa.setEditable(spCu == null);
            txtTen = taoO(spCu == null ? "" : spCu.getTenSP());
            cmbDM = new JComboBox<>(DanhMucSP.values());
            UiTheme.dinhDangComboBox(cmbDM);
            cmbTH = new JComboBox<>(dsThuongHieu.toArray(new ThuongHieu[0]));
            UiTheme.dinhDangComboBox(cmbTH);
            txtModel = taoO(spCu == null ? "" : spCu.getModel());
            txtDvt = taoO(spCu == null ? "Cái" : spCu.getDonViTinh());
            txtGia = taoO(spCu == null ? "" : String.valueOf((long) spCu.getGiaNiemYet()));
            txtTon = taoO(spCu == null ? "0" : String.valueOf(spCu.getSoLuongTon()));
            txtLoi = taoO(spCu == null ? "0" : String.valueOf(spCu.getSoLuongLoi()));
            txtToiThieu = taoO(spCu == null ? "5" : String.valueOf(spCu.getSoLuongTonToiThieu()));
            chkNgungBan = new JCheckBox("Chủ động ngừng kinh doanh");
            UiTheme.dinhDangCheckBox(chkNgungBan);
            txtTinhTrangHienTai = taoO("");
            txtTinhTrangHienTai.setEditable(false);
            txaThongSo = taoTextArea(spCu == null ? "" : spCu.getThongSoKyThuat());
            txaMoTa = taoTextArea(spCu == null ? "" : spCu.getMoTaSP());

            if (spCu != null) {
                cmbDM.setSelectedItem(spCu.getDanhMuc());
                for (int i = 0; i < cmbTH.getItemCount(); i++) {
                    if (cmbTH.getItemAt(i).getMaThuongHieu().equals(spCu.getThuongHieu().getMaThuongHieu())) {
                        cmbTH.setSelectedIndex(i);
                        break;
                    }
                }
                chkNgungBan.setSelected(spCu.getTinhTrang() == TinhTrangSP.NgungBan);
            }
            Runnable capNhatXemTruocTrangThai = this::capNhatTinhTrangHienTai;
            UiTheme.khiThayDoiText(txtTon, capNhatXemTruocTrangThai);
            UiTheme.khiThayDoiText(txtLoi, capNhatXemTruocTrangThai);
            chkNgungBan.addActionListener(e -> capNhatTinhTrangHienTai());
            capNhatTinhTrangHienTai();
        }

        private void capNhatTinhTrangHienTai() {
            if (chkNgungBan.isSelected()) {
                txtTinhTrangHienTai.setText(TinhTrangSP.NgungBan.getTenHienThi());
                return;
            }
            try {
                int ton = Integer.parseInt(txtTon.getText().trim());
                int loi = Integer.parseInt(txtLoi.getText().trim());
                int coTheBan = ton - loi;
                txtTinhTrangHienTai.setText(coTheBan > 0
                        ? TinhTrangSP.DangBan.getTenHienThi() + " (có thể bán: " + coTheBan + ")"
                        : TinhTrangSP.HetHang.getTenHienThi() + " (tồn khả dụng = 0)");
            } catch (NumberFormatException ex) {
                txtTinhTrangHienTai.setText("Tự tính theo Tồn kho - Hàng lỗi");
            }
        }
    }

    /** Hien thi chi tiet mot san pham. */
    public static void moChiTiet(Component parent, SanPham sp) {
        String noiDung = "Mã SP: " + sp.getMaSP()
                + "\nTên sản phẩm: " + sp.getTenSP()
                + "\nDanh mục: " + sp.getDanhMuc()
                + "\nThương hiệu: " + sp.getThuongHieu().getTenThuongHieu()
                + "\nModel: " + sp.getModel()
                + "\nGiá niêm yết (đã VAT): " + UiTheme.dinhDangTien(sp.getGiaNiemYet())
                + "\nTồn kho: " + sp.getSoLuongTon()
                + "\nHàng lỗi: " + sp.getSoLuongLoi()
                + "\nCó thể bán: " + sp.getSoLuongCoTheBan()
                + "\nTình trạng: " + sp.getTinhTrang()
                + (SanPhamBUS.sapHetHang(sp) ? "\n[!] Sắp hết hàng (ngưỡng: " + SanPhamBUS.nguongCanhBao(sp) + ")" : "")
                + "\nThông số kỹ thuật: " + sp.getThongSoKyThuat()
                + "\nMô tả: " + sp.getMoTaSP();
        JTextArea txa = new JTextArea(noiDung, 14, 42);
        txa.setEditable(false);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        UiTheme.dinhDangTextArea(txa);
        JScrollPane scr = UiTheme.bocScrollPane(txa);
        scr.setPreferredSize(new Dimension(500, 320));
        JOptionPane.showMessageDialog(parent, scr, "Chi tiết sản phẩm", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Chon file Excel va nhap danh sach san pham moi vao CSDL. */
    public static void nhapExcel(Component parent, SanPhamBUS sanPhamBUS, Runnable khiThanhCong) {
        Path tep = chonFileExcel(parent);
        if (tep == null) {
            return;
        }
        try {
            List<SanPham> ds = sanPhamBUS.docExcel(tep);
            StringBuilder xemTruoc = new StringBuilder();
            xemTruoc.append("File: ").append(tep.getFileName()).append("\n");
            xemTruoc.append(ds.size()).append(" sản phẩm hợp lệ.\n\n");
            int gioiHan = Math.min(ds.size(), 8);
            for (int i = 0; i < gioiHan; i++) {
                SanPham sp = ds.get(i);
                xemTruoc.append(sp.getMaSP()).append(" - ").append(sp.getTenSP())
                        .append(" | tồn: ").append(sp.getSoLuongTon()).append("\n");
            }
            if (ds.size() > 8) {
                xemTruoc.append("... và ").append(ds.size() - 8).append(" sản phẩm khác.\n");
            }
            xemTruoc.append("\nXác nhận nhập tất cả vào CSDL?");
            int xacNhan = JOptionPane.showConfirmDialog(parent, xemTruoc.toString(),
                    "Xác nhận nhập sản phẩm từ Excel", JOptionPane.YES_NO_OPTION);
            if (xacNhan != JOptionPane.YES_OPTION) {
                return;
            }
            int soDaNhap = sanPhamBUS.nhapExcel(ds);
            UiTheme.hienThiThongBao(parent, "Đã thêm " + soDaNhap + " sản phẩm từ Excel vào SQL Server.");
            if (khiThanhCong != null) {
                khiThanhCong.run();
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(parent, ex);
        }
    }

    /** Chon file Excel va cong them ton kho hang loat vao CSDL. */
    public static void congTonExcel(Component parent, SanPhamBUS sanPhamBUS, Runnable khiThanhCong) {
        Path tep = chonFileExcel(parent);
        if (tep == null) {
            return;
        }
        try {
            List<SanPham> ds = sanPhamBUS.docExcelCongTon(tep);
            StringBuilder xemTruoc = new StringBuilder();
            xemTruoc.append("File: ").append(tep.getFileName()).append("\n");
            xemTruoc.append(ds.size()).append(" sản phẩm hợp lệ để cộng thêm tồn kho.\n\n");
            int gioiHan = Math.min(ds.size(), 8);
            for (int i = 0; i < gioiHan; i++) {
                SanPham sp = ds.get(i);
                xemTruoc.append(sp.getMaSP()).append(" - ").append(sp.getTenSP())
                        .append(" | tồn sau nhập: ").append(sp.getSoLuongTon())
                        .append(" (").append(sp.getTinhTrang()).append(")\n");
            }
            if (ds.size() > 8) {
                xemTruoc.append("... và ").append(ds.size() - 8).append(" sản phẩm khác.\n");
            }
            xemTruoc.append("\nXác nhận cộng tồn kho cho tất cả vào CSDL?");
            int xacNhan = JOptionPane.showConfirmDialog(parent, xemTruoc.toString(),
                    "Xác nhận cộng tồn kho từ Excel", JOptionPane.YES_NO_OPTION);
            if (xacNhan != JOptionPane.YES_OPTION) {
                return;
            }
            int soDaCapNhat = sanPhamBUS.congTonExcel(ds);
            UiTheme.hienThiThongBao(parent, "Đã cộng tồn kho cho " + soDaCapNhat + " sản phẩm trong SQL Server.");
            if (khiThanhCong != null) {
                khiThanhCong.run();
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(parent, ex);
        }
    }

    /** Chon noi luu va xuat file Excel mau nhap san pham moi (.xlsx). */
    public static void taiMauExcel(Component parent, SanPhamBUS sanPhamBUS) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Lưu file Excel mẫu nhập sản phẩm (.xlsx)");
        chooser.setSelectedFile(new java.io.File("Mau_Nhap_SanPham_GreenHome.xlsx"));
        chooser.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path tep = chooser.getSelectedFile().toPath();
        if (!tep.getFileName().toString().toLowerCase().endsWith(".xlsx")) {
            tep = tep.resolveSibling(tep.getFileName() + ".xlsx");
        }
        try {
            sanPhamBUS.xuatExcelMauNhapMoi(tep);
            UiTheme.hienThiThongBao(parent, "Đã xuất file Excel mẫu thành công tại:\n" + tep.toAbsolutePath());
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(parent, ex);
        }
    }

    /** Chon noi luu va xuat file Excel mau cong them ton kho (.xlsx). */
    public static void taiMauExcelCongTon(Component parent, SanPhamBUS sanPhamBUS) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Lưu file Excel mẫu cộng tồn kho (.xlsx)");
        chooser.setSelectedFile(new java.io.File("Mau_Cong_Ton_SanPham_GreenHome.xlsx"));
        chooser.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path tep = chooser.getSelectedFile().toPath();
        if (!tep.getFileName().toString().toLowerCase().endsWith(".xlsx")) {
            tep = tep.resolveSibling(tep.getFileName() + ".xlsx");
        }
        try {
            sanPhamBUS.xuatExcelMauCongTon(tep);
            UiTheme.hienThiThongBao(parent, "Đã xuất file Excel mẫu cộng tồn thành công tại:\n" + tep.toAbsolutePath());
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(parent, ex);
        }
    }

    private static Path chonFileExcel(Component parent) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn file Excel .xlsx theo mẫu Green Home");
        chooser.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
        if (chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) {
            return chooser.getSelectedFile().toPath();
        }
        return null;
    }

    private static double docSoThucDuong(String vanBan, String tenTruong) {
        String s = (vanBan == null) ? "" : vanBan.trim();
        if (s.isEmpty()) {
            throw new IllegalArgumentException(tenTruong + " không được để trống.");
        }
        try {
            double giaTri = Double.parseDouble(s);
            if (!Double.isFinite(giaTri) || giaTri <= 0) {
                throw new IllegalArgumentException(tenTruong + " phải là số lớn hơn 0.");
            }
            return giaTri;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(tenTruong + " phải là số hợp lệ (không chứa chữ hoặc ký tự đặc biệt).");
        }
    }

    private static int docSoNguyenKhongAm(String vanBan, String tenTruong) {
        String s = (vanBan == null) ? "" : vanBan.trim();
        if (s.isEmpty()) {
            throw new IllegalArgumentException(tenTruong + " không được để trống.");
        }
        try {
            int giaTri = Integer.parseInt(s);
            if (giaTri < 0) {
                throw new IllegalArgumentException(tenTruong + " phải là số nguyên lớn hơn hoặc bằng 0.");
            }
            return giaTri;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(tenTruong + " phải là số nguyên hợp lệ (VD: 0, 5, 10).");
        }
    }

    private static JTextField taoO(String giaTri) {
        JTextField txt = new JTextField(giaTri == null ? "" : giaTri);
        UiTheme.dinhDangInput(txt);
        return txt;
    }

    private static JTextArea taoTextArea(String giaTri) {
        JTextArea txa = new JTextArea(giaTri == null ? "" : giaTri, 3, 16);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        UiTheme.dinhDangTextArea(txa);
        return txa;
    }

    private static JPanel taoCot(String nhan, Component comp) {
        JPanel pnl = new JPanel(new BorderLayout(0, 6));
        pnl.setOpaque(false);
        pnl.add(UiTheme.taoNhan(nhan, 12, Font.BOLD, UiTheme.TEXT_MUTED), BorderLayout.NORTH);
        pnl.add(comp, BorderLayout.CENTER);
        return pnl;
    }
}