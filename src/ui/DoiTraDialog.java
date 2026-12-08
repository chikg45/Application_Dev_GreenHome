package ui;

import bus.DoiTraBUS;
import dto.DoiTraDTO;
import enums.HinhThucXuLy;
import enums.TinhTrangKhiDoiTra;
import enums.TrangThaiDuyet;
import entity.KhachHang;
import entity.PhieuDoiTra;
import entity.ChiTietPhieuDoiTra;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.GraphicsEnvironment;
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
import java.util.List;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Map;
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
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.BorderFactory;
import javax.swing.text.JTextComponent;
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
        Rectangle manHinh = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dlg.setSize(Math.min(1000, manHinh.width - 40), Math.min(850, manHinh.height - 40));
        dlg.setMinimumSize(new Dimension(Math.min(700, dlg.getWidth()), Math.min(540, dlg.getHeight())));
        dlg.setLocationRelativeTo(parent);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JButton btnGui = UiTheme.taoNutXanhLa("Gửi Quản lý duyệt");
        FormLapPhieu f = new FormLapPhieu(doiTraBUS, hd, btnGui);
        JPanel khung = taoNoiDungLapPhieu(hd, f);
        JPanel day = new JPanel(new BorderLayout(0, 8));
        day.setBackground(UiTheme.BG_SURFACE);
        day.setBorder(new EmptyBorder(8, 20, 10, 20));
        day.add(f.pnlDuKien, BorderLayout.CENTER);
        day.add(taoThanhNutLapPhieu(parent, dlg, doiTraBUS, hd, f, btnGui, khiThanhCong), BorderLayout.SOUTH);
        khung.add(day, BorderLayout.SOUTH);
        dlg.setContentPane(khung);
        dlg.setVisible(true);
    }

    private static JPanel taoNoiDungLapPhieu(DoiTraDTO.HoaDonGoc hd, FormLapPhieu f) {
        JPanel khung = new JPanel(new BorderLayout());
        khung.setBackground(UiTheme.BG_APP);
        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setBackground(UiTheme.BG_SURFACE);
        header.setBorder(new EmptyBorder(14, 20, 12, 20));
        header.add(UiTheme.taoNhanTrai("LẬP PHIẾU ĐỔI/TRẢ", 20, Font.BOLD, UiTheme.BRAND_EMERALD_DARK), BorderLayout.NORTH);
        header.add(UiTheme.taoNhanTrai("Hóa đơn " + hd.getMaHD() + "  •  Ngày mua: " + hd.getNgayMua().format(NGAY_FMT),
                13, Font.PLAIN, UiTheme.TEXT_MUTED), BorderLayout.CENTER);
        khung.add(header, BorderLayout.NORTH);

        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBackground(UiTheme.BG_APP);
        pnl.setBorder(new EmptyBorder(12, 20, 12, 20));
        JPanel lienHe = taoKhoiTrang();
        lienHe.add(UiTheme.taoNhanTrai("1. THÔNG TIN LIÊN HỆ", 14, Font.BOLD, UiTheme.TEXT_PRIMARY));
        lienHe.add(Box.createVerticalStrut(8));
        JPanel haiCot = new JPanel(new GridLayout(1, 2, 16, 0));
        haiCot.setOpaque(false);
        haiCot.setAlignmentX(Component.LEFT_ALIGNMENT);
        haiCot.add(taoCotTruong("Người liên hệ *", f.txtLienHe, f.lblLoiLienHe));
        haiCot.add(taoCotTruong("Số điện thoại (10 số) *", f.txtSdt, f.lblLoiSdt));
        lienHe.add(haiCot);
        JPanel haiCotTiepNhan = new JPanel(new GridLayout(1, 2, 16, 0));
        haiCotTiepNhan.setOpaque(false);
        haiCotTiepNhan.setAlignmentX(Component.LEFT_ALIGNMENT);
        haiCotTiepNhan.add(taoCotTruong("Hiện trạng chung khi tiếp nhận *", f.txtHienTrang, f.lblLoiHienTrang));
        haiCotTiepNhan.add(taoCotTruong("Phụ kiện đi kèm *", f.txtPhuKien, f.lblLoiPhuKien));
        lienHe.add(haiCotTiepNhan);
        gioiHanChieuCao(lienHe);
        pnl.add(lienHe);
        pnl.add(Box.createVerticalStrut(14));
        pnl.add(UiTheme.taoNhanTrai("2. CHỌN THIẾT BỊ ĐỔI/TRẢ", 14, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnl.add(Box.createVerticalStrut(4));
        pnl.add(UiTheme.taoNhanTrai("Tích chọn để mở thông tin xử lý của từng thiết bị.", 12, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnl.add(UiTheme.taoNhanTrai("Máy cùng dòng hóa đơn phải cùng cách xử lý, tình trạng và lý do.", 12, Font.PLAIN, UiTheme.WARN_AMBER_TEXT));
        JPanel pnlChon = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pnlChon.setOpaque(false);
        pnlChon.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton btnChonHet = UiTheme.taoNutPhu("Chọn tất cả hợp lệ");
        JButton btnBoChon = UiTheme.taoNutPhu("Bỏ chọn tất cả");
        btnChonHet.addActionListener(e -> f.chonTatCa(true));
        btnBoChon.addActionListener(e -> f.chonTatCa(false));
        pnlChon.add(btnChonHet);
        pnlChon.add(btnBoChon);
        gioiHanChieuCao(pnlChon);
        pnl.add(pnlChon);
        pnl.add(f.lblLoiSerial);
        pnl.add(Box.createVerticalStrut(5));
        pnl.add(f.pnlDanhSach);
        pnl.add(Box.createVerticalGlue());
        JScrollPane scroll = new JScrollPane(pnl);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        khung.add(scroll, BorderLayout.CENTER);
        return khung;
    }

    private static JPanel taoKhoiTrang() {
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.BORDER), new EmptyBorder(12, 14, 12, 14)));
        return pnl;
    }

    private static JPanel taoCotTruong(String ten, JComponent comp, JLabel loi) {
        JPanel pnl = new JPanel();
        pnl.setOpaque(false);
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setAlignmentX(Component.LEFT_ALIGNMENT);
        themTruong(pnl, ten, comp, loi);
        gioiHanChieuCao(pnl);
        return pnl;
    }

    private static void gioiHanChieuCao(JPanel pnl) {
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, pnl.getPreferredSize().height));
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
            List<DoiTraDTO.DongYeuCau> dsTra = f.layDanhSachYeuCau();

            String maPhieu = doiTraBUS.guiPhieu(
                    hd.getMaHD(), PhienDangNhap.maNVAnToan(),
                    f.txtLienHe.getText(), f.txtSdt.getText(),
                    f.txtHienTrang.getText(), f.txtPhuKien.getText(), dsTra);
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

        f.lblLoiSerial.setText(" ");
        String loiSerial = f.layLoiSerial();
        if (loiSerial != null) {
            themLoi(f.lblLoiSerial, "Serial/IMEI", loiSerial, dsLoi);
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
        final List<TheThietBi> cards = new ArrayList<>();
        final JPanel pnlDanhSach = new JPanel();
        final JLabel lblLoiSerial = taoNhanLoi();
        final JLabel lblLoiLienHe = taoNhanLoi();
        final JLabel lblLoiSdt = taoNhanLoi();
        final JLabel lblLoiHienTrang = taoNhanLoi();
        final JLabel lblLoiPhuKien = taoNhanLoi();
        final JTextField txtLienHe;
        final JTextField txtSdt;
        final JTextField txtHienTrang = taoInput("");
        final JTextField txtPhuKien = taoInput("Đầy đủ phụ kiện, hộp");
        final JPanel pnlDuKien = taoKhoiTrang();
        final JLabel lblSoLuongChon = UiTheme.taoNhanTrai("Đã chọn: 0", 13, Font.BOLD, UiTheme.TEXT_PRIMARY);
        final JLabel lblTacDongKho = UiTheme.taoNhanTrai("Đổi mới: 0  |  Hoàn tiền: 0", 13, Font.BOLD, UiTheme.TEXT_PRIMARY);
        final JLabel lblTienHoanDuKien = UiTheme.taoNhanTrai("0 đ", 23, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
        final JLabel lblDiemHoanLaiDuKien = UiTheme.taoNhanTrai("Điểm hoàn dự kiến: 0 điểm", 12, Font.PLAIN, UiTheme.TEXT_MUTED);
        boolean dangCapNhat;
        boolean daChamSerial;

        FormLapPhieu(DoiTraBUS doiTraBUS, DoiTraDTO.HoaDonGoc hd, JButton btnGui) {
            this.doiTraBUS = doiTraBUS;
            this.hd = hd;
            this.btnGui = btnGui;
            laVangLai = KhachHang.SDT_KHACH_VANG_LAI.equals(hd.getSoDienThoai());
            txtLienHe = taoInput(hd.getTenKhachHang());
            txtSdt = taoInput(laVangLai ? "" : hd.getSoDienThoai());
            pnlDanhSach.setLayout(new BoxLayout(pnlDanhSach, BoxLayout.Y_AXIS));
            pnlDanhSach.setAlignmentX(Component.LEFT_ALIGNMENT);
            pnlDanhSach.setOpaque(false);
            pnlDuKien.setBackground(UiTheme.BRAND_EMERALD_SOFT);
            JPanel thongKe = new JPanel(new GridLayout(1, 2, 12, 0));
            thongKe.setOpaque(false);
            thongKe.setAlignmentX(Component.LEFT_ALIGNMENT);
            thongKe.add(lblSoLuongChon);
            thongKe.add(lblTacDongKho);
            pnlDuKien.add(thongKe);
            pnlDuKien.add(Box.createVerticalStrut(5));
            pnlDuKien.add(UiTheme.taoNhanTrai("TỔNG TIỀN HOÀN DỰ KIẾN", 11, Font.BOLD, UiTheme.TEXT_MUTED));
            pnlDuKien.add(lblTienHoanDuKien);
            pnlDuKien.add(lblDiemHoanLaiDuKien);
            napTatCaSerial();
            theoDoiTruong(txtLienHe, lblLoiLienHe, () -> loiDoDai(txtLienHe.getText(), 2, 100));
            theoDoiTruong(txtSdt, lblLoiSdt, () -> txtSdt.getText().trim().matches("0[0-9]{9}") ? null : "Phải gồm đúng 10 số, bắt đầu bằng 0.");
            theoDoiTruong(txtHienTrang, lblLoiHienTrang, () -> loiDoDai(txtHienTrang.getText(), 2, 500));
            theoDoiTruong(txtPhuKien, lblLoiPhuKien, () -> loiDoDai(txtPhuKien.getText(), 2, 255));
            hienLoi(lblLoiHienTrang, loiDoDai(txtHienTrang.getText(), 2, 500));
            if (laVangLai) hienLoi(lblLoiSdt, "Nhập số điện thoại liên hệ của khách.");
            capNhat();
        }

        private void theoDoiTruong(JTextField txt, JLabel lbl, java.util.function.Supplier<String> kiemTra) {
            Runnable thayDoi = () -> { hienLoi(lbl, kiemTra.get()); capNhat(); };
            theoDoiText(txt, thayDoi);
            txt.addFocusListener(new FocusAdapter() {
                @Override public void focusLost(FocusEvent e) { thayDoi.run(); }
            });
        }

        private void napTatCaSerial() {
            for (DoiTraDTO.DongHoaDon dong : hd.getDanhSachDong()) {
                Set<String> daYeuCau = new HashSet<>();
                for (String sn : dong.getDanhSachSerialDaYeuCau()) daYeuCau.add(SerialUtils.chuanHoa(sn));
                List<String> ds = dong.getDanhSachSerialGoc();
                if (ds.isEmpty()) themThe(dong, "—", "Hóa đơn chưa có Serial");
                for (String sn : ds) {
                    String tt = !dong.isSerialGocHopLe() ? "Serial hóa đơn không hợp lệ"
                            : !dong.isLichSuSerialHopLe() ? "Cần đối chiếu phiếu cũ"
                            : daYeuCau.contains(SerialUtils.chuanHoa(sn)) ? "Đã có phiếu đổi/trả"
                            : dong.getSoLuongConLai() <= 0 ? "Đã hết số lượng đổi/trả" : "Có thể chọn";
                    themThe(dong, sn, tt);
                }
            }
        }

        private void themThe(DoiTraDTO.DongHoaDon dong, String sn, String tt) {
            TheThietBi card = new TheThietBi(dong, sn, tt);
            cards.add(card);
            pnlDanhSach.add(card.pnl);
            pnlDanhSach.add(Box.createVerticalStrut(8));
        }

        private final class TheThietBi {
            final DoiTraDTO.DongHoaDon dong;
            final String serial;
            final boolean hopLe;
            final JPanel pnl = taoKhoiTrang();
            final JPanel chiTiet = new JPanel();
            final JCheckBox chk = new JCheckBox();
            final JComboBox<HinhThucXuLy> huong = new JComboBox<>(HinhThucXuLy.values());
            final JComboBox<TinhTrangKhiDoiTra> tinhTrang = new JComboBox<>(TinhTrangKhiDoiTra.values());
            final JTextArea lyDo = new JTextArea(2, 30);
            final JLabel loiHuong = taoNhanLoi(), loiTinhTrang = taoNhanLoi(), loiLyDo = taoNhanLoi(), loiNhom = taoNhanLoi();

            TheThietBi(DoiTraDTO.DongHoaDon dong, String serial, String trangThai) {
                this.dong = dong;
                this.serial = serial;
                hopLe = "Có thể chọn".equals(trangThai);
                JPanel hang = new JPanel(new BorderLayout(10, 0));
                hang.setOpaque(false);
                hang.setAlignmentX(Component.LEFT_ALIGNMENT);
                UiTheme.dinhDangCheckBox(chk);
                chk.setOpaque(false);
                chk.setEnabled(hopLe);
                chk.setToolTipText(trangThai);
                chk.getAccessibleContext().setAccessibleName("Chọn " + dong.getTenSP() + " " + serial);
                hang.add(chk, BorderLayout.WEST);
                JPanel ten = new JPanel();
                ten.setOpaque(false);
                ten.setLayout(new BoxLayout(ten, BoxLayout.Y_AXIS));
                ten.add(UiTheme.taoNhanTrai(dong.getTenSP(), 15, Font.BOLD, UiTheme.TEXT_PRIMARY));
                ten.add(UiTheme.taoNhanTrai(dong.getMaSP() + "  •  Serial: " + serial, 12, Font.PLAIN, UiTheme.TEXT_MUTED));
                ten.add(UiTheme.taoNhanTrai(trangThai, 12, Font.PLAIN, hopLe ? UiTheme.BRAND_EMERALD_DARK : UiTheme.DANGER_RED));
                hang.add(ten, BorderLayout.CENTER);
                hang.add(UiTheme.taoNhan(UiTheme.dinhDangTien(dong.getGiaThucTra()), 14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK), BorderLayout.EAST);
                pnl.add(hang);
                chiTiet.setOpaque(false);
                chiTiet.setLayout(new BoxLayout(chiTiet, BoxLayout.Y_AXIS));
                chiTiet.setAlignmentX(Component.LEFT_ALIGNMENT);
                chiTiet.add(Box.createVerticalStrut(10));
                chiTiet.add(UiTheme.taoDuongKe());
                chiTiet.add(Box.createVerticalStrut(10));
                UiTheme.dinhDangComboBox(huong);
                UiTheme.dinhDangComboBox(tinhTrang);
                huong.setSelectedIndex(-1);
                tinhTrang.setSelectedIndex(-1);
                JPanel cot = new JPanel(new GridLayout(1, 2, 12, 0));
                cot.setOpaque(false);
                cot.setAlignmentX(Component.LEFT_ALIGNMENT);
                cot.add(taoCotTruong("Hình thức xử lý *", huong, loiHuong));
                cot.add(taoCotTruong("Tình trạng sản phẩm *", tinhTrang, loiTinhTrang));
                gioiHanChieuCao(cot);
                chiTiet.add(cot);
                lyDo.setFont(UiTheme.font(13, Font.PLAIN));
                lyDo.setLineWrap(true);
                lyDo.setWrapStyleWord(true);
                lyDo.setBorder(new EmptyBorder(6, 8, 6, 8));
                JScrollPane lyDoScroll = new JScrollPane(lyDo);
                lyDoScroll.setPreferredSize(new Dimension(200, 62));
                chiTiet.add(taoCotTruong("Lý do đổi/trả (10–500 ký tự) *", lyDoScroll, loiLyDo));
                chiTiet.add(loiNhom);
                pnl.add(chiTiet);
                chk.addActionListener(e -> { daChamSerial = true; capNhatHienThi(); capNhat(); });
                huong.addActionListener(e -> capNhat());
                tinhTrang.addActionListener(e -> capNhat());
                theoDoiText(lyDo, () -> capNhat());
                capNhatHienThi();
            }
            boolean selected() { return chk.isSelected(); }
            void capNhatHienThi() {
                chiTiet.setVisible(selected());
                pnl.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(selected() ? UiTheme.BRAND_EMERALD_DARK : UiTheme.BORDER), new EmptyBorder(12, 14, 12, 14)));
                gioiHanChieuCao(pnl);
                pnl.revalidate();
                pnl.repaint();
            }
            boolean cungXuLy(TheThietBi khac) {
                return huong.getSelectedItem() == khac.huong.getSelectedItem()
                        && tinhTrang.getSelectedItem() == khac.tinhTrang.getSelectedItem()
                        && lyDo.getText().trim().equals(khac.lyDo.getText().trim());
            }
        }

        private void chonTatCa(boolean chon) {
            dangCapNhat = true;
            try {
                for (TheThietBi c : cards) {
                    c.chk.setSelected(chon && c.hopLe);
                    c.capNhatHienThi();
                }
            } finally { dangCapNhat = false; }
            daChamSerial = true;
            capNhat();
        }

        List<DoiTraDTO.DongYeuCau> layDanhSachYeuCau() {
            Map<Integer, List<String>> serials = new LinkedHashMap<>();
            Map<Integer, TheThietBi> dau = new LinkedHashMap<>();
            for (TheThietBi c : cards) if (c.selected()) {
                int id = c.dong.getIdChiTietHD();
                dau.putIfAbsent(id, c);
                serials.computeIfAbsent(id, k -> new ArrayList<>()).add(c.serial);
            }
            List<DoiTraDTO.DongYeuCau> ds = new ArrayList<>();
            serials.forEach((id, sn) -> {
                TheThietBi c = dau.get(id);
                ds.add(new DoiTraDTO.DongYeuCau(id, sn, (HinhThucXuLy)c.huong.getSelectedItem(),
                        (TinhTrangKhiDoiTra)c.tinhTrang.getSelectedItem(), c.lyDo.getText().trim()));
            });
            return ds;
        }

        String layLoiSerial() {
            String loiDau = null;
            Map<Integer, TheThietBi> dau = new LinkedHashMap<>();
            Set<String> serialTrongPhieu = new HashSet<>();
            int sl = 0;
            for (TheThietBi c : cards) {
                String h = null, t = null, l = null, n = null;
                if (c.selected()) {
                    sl++;
                    h = c.huong.getSelectedItem() == null ? "Vui lòng chọn hướng xử lý." : null;
                    t = c.tinhTrang.getSelectedItem() == null ? "Vui lòng chọn tình trạng." : null;
                    l = loiDoDai(c.lyDo.getText(), 10, 500);
                    TheThietBi cu = dau.putIfAbsent(c.dong.getIdChiTietHD(), c);
                    if (cu != null && !c.cungXuLy(cu)) n = "Cùng dòng hóa đơn, khác cách xử lý: lập phiếu riêng.";
                    if (!c.hopLe) n = "Thiết bị không đủ điều kiện đổi/trả.";
                    if (!serialTrongPhieu.add(SerialUtils.chuanHoa(c.serial))) n = "Serial bị trùng trong phiếu.";
                }
                hienLoi(c.loiHuong, h); hienLoi(c.loiTinhTrang, t); hienLoi(c.loiLyDo, l); hienLoi(c.loiNhom, n);
                if (loiDau == null) loiDau = h != null ? h : t != null ? t : l != null ? l : n;
            }
            if (sl == 0) return "Vui lòng chọn ít nhất một thiết bị cần đổi/trả.";
            for (DoiTraDTO.DongYeuCau yc : layDanhSachYeuCau()) {
                TheThietBi c = dau.get(yc.getIdChiTietHD());
                DoiTraDTO.DongHoaDon d = c.dong;
                String loi = SerialUtils.loiKiemTraDoiTra(d.getSerialIMEI(), d.getSoLuong(), yc.getDanhSachSerial(), d.getDanhSachSerialDaYeuCau(), !d.isLichSuSerialHopLe());
                if (loi == null && yc.getSoLuong() > d.getSoLuongConLai()) loi = "Vượt số lượng còn lại.";
                if (loi != null) { hienLoi(c.loiNhom, loi); if (loiDau == null) loiDau = loi; }
            }
            return loiDau;
        }

        private void capNhat() {
            if (dangCapNhat) return;
            String loi = layLoiSerial();
            int doi = 0, tra = 0, sl = 0;
            BigDecimal hoan = BigDecimal.ZERO;
            double giaTriTraGoc = 0, tongHangHD = 0;
            for (DoiTraDTO.DongHoaDon d : hd.getDanhSachDong()) tongHangHD += d.getDonGiaGoc().doubleValue() * d.getSoLuong();
            for (TheThietBi c : cards) if (c.selected()) {
                sl++;
                if (c.huong.getSelectedItem() == HinhThucXuLy.DOI_SAN_PHAM) doi++;
                if (c.huong.getSelectedItem() == HinhThucXuLy.HOAN_TIEN) {
                    tra++;
                    hoan = hoan.add(DoiTraBUS.tinhTienHoanDuKien(HinhThucXuLy.HOAN_TIEN, c.dong.getGiaThucTra(), 1));
                    giaTriTraGoc += c.dong.getDonGiaGoc().doubleValue();
                }
            }
            lblSoLuongChon.setText("Đã chọn: " + sl + " thiết bị");
            lblTacDongKho.setText("Đổi mới: " + doi + "  |  Hoàn tiền: " + tra);
            lblTienHoanDuKien.setText(UiTheme.dinhDangTien(hoan));
            int diem = DoiTraBUS.tinhDiemHoanLaiDuKien(HinhThucXuLy.HOAN_TIEN, hd.getDiemSuDung(), giaTriTraGoc, tongHangHD, laVangLai);
            lblDiemHoanLaiDuKien.setText("Điểm hoàn dự kiến: " + diem + " điểm" + (loi != null && sl > 0 ? "  •  Chưa đủ thông tin hợp lệ" : ""));
            hienLoi(lblLoiSerial, daChamSerial && sl == 0 ? loi : null);
            btnGui.setEnabled(loi == null && loiDoDai(txtLienHe.getText(), 2, 100) == null
                    && txtSdt.getText().trim().matches("0[0-9]{9}")
                    && loiDoDai(txtHienTrang.getText(), 2, 500) == null && loiDoDai(txtPhuKien.getText(), 2, 255) == null);
            pnlDanhSach.revalidate();
        }

        private static String loiDoDai(String giaTri, int min, int max) {
            int n = giaTri == null ? 0 : giaTri.trim().length();
            return n < min || n > max ? "Vui lòng nhập từ " + min + " đến " + max + " ký tự." : null;
        }
        void focusTruongLoiDauTien() {
            for (TheThietBi c : cards) if (c.selected()) {
                if (!c.loiHuong.getText().trim().isEmpty()) { c.huong.requestFocusInWindow(); return; }
                if (!c.loiTinhTrang.getText().trim().isEmpty()) { c.tinhTrang.requestFocusInWindow(); return; }
                if (!c.loiLyDo.getText().trim().isEmpty()) { c.lyDo.requestFocusInWindow(); return; }
                if (!c.loiNhom.getText().trim().isEmpty()) { c.chk.requestFocusInWindow(); return; }
            }
            if (!lblLoiLienHe.getText().trim().isEmpty()) txtLienHe.requestFocusInWindow();
            else if (!lblLoiSdt.getText().trim().isEmpty()) txtSdt.requestFocusInWindow();
            else if (!lblLoiHienTrang.getText().trim().isEmpty()) txtHienTrang.requestFocusInWindow();
            else if (!lblLoiPhuKien.getText().trim().isEmpty()) txtPhuKien.requestFocusInWindow();
        }
    }

    private static void hienLoi(JLabel lbl, String loi) { lbl.setText(loi == null ? " " : "! " + loi); }
    private static void theoDoiText(JTextComponent txt, Runnable thayDoi) {
        txt.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { thayDoi.run(); }
            @Override public void removeUpdate(DocumentEvent e) { thayDoi.run(); }
            @Override public void changedUpdate(DocumentEvent e) { thayDoi.run(); }
        });
    }

    /** Buoc 3: Quan ly doi chieu hoa don goc & Phe duyet / Tu choi phieu doi/tra. */
    public static void moChiTietPhieu(Component parent, DoiTraBUS doiTraBUS, DoiTraDTO.Phieu p,
                                      boolean laQuanLy, String tenTrangThai, Runnable khiThanhCong) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(owner, "Chi tiết phiếu đổi/trả " + p.getMaPhieu(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(760, 540);
        dlg.setLocationRelativeTo(parent);

        JPanel pnl = new JPanel(new BorderLayout(0, 14));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel pnlThongTin = UiTheme.taoBoxDoc();
        pnlThongTin.add(UiTheme.taoNhan("Phiếu " + p.getMaPhieu() + " (" + tenTrangThai + ")",
                17, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(Box.createVerticalStrut(10));
        pnlThongTin.add(UiTheme.taoNhan("Hóa đơn gốc: " + p.getMaHD(), 13, Font.BOLD, UiTheme.ACCENT_BLUE));
        pnlThongTin.add(UiTheme.taoNhanTrai("Sản phẩm và Serial đổi/trả:", 13, Font.BOLD, UiTheme.TEXT_PRIMARY));
        JTextArea txtChiTiet = new JTextArea(p.getTomTatSanPham().isEmpty() ? "—" : p.getTomTatSanPham().replace("; ", "\n"));
        txtChiTiet.setEditable(false);
        txtChiTiet.setLineWrap(true);
        txtChiTiet.setWrapStyleWord(true);
        txtChiTiet.setFont(UiTheme.font(13, Font.PLAIN));
        txtChiTiet.setBackground(UiTheme.BG_ROW_ALT);
        txtChiTiet.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane scrChiTiet = new JScrollPane(txtChiTiet);
        scrChiTiet.setAlignmentX(Component.LEFT_ALIGNMENT);
        scrChiTiet.setPreferredSize(new Dimension(520, 125));
        scrChiTiet.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));
        pnlThongTin.add(scrChiTiet);
        pnlThongTin.add(UiTheme.taoNhan("Người lập phiếu: " + p.getTenNguoiLap(), 13, Font.PLAIN, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(UiTheme.taoNhan("Người duyệt: " + (p.getTenNguoiDuyet().isEmpty() ? "Chưa duyệt" : p.getTenNguoiDuyet()),
                13, Font.PLAIN, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(UiTheme.taoNhan("Liên hệ: " + p.getTenLienHe() + " - " + p.getSdtLienHe(), 13, Font.PLAIN, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(UiTheme.taoNhan(
                "Hướng xử lý: " + p.getMoTaHuongXuLy()
                + " | Tình trạng: " + p.getMoTaTinhTrang(),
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
                "Tiền hoàn theo yêu cầu (DT-05): " + UiTheme.dinhDangTien(p.getTongTienHoan()),
                13, Font.BOLD, UiTheme.DANGER_RED));
        int diemHoan = p.getDiemHoanLaiDuKien();
        String moTaDiem = diemHoan > 0
                ? "+" + diemHoan + " điểm (ước tính theo tỷ lệ, giới hạn theo điểm còn lại)"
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
            JButton btnPheDuyet = UiTheme.taoNutXanhLa("Xét duyệt từng thiết bị");
            btnTuChoi.addActionListener(e -> xuLyDuyet(dlg, doiTraBUS, p.getMaPhieu(), false, khiThanhCong));
            btnPheDuyet.addActionListener(e -> moXetDuyetTungThietBi(dlg, doiTraBUS, p.getMaPhieu(), khiThanhCong));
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

    /** Quản lý quyết định riêng từng thiết bị, không thay đổi yêu cầu của nhân viên. */
    private static void moXetDuyetTungThietBi(JDialog cha, DoiTraBUS bus, String maPhieu, Runnable khiThanhCong) {
        try {
            PhieuDoiTra phieu = bus.layPhieuXetDuyet(maPhieu, PhienDangNhap.maNVAnToan());
            List<ChiTietPhieuDoiTra> cacDong = new ArrayList<>();
            List<String> serials = new ArrayList<>();
            Set<String> daGap = new HashSet<>();
            DefaultTableModel model = new DefaultTableModel(new String[]{"Sản phẩm", "Serial/IMEI", "Yêu cầu", "Tình trạng", "Lý do", "Tiền hoàn", "Xét duyệt"}, 0) {
                @Override public boolean isCellEditable(int row, int col) { return col == 6; }
                @Override public Class<?> getColumnClass(int col) { return col == 6 ? TrangThaiDuyet.class : String.class; }
            };
            for (ChiTietPhieuDoiTra ct : phieu.getDanhSachChiTiet()) {
                List<String> ds = SerialUtils.tachDanhSach(ct.getSerialIMEI());
                if (ds.size() != ct.getSoLuong()) throw new IllegalArgumentException("Phiếu cũ thiếu Serial. Hãy đối chiếu trước khi xét duyệt hoặc từ chối toàn phiếu.");
                for (String sn : ds) {
                    if (!daGap.add(SerialUtils.chuanHoa(sn))) throw new IllegalArgumentException("Phiếu có Serial trùng: " + sn);
                    serials.add(sn); cacDong.add(ct);
                    BigDecimal tien = ct.getHinhThucXuLy() == HinhThucXuLy.HOAN_TIEN
                            ? BigDecimal.valueOf(ct.getDonGia()) : BigDecimal.ZERO;
                    model.addRow(new Object[]{ct.getSanPham().getTenSP(), sn, ct.getHinhThucXuLy().getTenHienThi(),
                            ct.getTinhTrangKhiDoiTra().getTenHienThi(), ct.getLyDo(), UiTheme.dinhDangTien(tien), TrangThaiDuyet.CHO_DUYET});
                }
            }
            if (serials.isEmpty()) throw new IllegalArgumentException("Phiếu không có thiết bị.");
            JDialog dlg = new JDialog(cha, "Xét duyệt từng thiết bị - " + maPhieu, true);
            dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dlg.setSize(1180, 540);
            JPanel root = new JPanel(new BorderLayout(0, 12));
            root.setBackground(UiTheme.BG_SURFACE);
            root.setBorder(new EmptyBorder(16, 16, 16, 16));
            JPanel top = UiTheme.taoBoxDoc();
            top.add(UiTheme.taoNhanTrai("Xét duyệt theo Serial/IMEI - " + maPhieu, 17, Font.BOLD, UiTheme.TEXT_PRIMARY));
            top.add(UiTheme.taoNhanTrai("Chọn Đã duyệt, Từ chối hoặc giữ Chờ duyệt cho từng thiết bị.", 13, Font.PLAIN, UiTheme.TEXT_MUTED));
            top.add(UiTheme.taoNhanTrai("Hệ thống tự tách phiếu nếu kết quả khác nhau; chỉ thiết bị được duyệt mới cập nhật kho/điểm.", 13, Font.PLAIN, UiTheme.TEXT_MUTED));
            root.add(top, BorderLayout.NORTH);
            JTable table = new JTable(model);
            UiTheme.dinhDangBang(table);
            table.setAutoCreateRowSorter(false);
            table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
            table.getColumnModel().getColumn(0).setPreferredWidth(210);
            table.getColumnModel().getColumn(1).setPreferredWidth(145);
            table.getColumnModel().getColumn(2).setPreferredWidth(130);
            table.getColumnModel().getColumn(3).setPreferredWidth(125);
            table.getColumnModel().getColumn(4).setPreferredWidth(250);
            table.getColumnModel().getColumn(5).setPreferredWidth(105);
            table.getColumnModel().getColumn(6).setPreferredWidth(125);
            // Hiển thị đầy đủ lý do dài khi rê chuột, không cần sửa nội dung tiếp nhận.
            table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
                @Override public java.awt.Component getTableCellRendererComponent(JTable tbl, Object value,
                        boolean selected, boolean focus, int row, int col) {
                    java.awt.Component comp = tbl.getDefaultRenderer(Object.class)
                            .getTableCellRendererComponent(tbl, value, selected, focus, row, col);
                    // Dùng renderer riêng để tooltip không ảnh hưởng các cột khác.
                    super.getTableCellRendererComponent(tbl, value, selected, focus, row, col);
                    setBackground(comp.getBackground()); setForeground(comp.getForeground());
                    setBorder(new EmptyBorder(0, 10, 0, 10));
                    String lyDo = value == null ? "" : value.toString();
                    setToolTipText(lyDo.isBlank() ? null : lyDo);
                    return this;
                }
            });
            JComboBox<TrangThaiDuyet> cb = new JComboBox<>(new TrangThaiDuyet[]{TrangThaiDuyet.CHO_DUYET, TrangThaiDuyet.DA_DUYET, TrangThaiDuyet.TU_CHOI});
            table.getColumnModel().getColumn(6).setCellEditor(new javax.swing.DefaultCellEditor(cb));
            root.add(UiTheme.bocScrollPane(table), BorderLayout.CENTER);
            JPanel bottom = new JPanel(new BorderLayout(0, 8)); bottom.setOpaque(false);
            JLabel tong = UiTheme.taoNhanTrai("", 13, Font.BOLD, UiTheme.TEXT_PRIMARY);
            Runnable capNhat = () -> {
                int duyet = 0, tuChoi = 0; BigDecimal tien = BigDecimal.ZERO;
                for (int i = 0; i < model.getRowCount(); i++) {
                    TrangThaiDuyet tt = (TrangThaiDuyet) model.getValueAt(i, 6);
                    if (tt == TrangThaiDuyet.DA_DUYET) {
                        duyet++;
                        if (cacDong.get(i).getHinhThucXuLy() == HinhThucXuLy.HOAN_TIEN)
                            tien = tien.add(BigDecimal.valueOf(cacDong.get(i).getDonGia()));
                    } else if (tt == TrangThaiDuyet.TU_CHOI) tuChoi++;
                }
                tong.setText("Duyệt: " + duyet + " | Từ chối: " + tuChoi + " | Chờ: " + (serials.size()-duyet-tuChoi)
                        + " | Tiền hoàn được duyệt: " + UiTheme.dinhDangTien(tien));
            };
            model.addTableModelListener(e -> capNhat.run()); capNhat.run();
            bottom.add(tong, BorderLayout.NORTH);
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT)); buttons.setOpaque(false);
            JButton all = UiTheme.taoNutPhu("Duyệt tất cả");
            JButton reject = UiTheme.taoNutPhu("Từ chối tất cả");
            JButton reset = UiTheme.taoNutPhu("Đặt lại chờ duyệt");
            JButton ok = UiTheme.taoNutXanhLa("Xác nhận xét duyệt");
            JButton close = UiTheme.taoNutPhu("Hủy");
            java.util.function.Consumer<TrangThaiDuyet> chonHet = tt -> {
                if (table.isEditing()) table.getCellEditor().cancelCellEditing();
                for (int i = 0; i < model.getRowCount(); i++) model.setValueAt(tt, i, 6);
            };
            all.addActionListener(e -> chonHet.accept(TrangThaiDuyet.DA_DUYET));
            reject.addActionListener(e -> chonHet.accept(TrangThaiDuyet.TU_CHOI));
            reset.addActionListener(e -> chonHet.accept(TrangThaiDuyet.CHO_DUYET));
            close.addActionListener(e -> dlg.dispose());
            ok.addActionListener(e -> {
                if (table.isEditing() && !table.getCellEditor().stopCellEditing()) return;
                Map<String, TrangThaiDuyet> luaChon = new LinkedHashMap<>();
                for (int i = 0; i < serials.size(); i++) luaChon.put(serials.get(i), (TrangThaiDuyet) model.getValueAt(i, 6));
                if (luaChon.values().stream().allMatch(tt -> tt == TrangThaiDuyet.CHO_DUYET)) {
                    UiTheme.hienThiCanhBao(dlg, "Hãy duyệt hoặc từ chối ít nhất một thiết bị."); return;
                }
                if (JOptionPane.showConfirmDialog(dlg, tong.getText() + "\nXác nhận kết quả? Các thiết bị còn chờ sẽ được giữ trong phiếu chờ duyệt.",
                        "Xác nhận xét duyệt", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                try {
                    DoiTraDTO.KetQuaDuyet ketQua = bus.xetDuyetTungThietBi(maPhieu, PhienDangNhap.maNVAnToan(), luaChon);
                    StringBuilder msg = new StringBuilder("Xét duyệt thành công!");
                    for (TrangThaiDuyet tt : TrangThaiDuyet.values()) {
                        String ma = ketQua.maPhieuTheoTrangThai().get(tt);
                        if (ma != null) msg.append("\n").append(tt.getTenHienThi()).append(": ").append(ma);
                    }
                    msg.append("\nĐiểm thực tế vừa hoàn: ").append(ketQua.diemDaHoan());
                    UiTheme.hienThiThongBao(dlg, msg.toString());
                    dlg.dispose(); cha.dispose();
                    if (khiThanhCong != null) khiThanhCong.run();
                } catch (Exception ex) { UiTheme.hienThiLoi(dlg, ex); }
            });
            buttons.add(all); buttons.add(reject); buttons.add(reset); buttons.add(close); buttons.add(ok);
            bottom.add(buttons, BorderLayout.SOUTH); root.add(bottom, BorderLayout.SOUTH);
            dlg.setContentPane(root); dlg.setLocationRelativeTo(cha); dlg.setVisible(true);
        } catch (Exception ex) { UiTheme.hienThiLoi(cha, ex); }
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
