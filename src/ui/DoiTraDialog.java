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
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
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
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import net.sf.jasperreports.engine.JasperPrint;
import report.InBaoCaoJasper;
import ui.theme.UiTheme;
import util.PhienDangNhap;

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
            JDialog dlg = new JDialog(owner, "Bước 1 / 3 — Chọn hóa đơn gốc (trong hạn 7 ngày)",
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
        JPanel pnlDau = UiTheme.taoBoxDoc();
        pnlDau.add(taoBannerBuoc("BƯỚC 1 / 3 · CHỌN HÓA ĐƠN GỐC HỢP LỆ (DT-01: TỐI ĐA 7 NGÀY KỂ TỪ NGÀY MUA)"));
        pnlDau.add(Box.createVerticalStrut(10));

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
        pnlDau.add(pnlLoc);
        return pnlDau;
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
        JButton btnChon = UiTheme.taoNutChinh("Tiếp tục Bước 2: Kiểm tra & Lập phiếu →");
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
        JDialog dlg = new JDialog(owner, "Bước 2 / 3 — Kiểm tra hàng & Lập phiếu (" + hd.getMaHD() + ")",
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(680, 680);
        dlg.setLocationRelativeTo(parent);

        JButton btnGui = UiTheme.taoNutChinh("Gửi Quản lý duyệt (Bước 3)");
        FormLapPhieu f = new FormLapPhieu(doiTraBUS, hd, btnGui);
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(16, 22, 16, 22));

        pnl.add(taoBannerBuoc("BƯỚC 2 / 3 · KIỂM TRA SERIAL/IMEI, TÌNH TRẠNG HÀNG & DỰ TÍNH HOÀN TIỀN"));
        pnl.add(Box.createVerticalStrut(8));
        pnl.add(UiTheme.taoNhanTrai(
                "Hóa đơn: " + hd.getMaHD() + " | Khách: " + hd.getTenKhachHang()
                + " | SĐT: " + hd.getSoDienThoai() + " | Ngày mua: " + hd.getNgayMua().format(NGAY_FMT),
                12, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnl.add(Box.createVerticalStrut(10));

        themTruong(pnl, "Sản phẩm trong hóa đơn *", f.cmbSanPham, f.lblLoiSanPham);
        pnl.add(f.lblThongTinDong);
        pnl.add(Box.createVerticalStrut(8));
        themTruong(pnl, "Số lượng đổi/trả *", f.spnSoLuong, f.lblLoiSoLuong);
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
        // Kiểm tra tất cả trường cùng một lần, không dừng ở lỗi đầu tiên.
        List<String> dsLoi = kiemTraFormLapPhieu(f);
        if (!dsLoi.isEmpty()) {
            JOptionPane.showMessageDialog(
                    dlg,
                    "Phiếu chưa thể gửi. Vui lòng sửa tất cả lỗi sau:\n\n"
                    + String.join("\n", dsLoi),
                    "Thông tin phiếu chưa hợp lệ",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        try {
            int idx = f.cmbSanPham.getSelectedIndex();
            DoiTraDTO.DongHoaDon dongGoc = hd.getDanhSachDong().get(idx);
            if (dongGoc.getSoLuongConLai() <= 0) {
                throw new IllegalArgumentException("Sản phẩm này đã dùng hết số lượng có thể đổi/trả (DT-02).");
            }
            int sl = (Integer) f.spnSoLuong.getValue();
            if (sl <= 0) {
                throw new IllegalArgumentException("Số lượng đổi/trả phải lớn hơn 0.");
            }
            HinhThucXuLy huong = (HinhThucXuLy) f.cmbHuongXuLy.getSelectedItem();
            TinhTrangKhiDoiTra tinhTrang = (TinhTrangKhiDoiTra) f.cmbTinhTrang.getSelectedItem();

            List<DoiTraDTO.DongYeuCau> dsTra = List.of(new DoiTraDTO.DongYeuCau(dongGoc.getIdChiTietHD(), sl));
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

    /** Kiểm tra đồng thời toàn bộ trường bắt buộc ở Bước 2. */
    private static List<String> kiemTraFormLapPhieu(FormLapPhieu f) {
        List<String> dsLoi = new ArrayList<>();

        // Xóa thông báo lỗi của lần kiểm tra trước.
        JLabel[] cacNhanLoi = {
            f.lblLoiSanPham, f.lblLoiSoLuong, f.lblLoiHuongXuLy,
            f.lblLoiTinhTrang, f.lblLoiLienHe, f.lblLoiSdt,
            f.lblLoiLyDo, f.lblLoiHienTrang, f.lblLoiPhuKien
        };
        for (JLabel lbl : cacNhanLoi) {
            lbl.setText(" ");
        }

        // 1. Sản phẩm trong hóa đơn.
        int idx = f.cmbSanPham.getSelectedIndex();
        boolean coSanPhamHopLe = idx >= 0 && idx < f.hd.getDanhSachDong().size();
        if (!coSanPhamHopLe) {
            themLoi(f.lblLoiSanPham, "Sản phẩm",
                    "Vui lòng chọn sản phẩm cần đổi/trả.", dsLoi);
        }

        // 2. Số lượng đổi/trả.
        if (coSanPhamHopLe) {
            int conLai = f.hd.getDanhSachDong().get(idx).getSoLuongConLai();
            int soLuong = ((Number) f.spnSoLuong.getValue()).intValue();
            if (conLai <= 0) {
                themLoi(f.lblLoiSoLuong, "Số lượng",
                        "Sản phẩm đã hết số lượng có thể đổi/trả.", dsLoi);
            } else if (soLuong <= 0 || soLuong > conLai) {
                themLoi(f.lblLoiSoLuong, "Số lượng",
                        "Số lượng phải từ 1 đến " + conLai + ".", dsLoi);
            }
        }

        // 3. Hướng xử lý.
        HinhThucXuLy huong = (HinhThucXuLy) f.cmbHuongXuLy.getSelectedItem();
        if (huong != HinhThucXuLy.HOAN_TIEN && huong != HinhThucXuLy.DOI_SAN_PHAM) {
            themLoi(f.lblLoiHuongXuLy, "Hướng xử lý",
                    "Vui lòng chọn Hoàn tiền hoặc Đổi sản phẩm tương đương.", dsLoi);
        }

        // 4. Tình trạng sản phẩm.
        if (f.cmbTinhTrang.getSelectedItem() == null) {
            themLoi(f.lblLoiTinhTrang, "Tình trạng sản phẩm",
                    "Vui lòng chọn tình trạng sản phẩm khi nhận lại.", dsLoi);
        }

        // 5. Người liên hệ: BUS hiện quy định 2–100 ký tự.
        kiemTraDoDaiTruong(f.txtLienHe.getText(), 2, 100,
                f.lblLoiLienHe, "Người liên hệ", dsLoi);

        // 6. Số điện thoại: đúng 10 chữ số, bắt đầu bằng 0.
        String sdt = f.txtSdt.getText() == null ? "" : f.txtSdt.getText().trim();
        if (!sdt.matches("0[0-9]{9}")) {
            themLoi(f.lblLoiSdt, "Số điện thoại",
                    "Phải gồm đúng 10 chữ số và bắt đầu bằng số 0.", dsLoi);
        }

        // 7. Lý do đổi/trả: BUS hiện quy định 10–500 ký tự.
        kiemTraDoDaiTruong(f.txtLyDo.getText(), 10, 500,
                f.lblLoiLyDo, "Lý do đổi/trả", dsLoi);

        // 8. Hiện trạng sản phẩm: BUS hiện quy định 2–500 ký tự.
        kiemTraDoDaiTruong(f.txtHienTrang.getText(), 2, 500,
                f.lblLoiHienTrang, "Hiện trạng sản phẩm", dsLoi);

        // 9. Phụ kiện đi kèm: BUS hiện quy định 2–255 ký tự.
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
        lblLoi.setText("⚠ " + noiDung);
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

        // Nhãn báo lỗi đặt ngay dưới từng trường bắt buộc.
        final JLabel lblLoiSanPham = taoNhanLoi();
        final JLabel lblLoiSoLuong = taoNhanLoi();
        final JLabel lblLoiHuongXuLy = taoNhanLoi();
        final JLabel lblLoiTinhTrang = taoNhanLoi();
        final JLabel lblLoiLienHe = taoNhanLoi();
        final JLabel lblLoiSdt = taoNhanLoi();
        final JLabel lblLoiLyDo = taoNhanLoi();
        final JLabel lblLoiHienTrang = taoNhanLoi();
        final JLabel lblLoiPhuKien = taoNhanLoi();

        final JSpinner spnSoLuong = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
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
            UiTheme.dinhDangSpinner(spnSoLuong);
            UiTheme.dinhDangComboBox(cmbHuongXuLy);
            UiTheme.dinhDangComboBox(cmbTinhTrang);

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

            cmbSanPham.addActionListener(e -> {
                capNhatGioiHanSoLuong();
                capNhatXemTruoc();
            });
            spnSoLuong.addChangeListener(e -> capNhatXemTruoc());
            cmbHuongXuLy.addActionListener(e -> capNhatXemTruoc());
            cmbTinhTrang.addActionListener(e -> capNhatXemTruoc());
            capNhatGioiHanSoLuong();
            capNhatXemTruoc();
        }

        private void capNhatGioiHanSoLuong() {
            int idx = cmbSanPham.getSelectedIndex();
            if (idx >= 0 && idx < hd.getDanhSachDong().size()) {
                int conLai = hd.getDanhSachDong().get(idx).getSoLuongConLai();
                if (conLai <= 0) {
                    spnSoLuong.setModel(new SpinnerNumberModel(0, 0, 0, 1));
                    spnSoLuong.setEnabled(false);
                    btnGui.setEnabled(false);
                    btnGui.setToolTipText("Sản phẩm này đã dùng hết số lượng có thể đổi/trả (DT-02).");
                } else {
                    spnSoLuong.setModel(new SpinnerNumberModel(1, 1, conLai, 1));
                    spnSoLuong.setEnabled(true);
                    btnGui.setEnabled(true);
                    btnGui.setToolTipText(null);
                }
            }
        }

        private void capNhatXemTruoc() {
            int idx = cmbSanPham.getSelectedIndex();
            if (idx < 0 || idx >= hd.getDanhSachDong().size()) {
                return;
            }
            DoiTraDTO.DongHoaDon dong = hd.getDanhSachDong().get(idx);
            String serialText = dong.getSerialIMEI().isEmpty() ? "(Không ghi nhận Serial)" : dong.getSerialIMEI();
            lblThongTinDong.setText("Serial/IMEI gốc: " + serialText
                    + "  |  Đã mua: " + dong.getSoLuong()
                    + "  |  Đã yêu cầu: " + dong.getSoLuongDaYeuCau()
                    + "  |  Còn trả: " + dong.getSoLuongConLai());
            lblThongTinDong.setForeground(dong.getSoLuongConLai() > 0 ? UiTheme.ACCENT_BLUE : UiTheme.DANGER_RED);

            int sl = (Integer) spnSoLuong.getValue();
            if (dong.getSoLuongConLai() <= 0 || sl <= 0) {
                lblTienHoanDuKien.setText("Sản phẩm này đã hết lượt đổi/trả (Còn trả: 0/" + dong.getSoLuong() + ").");
                lblTienHoanDuKien.setForeground(UiTheme.DANGER_RED);
                lblDiemHoanLaiDuKien.setText("Điểm hoàn lại dự kiến (TD-06): 0 điểm");
                lblDiemHoanLaiDuKien.setForeground(UiTheme.WARN_AMBER_TEXT);
                lblTacDongKho.setText("Vui lòng chọn sản phẩm khác hoặc quay lại chọn hóa đơn khác.");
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
    }

    /** Buoc 3: Quan ly doi chieu hoa don goc & Phe duyet / Tu choi phieu doi/tra. */
    public static void moChiTietPhieu(Component parent, DoiTraBUS doiTraBUS, DoiTraDTO.Phieu p,
                                      boolean laQuanLy, String tenTrangThai, Runnable khiThanhCong) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(owner, "Bước 3 / 3 — Chi tiết & Phê duyệt phiếu " + p.getMaPhieu(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(600, 500);
        dlg.setLocationRelativeTo(parent);

        JPanel pnl = new JPanel(new BorderLayout(0, 14));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(18, 22, 18, 22));

        pnl.add(taoBannerBuoc("BƯỚC 3 / 3 · ĐỐI CHIẾU THÔNG TIN & XÉT DUYỆT PHIẾU ĐỔI / TRẢ"), BorderLayout.NORTH);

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

    private static JPanel taoBannerBuoc(String tieuDe) {
        UiTheme.RoundedPanel banner = new UiTheme.RoundedPanel(UiTheme.DATE_BADGE_BG, UiTheme.DATE_BADGE_BORDER, 8);
        banner.setLayout(new BorderLayout());
        banner.setBorder(new EmptyBorder(8, 12, 8, 12));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        banner.add(UiTheme.taoNhan(tieuDe, 12, Font.BOLD, UiTheme.DATE_BADGE_FG), BorderLayout.CENTER);
        return banner;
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
