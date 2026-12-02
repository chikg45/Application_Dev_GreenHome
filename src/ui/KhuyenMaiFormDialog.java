package ui;

import bus.KhuyenMaiBUS;
import entity.KhuyenMai;
import enums.LoaiGiam;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import ui.theme.UiTheme;

/**
 * Hop thoai Them / Sua / Xem chi tiet chuong trinh khuyen mai (Studio Light Mode).
 * Su dung BoChonNgayGio va BoChonSanPhamKMPanel voi bo loc tieu chi day du.
 */
public final class KhuyenMaiFormDialog {

    private static final DateTimeFormatter DINH_DANG_NGAY =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private KhuyenMaiFormDialog() {
    }

    /** Hien thi hop thoai chi tiet khuyen mai va danh sach san pham ap dung. */
    public static void xemChiTiet(Component parent, KhuyenMaiBUS khuyenMaiBUS, KhuyenMai km) {
        try {
            Map<String, String> dsSP = khuyenMaiBUS.laySanPhamApDung(km.getMaKM());
            StringBuilder sb = new StringBuilder();
            sb.append("Mã KM: ").append(km.getMaKM()).append("\n");
            sb.append("Tên chương trình: ").append(km.getTenKM()).append("\n");
            sb.append("Loại giảm: ").append(km.getLoaiGiam()).append("\n");
            sb.append("Phần trăm giảm: ").append(km.getPhanTramGiam()).append("%\n");
            sb.append("Số tiền giảm: ").append(UiTheme.dinhDangTien(km.getSoTienGiam())).append("\n");
            sb.append("Bắt đầu: ").append(km.getNgayBatDau().format(DINH_DANG_NGAY)).append("\n");
            sb.append("Kết thúc: ").append(km.getNgayKetThuc().format(DINH_DANG_NGAY)).append("\n");
            sb.append("Trạng thái: ").append(khuyenMaiBUS.layTrangThai(km)).append("\n");
            sb.append("Mô tả: ").append(km.getMoTaKM() == null ? "" : km.getMoTaKM()).append("\n\n");
            sb.append("SẢN PHẨM ÁP DỤNG (").append(dsSP.size()).append("):\n");
            if (dsSP.isEmpty()) {
                sb.append("Chưa gán sản phẩm nào.");
            } else {
                for (Map.Entry<String, String> entry : dsSP.entrySet()) {
                    sb.append("• ").append(entry.getKey()).append(" — ").append(entry.getValue()).append("\n");
                }
            }

            JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent),
                    "Chi tiết khuyến mãi - " + km.getMaKM(), Dialog.ModalityType.APPLICATION_MODAL);
            dlg.setSize(560, 460);
            dlg.setLocationRelativeTo(parent);

            JPanel pnl = new JPanel(new BorderLayout(0, 12));
            pnl.setBackground(UiTheme.BG_APP);
            pnl.setBorder(new EmptyBorder(18, 20, 18, 20));

            JTextArea txaChiTiet = new JTextArea(sb.toString());
            txaChiTiet.setEditable(false);
            txaChiTiet.setLineWrap(true);
            txaChiTiet.setWrapStyleWord(true);
            UiTheme.dinhDangTextArea(txaChiTiet);
            txaChiTiet.setCaretPosition(0);
            pnl.add(UiTheme.bocScrollPane(txaChiTiet), BorderLayout.CENTER);

            JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            pnlNut.setOpaque(false);
            JButton btnDong = UiTheme.taoNutPhu("Đóng");
            btnDong.addActionListener(e -> dlg.dispose());
            pnlNut.add(btnDong);
            pnl.add(pnlNut, BorderLayout.SOUTH);

            dlg.setContentPane(pnl);
            dlg.setVisible(true);
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(parent, ex);
        }
    }

    /** Mo hop thoai them moi hoac cap nhat khuyen mai. */
    public static void moHopThoaiLuu(Component parent, KhuyenMaiBUS khuyenMaiBUS,
                                     KhuyenMai kmCu, Runnable khiThanhCong) {
        boolean dangSua = (kmCu != null);
        String maDuKien;
        List<String> dsMaDaChon;
        LinkedHashMap<String, String> dsDanhMuc;
        LinkedHashMap<String, String> dsThuongHieu;
        try {
            maDuKien = dangSua ? kmCu.getMaKM() : khuyenMaiBUS.xemTruocMaTiepTheo();
            dsMaDaChon = dangSua ? khuyenMaiBUS.layMaSanPhamApDung(kmCu.getMaKM()) : Collections.emptyList();
            dsDanhMuc = khuyenMaiBUS.layDanhMucSanPham();
            dsThuongHieu = khuyenMaiBUS.layThuongHieuSanPham();
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(parent, ex);
            return;
        }

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent),
                dangSua ? "Sửa khuyến mãi " + kmCu.getMaKM() : "Thêm khuyến mãi",
                Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(880, 740);
        dlg.setMinimumSize(new Dimension(740, 620));
        dlg.setLocationRelativeTo(parent);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(UiTheme.BG_SURFACE);

        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setBackground(UiTheme.BG_SURFACE);
        pnlDau.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(16, 22, 16, 22)));
        pnlDau.add(UiTheme.taoNhan(dangSua ? "Cập nhật khuyến mãi" : "Thêm chương trình khuyến mãi",
                18, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.WEST);
        pnlGoc.add(pnlDau, BorderLayout.NORTH);

        JTextField txtMaKM = new JTextField(maDuKien);
        UiTheme.dinhDangInput(txtMaKM);
        txtMaKM.setEditable(false);
        txtMaKM.setBackground(UiTheme.BG_HEADER);

        JTextField txtTenKM = new JTextField(dangSua ? kmCu.getTenKM() : "");
        UiTheme.dinhDangInput(txtTenKM);

        JComboBox<LoaiGiam> cmbLoaiGiam = new JComboBox<>(LoaiGiam.values());
        UiTheme.dinhDangComboBox(cmbLoaiGiam);
        if (dangSua) {
            cmbLoaiGiam.setSelectedItem(kmCu.getLoaiGiam());
        }

        String giaTriBanDau = "10";
        if (dangSua) {
            double val = kmCu.getLoaiGiam() == LoaiGiam.PHAN_TRAM
                    ? kmCu.getPhanTramGiam() : kmCu.getSoTienGiam();
            giaTriBanDau = String.valueOf(val);
        }
        JTextField txtGiaTri = new JTextField(giaTriBanDau);
        UiTheme.dinhDangInput(txtGiaTri);

        BoChonNgayGio pnlBatDau = new BoChonNgayGio(dangSua ? kmCu.getNgayBatDau() : LocalDateTime.now());
        BoChonNgayGio pnlKetThuc = new BoChonNgayGio(dangSua ? kmCu.getNgayKetThuc() : LocalDateTime.now().plusDays(7));
        BoChonSanPhamKMPanel pnlChonSP = new BoChonSanPhamKMPanel(khuyenMaiBUS, dsDanhMuc, dsThuongHieu, dsMaDaChon);

        JTextArea txaMoTa = new JTextArea(dangSua && kmCu.getMoTaKM() != null ? kmCu.getMoTaKM() : "", 3, 20);
        txaMoTa.setLineWrap(true);
        txaMoTa.setWrapStyleWord(true);
        UiTheme.dinhDangTextArea(txaMoTa);

        JPanel pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setBackground(UiTheme.BG_SURFACE);
        pnlForm.setBorder(new EmptyBorder(14, 20, 14, 20));
        themTruongForm(pnlForm, 0, "Mã KM (tự động):", txtMaKM, 36);
        themTruongForm(pnlForm, 1, "Tên chương trình:", txtTenKM, 36);
        themTruongForm(pnlForm, 2, "Loại giảm:", cmbLoaiGiam, 36);
        themTruongForm(pnlForm, 3, "Giá trị giảm:", txtGiaTri, 36);
        themTruongForm(pnlForm, 4, "Ngày giờ bắt đầu:", pnlBatDau, 36);
        themTruongForm(pnlForm, 5, "Ngày giờ kết thúc:", pnlKetThuc, 36);
        themTruongForm(pnlForm, 6, "Mô tả:", UiTheme.bocScrollPane(txaMoTa), 68);
        themTruongForm(pnlForm, 7, "Sản phẩm áp dụng:", pnlChonSP, 350);

        JScrollPane scrForm = new JScrollPane(pnlForm);
        scrForm.setBorder(null);
        scrForm.getViewport().setBackground(UiTheme.BG_SURFACE);
        scrForm.getVerticalScrollBar().setUnitIncrement(16);
        pnlGoc.add(scrForm, BorderLayout.CENTER);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        pnlNut.setBackground(UiTheme.BG_SURFACE_ALT);
        pnlNut.setBorder(new MatteBorder(1, 0, 0, 0, UiTheme.BORDER));
        JButton btnHuy = UiTheme.taoNutPhu("Hủy");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu khuyến mãi");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> {
            try {
                LoaiGiam loai = (LoaiGiam) cmbLoaiGiam.getSelectedItem();
                double mucGiam = Double.parseDouble(txtGiaTri.getText().trim());
                List<String> dsMaChon = pnlChonSP.layDanhSachMaDaChon();
                if (dsMaChon.isEmpty()) {
                    throw new IllegalArgumentException("Hãy chọn ít nhất một sản phẩm áp dụng.");
                }
                KhuyenMai kmMoi = new KhuyenMai(
                        dangSua ? kmCu.getMaKM() : maDuKien,
                        txtTenKM.getText().trim(),
                        loai == LoaiGiam.PHAN_TRAM ? mucGiam : 0,
                        pnlBatDau.layThoiGian(),
                        pnlKetThuc.layThoiGian(),
                        txaMoTa.getText(),
                        loai,
                        loai == LoaiGiam.SO_TIEN ? mucGiam : 0
                );
                String maDaLuu;
                if (dangSua) {
                    if (!khuyenMaiBUS.capNhatKemSanPham(kmMoi, dsMaChon)) {
                        throw new IllegalArgumentException("Không tìm thấy khuyến mãi cần cập nhật.");
                    }
                    maDaLuu = kmMoi.getMaKM();
                } else {
                    maDaLuu = khuyenMaiBUS.themTuDong(kmMoi, dsMaChon).getMaKM();
                }
                dlg.dispose();
                if (khiThanhCong != null) {
                    khiThanhCong.run();
                }
                UiTheme.hienThiThongBao(parent, "Lưu khuyến mãi thành công. Mã: " + maDaLuu);
            } catch (RuntimeException ex) {
                UiTheme.hienThiLoi(dlg, ex);
            }
        });

        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnlGoc.add(pnlNut, BorderLayout.SOUTH);
        dlg.setContentPane(pnlGoc);
        dlg.setVisible(true);
    }

    private static void themTruongForm(JPanel pnlForm, int dong, String nhan, JComponent comp, int chieuCao) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = dong;
        g.insets = new Insets(5, 6, 5, 6);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0;
        g.weightx = 0;
        pnlForm.add(UiTheme.taoNhan(nhan, 13, Font.BOLD, UiTheme.TEXT_MUTED), g);
        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        comp.setPreferredSize(new Dimension(340, chieuCao));
        pnlForm.add(comp, g);
    }

    /** Bo chon ngay gio bang JSpinner dong bo Studio Light Mode. */
    static class BoChonNgayGio extends JPanel {
        private final JSpinner spnNgay;
        private final JSpinner spnGio;
        private final JSpinner spnPhut;

        BoChonNgayGio(LocalDateTime banDau) {
            super(new FlowLayout(FlowLayout.LEFT, 6, 0));
            setOpaque(false);
            Date ngay = Date.from(banDau.atZone(ZoneId.systemDefault()).toInstant());
            spnNgay = new JSpinner(new SpinnerDateModel(ngay, null, null, Calendar.DAY_OF_MONTH));
            spnNgay.setEditor(new JSpinner.DateEditor(spnNgay, "dd/MM/yyyy"));
            spnGio = new JSpinner(new SpinnerNumberModel(banDau.getHour(), 0, 23, 1));
            spnPhut = new JSpinner(new SpinnerNumberModel(banDau.getMinute(), 0, 59, 1));
            UiTheme.dinhDangSpinner(spnNgay);
            UiTheme.dinhDangSpinner(spnGio);
            UiTheme.dinhDangSpinner(spnPhut);
            spnNgay.setPreferredSize(new Dimension(145, 34));
            spnGio.setPreferredSize(new Dimension(60, 34));
            spnPhut.setPreferredSize(new Dimension(60, 34));
            add(spnNgay);
            add(spnGio);
            add(UiTheme.taoNhan(":", 14, Font.BOLD, UiTheme.TEXT_PRIMARY));
            add(spnPhut);
        }

        LocalDateTime layThoiGian() {
            LocalDate ngay = ((Date) spnNgay.getValue()).toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDate();
            return ngay.atTime((Integer) spnGio.getValue(), (Integer) spnPhut.getValue());
        }
    }
}
