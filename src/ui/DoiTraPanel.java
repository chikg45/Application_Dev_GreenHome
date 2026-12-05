package ui;

import bus.DoiTraBUS;
import dto.DoiTraDTO;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import net.sf.jasperreports.engine.JasperPrint;
import report.InBaoCaoJasper;
import ui.theme.UiTheme;
import util.HoTroPhimTat;

/**
 * Man hinh Tiep nhan va Phe duyet Doi/Tra san pham theo quy trinh 3 buoc ro rang (UC007, UC008).
 * Chi goi DoiTraBUS va dung cac lop DTO trong package dto.
 */
public class DoiTraPanel extends JPanel implements HoTroPhimTat {

    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final String GOI_Y_TIM_KIEM =
            "Tìm theo: Mã phiếu, Mã HĐ, Tên/Mã SP, Serial/IMEI, Tình trạng SP, Khách hàng, SĐT, Lý do...";

    private final boolean laQuanLy;
    private final DoiTraBUS doiTraBUS;
    private final List<DoiTraDTO.Phieu> dsTatCaPhieu = new ArrayList<>();
    private final List<DoiTraDTO.Phieu> dsPhieuHienThi = new ArrayList<>();

    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<String> cmbTinhTrangSP = new JComboBox<>(
            new String[]{"Tất cả tình trạng SP", "Còn nguyên vẹn", "Lỗi kỹ thuật", "Hư hỏng"});
    private final JComboBox<String> cmbHuongXuLy = new JComboBox<>(
            new String[]{"Tất cả hướng xử lý", "Trả hàng & hoàn tiền", "Đổi SP tương đương", "Bảo hành"});
    private final JComboBox<String> cmbTrangThai = new JComboBox<>(
            new String[]{"Tất cả trạng thái", "Chờ duyệt", "Đã duyệt", "Từ chối"});
    private final JLabel lblChoDuyet = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.WARN_AMBER);
    private final JLabel lblDaDuyet = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.BRAND_EMERALD);
    private final JLabel lblTuChoi = UiTheme.taoNhan("0", 22, Font.BOLD, UiTheme.DANGER_RED);

    private final DefaultTableModel mdlBang = UiTheme.taoModelBang(
            "Mã phiếu", "Mã hóa đơn", "Sản phẩm đổi/trả", "Người liên hệ", "SĐT",
            "Tình trạng SP", "Hướng xử lý", "Tiền hoàn dự kiến", "Trạng thái", "Ngày lập");
    private final JTable tblPhieu = new JTable(mdlBang);

    public DoiTraPanel(boolean laQuanLy) {
        this.laQuanLy = laQuanLy;
        this.doiTraBUS = new DoiTraBUS();
        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(new EmptyBorder(20, 26, 20, 26));
        taoGiaoDien();
        lamMoiTuCSDL();
    }

    @Override
    public void phimThemMoi() {
        if (laQuanLy) {
            UiTheme.hienThiThongBao(this,
                    "Quản lý không tự lập phiếu đổi/trả. Vui lòng chọn phiếu Chờ duyệt để xét duyệt.");
            return;
        }
        DoiTraDialog.moChonHoaDon(this, doiTraBUS, this::lamMoiTuCSDL);
    }

    @Override
    public void phimTimKiem() {
        txtTimKiem.requestFocusInWindow();
        if (!laGoiYTimKiem()) {
            txtTimKiem.selectAll();
        }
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
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);

        JPanel pnlTieuDe = new JPanel(new BorderLayout());
        pnlTieuDe.setOpaque(false);
        JPanel pnlChu = UiTheme.taoBoxDoc();
        pnlChu.add(UiTheme.taoNhan("Xử lý Đổi / Trả hàng (Hạn 7 ngày)", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlChu.add(Box.createVerticalStrut(4));
        pnlChu.add(UiTheme.taoNhan(
                laQuanLy ? "Bước 3: Quản lý đối chiếu hóa đơn gốc, kiểm tra hàng nhận lại và phê duyệt cập nhật kho & điểm."
                         : "Bước 1–2: Tra cứu hóa đơn trong 7 ngày, kiểm tra Serial/tình trạng hàng và gửi Quản lý duyệt.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlTieuDe.add(pnlChu, BorderLayout.WEST);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        if (!laQuanLy) {
            JButton btnTiepNhan = UiTheme.taoNutChinh("+ Tiếp nhận đổi / trả");
            btnTiepNhan.setToolTipText("Mở Bước 1 chọn hóa đơn trong hạn 7 ngày (Ctrl + N)");
            btnTiepNhan.addActionListener(e -> DoiTraDialog.moChonHoaDon(this, doiTraBUS, this::lamMoiTuCSDL));
            pnlNut.add(btnTiepNhan);
        }
        JButton btnXemChiTiet = UiTheme.taoNutChinh(laQuanLy ? "Xem & Phê duyệt (Bước 3)" : "Xem chi tiết phiếu");
        JButton btnInPhieu = UiTheme.taoNutPhu("In phiếu");
        btnInPhieu.setToolTipText("Xem trước bản in A4 & in phiếu đổi/trả bằng JasperReports");
        JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");
        btnLamMoi.setToolTipText("Tải lại danh sách phiếu (F5)");
        btnXemChiTiet.addActionListener(e -> moChiTietPhieu());
        btnInPhieu.addActionListener(e -> inPhieuDangChon());
        btnLamMoi.addActionListener(e -> lamMoiTuCSDL());
        pnlNut.add(btnXemChiTiet);
        pnlNut.add(btnInPhieu);
        pnlNut.add(btnLamMoi);
        pnlTieuDe.add(pnlNut, BorderLayout.EAST);
        pnlDau.add(pnlTieuDe, BorderLayout.NORTH);

        JPanel pnlQuyTrinh = new JPanel(new GridLayout(1, 3, 12, 0));
        pnlQuyTrinh.setOpaque(false);
        pnlQuyTrinh.add(taoBuocCard("Bước 1 · Tiếp nhận (NV bán hàng)",
                "Tra cứu HĐ gốc (≤ 7 ngày) bằng Mã HĐ / SĐT."));
        pnlQuyTrinh.add(taoBuocCard("Bước 2 · Kiểm tra & Lập phiếu",
                "Kiểm tra Serial, SL còn trả & dự tính hoàn tiền."));
        pnlQuyTrinh.add(taoBuocCard("Bước 3 · Phê duyệt (Quản lý)",
                "Duyệt phiếu -> tự cập nhật kho bán/lỗi & điểm."));

        JPanel pnlKpi = new JPanel(new GridLayout(1, 3, 14, 0));
        pnlKpi.setOpaque(false);
        pnlKpi.setPreferredSize(new Dimension(0, 96));
        pnlKpi.add(UiTheme.taoTheKpi("Chờ duyệt", lblChoDuyet, "Đang chờ Quản lý xét duyệt", UiTheme.WARN_AMBER));
        pnlKpi.add(UiTheme.taoTheKpi("Đã duyệt", lblDaDuyet, "Đã cập nhật tồn kho & điểm", UiTheme.BRAND_EMERALD));
        pnlKpi.add(UiTheme.taoTheKpi("Từ chối", lblTuChoi, "Không đủ điều kiện đổi/trả", UiTheme.DANGER_RED));

        JPanel pnlGiuaDau = UiTheme.taoBoxDoc();
        pnlGiuaDau.add(pnlQuyTrinh);
        pnlGiuaDau.add(Box.createVerticalStrut(10));
        pnlGiuaDau.add(pnlKpi);
        pnlDau.add(pnlGiuaDau, BorderLayout.CENTER);
        return pnlDau;
    }

    private JPanel taoKhungBang() {
        UiTheme.RoundedPanel pnlBang = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlBang.setLayout(new BorderLayout(0, 12));
        pnlBang.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel pnlLoc = new JPanel(new BorderLayout(10, 0));
        pnlLoc.setOpaque(false);
        cauHinhOTimKiem();

        JPanel pnlBoLocPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlBoLocPhai.setOpaque(false);
        UiTheme.dinhDangComboBox(cmbTinhTrangSP);
        UiTheme.dinhDangComboBox(cmbHuongXuLy);
        UiTheme.dinhDangComboBox(cmbTrangThai);
        cmbTinhTrangSP.setPreferredSize(new Dimension(170, 36));
        cmbHuongXuLy.setPreferredSize(new Dimension(175, 36));
        cmbTrangThai.setPreferredSize(new Dimension(155, 36));
        pnlBoLocPhai.add(cmbTinhTrangSP);
        pnlBoLocPhai.add(cmbHuongXuLy);
        pnlBoLocPhai.add(cmbTrangThai);

        UiTheme.khiThayDoiText(txtTimKiem, this::locBang);
        cmbTinhTrangSP.addActionListener(e -> locBang());
        cmbHuongXuLy.addActionListener(e -> locBang());
        cmbTrangThai.addActionListener(e -> locBang());
        pnlLoc.add(txtTimKiem, BorderLayout.CENTER);
        pnlLoc.add(pnlBoLocPhai, BorderLayout.EAST);
        pnlBang.add(pnlLoc, BorderLayout.NORTH);

        cauHinhBang();
        pnlBang.add(UiTheme.bocScrollPane(tblPhieu), BorderLayout.CENTER);
        return pnlBang;
    }

    private void cauHinhOTimKiem() {
        UiTheme.dinhDangInput(txtTimKiem);
        txtTimKiem.setToolTipText(GOI_Y_TIM_KIEM + " (Ctrl + F)");
        txtTimKiem.setText(GOI_Y_TIM_KIEM);
        txtTimKiem.setForeground(UiTheme.TEXT_SUBTLE);
        txtTimKiem.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (laGoiYTimKiem()) {
                    txtTimKiem.setText("");
                    txtTimKiem.setForeground(UiTheme.TEXT_PRIMARY);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (txtTimKiem.getText().trim().isEmpty()) {
                    txtTimKiem.setText(GOI_Y_TIM_KIEM);
                    txtTimKiem.setForeground(UiTheme.TEXT_SUBTLE);
                }
            }
        });
    }

    private boolean laGoiYTimKiem() {
        return GOI_Y_TIM_KIEM.equals(txtTimKiem.getText());
    }

    private JPanel taoBuocCard(String tieuDe, String moTa) {
        UiTheme.RoundedPanel card = new UiTheme.RoundedPanel(UiTheme.BRAND_EMERALD_SOFT, UiTheme.BORDER, 10);
        card.setLayout(new BorderLayout(0, 3));
        card.setBorder(new EmptyBorder(9, 12, 9, 12));
        card.add(UiTheme.taoNhan(tieuDe, 12, Font.BOLD, UiTheme.BRAND_EMERALD_DARK), BorderLayout.NORTH);
        card.add(UiTheme.taoNhan(moTa, 11, Font.PLAIN, UiTheme.TEXT_MUTED), BorderLayout.CENTER);
        return card;
    }

    private void cauHinhBang() {
        UiTheme.dinhDangBang(tblPhieu);
        tblPhieu.setAutoCreateRowSorter(true);
        tblPhieu.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (isSelected) {
                    setBackground(UiTheme.BG_ROW_SELECTED);
                    setForeground(UiTheme.TEXT_ROW_SELECTED);
                } else {
                    setBackground(row % 2 == 0 ? UiTheme.BG_SURFACE : UiTheme.BG_ROW_ALT);
                    setForeground(UiTheme.TEXT_PRIMARY);
                    int modelCol = table.convertColumnIndexToModel(column);
                    if (modelCol == 5) {
                        setFont(UiTheme.font(13, Font.BOLD));
                        if ("Còn nguyên vẹn".equals(value)) setForeground(UiTheme.BRAND_EMERALD_DARK);
                        else if ("Lỗi kỹ thuật".equals(value)) setForeground(UiTheme.WARN_AMBER_TEXT);
                        else setForeground(UiTheme.DANGER_RED);
                    } else if (modelCol == 8) {
                        setFont(UiTheme.font(13, Font.BOLD));
                        if ("Đã duyệt".equals(value)) setForeground(UiTheme.BRAND_EMERALD_DARK);
                        else if ("Chờ duyệt".equals(value)) setForeground(UiTheme.WARN_AMBER_TEXT);
                        else setForeground(UiTheme.DANGER_RED);
                    }
                }
                return this;
            }
        });
        tblPhieu.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    moChiTietPhieu();
                }
            }
        });
    }

    /** Tai lai danh sach phieu doi/tra tu CSDL qua DoiTraBUS. */
    public void lamMoiTuCSDL() {
        try {
            dsTatCaPhieu.clear();
            dsTatCaPhieu.addAll(doiTraBUS.layDanhSachPhieu());
            capNhatKpi();
            locBang();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void capNhatKpi() {
        int cho = 0;
        int duyet = 0;
        int tuChoi = 0;
        for (DoiTraDTO.Phieu p : dsTatCaPhieu) {
            if ("CHO_DUYET".equals(p.getTrangThai())) cho++;
            else if ("DA_DUYET".equals(p.getTrangThai())) duyet++;
            else tuChoi++;
        }
        lblChoDuyet.setText(String.valueOf(cho));
        lblDaDuyet.setText(String.valueOf(duyet));
        lblTuChoi.setText(String.valueOf(tuChoi));
    }

    private void locBang() {
        String tuKhoa = laGoiYTimKiem() ? "" : txtTimKiem.getText().trim().toLowerCase();
        String tinhTrangLoc = String.valueOf(cmbTinhTrangSP.getSelectedItem());
        String trangThaiLoc = String.valueOf(cmbTrangThai.getSelectedItem());
        String huongLoc = String.valueOf(cmbHuongXuLy.getSelectedItem());
        mdlBang.setRowCount(0);
        dsPhieuHienThi.clear();

        for (DoiTraDTO.Phieu p : dsTatCaPhieu) {
            String tenTrangThai = tenTrangThai(p.getTrangThai());
            String tenTinhTrang = tenTinhTrangSP(p.getTinhTrangSP());
            String tenHuong = tenHuongXuLy(p.getHuongXuLy());
            String ngayLapStr = p.getNgayLap().format(DINH_DANG_GIO);

            boolean khopTinhTrang = "Tất cả tình trạng SP".equals(tinhTrangLoc) || tenTinhTrang.equals(tinhTrangLoc);
            boolean khopTT = "Tất cả trạng thái".equals(trangThaiLoc) || tenTrangThai.equals(trangThaiLoc);
            boolean khopHuong = "Tất cả hướng xử lý".equals(huongLoc) || tenHuong.equals(huongLoc);
            boolean khopTK = tuKhoa.isEmpty()
                    || p.getMaPhieu().toLowerCase().contains(tuKhoa)
                    || p.getMaHD().toLowerCase().contains(tuKhoa)
                    || p.getTomTatSanPham().toLowerCase().contains(tuKhoa)
                    || tenTinhTrang.toLowerCase().contains(tuKhoa)
                    || p.getTenLienHe().toLowerCase().contains(tuKhoa)
                    || p.getSdtLienHe().toLowerCase().contains(tuKhoa)
                    || p.getTenNguoiLap().toLowerCase().contains(tuKhoa)
                    || p.getTenNguoiDuyet().toLowerCase().contains(tuKhoa)
                    || p.getLyDo().toLowerCase().contains(tuKhoa)
                    || ngayLapStr.toLowerCase().contains(tuKhoa);
            if (khopTinhTrang && khopTT && khopHuong && khopTK) {
                dsPhieuHienThi.add(p);
                BigDecimal hoan = p.getTongTienHoan();
                String hienThiTienHoan = hoan.signum() > 0
                        ? UiTheme.dinhDangTien(hoan)
                        : ("BAO_HANH".equals(p.getHuongXuLy()) ? "0 đ (Bảo hành)" : "0 đ (Đổi mới)");
                mdlBang.addRow(new Object[]{
                    p.getMaPhieu(),
                    p.getMaHD(),
                    p.getTomTatSanPham().isEmpty() ? "—" : p.getTomTatSanPham(),
                    p.getTenLienHe(),
                    p.getSdtLienHe(),
                    tenTinhTrang,
                    tenHuong,
                    hienThiTienHoan,
                    tenTrangThai,
                    ngayLapStr
                });
            }
        }
    }

    private String tenHuongXuLy(String ma) {
        if ("HOAN_TIEN".equals(ma)) return "Trả hàng & hoàn tiền";
        if ("BAO_HANH".equals(ma)) return "Bảo hành";
        return "Đổi SP tương đương";
    }

    private String tenTinhTrangSP(String ma) {
        if ("CON_NGUYEN_VEN".equals(ma)) return "Còn nguyên vẹn";
        if ("LOI_KY_THUAT".equals(ma)) return "Lỗi kỹ thuật";
        return "Hư hỏng";
    }

    private String tenTrangThai(String ma) {
        if ("CHO_DUYET".equals(ma)) return "Chờ duyệt";
        if ("DA_DUYET".equals(ma)) return "Đã duyệt";
        return "Từ chối";
    }

    private void moChiTietPhieu() {
        int r = tblPhieu.getSelectedRow();
        if (r < 0) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một phiếu đổi/trả trên bảng.");
            return;
        }
        int modelRow = tblPhieu.convertRowIndexToModel(r);
        if (modelRow < 0 || modelRow >= dsPhieuHienThi.size()) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một phiếu đổi/trả trên bảng.");
            return;
        }
        DoiTraDTO.Phieu p = dsPhieuHienThi.get(modelRow);
        DoiTraDialog.moChiTietPhieu(this, doiTraBUS, p, laQuanLy, tenTrangThai(p.getTrangThai()), this::lamMoiTuCSDL);
    }

    private void inPhieuDangChon() {
        int r = tblPhieu.getSelectedRow();
        if (r < 0) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một phiếu đổi/trả trên bảng để in.");
            return;
        }
        int modelRow = tblPhieu.convertRowIndexToModel(r);
        if (modelRow < 0 || modelRow >= dsPhieuHienThi.size()) {
            UiTheme.hienThiThongBao(this, "Vui lòng chọn một phiếu đổi/trả trên bảng để in.");
            return;
        }
        DoiTraDTO.Phieu p = dsPhieuHienThi.get(modelRow);
        try {
            JasperPrint banIn = InBaoCaoJasper.taoBanInPhieuDoiTra(p, tenTrangThai(p.getTrangThai()));
            InBaoCaoJasper.xemTruocVaIn(this, "Phiếu đổi/trả " + p.getMaPhieu(), banIn);
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }
}
