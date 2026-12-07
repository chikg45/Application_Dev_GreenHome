package ui;

import bus.DoiTraBUS;
import dto.DoiTraDTO;
import enums.HinhThucXuLy;
import enums.TinhTrangKhiDoiTra;
import enums.TrangThaiDuyet;
import entity.KhachHang;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelEvent;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import net.sf.jasperreports.engine.JasperPrint;
import report.InBaoCaoJasper;
import ui.theme.UiTheme;
import util.PhienDangNhap;
import util.SerialUtils;

/**
 * Cac hop thoai quy trinh 3 buoc Tiep nhan va Phe duyet Doi/Tra san pham (Studio Light Mode).
 */
public final class DoiTraDialog {

    private static final DateTimeFormatter NGAY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String GOI_Y_TIM_HD =
            "Tìm theo: Mã HĐ, SĐT, Tên khách hàng, Tên/Mã SP, Serial/IMEI hoặc Ngày mua (dd/MM/yyyy)...";

    private DoiTraDialog() {
    }

    /** Bước 1: Chuyển sang màn hình Hóa đơn để chọn hóa đơn gốc (trong hạn 7 ngày), rồi quay lại lập phiếu. */
    public static void moChonHoaDon(Component parent, DoiTraBUS doiTraBUS, Runnable khiThanhCong) {
        DoiTraDTO.HoaDonGoc hd = MainFrame.thucHienTaiTrang(parent, "Hóa đơn",
                page -> chonHoaDonTaiTrang(page, doiTraBUS));
        if (hd != null) {
            moLapPhieu(parent, doiTraBUS, hd, khiThanhCong);
        }
    }

    /** Chỉ chọn hóa đơn hợp lệ tại màn hình Hóa đơn; việc lập phiếu thực hiện tại màn hình Đổi / trả. */
    private static DoiTraDTO.HoaDonGoc chonHoaDonTaiTrang(Component parent, DoiTraBUS doiTraBUS) {
        final DoiTraDTO.HoaDonGoc[] ketQua = new DoiTraDTO.HoaDonGoc[1];
        try {
            List<DoiTraDTO.HoaDonGoc> dsHDGoc = doiTraBUS.layDanhSachHoaDon();
            Window owner = SwingUtilities.getWindowAncestor(parent);
            JDialog dlg = new JDialog(owner, "Chọn hóa đơn gốc đổi/trả (hạn 7 ngày)",
                    JDialog.ModalityType.APPLICATION_MODAL);
            dlg.setSize(860, 520);
            dlg.setLocationRelativeTo(parent);

            JPanel pnl = new JPanel(new BorderLayout(0, 12));
            pnl.setBackground(UiTheme.BG_APP);
            pnl.setBorder(new EmptyBorder(16, 20, 16, 20));

            JTextField txtTim = new JTextField();
            JCheckBox chkChiConHan = new JCheckBox("Chỉ hiện hóa đơn còn hạn 7 ngày", true);
            pnl.add(taoThanhLocHoaDon(txtTim, chkChiConHan), BorderLayout.NORTH);

            DefaultTableModel mdlHD = UiTheme.taoModelBang(
                    "Mã hóa đơn", "Khách hàng", "SĐT", "Ngày mua", "Thời hạn đổi/trả");
            JTable tblHD = taoBangHoaDonDoiTra(mdlHD);
            List<DoiTraDTO.HoaDonGoc> dsHienThi = new ArrayList<>();

            Runnable locHD = () -> locDanhSachHoaDon(
                    doiTraBUS, dsHDGoc, layTuKhoaTimHD(txtTim), chkChiConHan.isSelected(), mdlHD, dsHienThi);
            UiTheme.khiThayDoiText(txtTim, locHD);
            txtTim.addActionListener(e -> {
                locHD.run();
                if (dsHienThi.size() == 1) {
                    tblHD.setRowSelectionInterval(0, 0);
                }
            });
            chkChiConHan.addActionListener(e -> locHD.run());
            locHD.run();

            pnl.add(UiTheme.bocScrollPane(tblHD), BorderLayout.CENTER);
            pnl.add(taoThanhNutChonHoaDon(dlg, tblHD, dsHienThi, doiTraBUS, hd -> ketQua[0] = hd),
                    BorderLayout.SOUTH);

            dlg.setContentPane(pnl);
            dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dlg.setVisible(true);
        } catch (Exception ex) {
            UiTheme.hienThiLoi(parent, ex);
        }
        return ketQua[0];
    }

    private static JPanel taoThanhLocHoaDon(JTextField txtTim, JCheckBox chkChiConHan) {
        JPanel pnlLoc = new JPanel(new BorderLayout(10, 0));
        pnlLoc.setOpaque(false);
        pnlLoc.setAlignmentX(Component.LEFT_ALIGNMENT);
        UiTheme.dinhDangInput(txtTim);
        txtTim.setToolTipText(GOI_Y_TIM_HD);
        UiTheme.datPlaceholder(txtTim, GOI_Y_TIM_HD);
        UiTheme.dinhDangCheckBox(chkChiConHan);
        pnlLoc.add(UiTheme.taoNhan("Tìm kiếm:", 13, Font.BOLD, UiTheme.TEXT_MUTED), BorderLayout.WEST);
        pnlLoc.add(txtTim, BorderLayout.CENTER);
        pnlLoc.add(chkChiConHan, BorderLayout.EAST);
        return pnlLoc;
    }

    private static String layTuKhoaTimHD(JTextField txtTim) {
        String text = txtTim.getText();
        return GOI_Y_TIM_HD.equals(text) ? "" : text;
    }

    private static JTable taoBangHoaDonDoiTra(DefaultTableModel mdlHD) {
        JTable tblHD = new JTable(mdlHD);
        UiTheme.dinhDangBang(tblHD);
        tblHD.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (isSelected) {
                    setBackground(UiTheme.BG_ROW_SELECTED);
                    setForeground(UiTheme.TEXT_ROW_SELECTED);
                } else {
                    setBackground(row % 2 == 0 ? UiTheme.BG_SURFACE : UiTheme.BG_ROW_ALT);
                    setForeground(UiTheme.TEXT_PRIMARY);
                    if (column == 4) {
                        setFont(UiTheme.font(12, Font.BOLD));
                        String txt = String.valueOf(value);
                        setForeground(txt.startsWith("Còn hạn") ? UiTheme.BRAND_EMERALD_DARK : UiTheme.DANGER_RED);
                    }
                }
                return this;
            }
        });
        return tblHD;
    }

    private static void locDanhSachHoaDon(DoiTraBUS doiTraBUS, List<DoiTraDTO.HoaDonGoc> dsHDGoc,
                                          String tuKhoa, boolean chiConHan, DefaultTableModel mdlHD,
                                          List<DoiTraDTO.HoaDonGoc> dsHienThi) {
        String key = tuKhoa.trim().toLowerCase();
        boolean sdtExact = key.matches("0[0-9]{9}");
        mdlHD.setRowCount(0);
        dsHienThi.clear();
        for (DoiTraDTO.HoaDonGoc hd : dsHDGoc) {
            long soNgay = doiTraBUS.tinhSoNgayTuKhiMua(hd.getNgayMua());
            boolean conHan = doiTraBUS.kiemTraConHanDoiTra(hd.getNgayMua());
            if (chiConHan && !conHan) {
                continue;
            }
            String ngayMuaStr = hd.getNgayMua().format(NGAY_FMT);
            boolean khopDongSP = false;
            for (DoiTraDTO.DongHoaDon d : hd.getDanhSachDong()) {
                if (d.getMaSP().toLowerCase().contains(key)
                        || d.getTenSP().toLowerCase().contains(key)
                        || d.getSerialIMEI().toLowerCase().contains(key)) {
                    khopDongSP = true;
                    break;
                }
            }

            boolean khop = key.isEmpty() || (sdtExact
                    ? key.equals(hd.getSoDienThoai())
                    : (hd.getMaHD().toLowerCase().contains(key)
                            || hd.getTenKhachHang().toLowerCase().contains(key)
                            || hd.getSoDienThoai().toLowerCase().contains(key)
                            || ngayMuaStr.contains(key)
                            || khopDongSP));
            if (khop) {
                dsHienThi.add(hd);
                int tongConTra = 0;
                for (DoiTraDTO.DongHoaDon d : hd.getDanhSachDong()) {
                    tongConTra += d.getSoLuongConLai();
                }
                String han;
                if (!conHan) {
                    han = "Quá hạn (" + soNgay + " ngày)";
                } else if (tongConTra <= 0) {
                    han = "Đã đổi/trả hết (0 SP còn lại)";
                } else {
                    han = "Còn hạn (" + (7 - soNgay) + "/7 ngày còn lại)";
                }
                mdlHD.addRow(new Object[]{
                    hd.getMaHD(), hd.getTenKhachHang(), hd.getSoDienThoai(),
                    ngayMuaStr, han
                });
            }
        }
    }

    private static JPanel taoThanhNutChonHoaDon(JDialog dlg, JTable tblHD,
                                                List<DoiTraDTO.HoaDonGoc> dsHienThi,
                                                DoiTraBUS doiTraBUS,
                                                Consumer<DoiTraDTO.HoaDonGoc> khiChon) {
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnDong = UiTheme.taoNutPhu("Đóng");
        JButton btnChon = UiTheme.taoNutChinh("Tiếp tục lập phiếu →");
        Runnable tiepTucBuoc2 = () -> {
            int r = tblHD.getSelectedRow();
            if (r < 0) {
                UiTheme.hienThiThongBao(dlg, "Chọn một hóa đơn để lập phiếu đổi/trả.");
                return;
            }
            int modelRow = tblHD.convertRowIndexToModel(r);
            if (modelRow < 0 || modelRow >= dsHienThi.size()) {
                return;
            }
            DoiTraDTO.HoaDonGoc hdChon = dsHienThi.get(modelRow);
            if (!doiTraBUS.kiemTraConHanDoiTra(hdChon.getNgayMua())) {
                UiTheme.hienThiCanhBao(dlg, "Hóa đơn " + hdChon.getMaHD() + " đã quá hạn đổi/trả 7 ngày (DT-01).");
                return;
            }
            int tongConTra = 0;
            for (DoiTraDTO.DongHoaDon d : hdChon.getDanhSachDong()) {
                tongConTra += d.getSoLuongConLai();
            }
            if (tongConTra <= 0) {
                UiTheme.hienThiCanhBao(dlg, "Hóa đơn " + hdChon.getMaHD() + " đã đổi/trả hết toàn bộ sản phẩm (DT-02).");
                return;
            }
            khiChon.accept(hdChon);
            dlg.dispose();
        };
        btnDong.addActionListener(e -> dlg.dispose());
        btnChon.addActionListener(e -> tiepTucBuoc2.run());
        tblHD.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) tiepTucBuoc2.run(); }
        });
        pnlNut.add(btnDong);
        pnlNut.add(btnChon);
        return pnlNut;
    }

    /** Buoc 2: Kiem tra san pham, Serial/IMEI, tinh truoc tien hoan (DT-05) & diem hoan lai (TD-06). */
    public static void moLapPhieu(Component parent, DoiTraBUS doiTraBUS,
                                  DoiTraDTO.HoaDonGoc hd, Runnable khiThanhCong) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(owner, "Lập phiếu đổi/trả (" + hd.getMaHD() + ")",
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(850, 790);
        dlg.setMinimumSize(new Dimension(760, 650));
        dlg.setLocationRelativeTo(parent);

        JButton btnGui = UiTheme.taoNutChinh("Gửi Quản lý duyệt");
        FormLapPhieu f = new FormLapPhieu(doiTraBUS, hd, btnGui);
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(16, 22, 16, 22));

        pnl.add(UiTheme.taoNhanTrai(
                "Hóa đơn: " + hd.getMaHD() + " | Khách: " + hd.getTenKhachHang()
                + " | SĐT: " + hd.getSoDienThoai() + " | Ngày mua: " + hd.getNgayMua().format(NGAY_FMT),
                12, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnl.add(Box.createVerticalStrut(10));

        themTruong(pnl, "Sản phẩm trong hóa đơn *", f.cmbSanPham, f.lblLoiSanPham);
        pnl.add(f.lblThongTinDong);
        pnl.add(Box.createVerticalStrut(5));
        pnl.add(f.lblSoLuongChon);
        themTruong(pnl, "Chọn đúng Serial/IMEI của từng thiết bị cần đổi/trả *",
                f.scrSerial, f.lblLoiSerial);
        themTruong(pnl, "Hướng xử lý *", f.cmbHuongXuLy, f.lblLoiHuongXuLy);
        themTruong(pnl, "Tình trạng sản phẩm khi nhận lại *", f.cmbTinhTrang, f.lblLoiTinhTrang);
        pnl.add(f.pnlDuKien);
        pnl.add(Box.createVerticalStrut(10));
        themTruong(pnl, "Người liên hệ *", f.txtLienHe, f.lblLoiLienHe);
        themTruong(pnl, "Số điện thoại liên hệ (10 số) *", f.txtSdt, f.lblLoiSdt);
        themTruong(pnl, "Lý do đổi/trả (ít nhất 10 ký tự) *", f.txtLyDo, f.lblLoiLyDo);
        themTruong(pnl, "Hiện trạng sản phẩm kiểm tra thực tế *", f.txtHienTrang, f.lblLoiHienTrang);
        themTruong(pnl, "Phụ kiện đi kèm *", f.txtPhuKien, f.lblLoiPhuKien);
        pnl.add(Box.createVerticalStrut(8));
        pnl.add(taoThanhNutLapPhieu(parent, dlg, doiTraBUS, hd, f, btnGui, khiThanhCong));

        dlg.setContentPane(UiTheme.bocScrollPane(pnl));
        dlg.setVisible(true);
    }

    private static JPanel taoThanhNutLapPhieu(Component parent, JDialog dlg, DoiTraBUS doiTraBUS,
                                              DoiTraDTO.HoaDonGoc hd, FormLapPhieu f,
                                              JButton btnGui, Runnable khiThanhCong) {
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        pnlNut.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlNut.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        JButton btnQuayLai = UiTheme.taoNutPhu("← Chọn lại HĐ");
        JButton btnHuy = UiTheme.taoNutPhu("Đóng");
        btnQuayLai.addActionListener(e -> {
            dlg.dispose();
            moChonHoaDon(parent, doiTraBUS, khiThanhCong);
        });
        btnHuy.addActionListener(e -> dlg.dispose());
        btnGui.addActionListener(e -> xuLyGuiPhieu(dlg, doiTraBUS, hd, f, khiThanhCong));
        pnlNut.add(btnQuayLai);
        pnlNut.add(btnHuy);
        pnlNut.add(btnGui);
        return pnlNut;
    }

    private static void xuLyGuiPhieu(JDialog dlg, DoiTraBUS doiTraBUS, DoiTraDTO.HoaDonGoc hd,
                                     FormLapPhieu f, Runnable khiThanhCong) {
        // Lỗi được hiển thị ngay dưới từng trường; không bật hộp thoại tổng hợp lỗi.
        List<String> dsLoi = kiemTraFormLapPhieu(f);
        if (!dsLoi.isEmpty()) {
            f.focusTruongLoiDauTien();
            return;
        }

        try {
            int idx = f.cmbSanPham.getSelectedIndex();
            DoiTraDTO.DongHoaDon dongGoc = hd.getDanhSachDong().get(idx);
            List<String> serialChon = f.laySerialDaChon();
            if (serialChon.isEmpty()) {
                f.lblLoiSerial.setText("! Vui lòng chọn ít nhất một thiết bị cần đổi/trả.");
                f.tblSerial.requestFocusInWindow();
                return;
            }

            HinhThucXuLy huong = (HinhThucXuLy) f.cmbHuongXuLy.getSelectedItem();
            TinhTrangKhiDoiTra tinhTrang = (TinhTrangKhiDoiTra) f.cmbTinhTrang.getSelectedItem();
            List<DoiTraDTO.DongYeuCau> dsTra = List.of(
                    new DoiTraDTO.DongYeuCau(dongGoc.getIdChiTietHD(), serialChon));

            String maPhieu = doiTraBUS.guiPhieu(
                    hd.getMaHD(), PhienDangNhap.maNVAnToan(),
                    f.txtLienHe.getText(), f.txtSdt.getText(), f.txtLyDo.getText(),
                    f.txtHienTrang.getText(), f.txtPhuKien.getText(),
                    huong, tinhTrang, dsTra);
            UiTheme.hienThiThongBao(dlg, "Đã gửi phiếu đổi/trả " + maPhieu + " lên Quản lý duyệt!");
            dlg.dispose();
            if (khiThanhCong != null) {
                khiThanhCong.run();
            }
        } catch (Exception ex) {
            UiTheme.hienThiLoi(dlg, ex);
        }
    }

    /** Kiểm tra tất cả trường; khi gõ dữ liệu, lỗi riêng của trường được cập nhật tức thời. */
    private static List<String> kiemTraFormLapPhieu(FormLapPhieu f) {
        List<String> dsLoi = new ArrayList<>();

        int idx = f.cmbSanPham.getSelectedIndex();
        boolean coSanPhamHopLe = idx >= 0 && idx < f.hd.getDanhSachDong().size();
        f.lblLoiSanPham.setText(" ");
        if (!coSanPhamHopLe) {
            themLoi(f.lblLoiSanPham, "Sản phẩm", "Vui lòng chọn sản phẩm cần đổi/trả.", dsLoi);
        }

        f.lblLoiSerial.setText(" ");
        String loiSerial = f.layLoiSerial();
        if (loiSerial != null) {
            themLoi(f.lblLoiSerial, "Serial/IMEI", loiSerial, dsLoi);
        }

        f.lblLoiHuongXuLy.setText(" ");
        HinhThucXuLy huong = (HinhThucXuLy) f.cmbHuongXuLy.getSelectedItem();
        if (huong != HinhThucXuLy.HOAN_TIEN && huong != HinhThucXuLy.DOI_SAN_PHAM) {
            themLoi(f.lblLoiHuongXuLy, "Hướng xử lý",
                    "Vui lòng chọn Hoàn tiền hoặc Đổi sản phẩm tương đương.", dsLoi);
        }

        f.lblLoiTinhTrang.setText(" ");
        if (f.cmbTinhTrang.getSelectedItem() == null) {
            themLoi(f.lblLoiTinhTrang, "Tình trạng sản phẩm",
                    "Vui lòng chọn tình trạng sản phẩm khi nhận lại.", dsLoi);
        }

        f.lblLoiLienHe.setText(" ");
        kiemTraDoDaiTruong(f.txtLienHe.getText(), 2, 100,
                f.lblLoiLienHe, "Người liên hệ", dsLoi);

        f.lblLoiSdt.setText(" ");
        String sdt = f.txtSdt.getText() == null ? "" : f.txtSdt.getText().trim();
        if (!sdt.matches("0[0-9]{9}")) {
            themLoi(f.lblLoiSdt, "Số điện thoại",
                    "Phải gồm đúng 10 chữ số và bắt đầu bằng số 0.", dsLoi);
        }

        f.lblLoiLyDo.setText(" ");
        kiemTraDoDaiTruong(f.txtLyDo.getText(), 10, 500,
                f.lblLoiLyDo, "Lý do đổi/trả", dsLoi);

        f.lblLoiHienTrang.setText(" ");
        kiemTraDoDaiTruong(f.txtHienTrang.getText(), 2, 500,
                f.lblLoiHienTrang, "Hiện trạng sản phẩm", dsLoi);

        f.lblLoiPhuKien.setText(" ");
        kiemTraDoDaiTruong(f.txtPhuKien.getText(), 2, 255,
                f.lblLoiPhuKien, "Phụ kiện đi kèm", dsLoi);

        return dsLoi;
    }

    private static void kiemTraDoDaiTruong(String giaTri, int min, int max,
                                           JLabel lblLoi, String tenTruong,
                                           List<String> dsLoi) {
        int doDai = giaTri == null ? 0 : giaTri.trim().length();
        if (doDai < min || doDai > max) {
            themLoi(lblLoi, tenTruong,
                    "Vui lòng nhập từ " + min + " đến " + max + " ký tự.", dsLoi);
        }
    }

    private static void themLoi(JLabel lblLoi, String tenTruong,
                                String noiDung, List<String> dsLoi) {
        lblLoi.setText("! " + noiDung);
        dsLoi.add("• " + tenTruong + ": " + noiDung);
    }

    private static JLabel taoNhanLoi() {
        JLabel lbl = new JLabel(" ");
        lbl.setFont(UiTheme.font(11, Font.PLAIN));
        lbl.setForeground(UiTheme.DANGER_RED);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private static final class FormLapPhieu {
        final DoiTraBUS doiTraBUS;
        final DoiTraDTO.HoaDonGoc hd;
        final boolean laVangLai;
        final JButton btnGui;
        final JComboBox<String> cmbSanPham = new JComboBox<>();
        final JLabel lblThongTinDong = UiTheme.taoNhanTrai(" ", 12, Font.BOLD, UiTheme.ACCENT_BLUE);
        final JLabel lblSoLuongChon = UiTheme.taoNhanTrai("Số lượng thiết bị chọn đổi/trả: 0", 12, Font.BOLD, UiTheme.TEXT_PRIMARY);

        final JLabel lblLoiSanPham = taoNhanLoi();
        final JLabel lblLoiSerial = taoNhanLoi();
        final JLabel lblLoiHuongXuLy = taoNhanLoi();
        final JLabel lblLoiTinhTrang = taoNhanLoi();
        final JLabel lblLoiLienHe = taoNhanLoi();
        final JLabel lblLoiSdt = taoNhanLoi();
        final JLabel lblLoiLyDo = taoNhanLoi();
        final JLabel lblLoiHienTrang = taoNhanLoi();
        final JLabel lblLoiPhuKien = taoNhanLoi();

        final DefaultTableModel mdlSerial = new DefaultTableModel(
                new Object[]{"Chọn", "Serial/IMEI", "Trạng thái"}, 0) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Boolean.class : String.class;
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0 && "Có thể chọn".equals(getValueAt(row, 2));
            }
        };
        final JTable tblSerial = new JTable(mdlSerial);
        final JScrollPane scrSerial = new JScrollPane(tblSerial);

        final JComboBox<HinhThucXuLy> cmbHuongXuLy = new JComboBox<>(
                new HinhThucXuLy[]{HinhThucXuLy.HOAN_TIEN, HinhThucXuLy.DOI_SAN_PHAM});
        final JComboBox<TinhTrangKhiDoiTra> cmbTinhTrang = new JComboBox<>(TinhTrangKhiDoiTra.values());
        final JTextField txtLienHe;
        final JTextField txtSdt;
        final JTextField txtLyDo = taoInput("");
        final JTextField txtHienTrang = taoInput("");
        final JTextField txtPhuKien = taoInput("Đầy đủ phụ kiện, hộp");
        final UiTheme.RoundedPanel pnlDuKien = new UiTheme.RoundedPanel(UiTheme.BRAND_EMERALD_SOFT, UiTheme.BORDER, 10);
        final JLabel lblTienHoanDuKien = UiTheme.taoNhanTrai("Tiền hoàn dự kiến (DT-05): 0 đ", 13, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
        final JLabel lblDiemHoanLaiDuKien = UiTheme.taoNhanTrai("Điểm hoàn lại dự kiến (TD-06): 0 điểm", 12, Font.BOLD, UiTheme.WARN_AMBER_TEXT);
        final JLabel lblTacDongKho = UiTheme.taoNhanTrai("Tác động kho khi duyệt: ", 12, Font.PLAIN, UiTheme.TEXT_PRIMARY);

        private final Set<JTextField> truongDaCham = Collections.newSetFromMap(new IdentityHashMap<>());
        private boolean dangNapBangSerial;
        private boolean daChamSerial;

        FormLapPhieu(DoiTraBUS doiTraBUS, DoiTraDTO.HoaDonGoc hd, JButton btnGui) {
            this.doiTraBUS = doiTraBUS;
            this.hd = hd;
            this.btnGui = btnGui;
            this.laVangLai = KhachHang.SDT_KHACH_VANG_LAI.equals(hd.getSoDienThoai());

            int indexConTraDauTien = -1;
            for (int i = 0; i < hd.getDanhSachDong().size(); i++) {
                DoiTraDTO.DongHoaDon d = hd.getDanhSachDong().get(i);
                if (indexConTraDauTien < 0 && d.getSoLuongConLai() > 0) {
                    indexConTraDauTien = i;
                }
                cmbSanPham.addItem(d.getMaSP() + " - " + d.getTenSP()
                        + " (Còn trả: " + d.getSoLuongConLai() + "/" + d.getSoLuong()
                        + " | Thực trả: " + UiTheme.dinhDangTien(d.getGiaThucTra()) + ")");
            }
            if (indexConTraDauTien >= 0) {
                cmbSanPham.setSelectedIndex(indexConTraDauTien);
            }

            UiTheme.dinhDangComboBox(cmbSanPham);
            UiTheme.dinhDangComboBox(cmbHuongXuLy);
            UiTheme.dinhDangComboBox(cmbTinhTrang);
            UiTheme.dinhDangBang(tblSerial);
            tblSerial.setRowHeight(28);
            tblSerial.setFillsViewportHeight(true);
            tblSerial.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            if (tblSerial.getColumnModel().getColumnCount() == 3) {
                tblSerial.getColumnModel().getColumn(0).setPreferredWidth(55);
                tblSerial.getColumnModel().getColumn(0).setMaxWidth(65);
                tblSerial.getColumnModel().getColumn(1).setPreferredWidth(300);
                tblSerial.getColumnModel().getColumn(2).setPreferredWidth(210);
            }
            scrSerial.setPreferredSize(new Dimension(650, 155));

            txtLienHe = taoInput(hd.getTenKhachHang());
            txtSdt = taoInput(laVangLai ? "" : hd.getSoDienThoai());

            pnlDuKien.setLayout(new BoxLayout(pnlDuKien, BoxLayout.Y_AXIS));
            pnlDuKien.setBorder(new EmptyBorder(10, 14, 10, 14));
            pnlDuKien.setAlignmentX(Component.LEFT_ALIGNMENT);
            pnlDuKien.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
            pnlDuKien.add(lblTienHoanDuKien);
            pnlDuKien.add(Box.createVerticalStrut(3));
            pnlDuKien.add(lblDiemHoanLaiDuKien);
            pnlDuKien.add(Box.createVerticalStrut(3));
            pnlDuKien.add(lblTacDongKho);

            theoDoiTruong(txtLienHe);
            theoDoiTruong(txtSdt);
            theoDoiTruong(txtLyDo);
            theoDoiTruong(txtHienTrang);
            theoDoiTruong(txtPhuKien);

            cmbSanPham.addActionListener(e -> {
                napSerialTheoSanPham();
                capNhatXemTruoc();
            });
            mdlSerial.addTableModelListener(e -> {
                if (!dangNapBangSerial && e.getType() == TableModelEvent.UPDATE
                        && (e.getColumn() == 0 || e.getColumn() == TableModelEvent.ALL_COLUMNS)) {
                    daChamSerial = true;
                    capNhatXemTruoc();
                    capNhatLoiSerialLive();
                }
            });
            cmbHuongXuLy.addActionListener(e -> capNhatXemTruoc());
            cmbTinhTrang.addActionListener(e -> capNhatXemTruoc());

            napSerialTheoSanPham();
            capNhatXemTruoc();
        }

        private void theoDoiTruong(JTextField txt) {
            DocumentListener listener = new DocumentListener() {
                private void thayDoi() {
                    truongDaCham.add(txt);
                    capNhatLoiTruongLive(txt);
                }
                @Override public void insertUpdate(DocumentEvent e) { thayDoi(); }
                @Override public void removeUpdate(DocumentEvent e) { thayDoi(); }
                @Override public void changedUpdate(DocumentEvent e) { thayDoi(); }
            };
            txt.getDocument().addDocumentListener(listener);
            txt.addFocusListener(new FocusAdapter() {
                @Override public void focusLost(FocusEvent e) {
                    truongDaCham.add(txt);
                    capNhatLoiTruongLive(txt);
                }
            });
        }

        private void capNhatLoiTruongLive(JTextField txt) {
            String loi = null;
            JLabel lbl = null;
            if (txt == txtLienHe) {
                lbl = lblLoiLienHe;
                loi = loiDoDai(txt.getText(), 2, 100);
            } else if (txt == txtSdt) {
                lbl = lblLoiSdt;
                String sdt = txt.getText() == null ? "" : txt.getText().trim();
                if (!sdt.matches("0[0-9]{9}")) {
                    loi = "Phải gồm đúng 10 chữ số và bắt đầu bằng số 0.";
                }
            } else if (txt == txtLyDo) {
                lbl = lblLoiLyDo;
                loi = loiDoDai(txt.getText(), 10, 500);
            } else if (txt == txtHienTrang) {
                lbl = lblLoiHienTrang;
                loi = loiDoDai(txt.getText(), 2, 500);
            } else if (txt == txtPhuKien) {
                lbl = lblLoiPhuKien;
                loi = loiDoDai(txt.getText(), 2, 255);
            }
            if (lbl != null) {
                lbl.setText(loi == null ? " " : "! " + loi);
            }
        }

        private void napSerialTheoSanPham() {
            dangNapBangSerial = true;
            mdlSerial.setRowCount(0);
            daChamSerial = false;

            int idx = cmbSanPham.getSelectedIndex();
            if (idx < 0 || idx >= hd.getDanhSachDong().size()) {
                dangNapBangSerial = false;
                lblLoiSerial.setText(" ");
                return;
            }

            DoiTraDTO.DongHoaDon dong = hd.getDanhSachDong().get(idx);
            List<String> serialGoc = dong.getDanhSachSerialGoc();
            boolean serialGocHopLe = dong.isSerialGocHopLe();
            boolean lichSuHopLe = dong.isLichSuSerialHopLe();
            Set<String> serialDaYeuCau = new java.util.HashSet<>();
            for (String serial : dong.getDanhSachSerialDaYeuCau()) {
                serialDaYeuCau.add(SerialUtils.chuanHoa(serial));
            }

            for (String serial : serialGoc) {
                String trangThai;
                if (!serialGocHopLe) {
                    trangThai = "Serial hóa đơn không hợp lệ";
                } else if (!lichSuHopLe) {
                    trangThai = "Cần đối chiếu phiếu cũ";
                } else if (serialDaYeuCau.contains(SerialUtils.chuanHoa(serial))) {
                    trangThai = "Đã có phiếu đổi/trả";
                } else {
                    trangThai = "Có thể chọn";
                }
                mdlSerial.addRow(new Object[]{false, serial, trangThai});
            }

            dangNapBangSerial = false;
            if (!serialGocHopLe) {
                lblLoiSerial.setText("! Hóa đơn chưa lưu đủ Serial/IMEI riêng cho từng thiết bị.");
            } else if (!lichSuHopLe) {
                lblLoiSerial.setText("! Lịch sử đổi/trả cũ chưa xác định được Serial của từng thiết bị. "
                        + "Vui lòng đối chiếu với Quản lý trước khi tiếp tục.");
            } else {
                lblLoiSerial.setText("! Vui lòng chọn ít nhất một Serial/IMEI của thiết bị cần đổi/trả.");
            }
            capNhatSoLuongChon();
        }

        List<String> laySerialDaChon() {
            List<String> ketQua = new ArrayList<>();
            for (int i = 0; i < mdlSerial.getRowCount(); i++) {
                if (Boolean.TRUE.equals(mdlSerial.getValueAt(i, 0))) {
                    ketQua.add(String.valueOf(mdlSerial.getValueAt(i, 1)));
                }
            }
            return ketQua;
        }

        private void capNhatSoLuongChon() {
            lblSoLuongChon.setText("Số lượng thiết bị chọn đổi/trả: " + laySerialDaChon().size());
        }

        String layLoiSerial() {
            int idx = cmbSanPham.getSelectedIndex();
            if (idx < 0 || idx >= hd.getDanhSachDong().size()) {
                return "Vui lòng chọn sản phẩm cần đổi/trả.";
            }
            DoiTraDTO.DongHoaDon dong = hd.getDanhSachDong().get(idx);
            if (!dong.isSerialGocHopLe()) {
                return "Hóa đơn gốc chưa lưu đủ Serial/IMEI riêng cho từng thiết bị.";
            }
            if (!dong.isLichSuSerialHopLe()) {
                return dong.isLichSuSerialKhongRoRang()
                        ? "Lịch sử đổi/trả cũ chưa ghi nhận Serial riêng cho từng thiết bị; cần Quản lý đối chiếu."
                        : "Lịch sử Serial đã yêu cầu có dữ liệu không hợp lệ hoặc trùng lặp.";
            }
            return SerialUtils.loiKiemTraDoiTra(
                    dong.getSerialIMEI(), dong.getSoLuong(), laySerialDaChon(),
                    dong.getDanhSachSerialDaYeuCau(), false);
        }

        private void capNhatLoiSerialLive() {
            String loi = layLoiSerial();
            if (loi == null) {
                lblLoiSerial.setText(" ");
            } else if (daChamSerial || !loi.startsWith("Vui lòng chọn")) {
                lblLoiSerial.setText("! " + loi);
            }
        }

        private void capNhatXemTruoc() {
            int idx = cmbSanPham.getSelectedIndex();
            if (idx < 0 || idx >= hd.getDanhSachDong().size()) {
                return;
            }
            DoiTraDTO.DongHoaDon dong = hd.getDanhSachDong().get(idx);
            List<String> serialChon = laySerialDaChon();
            int sl = serialChon.size();
            lblThongTinDong.setText("Serial/IMEI gốc: " + String.join(", ", dong.getDanhSachSerialGoc())
                    + "  |  Đã mua: " + dong.getSoLuong()
                    + "  |  Đã yêu cầu: " + dong.getSoLuongDaYeuCau()
                    + "  |  Còn trả: " + dong.getSoLuongConLai());
            lblThongTinDong.setForeground(dong.getSoLuongConLai() > 0 ? UiTheme.ACCENT_BLUE : UiTheme.DANGER_RED);
            capNhatSoLuongChon();

            if (sl <= 0) {
                lblTienHoanDuKien.setText("Tiền hoàn dự kiến (DT-05): 0 đ — Chưa chọn thiết bị");
                lblTienHoanDuKien.setForeground(UiTheme.DANGER_RED);
                lblDiemHoanLaiDuKien.setText("Điểm hoàn lại dự kiến (TD-06): 0 điểm");
                lblDiemHoanLaiDuKien.setForeground(UiTheme.WARN_AMBER_TEXT);
                lblTacDongKho.setText("Chọn ít nhất một Serial/IMEI để xem tác động kho.");
                return;
            }

            lblTienHoanDuKien.setForeground(UiTheme.BRAND_EMERALD_DARK);
            HinhThucXuLy huong = (HinhThucXuLy) cmbHuongXuLy.getSelectedItem();
            TinhTrangKhiDoiTra tt = (TinhTrangKhiDoiTra) cmbTinhTrang.getSelectedItem();
            BigDecimal hoan = DoiTraBUS.tinhTienHoanDuKien(huong, dong.getGiaThucTra(), sl);
            int diemHoan = doiTraBUS.tinhDiemHoanDuKienChoDong(hd, dong, sl, huong);

            lblTienHoanDuKien.setText(huong == HinhThucXuLy.HOAN_TIEN
                    ? "Tiền hoàn dự kiến (DT-05 theo giá thực trả): " + UiTheme.dinhDangTien(hoan)
                    : "Tiền hoàn dự kiến (DT-05): 0 đ (Đổi sản phẩm tương đương)");
            if (laVangLai) {
                lblDiemHoanLaiDuKien.setText("Điểm hoàn lại dự kiến (TD-06): 0 điểm (Khách vãng lai)");
                lblDiemHoanLaiDuKien.setForeground(UiTheme.TEXT_MUTED);
            } else if (hd.getDiemSuDung() <= 0) {
                lblDiemHoanLaiDuKien.setText("Điểm hoàn lại dự kiến (TD-06): 0 điểm (HĐ gốc không dùng điểm)");
                lblDiemHoanLaiDuKien.setForeground(UiTheme.TEXT_MUTED);
            } else if (huong != HinhThucXuLy.HOAN_TIEN) {
                lblDiemHoanLaiDuKien.setText("Điểm hoàn lại dự kiến (TD-06): 0 điểm (Chỉ hoàn khi duyệt hoàn tiền)");
                lblDiemHoanLaiDuKien.setForeground(UiTheme.WARN_AMBER_TEXT);
            } else {
                lblDiemHoanLaiDuKien.setText("Điểm hoàn lại dự kiến (TD-06): +" + diemHoan
                        + " điểm (HĐ gốc đã dùng " + hd.getDiemSuDung() + " điểm)");
                lblDiemHoanLaiDuKien.setForeground(UiTheme.BRAND_EMERALD_DARK);
            }
            lblTacDongKho.setText("Khi Quản lý duyệt: " + moTaTacDongKho(huong, tt, sl));
        }

        private static String loiDoDai(String giaTri, int min, int max) {
            int doDai = giaTri == null ? 0 : giaTri.trim().length();
            return doDai < min || doDai > max
                    ? "Vui lòng nhập từ " + min + " đến " + max + " ký tự." : null;
        }

        void focusTruongLoiDauTien() {
            if (!lblLoiSanPham.getText().trim().isEmpty()) {
                cmbSanPham.requestFocusInWindow();
            } else if (!lblLoiSerial.getText().trim().isEmpty()) {
                tblSerial.requestFocusInWindow();
            } else if (!lblLoiLienHe.getText().trim().isEmpty()) {
                txtLienHe.requestFocusInWindow();
            } else if (!lblLoiSdt.getText().trim().isEmpty()) {
                txtSdt.requestFocusInWindow();
            } else if (!lblLoiLyDo.getText().trim().isEmpty()) {
                txtLyDo.requestFocusInWindow();
            } else if (!lblLoiHienTrang.getText().trim().isEmpty()) {
                txtHienTrang.requestFocusInWindow();
            } else if (!lblLoiPhuKien.getText().trim().isEmpty()) {
                txtPhuKien.requestFocusInWindow();
            }
        }
    }

    /** Buoc 3: Quan ly doi chieu hoa don goc & Phe duyet / Tu choi phieu doi/tra. */
    public static void moChiTietPhieu(Component parent, DoiTraBUS doiTraBUS, DoiTraDTO.Phieu p,
                                      boolean laQuanLy, String tenTrangThai, Runnable khiThanhCong) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(owner, "Chi tiết phiếu đổi/trả " + p.getMaPhieu(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(600, 480);
        dlg.setLocationRelativeTo(parent);

        JPanel pnl = new JPanel(new BorderLayout(0, 14));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel pnlThongTin = UiTheme.taoBoxDoc();
        pnlThongTin.add(UiTheme.taoNhan("Phiếu " + p.getMaPhieu() + " (" + tenTrangThai + ")",
                17, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(Box.createVerticalStrut(10));
        pnlThongTin.add(UiTheme.taoNhan("Hóa đơn gốc: " + p.getMaHD(), 13, Font.BOLD, UiTheme.ACCENT_BLUE));
        pnlThongTin.add(UiTheme.taoNhan("Sản phẩm đổi/trả: " + (p.getTomTatSanPham().isEmpty() ? "—" : p.getTomTatSanPham()),
                13, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(UiTheme.taoNhan("Người lập phiếu: " + p.getTenNguoiLap(), 13, Font.PLAIN, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(UiTheme.taoNhan("Người duyệt: " + (p.getTenNguoiDuyet().isEmpty() ? "Chưa duyệt" : p.getTenNguoiDuyet()),
                13, Font.PLAIN, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(UiTheme.taoNhan("Liên hệ: " + p.getTenLienHe() + " - " + p.getSdtLienHe(), 13, Font.PLAIN, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(UiTheme.taoNhan(
                "Hướng xử lý: " + p.getHuongXuLy().getTenHienThi()
                + " | Tình trạng: " + p.getTinhTrangSP().getTenHienThi(),
                13, Font.BOLD, UiTheme.BRAND_EMERALD_DARK));
        pnlThongTin.add(Box.createVerticalStrut(8));
        pnlThongTin.add(UiTheme.taoNhan("Lý do: " + p.getLyDo(), 13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlThongTin.add(UiTheme.taoNhan("Hiện trạng: " + p.getHienTrang(), 13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlThongTin.add(UiTheme.taoNhan("Phụ kiện đi kèm: " + p.getPhuKien(), 13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlThongTin.add(Box.createVerticalStrut(10));

        UiTheme.RoundedPanel pnlTongKet = new UiTheme.RoundedPanel(UiTheme.WARN_AMBER_SOFT, UiTheme.BORDER, 10);
        pnlTongKet.setLayout(new BoxLayout(pnlTongKet, BoxLayout.Y_AXIS));
        pnlTongKet.setBorder(new EmptyBorder(10, 12, 10, 12));
        pnlTongKet.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTongKet.add(UiTheme.taoNhanTrai(
                "Tổng tiền hoàn (DT-05): " + (p.getHuongXuLy() == HinhThucXuLy.HOAN_TIEN
                        ? UiTheme.dinhDangTien(p.getTongTienHoan())
                        : "0 đ (Đổi sản phẩm tương đương)"),
                13, Font.BOLD, UiTheme.DANGER_RED));
        int diemHoan = p.getDiemHoanLaiDuKien();
        String moTaDiem = diemHoan > 0
                ? "+" + diemHoan + " điểm" + (p.getTrangThai() == TrangThaiDuyet.DA_DUYET
                        ? " (đã hoàn lại cho khách)"
                        : " (hoàn lại khi duyệt hoàn tiền)")
                : "0 điểm (chỉ hoàn khi duyệt hoàn tiền & HĐ gốc có dùng điểm)";
        pnlTongKet.add(UiTheme.taoNhanTrai(
                "Điểm tích lũy hoàn lại (TD-06): " + moTaDiem,
                12, Font.BOLD, diemHoan > 0 ? UiTheme.BRAND_EMERALD_DARK : UiTheme.WARN_AMBER_TEXT));
        pnlThongTin.add(pnlTongKet);
        pnl.add(UiTheme.bocScrollPane(pnlThongTin), BorderLayout.CENTER);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        final boolean[] yeuCauXemHDGoc = new boolean[1];
        JButton btnXemHDGoc = UiTheme.taoNutPhu("Xem HĐ gốc");
        btnXemHDGoc.setToolTipText("Chuyển sang trang Hóa đơn để xem & đối chiếu hóa đơn gốc " + p.getMaHD());
        btnXemHDGoc.addActionListener(e -> {
            yeuCauXemHDGoc[0] = true;
            dlg.dispose();
        });
        pnlNut.add(btnXemHDGoc);
        JButton btnInPhieu = UiTheme.taoNutPhu("Xem trước & In phiếu");
        btnInPhieu.setToolTipText("Xem trước và in phiếu đổi/trả chuẩn A4 bằng JasperReports");
        btnInPhieu.addActionListener(e -> {
            try {
                JasperPrint banIn = InBaoCaoJasper.taoBanInPhieuDoiTra(p, tenTrangThai);
                InBaoCaoJasper.xemTruocVaIn(dlg, "Phiếu đổi/trả " + p.getMaPhieu(), banIn);
            } catch (Exception ex) {
                UiTheme.hienThiLoi(dlg, ex);
            }
        });
        pnlNut.add(btnInPhieu);
        if (laQuanLy && p.getTrangThai() == TrangThaiDuyet.CHO_DUYET) {
            JButton btnTuChoi = UiTheme.taoNutNguyHiem("Từ chối phiếu");
            JButton btnPheDuyet = UiTheme.taoNutXanhLa("Phê duyệt & Cập nhật kho/điểm");
            btnTuChoi.addActionListener(e -> xuLyDuyet(dlg, doiTraBUS, p.getMaPhieu(), false, khiThanhCong));
            btnPheDuyet.addActionListener(e -> xuLyDuyet(dlg, doiTraBUS, p.getMaPhieu(), true, khiThanhCong));
            pnlNut.add(btnTuChoi);
            pnlNut.add(btnPheDuyet);
        }
        JButton btnDong = UiTheme.taoNutPhu("Đóng");
        btnDong.addActionListener(e -> dlg.dispose());
        pnlNut.add(btnDong);
        pnl.add(pnlNut, BorderLayout.SOUTH);

        dlg.setContentPane(pnl);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dlg.setVisible(true);
        if (yeuCauXemHDGoc[0]) {
            MainFrame.thucHienTaiTrang(parent, "Hóa đơn", page -> {
                ((HoaDonPanel) page).moHoaDonTheoMa(p.getMaHD());
                return null;
            });
        }
    }

    private static String moTaTacDongKho(HinhThucXuLy huong, TinhTrangKhiDoiTra tt, int sl) {
        if (huong == HinhThucXuLy.HOAN_TIEN) {
            return tt == TinhTrangKhiDoiTra.CON_NGUYEN_VEN
                    ? "+" + sl + " vào kho sẵn bán (trả lại hàng tốt)"
                    : "+" + sl + " vào tồn kho & +" + sl + " hàng lỗi (khả dụng không đổi)";
        }
        return tt == TinhTrangKhiDoiTra.CON_NGUYEN_VEN
                ? "Đổi mới ngang hàng (cần tồn khả dụng >= " + sl + ")"
                : "+" + sl + " hàng lỗi (tồn sẵn bán giảm " + sl + " để xuất hàng mới đổi)";
    }

    private static void xuLyDuyet(JDialog dlg, DoiTraBUS doiTraBUS, String maPhieu,
                                  boolean dongY, Runnable khiThanhCong) {
        String hanhDong = dongY ? "phê duyệt" : "từ chối";
        int xacNhan = JOptionPane.showConfirmDialog(dlg,
                "Xác nhận " + hanhDong + " phiếu " + maPhieu + "?",
                "Xác nhận xét duyệt", JOptionPane.YES_NO_OPTION);
        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            doiTraBUS.xetDuyet(maPhieu, PhienDangNhap.maNVAnToan(), dongY);
            UiTheme.hienThiThongBao(dlg, "Đã " + hanhDong + " phiếu " + maPhieu + " thành công!");
            dlg.dispose();
            if (khiThanhCong != null) {
                khiThanhCong.run();
            }
        } catch (Exception ex) {
            UiTheme.hienThiLoi(dlg, ex);
        }
    }

    private static JTextField taoInput(String giaTri) {
        JTextField txt = new JTextField(giaTri);
        UiTheme.dinhDangInput(txt);
        return txt;
    }

    private static void themTruong(JPanel pnl, String nhan, JComponent comp, JLabel lblLoi) {
        pnl.add(UiTheme.taoNhanTrai(nhan, 12, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(3));

        comp.setAlignmentX(Component.LEFT_ALIGNMENT);
        Dimension pref = comp.getPreferredSize();
        comp.setMaximumSize(new Dimension(Integer.MAX_VALUE, Math.max(36, pref.height)));
        pnl.add(comp);

        // Hiện lỗi ngay dưới trường tương ứng.
        lblLoi.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblLoi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        pnl.add(lblLoi);
        pnl.add(Box.createVerticalStrut(7));
    }
}
