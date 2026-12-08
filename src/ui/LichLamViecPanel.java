package ui;

import bus.NhanVienBUS;
import bus.PhanCongCaBUS;
import entity.CaLamViec;
import entity.NhanVien;
import entity.PhanCongCa;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import ui.theme.UiTheme;
import util.HoTroPhimTat;
import util.PhienDangNhap;
import util.QuanLyHoanTac;

/**
 * Man hinh Lich lam viec dang LICH TUAN TRUC QUAN (Calendar Grid Thu 2 -> Chu nhat x 2 ca co dinh).
 * Ho tro phan cong/huy ca truc tiep tren tung o lich cho Quan ly va xem lich ca nhan cho Nhan vien (CL-01..CL-07).
 */
public class LichLamViecPanel extends JPanel implements HoTroPhimTat {

    private static final DateTimeFormatter NGAY_FULL = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_NGAN = DateTimeFormatter.ofPattern("dd/MM");

    private final boolean laQuanLy;
    private final String tenNguoiDung;
    private LocalDate dauTuan = LocalDate.now().with(DayOfWeek.MONDAY);

    private List<PhanCongCa> dsLich = new ArrayList<>();
    private List<CaLamViec> dsCa = new ArrayList<>();
    private List<NhanVien> dsNhanVien = new ArrayList<>();
    private PhanCongCa pcDangChon;

    private final JLabel lblKhoangTuan = UiTheme.taoNhan("", 14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);
    private final JLabel lblTongCaTuan = UiTheme.taoNhan("Tổng ca trong tuần: 0", 12, Font.BOLD, UiTheme.ACCENT_BLUE);
    private final JPanel pnlLuoiLich = new JPanel(new GridBagLayout());

    public LichLamViecPanel(boolean laQuanLy, String tenNguoiDung) {
        this.laQuanLy = laQuanLy;
        this.tenNguoiDung = tenNguoiDung;

        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.BG_APP);
        setBorder(new EmptyBorder(22, 26, 22, 26));
        taoGiaoDien();
        lamMoiTuCSDL();
    }

    @Override
    public void phimThemMoi() {
        if (laQuanLy) {
            moHopThoaiPhanCongNhieuNgay();
        }
    }

    @Override
    public void phimLamMoi() {
        lamMoiTuCSDL();
    }

    @Override
    public void phimXoa() {
        if (laQuanLy) {
            huyCaDangChon();
        }
    }

    @Override
    public void phimHoanTac() {
        if (!laQuanLy || !QuanLyHoanTac.getInstance().coTheHoanTac()) {
            return;
        }
        try {
            String moTa = QuanLyHoanTac.getInstance().hoanTac();
            if (moTa != null) {
                UiTheme.hienThiThongBao(this, "Đã hoàn tác: " + moTa);
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void taoGiaoDien() {
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);
        pnlDau.add(taoPhanTieuDe(), BorderLayout.NORTH);
        pnlDau.add(taoThanhDieuHuongTuan(), BorderLayout.SOUTH);
        add(pnlDau, BorderLayout.NORTH);

        UiTheme.RoundedPanel pnlKhungLich = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlKhungLich.setLayout(new BorderLayout());
        pnlKhungLich.setBorder(new EmptyBorder(14, 14, 14, 14));
        pnlLuoiLich.setBackground(UiTheme.BG_SURFACE);
        JScrollPane scr = UiTheme.bocScrollPane(pnlLuoiLich);
        scr.getVerticalScrollBar().setUnitIncrement(16);
        pnlKhungLich.add(scr, BorderLayout.CENTER);
        add(pnlKhungLich, BorderLayout.CENTER);
    }

    private JPanel taoPhanTieuDe() {
        JPanel pnlTieuDe = new JPanel(new BorderLayout());
        pnlTieuDe.setOpaque(false);
        JPanel pnlChu = new JPanel();
        pnlChu.setOpaque(false);
        pnlChu.setLayout(new BoxLayout(pnlChu, BoxLayout.Y_AXIS));
        pnlChu.add(UiTheme.taoNhan("Lịch làm việc theo tuần", 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlChu.add(Box.createVerticalStrut(4));
        pnlChu.add(UiTheme.taoNhan(
                laQuanLy ? "Lưới lịch 2 ca cố định (Ca sáng 06:00–14:00, Ca tối 14:00–22:00). Bấm '+' tại ô ngày/ca để xếp lịch, [×] để hủy hoặc Ctrl + Z để hoàn tác."
                         : "Lịch làm việc cá nhân theo tuần đã được phân công cho " + tenNguoiDung + " (CL-02).",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlTieuDe.add(pnlChu, BorderLayout.WEST);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        if (laQuanLy) {
            JButton btnNhanVien = UiTheme.taoNutPhu("Trang nhân viên →");
            btnNhanVien.setToolTipText("Chuyển sang màn hình Quản lý nhân viên");
            btnNhanVien.addActionListener(e -> MainFrame.chuyenTrang(this, "Nhân viên"));
            pnlNut.add(btnNhanVien);

            JButton btnPhanCong = UiTheme.taoNutChinh("+ Phân công ca");
            btnPhanCong.setToolTipText("Phân công nhanh cho nhiều ngày trong tuần (Ctrl + N)");
            btnPhanCong.addActionListener(e -> moHopThoaiPhanCongNhieuNgay());
            pnlNut.add(btnPhanCong);
        }
        JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");
        btnLamMoi.setToolTipText("Tải lại lịch tuần (F5)");
        btnLamMoi.addActionListener(e -> lamMoiTuCSDL());
        pnlNut.add(btnLamMoi);
        pnlTieuDe.add(pnlNut, BorderLayout.EAST);
        return pnlTieuDe;
    }

    private JPanel taoThanhDieuHuongTuan() {
        UiTheme.RoundedPanel pnlTuan = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 10);
        pnlTuan.setLayout(new BorderLayout(12, 0));
        pnlTuan.setBorder(new EmptyBorder(8, 12, 8, 14));

        JPanel pnlDieuHuongTuan = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlDieuHuongTuan.setOpaque(false);
        JButton btnTuanTruoc = UiTheme.taoNutPhu("‹ Tuần trước");
        JButton btnTuanNay = UiTheme.taoNutPhu("Tuần này");
        JButton btnTuanSau = UiTheme.taoNutPhu("Tuần sau ›");

        btnTuanTruoc.addActionListener(e -> { dauTuan = dauTuan.minusWeeks(1); lamMoiTuCSDL(); });
        btnTuanNay.addActionListener(e -> { dauTuan = LocalDate.now().with(DayOfWeek.MONDAY); lamMoiTuCSDL(); });
        btnTuanSau.addActionListener(e -> { dauTuan = dauTuan.plusWeeks(1); lamMoiTuCSDL(); });

        pnlDieuHuongTuan.add(btnTuanTruoc);
        pnlDieuHuongTuan.add(btnTuanNay);
        pnlDieuHuongTuan.add(btnTuanSau);
        pnlDieuHuongTuan.add(Box.createHorizontalStrut(10));
        pnlDieuHuongTuan.add(lblKhoangTuan);
        pnlTuan.add(pnlDieuHuongTuan, BorderLayout.WEST);
        pnlTuan.add(lblTongCaTuan, BorderLayout.EAST);
        return pnlTuan;
    }

    /** Tai lai lich lam viec tuan hien tai tu SQL Server va ve lai luoi Calendar Grid. */
    public void lamMoiTuCSDL() {
        try {
            LocalDate cuoiTuan = dauTuan.plusDays(6);
            lblKhoangTuan.setText("Tuần: " + dauTuan.format(NGAY_FULL) + " — " + cuoiTuan.format(NGAY_FULL));

            String maNV = PhienDangNhap.maNVAnToan();
            PhanCongCaBUS bus = layPhanCongCaBUS(maNV);
            dsCa = bus.layDanhSachCa();
            dsLich = bus.layLich(dauTuan, cuoiTuan, laQuanLy ? null : maNV);
            if (laQuanLy) {
                NhanVienBUS nvBus = layNhanVienBUS(maNV);
                dsNhanVien = nvBus.layNhanVienCoThePhanCong();
            }
            if (pcDangChon != null && !dsLich.contains(pcDangChon)) {
                pcDangChon = null;
            }
            lblTongCaTuan.setText("Số lượt trực trong tuần: " + dsLich.size());
            veLuoiLichTuan();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void veLuoiLichTuan() {
        pnlLuoiLich.removeAll();
        LocalDate homNay = LocalDate.now();

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.BOTH;

        // Hang 0: Tieu de cot (Ca lam viec | Thu 2 .. Chu nhat)
        g.gridy = 0;
        g.gridx = 0;
        g.weightx = 0.75;
        g.weighty = 0;
        pnlLuoiLich.add(taoHeaderCa(), g);

        for (int i = 0; i < 7; i++) {
            LocalDate ngay = dauTuan.plusDays(i);
            g.gridx = i + 1;
            g.weightx = 1.0;
            pnlLuoiLich.add(taoHeaderNgay(ngay, ngay.equals(homNay)), g);
        }

        // Nhom danh sach phan cong theo (ngay + "_" + maCa)
        Map<String, List<PhanCongCa>> nhom = new LinkedHashMap<>();
        for (PhanCongCa pc : dsLich) {
            String key = pc.getNgayLam() + "_" + pc.getCaLamViec().getMaCa();
            List<PhanCongCa> ds = nhom.computeIfAbsent(key, k -> new ArrayList<>());
            ds.add(pc);
        }

        // Cac hang ca lam viec co dinh
        for (int r = 0; r < dsCa.size(); r++) {
            CaLamViec ca = dsCa.get(r);
            g.gridy = r + 1;
            g.weighty = 1.0;

            g.gridx = 0;
            g.weightx = 0.75;
            pnlLuoiLich.add(taoOThongTinCa(ca), g);

            for (int c = 0; c < 7; c++) {
                LocalDate ngay = dauTuan.plusDays(c);
                String key = ngay + "_" + ca.getMaCa();
                List<PhanCongCa> dsTrongO = nhom.getOrDefault(key, List.of());
                g.gridx = c + 1;
                g.weightx = 1.0;
                pnlLuoiLich.add(taoOLichNgayCa(ngay, ca, dsTrongO, ngay.equals(homNay)), g);
            }
        }

        pnlLuoiLich.revalidate();
        pnlLuoiLich.repaint();
    }

    private JPanel taoHeaderCa() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(UiTheme.BG_HEADER);
        p.setBorder(new CompoundBorder(new LineBorder(UiTheme.BORDER, 1, true), new EmptyBorder(10, 10, 10, 10)));
        JLabel lbl = UiTheme.taoNhan("Ca làm việc", 12, Font.BOLD, UiTheme.TEXT_HEADER);
        lbl.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(lbl, BorderLayout.CENTER);
        return p;
    }

    private JPanel taoHeaderNgay(LocalDate ngay, boolean laHomNay) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(laHomNay ? UiTheme.DATE_BADGE_BG : UiTheme.BG_HEADER);
        p.setBorder(new CompoundBorder(
                new LineBorder(laHomNay ? UiTheme.ACCENT_BLUE : UiTheme.BORDER, laHomNay ? 2 : 1, true),
                new EmptyBorder(8, 6, 8, 6)));

        String thuChu = tenThu(ngay.getDayOfWeek());
        JLabel lblThu = UiTheme.taoNhan(thuChu, 12, Font.BOLD,
                laHomNay ? UiTheme.ACCENT_BLUE : UiTheme.TEXT_PRIMARY);
        lblThu.setAlignmentX(CENTER_ALIGNMENT);
        JLabel lblNgay = UiTheme.taoNhan(ngay.format(NGAY_NGAN) + (laHomNay ? " (Hôm nay)" : ""),
                11, Font.BOLD, laHomNay ? UiTheme.DATE_BADGE_FG : UiTheme.TEXT_MUTED);
        lblNgay.setAlignmentX(CENTER_ALIGNMENT);

        p.add(lblThu);
        p.add(Box.createVerticalStrut(2));
        p.add(lblNgay);
        return p;
    }

    private JPanel taoOThongTinCa(CaLamViec ca) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(UiTheme.BG_ROW_ALT);
        p.setBorder(new CompoundBorder(new LineBorder(UiTheme.BORDER, 1, true), new EmptyBorder(12, 8, 12, 8)));
        p.setPreferredSize(new Dimension(104, 146));
        p.add(UiTheme.taoNhanTrai(ca.getTenCa(), 13, Font.BOLD, UiTheme.TEXT_PRIMARY));
        p.add(Box.createVerticalStrut(4));
        p.add(UiTheme.taoNhanTrai(ca.getGioBatDau() + " – " + ca.getGioKetThuc(),
                12, Font.BOLD, UiTheme.BRAND_EMERALD_DARK));
        p.add(Box.createVerticalStrut(4));
        p.add(UiTheme.taoNhanTrai(ca.getMaCa(), 11, Font.PLAIN, UiTheme.TEXT_SUBTLE));
        return p;
    }

    private JPanel taoOLichNgayCa(LocalDate ngay, CaLamViec ca, List<PhanCongCa> dsTrongO, boolean laHomNay) {
        JPanel cell = new JPanel(new BorderLayout(0, 6));
        cell.setBackground(laHomNay ? UiTheme.DATE_BADGE_BG : UiTheme.BG_SURFACE);
        cell.setBorder(new CompoundBorder(
                new LineBorder(laHomNay ? UiTheme.DATE_BADGE_BORDER : UiTheme.BORDER, 1, true),
                new EmptyBorder(7, 7, 7, 7)));
        cell.setPreferredSize(new Dimension(104, 146));

        JPanel pnlThe = UiTheme.taoBoxDoc();
        if (dsTrongO.isEmpty()) {
            JLabel lblTrong = UiTheme.taoNhanTrai("Chưa phân công", 11, Font.ITALIC, UiTheme.TEXT_SUBTLE);
            pnlThe.add(lblTrong);
        } else {
            for (PhanCongCa pc : dsTrongO) {
                pnlThe.add(taoTheNhanVien(pc));
                pnlThe.add(Box.createVerticalStrut(5));
            }
        }
        cell.add(pnlThe, BorderLayout.CENTER);

        if (laQuanLy) {
            boolean daDuNguoi = dsTrongO.size() >= PhanCongCaBUS.SO_NGUOI_TOI_DA_MOT_CA;
            JButton btnThemO = UiTheme.taoNutNho(daDuNguoi ? "Đủ 4/4" : "+", null);
            btnThemO.setEnabled(!daDuNguoi);
            btnThemO.setToolTipText(daDuNguoi
                    ? "Ca đã đủ tối đa " + PhanCongCaBUS.SO_NGUOI_TOI_DA_MOT_CA + " nhân viên"
                    : "Phân nhanh vào " + ca.getTenCa() + " ngày " + ngay.format(NGAY_FULL));
            btnThemO.addActionListener(e -> moHopThoaiPhanCongMotNgay(ngay, ca));
            cell.add(btnThemO, BorderLayout.SOUTH);
        }
        return cell;
    }

    private JPanel taoTheNhanVien(PhanCongCa pc) {
        boolean dangChon = pc.equals(pcDangChon);
        UiTheme.RoundedPanel chip = new UiTheme.RoundedPanel(
                dangChon ? UiTheme.BG_ROW_SELECTED : UiTheme.BRAND_EMERALD_SOFT,
                dangChon ? UiTheme.ACCENT_BLUE : UiTheme.BORDER, 8);
        chip.setLayout(new BorderLayout(4, 0));
        chip.setBorder(new EmptyBorder(5, 7, 5, 5));
        chip.setAlignmentX(LEFT_ALIGNMENT);
        chip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.setToolTipText(pc.getMaPhanCong() + " · " + pc.getNhanVien().getMaNV() + " - " + pc.getNhanVien().getHoTen());

        JPanel pnlChu = UiTheme.taoBoxDoc();
        pnlChu.add(UiTheme.taoNhanTrai(pc.getNhanVien().getHoTen(), 11, Font.BOLD,
                dangChon ? UiTheme.TEXT_ROW_SELECTED : UiTheme.TEXT_PRIMARY));
        pnlChu.add(UiTheme.taoNhanTrai(pc.getNhanVien().getMaNV(), 10, Font.PLAIN, UiTheme.TEXT_MUTED));
        chip.add(pnlChu, BorderLayout.CENTER);

        MouseAdapter chonChip = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                pcDangChon = pc;
                veLuoiLichTuan();
            }
        };
        chip.addMouseListener(chonChip);
        pnlChu.addMouseListener(chonChip);

        if (laQuanLy) {
            JButton btnHuyNhanh = new JButton("×");
            btnHuyNhanh.setFont(UiTheme.font(12, Font.BOLD));
            btnHuyNhanh.setForeground(UiTheme.DANGER_RED);
            btnHuyNhanh.setBorder(new EmptyBorder(0, 4, 0, 4));
            btnHuyNhanh.setContentAreaFilled(false);
            btnHuyNhanh.setFocusPainted(false);
            btnHuyNhanh.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnHuyNhanh.setToolTipText("Hủy ca " + pc.getMaPhanCong() + " (Hoàn tác bằng Ctrl + Z)");
            btnHuyNhanh.addActionListener(e -> xacNhanVaHuyCa(pc));
            chip.add(btnHuyNhanh, BorderLayout.EAST);
        }
        return chip;
    }

    private PhanCongCaBUS layPhanCongCaBUS(String maNV) {
        if (maNV == null) {
            throw new IllegalStateException("Vui lòng chạy ui.LoginFrame và đăng nhập trước.");
        }
        return new PhanCongCaBUS(maNV);
    }

    private NhanVienBUS layNhanVienBUS(String maNV) {
        if (maNV == null) {
            throw new IllegalStateException("Vui lòng chạy ui.LoginFrame và đăng nhập trước.");
        }
        return new NhanVienBUS(maNV);
    }

    private String tenThu(DayOfWeek dow) {
        return switch (dow) {
            case MONDAY -> "Thứ 2";
            case TUESDAY -> "Thứ 3";
            case WEDNESDAY -> "Thứ 4";
            case THURSDAY -> "Thứ 5";
            case FRIDAY -> "Thứ 6";
            case SATURDAY -> "Thứ 7";
            case SUNDAY -> "Chủ nhật";
        };
    }

    /** Nút '+ Phân công ca' ở trên: chọn nhân viên, chọn NHIỀU ngày trong tuần và chọn ca. */
    private void moHopThoaiPhanCongNhieuNgay() {
        if (dsNhanVien.isEmpty() || dsCa.isEmpty()) {
            UiTheme.hienThiThongBao(this, "Chưa có nhân viên hoạt động hoặc danh sách ca làm việc.");
            return;
        }
        JDialog dlg = taoDialogPhanCong("Phân công ca theo tuần", 470, 480);
        JPanel pnl = taoKhungNoiDungDialog();

        Map<Integer, String> mapMaNV = new LinkedHashMap<>();
        JComboBox<String> cmbNhanVien = taoComboNhanVien(mapMaNV);

        List<LocalDate> dsNgayTuan = new ArrayList<>();
        List<JCheckBox> chkNgayList = new ArrayList<>();
        JPanel pnlNgay = taoLuoiChonNgayTuan(dsNgayTuan, chkNgayList);

        List<JCheckBox> chkCaList = new ArrayList<>();
        JPanel pnlCa = taoDanhSachChonCa(null, chkCaList);

        pnl.add(UiTheme.taoNhan("Nhân viên *", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(6));
        pnl.add(cmbNhanVien);
        pnl.add(Box.createVerticalStrut(12));
        pnl.add(UiTheme.taoNhan("Chọn các ngày trong tuần *", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(6));
        pnl.add(pnlNgay);
        pnl.add(Box.createVerticalStrut(12));
        pnl.add(UiTheme.taoNhan("Chọn ca làm việc *", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(6));
        pnl.add(pnlCa);
        pnl.add(Box.createVerticalStrut(16));

        ganNutLuuDialog(dlg, pnl, () -> {
            List<LocalDate> ngayChon = new ArrayList<>();
            for (int i = 0; i < chkNgayList.size(); i++) {
                if (chkNgayList.get(i).isSelected()) {
                    ngayChon.add(dsNgayTuan.get(i));
                }
            }
            if (ngayChon.isEmpty()) {
                UiTheme.hienThiCanhBao(dlg, "Vui lòng chọn ít nhất một ngày làm việc.");
                return;
            }
            luuPhanCong(dlg, mapMaNV.get(cmbNhanVien.getSelectedIndex()), ngayChon, chkCaList);
        });
        dlg.setVisible(true);
    }

    /** Nút '+' ngay trong ô lịch: cố định đúng ngày đó, chỉ chọn nhân viên và ca. */
    private void moHopThoaiPhanCongMotNgay(LocalDate ngayCoDinh, CaLamViec caMacDinh) {
        if (dsNhanVien.isEmpty() || dsCa.isEmpty()) {
            UiTheme.hienThiThongBao(this, "Chưa có nhân viên hoạt động hoặc danh sách ca làm việc.");
            return;
        }
        String tieuDeNgay = tenThu(ngayCoDinh.getDayOfWeek()) + " - " + ngayCoDinh.format(NGAY_FULL);
        JDialog dlg = taoDialogPhanCong("Phân ca ngày " + ngayCoDinh.format(NGAY_FULL), 430, 330);
        JPanel pnl = taoKhungNoiDungDialog();

        Map<Integer, String> mapMaNV = new LinkedHashMap<>();
        JComboBox<String> cmbNhanVien = taoComboNhanVien(mapMaNV);

        List<JCheckBox> chkCaList = new ArrayList<>();
        JPanel pnlCa = taoDanhSachChonCa(caMacDinh, chkCaList);

        pnl.add(UiTheme.taoNhan("Ngày làm việc: " + tieuDeNgay, 14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK));
        pnl.add(Box.createVerticalStrut(12));
        pnl.add(UiTheme.taoNhan("Nhân viên *", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(6));
        pnl.add(cmbNhanVien);
        pnl.add(Box.createVerticalStrut(12));
        pnl.add(UiTheme.taoNhan("Chọn ca làm việc *", 13, Font.BOLD, UiTheme.TEXT_MUTED));
        pnl.add(Box.createVerticalStrut(6));
        pnl.add(pnlCa);
        pnl.add(Box.createVerticalStrut(16));

        ganNutLuuDialog(dlg, pnl, () -> luuPhanCong(
                dlg, mapMaNV.get(cmbNhanVien.getSelectedIndex()), List.of(ngayCoDinh), chkCaList));
        dlg.setVisible(true);
    }

    private JDialog taoDialogPhanCong(String tieuDe, int rong, int cao) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, tieuDe, JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(rong, cao);
        dlg.setLocationRelativeTo(this);
        return dlg;
    }

    private JPanel taoKhungNoiDungDialog() {
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBackground(UiTheme.BG_SURFACE);
        pnl.setBorder(new EmptyBorder(18, 22, 18, 22));
        return pnl;
    }

    private JComboBox<String> taoComboNhanVien(Map<Integer, String> mapMaNV) {
        JComboBox<String> cmb = new JComboBox<>();
        int idx = 0;
        for (NhanVien nv : dsNhanVien) {
            cmb.addItem(nv.getMaNV() + " - " + nv.getHoTen());
            mapMaNV.put(idx++, nv.getMaNV());
        }
        UiTheme.dinhDangComboBox(cmb);
        return cmb;
    }

    /** Tạo lưới 7 checkbox ngày trong tuần đang xem để chọn nhiều ngày một lần. */
    private JPanel taoLuoiChonNgayTuan(List<LocalDate> dsNgayTuan, List<JCheckBox> chkNgayList) {
        JPanel pnl = new JPanel(new GridLayout(4, 2, 8, 4));
        pnl.setOpaque(false);
        LocalDate homNay = LocalDate.now();
        for (int i = 0; i < 7; i++) {
            LocalDate d = dauTuan.plusDays(i);
            dsNgayTuan.add(d);
            JCheckBox chk = new JCheckBox(tenThu(d.getDayOfWeek()) + " (" + d.format(NGAY_NGAN) + ")");
            UiTheme.dinhDangCheckBox(chk);
            chk.setSelected(d.equals(homNay));
            chkNgayList.add(chk);
            pnl.add(chk);
        }
        return pnl;
    }

    /** Tạo danh sách checkbox chọn ca làm việc. */
    private JPanel taoDanhSachChonCa(CaLamViec caMacDinh, List<JCheckBox> chkCaList) {
        JPanel pnlCa = UiTheme.taoBoxDoc();
        for (int i = 0; i < dsCa.size(); i++) {
            CaLamViec ca = dsCa.get(i);
            JCheckBox chk = new JCheckBox(ca.getTenCa() + " (" + ca.getGioBatDau() + " - " + ca.getGioKetThuc() + ")");
            UiTheme.dinhDangCheckBox(chk);
            boolean chonMacDinh = (caMacDinh != null && ca.getMaCa().equals(caMacDinh.getMaCa()))
                    || (caMacDinh == null && i == 0);
            chk.setSelected(chonMacDinh);
            chkCaList.add(chk);
            pnlCa.add(chk);
            if (i < dsCa.size() - 1) {
                pnlCa.add(Box.createVerticalStrut(4));
            }
        }
        return pnlCa;
    }

    private void ganNutLuuDialog(JDialog dlg, JPanel pnl, Runnable khiLuu) {
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnHuy = UiTheme.taoNutPhu("Quay lại");
        JButton btnLuu = UiTheme.taoNutChinh("Lưu phân công");
        btnHuy.addActionListener(e -> dlg.dispose());
        btnLuu.addActionListener(e -> khiLuu.run());
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnl.add(pnlNut);
        dlg.getRootPane().setDefaultButton(btnLuu);
        dlg.setContentPane(pnl);
    }

    /** Lưu phân công cho danh sách ngày và ca đã chọn qua PhanCongCaBUS (đúng kiến trúc 3 tầng). */
    private void luuPhanCong(JDialog dlg, String maNVChon, List<LocalDate> dsNgayChon, List<JCheckBox> chkCaList) {
        List<CaLamViec> caDuocChon = new ArrayList<>();
        for (int i = 0; i < chkCaList.size(); i++) {
            if (chkCaList.get(i).isSelected()) {
                caDuocChon.add(dsCa.get(i));
            }
        }
        if (caDuocChon.isEmpty()) {
            UiTheme.hienThiCanhBao(dlg, "Vui lòng chọn ít nhất một ca làm việc.");
            return;
        }
        List<String> dsMaMoi = new ArrayList<>();
        try {
            PhanCongCaBUS bus = layPhanCongCaBUS(PhienDangNhap.maNVAnToan());
            for (LocalDate ngay : dsNgayChon) {
                for (CaLamViec caChon : caDuocChon) {
                    dsMaMoi.add(bus.them(maNVChon, ngay, caChon.getMaCa()));
                }
            }
            UiTheme.hienThiThongBao(dlg, "Đã phân công thành công " + dsMaMoi.size() + " ca làm việc!");
            dlg.dispose();
            lamMoiTuCSDL();
        } catch (Exception ex) {
            if (!dsMaMoi.isEmpty()) {
                lamMoiTuCSDL();
            }
            UiTheme.hienThiLoi(dlg, ex);
        }
    }

    private void huyCaDangChon() {
        if (pcDangChon == null) {
            UiTheme.hienThiThongBao(this, "Vui lòng bấm chọn một thẻ nhân viên trên lịch hoặc bấm nút [×] ở góc thẻ để hủy.");
            return;
        }
        xacNhanVaHuyCa(pcDangChon);
    }

    private void xacNhanVaHuyCa(PhanCongCa pc) {
        int xacNhan = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn hủy ca " + pc.getMaPhanCong() + " của " + pc.getNhanVien().getHoTen()
                + " (" + pc.getCaLamViec().getTenCa() + " ngày " + pc.getNgayLam().format(NGAY_FULL) + ")?",
                "Xác nhận hủy ca", JOptionPane.YES_NO_OPTION);
        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }
        final String maPhanCongCu = pc.getMaPhanCong();
        final String maNV = pc.getNhanVien().getMaNV();
        final String hoTenNV = pc.getNhanVien().getHoTen();
        final LocalDate ngayLam = pc.getNgayLam();
        final String maCa = pc.getCaLamViec().getMaCa();
        final String tenCa = pc.getCaLamViec().getTenCa();
        try {
            String maQL = PhienDangNhap.maNVAnToan();
            layPhanCongCaBUS(maQL).huy(maPhanCongCu);
            if (pc.equals(pcDangChon)) {
                pcDangChon = null;
            }
            QuanLyHoanTac.getInstance().ghiNhan(
                    "Hủy ca " + tenCa + " của " + hoTenNV + " (" + ngayLam.format(NGAY_FULL) + ")",
                    () -> {
                        layPhanCongCaBUS(PhienDangNhap.maNVAnToan()).them(maNV, ngayLam, maCa);
                        lamMoiTuCSDL();
                    });
            UiTheme.hienThiThongBao(this,
                    "Đã hủy phân công ca " + maPhanCongCu + " (Nhấn Ctrl + Z để hoàn tác).");
            lamMoiTuCSDL();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }
}