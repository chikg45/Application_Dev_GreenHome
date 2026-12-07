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
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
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

    /** Hien thi chi tiet khuyen mai (an ma rieng doi voi nhan vien ban hang). */
    public static void xemChiTiet(Component parent, KhuyenMaiBUS khuyenMaiBUS, KhuyenMai km, boolean laQuanLy) {
        try {
            Map<String, String> dsSP = khuyenMaiBUS.laySanPhamApDung(km.getMaKM());
            StringBuilder sb = new StringBuilder();
            sb.append("Mã KM: ").append(km.getMaKM()).append("\n");
            sb.append("Tên chương trình: ").append(km.getTenKM()).append("\n");
            sb.append("Phạm vi áp dụng: ").append(km.isCanNhapMa()
                    ? "Khuyến mãi riêng (chỉ khách có mã mới dùng được)"
                    : "Khuyến mãi chung (tự động áp dụng)").append("\n");
            if (km.isCanNhapMa()) {
                sb.append("Mã áp dụng riêng: ").append(laQuanLy
                        ? km.getMaCode()
                        : "(Ẩn — chỉ khách hàng có mã mới cung cấp khi thanh toán)").append("\n");
            }
            sb.append("Điều kiện áp dụng: ").append(km.tomTatDieuKien()).append("\n");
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

        FormKhuyenMai form = new FormKhuyenMai(kmCu, maDuKien, khuyenMaiBUS, dsDanhMuc, dsThuongHieu, dsMaDaChon);
        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(UiTheme.BG_SURFACE);
        pnlGoc.add(taoPhanDauLuu(dangSua), BorderLayout.NORTH);
        pnlGoc.add(xayDungThanForm(form), BorderLayout.CENTER);
        pnlGoc.add(taoThanhNutLuu(parent, dlg, khuyenMaiBUS, kmCu, maDuKien, form, khiThanhCong), BorderLayout.SOUTH);

        dlg.setContentPane(pnlGoc);
        dlg.setVisible(true);
    }

    private static JPanel taoPhanDauLuu(boolean dangSua) {
        JPanel pnlDau = new JPanel(new BorderLayout(0, 4));
        pnlDau.setBackground(UiTheme.BG_SURFACE);
        pnlDau.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(14, 22, 14, 22)));
        pnlDau.add(UiTheme.taoNhan(dangSua ? "Cập nhật khuyến mãi" : "Thêm chương trình khuyến mãi",
                18, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.NORTH);
        pnlDau.add(UiTheme.taoNhan("Các trường có dấu (*) là bắt buộc. Lỗi định dạng sẽ hiển thị trực tiếp ngay dưới ô nhập.",
                12, Font.PLAIN, UiTheme.TEXT_MUTED), BorderLayout.SOUTH);
        return pnlDau;
    }

    private static JScrollPane xayDungThanForm(FormKhuyenMai f) {
        JPanel pnlDieuKien = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlDieuKien.setOpaque(false);
        pnlDieuKien.add(UiTheme.taoNhan("Đơn tối thiểu (đ):", 12, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlDieuKien.add(f.txtDonToiThieu);
        pnlDieuKien.add(f.chkChiThanhVien);

        JPanel pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setBackground(UiTheme.BG_SURFACE);
        pnlForm.setBorder(new EmptyBorder(14, 20, 14, 20));
        themTruongForm(pnlForm, 0, taoNhanTruong("Mã KM (tự động):"), f.txtMaKM, 36, null);
        themTruongForm(pnlForm, 1, f.lblTenKM, f.txtTenKM, 36, f.lblLoiTenKM);
        themTruongForm(pnlForm, 2, taoNhanTruong("Loại giảm *:"), f.cmbLoaiGiam, 36, null);
        themTruongForm(pnlForm, 3, f.lblGiaTri, f.txtGiaTri, 36, f.lblLoiGiaTri);
        themTruongForm(pnlForm, 4, taoNhanTruong("Phạm vi áp dụng *:"), f.cmbPhamVi, 36, null);
        themTruongForm(pnlForm, 5, f.lblMaCode, f.txtMaCode, 36, f.lblLoiMaCode);
        themTruongForm(pnlForm, 6, taoNhanTruong("Điều kiện áp dụng:"), pnlDieuKien, 38, f.lblLoiDonToiThieu);
        themTruongForm(pnlForm, 7, taoNhanTruong("Ngày giờ bắt đầu *:"), f.pnlBatDau, 36, null);
        themTruongForm(pnlForm, 8, taoNhanTruong("Ngày giờ kết thúc *:"), f.pnlKetThuc, 36, f.lblLoiThoiGian);
        themTruongForm(pnlForm, 9, taoNhanTruong("Mô tả:"), UiTheme.bocScrollPane(f.txaMoTa), 68, f.lblLoiMoTa);
        themTruongForm(pnlForm, 10, f.lblSanPham, f.pnlChonSP, 355, f.lblLoiSanPham);

        JScrollPane scrForm = new JScrollPane(pnlForm);
        scrForm.setBorder(null);
        scrForm.getViewport().setBackground(UiTheme.BG_SURFACE);
        scrForm.getVerticalScrollBar().setUnitIncrement(16);
        return scrForm;
    }

    private static JPanel taoThanhNutLuu(Component parent, JDialog dlg, KhuyenMaiBUS khuyenMaiBUS,
                                         KhuyenMai kmCu, String maDuKien,
                                         FormKhuyenMai f, Runnable khiThanhCong) {
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        pnlNut.setBackground(UiTheme.BG_SURFACE_ALT);
        pnlNut.setBorder(new MatteBorder(1, 0, 0, 0, UiTheme.BORDER));
        JButton btnHuy = UiTheme.taoNutPhu("Hủy");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu khuyến mãi");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> xuLyLuuKhuyenMai(parent, dlg, khuyenMaiBUS, kmCu, maDuKien, f, khiThanhCong));
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        return pnlNut;
    }

    private static void xuLyLuuKhuyenMai(Component parent, JDialog dlg, KhuyenMaiBUS khuyenMaiBUS,
                                         KhuyenMai kmCu, String maDuKien,
                                         FormKhuyenMai f, Runnable khiThanhCong) {
        if (!f.kiemTraTatCaTrucTiep()) {
            UiTheme.hienThiCanhBao(dlg, "Vui lòng kiểm tra và sửa các trường đang báo lỗi màu đỏ trên biểu mẫu.");
            return;
        }
        try {
            boolean dangSua = (kmCu != null);
            LoaiGiam loai = (LoaiGiam) f.cmbLoaiGiam.getSelectedItem();
            double mucGiam = docSoThuc(f.txtGiaTri.getText(), "Giá trị giảm");
            String chuoiDon = f.txtDonToiThieu.getText().trim();
            double donToiThieu = chuoiDon.isEmpty() ? 0 : docSoThuc(chuoiDon, "Đơn hàng tối thiểu");
            boolean laKhuyenMaiRieng = (f.cmbPhamVi.getSelectedIndex() == 1);

            List<String> dsMaChon = f.pnlChonSP.layDanhSachMaDaChon();
            KhuyenMai kmMoi = new KhuyenMai(
                    dangSua ? kmCu.getMaKM() : maDuKien,
                    f.txtTenKM.getText().trim(),
                    loai == LoaiGiam.PHAN_TRAM ? mucGiam : 0,
                    f.pnlBatDau.layThoiGian(),
                    f.pnlKetThuc.layThoiGian(),
                    f.txaMoTa.getText(),
                    loai,
                    loai == LoaiGiam.SO_TIEN ? mucGiam : 0
            );
            kmMoi.setDieuKienApDung(laKhuyenMaiRieng, f.txtMaCode.getText(),
                    donToiThieu, f.chkChiThanhVien.isSelected());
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
    }

    private static final class FormKhuyenMai {
        final JTextField txtMaKM;
        final JTextField txtTenKM;
        final JComboBox<LoaiGiam> cmbLoaiGiam;
        final JTextField txtGiaTri;
        final JComboBox<String> cmbPhamVi;
        final JTextField txtMaCode;
        final JTextField txtDonToiThieu;
        final JCheckBox chkChiThanhVien;
        final BoChonNgayGio pnlBatDau;
        final BoChonNgayGio pnlKetThuc;
        final BoChonSanPhamKMPanel pnlChonSP;
        final JTextArea txaMoTa;

        final JLabel lblTenKM = taoNhanTruong("Tên chương trình *:");
        final JLabel lblGiaTri = taoNhanTruong("Giá trị giảm *:");
        final JLabel lblMaCode = taoNhanTruong("Mã áp dụng riêng:");
        final JLabel lblSanPham = taoNhanTruong("Sản phẩm áp dụng *:");

        final JLabel lblLoiTenKM = taoNhanLoi();
        final JLabel lblLoiGiaTri = taoNhanLoi();
        final JLabel lblLoiMaCode = taoNhanLoi();
        final JLabel lblLoiDonToiThieu = taoNhanLoi();
        final JLabel lblLoiThoiGian = taoNhanLoi();
        final JLabel lblLoiMoTa = taoNhanLoi();
        final JLabel lblLoiSanPham = taoNhanLoi();

        FormKhuyenMai(KhuyenMai kmCu, String maDuKien, KhuyenMaiBUS khuyenMaiBUS,
                      LinkedHashMap<String, String> dsDanhMuc,
                      LinkedHashMap<String, String> dsThuongHieu, List<String> dsMaDaChon) {
            boolean dangSua = (kmCu != null);
            txtMaKM = new JTextField(maDuKien);
            UiTheme.dinhDangInput(txtMaKM);
            txtMaKM.setEditable(false);
            txtMaKM.setBackground(UiTheme.BG_HEADER);

            txtTenKM = new JTextField(dangSua ? kmCu.getTenKM() : "");
            UiTheme.dinhDangInput(txtTenKM);

            cmbLoaiGiam = new JComboBox<>(LoaiGiam.values());
            UiTheme.dinhDangComboBox(cmbLoaiGiam);
            if (dangSua) {
                cmbLoaiGiam.setSelectedItem(kmCu.getLoaiGiam());
            }

            String giaTriBanDau = dangSua
                    ? String.valueOf(kmCu.getLoaiGiam() == LoaiGiam.PHAN_TRAM
                            ? kmCu.getPhanTramGiam() : kmCu.getSoTienGiam())
                    : "10";
            txtGiaTri = new JTextField(giaTriBanDau);
            UiTheme.dinhDangInput(txtGiaTri);

            cmbPhamVi = new JComboBox<>(new String[]{
                "Khuyến mãi chung (tự động áp dụng)", "Khuyến mãi riêng (chỉ khách có mã)"
            });
            UiTheme.dinhDangComboBox(cmbPhamVi);
            cmbPhamVi.setSelectedIndex(dangSua && kmCu.isCanNhapMa() ? 1 : 0);

            txtMaCode = new JTextField(dangSua && kmCu.isCanNhapMa() && kmCu.getMaCode() != null
                    ? kmCu.getMaCode() : "");
            UiTheme.dinhDangInput(txtMaCode);
            txtMaCode.putClientProperty("JTextField.placeholderText", "VD: VIP2026, TRIAN10 (chỉ nhập khi là KM riêng)");

            String donBanDau = (dangSua && kmCu.getGiaTriDonToiThieu() > 0)
                    ? String.valueOf(Math.round(kmCu.getGiaTriDonToiThieu())) : "0";
            txtDonToiThieu = new JTextField(donBanDau);
            UiTheme.dinhDangInput(txtDonToiThieu);
            txtDonToiThieu.setPreferredSize(new Dimension(160, 34));
            txtDonToiThieu.setToolTipText("Nhập 0 nếu không yêu cầu giá trị đơn tối thiểu");

            chkChiThanhVien = new JCheckBox("Chỉ áp dụng cho khách hàng thành viên");
            UiTheme.dinhDangCheckBox(chkChiThanhVien);
            chkChiThanhVien.setSelected(dangSua && kmCu.isChiKhachThanhVien());

            pnlBatDau = new BoChonNgayGio(dangSua ? kmCu.getNgayBatDau() : LocalDateTime.now());
            pnlKetThuc = new BoChonNgayGio(dangSua ? kmCu.getNgayKetThuc() : LocalDateTime.now().plusDays(7));
            pnlChonSP = new BoChonSanPhamKMPanel(khuyenMaiBUS, dsDanhMuc, dsThuongHieu, dsMaDaChon);

            txaMoTa = new JTextArea(dangSua && kmCu.getMoTaKM() != null ? kmCu.getMoTaKM() : "", 3, 20);
            txaMoTa.setLineWrap(true);
            txaMoTa.setWrapStyleWord(true);
            UiTheme.dinhDangTextArea(txaMoTa);

            ganSuKienPhamVi();
            ganKiemTraTrucTiep();
        }

        private void ganSuKienPhamVi() {
            Runnable capNhat = () -> {
                boolean laRieng = cmbPhamVi.getSelectedIndex() == 1;
                lblMaCode.setText(laRieng ? "Mã áp dụng riêng *:" : "Mã áp dụng riêng:");
                txtMaCode.setEditable(laRieng);
                txtMaCode.setEnabled(laRieng);
                txtMaCode.setBackground(laRieng ? UiTheme.BG_SURFACE : UiTheme.BG_HEADER);
                if (!laRieng) {
                    txtMaCode.setText("");
                }
                kiemTraMaCodeTrucTiep();
            };
            capNhat.run();
            cmbPhamVi.addActionListener(e -> {
                capNhat.run();
                if (cmbPhamVi.getSelectedIndex() == 1) {
                    txtMaCode.requestFocusInWindow();
                }
            });
        }

        private void ganKiemTraTrucTiep() {
            UiTheme.khiThayDoiText(txtTenKM, this::kiemTraTenTrucTiep);
            UiTheme.khiThayDoiText(txtGiaTri, this::kiemTraGiaTriTrucTiep);
            cmbLoaiGiam.addActionListener(e -> kiemTraGiaTriTrucTiep());
            UiTheme.khiThayDoiText(txtMaCode, this::kiemTraMaCodeTrucTiep);
            UiTheme.khiThayDoiText(txtDonToiThieu, this::kiemTraDonToiThieuTrucTiep);
            pnlBatDau.khiThayDoi(this::kiemTraThoiGianTrucTiep);
            pnlKetThuc.khiThayDoi(this::kiemTraThoiGianTrucTiep);
            pnlChonSP.setKhiThayDoiChon(this::kiemTraSanPhamTrucTiep);
            txaMoTa.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { kiemTraMoTaTrucTiep(); }
                @Override public void removeUpdate(DocumentEvent e) { kiemTraMoTaTrucTiep(); }
                @Override public void changedUpdate(DocumentEvent e) { kiemTraMoTaTrucTiep(); }
            });
        }

        private boolean kiemTraTenTrucTiep() {
            String loi = KhuyenMaiBUS.kiemTraTenKhuyenMai(txtTenKM.getText());
            UiTheme.datTrangThaiLoi(txtTenKM, null, null, loi);
            hienThiLoiDong(lblLoiTenKM, loi);
            return loi == null;
        }

        private boolean kiemTraGiaTriTrucTiep() {
            String loi = KhuyenMaiBUS.kiemTraGiaTriGiam((LoaiGiam) cmbLoaiGiam.getSelectedItem(), txtGiaTri.getText());
            UiTheme.datTrangThaiLoi(txtGiaTri, null, null, loi);
            hienThiLoiDong(lblLoiGiaTri, loi);
            return loi == null;
        }

        private boolean kiemTraMaCodeTrucTiep() {
            boolean laRieng = cmbPhamVi.getSelectedIndex() == 1;
            String loi = KhuyenMaiBUS.kiemTraMaCodeNhap(laRieng, txtMaCode.getText());
            UiTheme.datTrangThaiLoi(txtMaCode, null, null, loi);
            hienThiLoiDong(lblLoiMaCode, loi);
            return loi == null;
        }

        private boolean kiemTraDonToiThieuTrucTiep() {
            String loi = KhuyenMaiBUS.kiemTraDonToiThieu(txtDonToiThieu.getText());
            UiTheme.datTrangThaiLoi(txtDonToiThieu, null, null, loi);
            hienThiLoiDong(lblLoiDonToiThieu, loi);
            return loi == null;
        }

        private boolean kiemTraThoiGianTrucTiep() {
            String loi = KhuyenMaiBUS.kiemTraThoiGianApDung(pnlBatDau.layThoiGian(), pnlKetThuc.layThoiGian());
            hienThiLoiDong(lblLoiThoiGian, loi);
            return loi == null;
        }

        private boolean kiemTraMoTaTrucTiep() {
            String loi = KhuyenMaiBUS.kiemTraMoTa(txaMoTa.getText());
            hienThiLoiDong(lblLoiMoTa, loi);
            return loi == null;
        }

        private boolean kiemTraSanPhamTrucTiep() {
            String loi = KhuyenMaiBUS.kiemTraDanhSachSanPhamApDung(pnlChonSP.layDanhSachMaDaChon());
            hienThiLoiDong(lblLoiSanPham, loi);
            return loi == null;
        }

        boolean kiemTraTatCaTrucTiep() {
            boolean okTen = kiemTraTenTrucTiep();
            boolean okGia = kiemTraGiaTriTrucTiep();
            boolean okMa = kiemTraMaCodeTrucTiep();
            boolean okDon = kiemTraDonToiThieuTrucTiep();
            boolean okTg = kiemTraThoiGianTrucTiep();
            boolean okMoTa = kiemTraMoTaTrucTiep();
            boolean okSp = kiemTraSanPhamTrucTiep();
            if (!okTen) {
                txtTenKM.requestFocusInWindow();
            } else if (!okGia) {
                txtGiaTri.requestFocusInWindow();
            } else if (!okMa) {
                txtMaCode.requestFocusInWindow();
            } else if (!okDon) {
                txtDonToiThieu.requestFocusInWindow();
            }
            return okTen && okGia && okMa && okDon && okTg && okMoTa && okSp;
        }
    }

    private static JLabel taoNhanTruong(String text) {
        return UiTheme.taoNhan(text, 13, Font.BOLD, UiTheme.TEXT_MUTED);
    }

    private static JLabel taoNhanLoi() {
        JLabel lbl = UiTheme.taoNhan(" ", 11, Font.PLAIN, UiTheme.DANGER_RED);
        lbl.setVisible(false);
        return lbl;
    }

    private static void hienThiLoiDong(JLabel lbl, String loi) {
        boolean coLoi = (loi != null && !loi.isBlank());
        lbl.setText(coLoi ? "• " + loi : " ");
        lbl.setVisible(coLoi);
    }

    private static double docSoThuc(String giaTri, String tenTruong) {
        try {
            return Double.parseDouble(giaTri.trim().replace(",", "").replace(" ", ""));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(tenTruong + " phải là một số hợp lệ.");
        }
    }

    private static void themTruongForm(JPanel pnlForm, int dong, JLabel lblNhan,
                                       JComponent comp, int chieuCao, JLabel lblLoi) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = dong;
        g.insets = new Insets(5, 6, 5, 6);
        g.anchor = GridBagConstraints.NORTHWEST;
        g.gridx = 0;
        g.weightx = 0;
        lblNhan.setBorder(new EmptyBorder(8, 0, 0, 0));
        pnlForm.add(lblNhan, g);
        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        comp.setPreferredSize(new Dimension(340, chieuCao));
        if (lblLoi == null) {
            pnlForm.add(comp, g);
        } else {
            JPanel pnlBoc = new JPanel(new BorderLayout(0, 3));
            pnlBoc.setOpaque(false);
            pnlBoc.add(comp, BorderLayout.CENTER);
            pnlBoc.add(lblLoi, BorderLayout.SOUTH);
            pnlForm.add(pnlBoc, g);
        }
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

        void khiThayDoi(Runnable suKien) {
            spnNgay.addChangeListener(e -> suKien.run());
            spnGio.addChangeListener(e -> suKien.run());
            spnPhut.addChangeListener(e -> suKien.run());
        }

        LocalDateTime layThoiGian() {
            LocalDate ngay = ((Date) spnNgay.getValue()).toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDate();
            return ngay.atTime((Integer) spnGio.getValue(), (Integer) spnPhut.getValue());
        }
    }
}
