package ui;

import bus.KhachHangBUS;
import dto.KhachHangThongKeDTO;
import entity.KhachHang;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;
import util.HoTroPhimTat;

/**
 * Man hinh Quan ly Khach hang va Diem tich luy (UC004, UC005 - Studio Light Mode).
 * Chi goi KhachHangBUS va dung KhachHangThongKeDTO + entity.KhachHang.
 */
public class KhachHangPanel extends JPanel implements HoTroPhimTat {

    private final KhachHangBUS khachHangBUS;
    private final List<KhachHangThongKeDTO> dsTatCa = new ArrayList<>();
    private final List<KhachHangThongKeDTO> dsDangHienThi = new ArrayList<>();

    private final JTextField txtTimKiem = new JTextField();
    private final UiTheme.BoLocNgay boLocNgay = new UiTheme.BoLocNgay();
    private final JComboBox<String> cmbSapXep = new JComboBox<>(new String[]{
        "Mặc định (Tên A → Z)",
        "Thời gian mua: Mới nhất",
        "Thời gian mua: Cũ nhất",
        "Chi tiêu: Cao → thấp",
        "Chi tiêu: Thấp → cao"
    });
    private final JLabel lblTongKhach = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.TEXT_PRIMARY);
    private final JLabel lblKhachCoDiem = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.BRAND_EMERALD);
    private final JLabel lblTongChiTieu = UiTheme.taoNhan("0 đ", 22, Font.BOLD, UiTheme.ACCENT_BLUE);

    private final DefaultTableModel mdlKhachHang = UiTheme.taoModelBang(
            "Mã KH", "Họ tên", "Số điện thoại", "Địa chỉ", "Điểm tích lũy", "Số HĐ", "Tổng chi tiêu", "Mua gần nhất");
    private final JTable tblKhachHang = new JTable(mdlKhachHang);

    public KhachHangPanel() {
        this.khachHangBUS = new KhachHangBUS();
        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.BG_APP);
        setBorder(new EmptyBorder(22, 26, 22, 26));
        taoGiaoDien();
        lamMoiTuCSDL();
    }

    @Override
    public void phimThemMoi() {
        moHopThoaiKhach(null);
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

    private void taoGiaoDien() {
        add(taoPhanDauTrang(), BorderLayout.NORTH);
        add(taoKhungBang(), BorderLayout.CENTER);
    }

    private JPanel taoPhanDauTrang() {
        JPanel pnlDau = new JPanel(new BorderLayout(0, 14));
        pnlDau.setOpaque(false);

        JPanel pnlTieuDe = new JPanel(new BorderLayout());
        pnlTieuDe.setOpaque(false);
        JPanel pnlChu = new JPanel();
        pnlChu.setOpaque(false);
        pnlChu.setLayout(new BoxLayout(pnlChu, BoxLayout.Y_AXIS));
        pnlChu.add(UiTheme.taoNhan("Quản lý khách hàng", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlChu.add(Box.createVerticalStrut(4));
        pnlChu.add(UiTheme.taoNhan("Quản lý hồ sơ thành viên, điểm tích lũy và lịch sử mua hàng.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlTieuDe.add(pnlChu, BorderLayout.WEST);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnThem = UiTheme.taoNutChinh("+ Thêm khách hàng");
        JButton btnXem = UiTheme.taoNutPhu("Xem lịch sử");
        JButton btnSua = UiTheme.taoNutPhu("Sửa thông tin");
        JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");

        btnThem.addActionListener(e -> moHopThoaiKhach(null));
        btnXem.addActionListener(e -> moLichSuKhach());
        btnSua.addActionListener(e -> suaKhachDangChon());
        btnLamMoi.addActionListener(e -> lamMoiTuCSDL());

        pnlNut.add(btnThem);
        pnlNut.add(btnXem);
        pnlNut.add(btnSua);
        pnlNut.add(btnLamMoi);
        pnlTieuDe.add(pnlNut, BorderLayout.EAST);
        pnlDau.add(pnlTieuDe, BorderLayout.NORTH);

        JPanel pnlKpi = new JPanel(new GridLayout(1, 3, 14, 0));
        pnlKpi.setOpaque(false);
        pnlKpi.setPreferredSize(new Dimension(0, 102));
        pnlKpi.add(UiTheme.taoTheKpi("Hồ sơ thành viên", lblTongKhach, "Không bao gồm khách vãng lai", UiTheme.TEXT_PRIMARY));
        pnlKpi.add(UiTheme.taoTheKpi("Khách có điểm tích lũy", lblKhachCoDiem, "Số dư điểm > 0", UiTheme.BRAND_EMERALD));
        pnlKpi.add(UiTheme.taoTheKpi("Tổng chi tiêu thành viên", lblTongChiTieu, "Tổng doanh số tích lũy", UiTheme.ACCENT_BLUE));
        pnlDau.add(pnlKpi, BorderLayout.CENTER);
        return pnlDau;
    }

    private void suaKhachDangChon() {
        KhachHangThongKeDTO chon = layDongDangChon();
        if (chon == null) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một khách hàng trên bảng để sửa.");
            return;
        }
        if (chon.getKhachHang().laKhachVangLai()) {
            UiTheme.hienThiCanhBao(this, "Không được sửa hoặc xóa hồ sơ Khách vãng lai.");
            return;
        }
        moHopThoaiKhach(chon.getKhachHang());
    }

    private JPanel taoKhungBang() {
        UiTheme.RoundedPanel pnlBang = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlBang.setLayout(new BorderLayout(0, 12));
        pnlBang.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel pnlThanhLoc = new JPanel(new BorderLayout(0, 8));
        pnlThanhLoc.setOpaque(false);

        JPanel pnlTim = new JPanel(new BorderLayout(10, 0));
        pnlTim.setOpaque(false);
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setToolTipText("Nhập chính xác SĐT 10 số, hoặc mã KH / tên (Ctrl + F)");
        txtTimKiem.addActionListener(e -> {
            locBang();
            if (tblKhachHang.getRowCount() == 1) {
                tblKhachHang.setRowSelectionInterval(0, 0);
            }
        });
        UiTheme.khiThayDoiText(txtTimKiem, this::locBang);
        cmbSapXep.addActionListener(e -> locBang());
        boLocNgay.khiThayDoi(this::locBang);
        pnlTim.add(UiTheme.taoNhan("Tìm kiếm:", 13, Font.BOLD, UiTheme.TEXT_MUTED), BorderLayout.WEST);
        pnlTim.add(txtTimKiem, BorderLayout.CENTER);
        pnlTim.add(UiTheme.taoCumSapXep(cmbSapXep, 215), BorderLayout.EAST);

        pnlThanhLoc.add(pnlTim, BorderLayout.NORTH);
        pnlThanhLoc.add(boLocNgay, BorderLayout.SOUTH);
        pnlBang.add(pnlThanhLoc, BorderLayout.NORTH);

        UiTheme.dinhDangBang(tblKhachHang);
        pnlBang.add(UiTheme.bocScrollPane(tblKhachHang), BorderLayout.CENTER);
        return pnlBang;
    }

    /** Tai lai danh sach khach hang tu SQL Server qua KhachHangBUS. */
    public void lamMoiTuCSDL() {
        try {
            dsTatCa.clear();
            List<LocalDate> dsNgay = new ArrayList<>();
            for (KhachHangThongKeDTO dto : khachHangBUS.layDanhSach()) {
                if (dto.getKhachHang().laKhachVangLai()) {
                    continue;
                }
                dsTatCa.add(dto);
                if (dto.getMocMuaGanNhat() != null) {
                    dsNgay.add(dto.getMocMuaGanNhat().toLocalDate());
                }
            }
            boLocNgay.capNhatDanhSachNam(dsNgay);
            capNhatKpi();
            locBang();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void capNhatKpi() {
        int coDiem = 0;
        long tongChi = 0;
        for (KhachHangThongKeDTO dto : dsTatCa) {
            if (dto.getKhachHang().getDiemTichLuy() > 0) {
                coDiem++;
            }
            tongChi += dto.getTongChiTieu();
        }
        lblTongKhach.setText(String.valueOf(dsTatCa.size()));
        lblKhachCoDiem.setText(String.valueOf(coDiem));
        lblTongChiTieu.setText(UiTheme.dinhDangTien(tongChi));
    }

    private void locBang() {
        String tuKhoa = txtTimKiem.getText().trim().toLowerCase();
        boolean timChinhXacSDT = tuKhoa.matches("0[0-9]{9}");
        mdlKhachHang.setRowCount(0);
        dsDangHienThi.clear();
        for (KhachHangThongKeDTO dto : dsTatCa) {
            KhachHang kh = dto.getKhachHang();
            boolean khop = timChinhXacSDT
                    ? tuKhoa.equals(kh.getSdtKH())
                    : (tuKhoa.isEmpty()
                            || kh.getMaKH().toLowerCase().contains(tuKhoa)
                            || kh.getTenKH().toLowerCase().contains(tuKhoa)
                            || kh.getSdtKH().toLowerCase().contains(tuKhoa));
            LocalDate ngayMua = dto.getMocMuaGanNhat() == null ? null : dto.getMocMuaGanNhat().toLocalDate();
            if (khop && boLocNgay.khop(ngayMua)) {
                dsDangHienThi.add(dto);
            }
        }
        sapXepKhachHang(dsDangHienThi, String.valueOf(cmbSapXep.getSelectedItem()));
        for (KhachHangThongKeDTO dto : dsDangHienThi) {
            KhachHang kh = dto.getKhachHang();
            mdlKhachHang.addRow(new Object[]{
                kh.getMaKH(),
                kh.getTenKH(),
                kh.getSdtKH(),
                kh.getDiaChi() == null ? "" : kh.getDiaChi(),
                kh.getDiemTichLuy(),
                dto.getSoHoaDon(),
                UiTheme.dinhDangTien(dto.getTongChiTieu()),
                dto.getNgayMuaGanNhat()
            });
        }
    }

    private static void sapXepKhachHang(List<KhachHangThongKeDTO> ds, String kieu) {
        Comparator<KhachHangThongKeDTO> cmpTen = (a, b) -> {
            int kq = UiTheme.soSanhChuoiVN(a.getKhachHang().getTenKH(), b.getKhachHang().getTenKH());
            return kq != 0 ? kq : a.getKhachHang().getMaKH().compareToIgnoreCase(b.getKhachHang().getMaKH());
        };
        Comparator<KhachHangThongKeDTO> cmp = switch (kieu) {
            case "Thời gian mua: Mới nhất" -> Comparator.comparing(
                    KhachHangThongKeDTO::getMocMuaGanNhat, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(cmpTen);
            case "Thời gian mua: Cũ nhất" -> Comparator.comparing(
                    KhachHangThongKeDTO::getMocMuaGanNhat, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(cmpTen);
            case "Chi tiêu: Cao → thấp" -> Comparator.comparingLong(KhachHangThongKeDTO::getTongChiTieu)
                    .reversed().thenComparing(cmpTen);
            case "Chi tiêu: Thấp → cao" -> Comparator.comparingLong(KhachHangThongKeDTO::getTongChiTieu)
                    .thenComparing(cmpTen);
            default -> cmpTen;
        };
        ds.sort(cmp);
    }

    private KhachHangThongKeDTO layDongDangChon() {
        int row = tblKhachHang.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int modelRow = tblKhachHang.convertRowIndexToModel(row);
        if (modelRow < 0 || modelRow >= dsDangHienThi.size()) {
            return null;
        }
        return dsDangHienThi.get(modelRow);
    }

    private void moHopThoaiKhach(KhachHang khachCu) {
        moHopThoaiKhach(khachCu, "");
    }

    /** Điểm vào dùng chung 1 form và KhachHangBUS của trang Khách hàng, trả về hồ sơ vừa lưu. */
    public KhachHang themKhachChoDonHang(String sdtGoiY) {
        return moHopThoaiKhach(null, sdtGoiY == null ? "" : sdtGoiY);
    }

    private KhachHang moHopThoaiKhach(KhachHang khachCu, String sdtGoiY) {
        final KhachHang[] ketQua = new KhachHang[1];
        boolean laThem = (khachCu == null);
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner,
                laThem ? "Thêm khách hàng mới" : "Cập nhật khách hàng " + khachCu.getMaKH(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(460, 350);
        dlg.setLocationRelativeTo(this);

        JPanel pnlForm = new JPanel();
        pnlForm.setLayout(new BoxLayout(pnlForm, BoxLayout.Y_AXIS));
        pnlForm.setBackground(UiTheme.BG_SURFACE);
        pnlForm.setBorder(new EmptyBorder(20, 24, 20, 24));

        JTextField txtHoTen = new JTextField(laThem ? "" : khachCu.getTenKH());
        JTextField txtSdt = new JTextField(laThem ? sdtGoiY : khachCu.getSdtKH());
        JTextField txtDiaChi = new JTextField(laThem || khachCu.getDiaChi() == null ? "" : khachCu.getDiaChi());
        UiTheme.dinhDangInput(txtHoTen);
        UiTheme.dinhDangInput(txtSdt);
        UiTheme.dinhDangInput(txtDiaChi);
        UiTheme.chiChoNhapSo(txtSdt, 10);

        JLabel lblHoTen = UiTheme.taoNhan("Họ tên *", 13, Font.BOLD, UiTheme.TEXT_MUTED);
        JLabel lblSdt = UiTheme.taoNhan("Số điện thoại (10 số) *", 13, Font.BOLD, UiTheme.TEXT_MUTED);
        final boolean[] daThuLuu = {false};

        Runnable kiemTra = () -> {
            String ten = txtHoTen.getText().trim();
            String loiTen = ten.isEmpty() ? "Nhập tên khách hàng"
                    : (ten.length() < 2 || ten.length() > 50 ? "Từ 2-50 ký tự" : null);
            UiTheme.datTrangThaiLoi(txtHoTen, lblHoTen, "Họ tên *", loiTen);

            String sdt = txtSdt.getText().trim();
            String loiSdt = !sdt.matches("0\\d{9}") ? "10 số, bắt đầu bằng 0" : null;
            UiTheme.datTrangThaiLoi(txtSdt, lblSdt, "Số điện thoại (10 số) *", loiSdt);
        };
        UiTheme.khiThayDoiText(txtHoTen, () -> { if (daThuLuu[0]) kiemTra.run(); });
        UiTheme.khiThayDoiText(txtSdt, () -> { if (daThuLuu[0]) kiemTra.run(); });

        pnlForm.add(lblHoTen);
        pnlForm.add(Box.createVerticalStrut(6));
        pnlForm.add(txtHoTen);
        pnlForm.add(Box.createVerticalStrut(12));

        pnlForm.add(lblSdt);
        pnlForm.add(Box.createVerticalStrut(6));
        pnlForm.add(txtSdt);
        pnlForm.add(Box.createVerticalStrut(12));

        pnlForm.add(UiTheme.taoNhan("Địa chỉ", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnlForm.add(Box.createVerticalStrut(6));
        pnlForm.add(txtDiaChi);
        pnlForm.add(Box.createVerticalStrut(20));

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnHuy = UiTheme.taoNutPhu("Quay lại");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu thông tin");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> {
            daThuLuu[0] = true;
            kiemTra.run();
            if (Boolean.TRUE.equals(txtHoTen.getClientProperty("greenhome.hasError"))
                    || Boolean.TRUE.equals(txtSdt.getClientProperty("greenhome.hasError"))) {
                return;
            }
            try {
                if (laThem) {
                    ketQua[0] = khachHangBUS.them(txtHoTen.getText(), txtSdt.getText(), txtDiaChi.getText());
                    UiTheme.hienThiThongBao(dlg, "Thêm khách hàng mới thành công!");
                } else {
                    khachHangBUS.capNhat(khachCu.getMaKH(), txtHoTen.getText(), txtSdt.getText(), txtDiaChi.getText());
                    UiTheme.hienThiThongBao(dlg, "Cập nhật thông tin khách hàng thành công!");
                }
                dlg.dispose();
                lamMoiTuCSDL();
            } catch (Exception ex) {
                UiTheme.hienThiLoi(dlg, ex);
            }
        });
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnlForm.add(pnlNut);

        dlg.getRootPane().setDefaultButton(btnLuu);
        dlg.setContentPane(pnlForm);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dlg.setVisible(true);
        return ketQua[0];
    }

    private void moLichSuKhach() {
        KhachHangThongKeDTO chon = layDongDangChon();
        if (chon == null) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một khách hàng để xem lịch sử mua hàng.");
            return;
        }
        KhachHang kh = chon.getKhachHang();
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Lịch sử mua hàng - " + kh.getTenKH(), JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(680, 460);
        dlg.setLocationRelativeTo(this);

        JPanel pnl = new JPanel(new BorderLayout(0, 12));
        pnl.setBackground(UiTheme.BG_APP);
        pnl.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel lblThongTin = UiTheme.taoNhan(
                kh.getMaKH() + " - " + kh.getTenKH() + " | SĐT: " + kh.getSdtKH()
                + " | Điểm hiện có: " + kh.getDiemTichLuy(),
                14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
        pnl.add(lblThongTin, BorderLayout.NORTH);

        DefaultTableModel mdlLichSu = UiTheme.taoModelBang("Mã hóa đơn", "Thời gian", "Tổng thanh toán");
        try {
            for (String[] row : khachHangBUS.layLichSuHoaDon(kh.getMaKH())) {
                mdlLichSu.addRow(new Object[]{row[0], row[1], UiTheme.dinhDangTien(new BigDecimal(row[2]))});
            }
        } catch (Exception ex) {
            UiTheme.hienThiLoi(dlg, ex);
        }

        JTable tblLichSu = new JTable(mdlLichSu);
        UiTheme.dinhDangBang(tblLichSu);
        pnl.add(UiTheme.bocScrollPane(tblLichSu), BorderLayout.CENTER);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnXemHD = UiTheme.taoNutChinh("Xem chi tiết hóa đơn");
        JButton btnDong = UiTheme.taoNutPhu("Đóng");
        final String[] maHD = new String[1];
        btnXemHD.addActionListener(e -> {
            int r = tblLichSu.getSelectedRow();
            if (r < 0) {
                UiTheme.hienThiThongBao(dlg, "Chọn một hóa đơn để xem chi tiết.");
                return;
            }
            maHD[0] = String.valueOf(mdlLichSu.getValueAt(tblLichSu.convertRowIndexToModel(r), 0));
            dlg.dispose();
        });
        btnDong.addActionListener(e -> dlg.dispose());
        pnlNut.add(btnXemHD);
        pnlNut.add(btnDong);
        pnl.add(pnlNut, BorderLayout.SOUTH);

        dlg.setContentPane(pnl);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dlg.setVisible(true);
        if (maHD[0] != null) {
            MainFrame.thucHienTaiTrang(this, "Hóa đơn", page -> {
                ((HoaDonPanel) page).moHoaDonTheoMa(maHD[0]);
                return null;
            });
        }
    }
}
