package ui;

import bus.BanHangBUS;
import dto.BaoGiaDTO;
import dto.GioHangDTO;
import entity.KhachHang;
import entity.SanPham;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import ui.theme.UiTheme;

/**
 * Màn hình 2 của quy trình Bán hàng: Tìm khách (để trống mặc định Khách vãng lai), áp mã khuyến mãi và dùng điểm.
 */
public class KhachHangKhuyenMaiPanel extends JPanel {

    private final BanHangBUS banHangBUS;
    private final GioHangDTO gioHang;
    private final List<SanPham> dsTatCaSanPham;
    private final List<KhachHang> dsTatCaKhachHang;
    private final Runnable khiQuayLai;
    private final Runnable khiTiepTuc;

    private final JTextField txtTimKhach = new JTextField();
    private final JLabel lblKhachDangChon = UiTheme.taoNhan(
            "Mặc định: Khách vãng lai (VL00000000) — bỏ trống ô tìm kiếm nếu không có thông tin KH",
            13, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JTextField txtMaKhuyenMai = new JTextField();
    private final JCheckBox chkDungDiem = new JCheckBox("Sử dụng toàn bộ điểm tích lũy");

    private final JLabel lblTongHang = UiTheme.taoNhan("0 đ", 14, Font.PLAIN, UiTheme.TEXT_PRIMARY);
    private final JLabel lblGiamKM = UiTheme.taoNhan("0 đ", 14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JLabel lblGiamDiem = UiTheme.taoNhan("0 đ", 14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JLabel lblCanTra = UiTheme.taoNhan("0 đ", 24, Font.BOLD, UiTheme.ACCENT_BLUE);

    private boolean dangCapNhatO;

    public KhachHangKhuyenMaiPanel(BanHangBUS banHangBUS, GioHangDTO gioHang,
                                 List<SanPham> dsTatCaSanPham, List<KhachHang> dsTatCaKhachHang,
                                 Runnable khiQuayLai, Runnable khiTiepTuc) {
        this.banHangBUS = banHangBUS;
        this.gioHang = gioHang;
        this.dsTatCaSanPham = dsTatCaSanPham;
        this.dsTatCaKhachHang = dsTatCaKhachHang;
        this.khiQuayLai = khiQuayLai;
        this.khiTiepTuc = khiTiepTuc;

        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.BG_APP);
        taoGiaoDien();
    }

    private void taoGiaoDien() {
        JPanel pnlGiua = new JPanel(new GridLayout(1, 2, 16, 0));
        pnlGiua.setOpaque(false);
        pnlGiua.add(taoTheKhachVaKhuyenMai());
        pnlGiua.add(taoTheTomTatDon());
        add(pnlGiua, BorderLayout.CENTER);
        add(taoThanhDieuHuong(), BorderLayout.SOUTH);
    }

    private JPanel taoTheKhachVaKhuyenMai() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBorder(new EmptyBorder(20, 22, 20, 22));

        themKhuVucKhachHang(pnl);
        pnl.add(Box.createVerticalStrut(22));
        javax.swing.JSeparator sep = UiTheme.taoDuongKe();
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        pnl.add(sep);
        pnl.add(Box.createVerticalStrut(18));
        themKhuVucKhuyenMaiVaDiem(pnl);
        pnl.add(Box.createVerticalGlue());
        return pnl;
    }

    private void themKhuVucKhachHang(JPanel pnl) {
        pnl.add(UiTheme.taoNhanTrai("1. Thông tin khách hàng (bỏ trống để chọn Khách vãng lai)",
                16, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnl.add(Box.createVerticalStrut(10));

        JPanel pnlTim = new JPanel(new BorderLayout(8, 0));
        pnlTim.setOpaque(false);
        pnlTim.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTim.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        UiTheme.dinhDangInput(txtTimKhach);
        txtTimKhach.putClientProperty("JTextField.placeholderText",
                "Nhập SĐT 10 số hoặc tên KH (bỏ trống = Khách vãng lai)");
        txtTimKhach.setToolTipText("Bỏ trống = Khách vãng lai (VL00000000); nhập SĐT 10 số hoặc tên rồi nhấn Enter");
        txtTimKhach.addActionListener(e -> timKhachHang());
        UiTheme.khiThayDoiText(txtTimKhach, () -> {
            if (!dangCapNhatO && txtTimKhach.getText().trim().isEmpty()) {
                datMacDinhVangLai();
            }
        });

        JButton btnTim = UiTheme.taoNutPhu("Tìm KH");
        JButton btnThemKH = UiTheme.taoNutChinh("+ Khách mới");
        btnTim.addActionListener(e -> timKhachHang());
        btnThemKH.addActionListener(e -> moThemKhachNhanh());

        JPanel pnlNutKH = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutKH.setOpaque(false);
        pnlNutKH.add(btnTim);
        pnlNutKH.add(btnThemKH);
        pnlTim.add(txtTimKhach, BorderLayout.CENTER);
        pnlTim.add(pnlNutKH, BorderLayout.EAST);
        pnl.add(pnlTim);
        pnl.add(Box.createVerticalStrut(12));

        UiTheme.RoundedPanel pnlHienKH = new UiTheme.RoundedPanel(UiTheme.BRAND_EMERALD_SOFT, UiTheme.BORDER, 10);
        pnlHienKH.setLayout(new BorderLayout());
        pnlHienKH.setBorder(new EmptyBorder(12, 14, 12, 14));
        pnlHienKH.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlHienKH.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        pnlHienKH.add(lblKhachDangChon, BorderLayout.CENTER);
        pnl.add(pnlHienKH);
    }

    private void themKhuVucKhuyenMaiVaDiem(JPanel pnl) {
        pnl.add(UiTheme.taoNhanTrai("2. Mã khuyến mãi & Điểm tích lũy", 16, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnl.add(Box.createVerticalStrut(10));

        JPanel pnlKM = new JPanel(new BorderLayout(8, 0));
        pnlKM.setOpaque(false);
        pnlKM.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlKM.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        UiTheme.dinhDangInput(txtMaKhuyenMai);
        txtMaKhuyenMai.setToolTipText("Nhập mã khuyến mãi riêng của khách (nếu có) rồi nhấn Enter");
        txtMaKhuyenMai.addActionListener(e -> apDungMaKhuyenMai());
        JButton btnApDung = UiTheme.taoNutPhu("Áp dụng mã");
        btnApDung.addActionListener(e -> apDungMaKhuyenMai());
        pnlKM.add(UiTheme.taoNhan("Mã KM:", 13, Font.BOLD, UiTheme.TEXT_MUTED), BorderLayout.WEST);
        pnlKM.add(txtMaKhuyenMai, BorderLayout.CENTER);
        pnlKM.add(btnApDung, BorderLayout.EAST);
        pnl.add(pnlKM);
        pnl.add(Box.createVerticalStrut(14));

        UiTheme.dinhDangCheckBox(chkDungDiem);
        chkDungDiem.setAlignmentX(Component.LEFT_ALIGNMENT);
        chkDungDiem.addActionListener(e -> {
            gioHang.setDungDiem(chkDungDiem.isSelected());
            tinhLaiTomTat();
        });
        pnl.add(chkDungDiem);
    }

    private JPanel taoTheTomTatDon() {
        UiTheme.RoundedPanel pnl = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBorder(new EmptyBorder(20, 22, 20, 22));

        pnl.add(UiTheme.taoNhanTrai("Tóm tắt tiền thanh toán", 16, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnl.add(Box.createVerticalStrut(18));

        UiTheme.RoundedPanel pnlTien = new UiTheme.RoundedPanel(UiTheme.BG_ROW_ALT, UiTheme.BORDER, 10);
        pnlTien.setLayout(new BoxLayout(pnlTien, BoxLayout.Y_AXIS));
        pnlTien.setBorder(new EmptyBorder(16, 18, 16, 18));
        pnlTien.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTien.add(taoDongTien("Tổng tiền hàng (đã gồm VAT 10%):", lblTongHang));
        pnlTien.add(Box.createVerticalStrut(12));
        pnlTien.add(taoDongTien("Khuyến mãi sản phẩm:", lblGiamKM));
        pnlTien.add(Box.createVerticalStrut(12));
        pnlTien.add(taoDongTien("Giảm bằng điểm tích lũy:", lblGiamDiem));
        pnlTien.add(Box.createVerticalStrut(14));
        pnlTien.add(UiTheme.taoDuongKe());
        pnlTien.add(Box.createVerticalStrut(14));
        pnlTien.add(taoDongTien("Khách cần thanh toán:", lblCanTra));
        pnl.add(pnlTien);
        pnl.add(Box.createVerticalGlue());
        return pnl;
    }

    private JPanel taoThanhDieuHuong() {
        JPanel pnl = new JPanel(new BorderLayout());
        pnl.setOpaque(false);
        JButton btnQuayLai = UiTheme.taoNutPhu("← Quay lại");
        JButton btnTiepTuc = UiTheme.taoNutChinh("Tiếp tục →");
        btnQuayLai.setPreferredSize(new Dimension(130, 40));
        btnTiepTuc.setPreferredSize(new Dimension(150, 40));
        btnQuayLai.addActionListener(e -> {
            if (khiQuayLai != null) {
                khiQuayLai.run();
            }
        });
        btnTiepTuc.addActionListener(e -> {
            gioHang.setMaKhuyenMai(txtMaKhuyenMai.getText().trim());
            gioHang.setDungDiem(chkDungDiem.isSelected());
            if (tinhLaiTomTat() && khiTiepTuc != null) {
                khiTiepTuc.run();
            }
        });
        pnl.add(btnQuayLai, BorderLayout.WEST);
        pnl.add(btnTiepTuc, BorderLayout.EAST);
        return pnl;
    }

    private static JPanel taoDongTien(String nhan, JLabel lblGiaTri) {
        JPanel pnlDong = new JPanel(new BorderLayout());
        pnlDong.setOpaque(false);
        pnlDong.add(UiTheme.taoNhan(nhan, 14, Font.PLAIN, UiTheme.TEXT_MUTED), BorderLayout.WEST);
        pnlDong.add(lblGiaTri, BorderLayout.EAST);
        return pnlDong;
    }

    /** Nạp trạng thái hiện tại của GioHangDTO mỗi khi chuyển sang Màn hình 2. */
    public void taiLaiHienThi() {
        KhachHang kh = gioHang.getKhachHang();
        if (kh == null) {
            kh = KhachHang.taoKhachVangLai();
            gioHang.setKhachHang(kh);
        }
        dangCapNhatO = true;
        try {
            txtTimKhach.setText(kh.laKhachVangLai() ? "" : kh.getSdtKH());
        } finally {
            dangCapNhatO = false;
        }
        txtMaKhuyenMai.setText(gioHang.getMaKhuyenMai());
        capNhatHienThiKhach();
        tinhLaiTomTat();
    }

    private void capNhatHienThiKhach() {
        KhachHang kh = gioHang.getKhachHang();
        if (kh == null || kh.laKhachVangLai()) {
            lblKhachDangChon.setText("Mặc định: Khách vãng lai (" + KhachHang.MA_KHACH_VANG_LAI
                    + ") — bỏ trống ô tìm kiếm nếu không có thông tin KH");
            chkDungDiem.setEnabled(false);
            chkDungDiem.setSelected(false);
            gioHang.setDungDiem(false);
        } else {
            lblKhachDangChon.setText(kh.getTenKH() + " — " + kh.getSdtKH()
                    + " (" + kh.getDiemTichLuy() + " điểm)");
            boolean coDiem = kh.getDiemTichLuy() > 0;
            chkDungDiem.setEnabled(coDiem);
            chkDungDiem.setSelected(coDiem && gioHang.isDungDiem());
        }
    }

    private void datMacDinhVangLai() {
        gioHang.setKhachHang(KhachHang.taoKhachVangLai());
        capNhatHienThiKhach();
        tinhLaiTomTat();
    }

    private void timKhachHang() {
        String tuKhoa = txtTimKhach.getText().trim();
        if (tuKhoa.isEmpty()) {
            datMacDinhVangLai();
            return;
        }
        if (tuKhoa.matches("[0-9]+")) {
            try {
                KhachHang kh = banHangBUS.timKhachChinhXacTheoSDT(tuKhoa);
                if (kh == null) {
                    UiTheme.hienThiThongBao(this, "Không tìm thấy khách hàng có SĐT " + tuKhoa + ".");
                    return;
                }
                gioHang.setKhachHang(kh);
                capNhatHienThiKhach();
                tinhLaiTomTat();
            } catch (Exception ex) {
                UiTheme.hienThiCanhBao(this, ex.getMessage());
            }
            return;
        }
        String key = tuKhoa.toLowerCase();
        for (KhachHang kh : dsTatCaKhachHang) {
            if (!kh.laKhachVangLai() && kh.getTenKH().toLowerCase().contains(key)) {
                gioHang.setKhachHang(kh);
                capNhatHienThiKhach();
                tinhLaiTomTat();
                return;
            }
        }
        UiTheme.hienThiThongBao(this, "Không tìm thấy khách hàng phù hợp.");
    }

    private void moThemKhachNhanh() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Thêm khách hàng mới", JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(440, 340);
        dlg.setLocationRelativeTo(this);

        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(20, 24, 20, 24));

        JTextField txtHoTen = new JTextField();
        JTextField txtSdt = new JTextField();
        JTextField txtDiaChi = new JTextField();
        UiTheme.dinhDangInput(txtHoTen);
        UiTheme.dinhDangInput(txtSdt);
        UiTheme.dinhDangInput(txtDiaChi);

        pnl.add(UiTheme.taoNhan("Họ tên *", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(6));
        pnl.add(txtHoTen);
        pnl.add(Box.createVerticalStrut(12));
        pnl.add(UiTheme.taoNhan("Số điện thoại (10 số) *", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(6));
        pnl.add(txtSdt);
        pnl.add(Box.createVerticalStrut(12));
        pnl.add(UiTheme.taoNhan("Địa chỉ", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(6));
        pnl.add(txtDiaChi);
        pnl.add(Box.createVerticalStrut(20));

        final KhachHang[] ketQua = new KhachHang[1];
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnHuy = UiTheme.taoNutPhu("Hủy");
        JButton btnLuu = UiTheme.taoNutChinh("Thêm & Chọn");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> {
            try {
                ketQua[0] = banHangBUS.themKhach(txtHoTen.getText(), txtSdt.getText(), txtDiaChi.getText());
                dlg.dispose();
            } catch (Exception ex) {
                UiTheme.hienThiLoi(dlg, ex);
            }
        });
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnl.add(pnlNut);

        dlg.getRootPane().setDefaultButton(btnLuu);
        dlg.setContentPane(pnl);
        dlg.setVisible(true);

        KhachHang khMoi = ketQua[0];
        if (khMoi != null) {
            dsTatCaKhachHang.add(khMoi);
            gioHang.setKhachHang(khMoi);
            dangCapNhatO = true;
            try {
                txtTimKhach.setText(khMoi.getSdtKH());
            } finally {
                dangCapNhatO = false;
            }
            capNhatHienThiKhach();
            tinhLaiTomTat();
        }
    }

    private void apDungMaKhuyenMai() {
        gioHang.setMaKhuyenMai(txtMaKhuyenMai.getText().trim());
        tinhLaiTomTat();
    }

    private boolean tinhLaiTomTat() {
        if (gioHang.isRong()) {
            return false;
        }
        String maKM = gioHang.getMaKhuyenMai();
        try {
            BaoGiaDTO bg = BanHangBUS.tinhGia(dsTatCaSanPham, gioHang.getSoLuongMap(),
                    gioHang.getKhachHang(), maKM, gioHang.isDungDiem(), LocalDateTime.now());
            lblTongHang.setText(UiTheme.dinhDangTien(bg.getTongTienHang()));
            lblGiamKM.setText("-" + UiTheme.dinhDangTien(bg.getTongGiamKhuyenMai()));
            lblGiamDiem.setText("-" + UiTheme.dinhDangTien((long) bg.getDiemSuDung() * KhachHang.GIA_TRI_MOT_DIEM));
            lblCanTra.setText(UiTheme.dinhDangTien(bg.getTienCanThanhToan()));
            return true;
        } catch (Exception ex) {
            UiTheme.hienThiCanhBao(this, ex.getMessage());
            if (!maKM.isEmpty()) {
                gioHang.setMaKhuyenMai("");
                txtMaKhuyenMai.setText("");
                tinhLaiTomTat();
            }
            return false;
        }
    }
}
