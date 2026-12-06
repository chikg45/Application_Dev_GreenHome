package ui;

import bus.ThongKeBUS;
import dto.ThongKeDTO;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;
import util.PhienDangNhap;

/**
 * Man hinh Tong quan (Dashboard) cua he thong Green Home (Studio Light Mode).
 * Tu dong dieu chinh goc nhin theo vai tro Quan ly (toan cua hang) va Nhan vien ban hang (ca nhan & canh bao ton kho).
 */
public class TongQuanPanel extends JPanel {

    private final String tenNguoiDung;
    private final boolean laQuanLy;
    private final ThongKeBUS thongKeBUS;
    private final Runnable dieuHuongBanHang;
    private final Runnable dieuHuongHoaDon;
    private final Runnable dieuHuongThongKe;
    private final Runnable dieuHuongDoiTra;
    private final Runnable dieuHuongLich;
    private final Runnable dieuHuongSanPhamSapHet;
    private final Runnable dieuHuongSanPhamHetHang;
    private final Runnable dieuHuongKhoSanPham;

    private final JLabel lblKpiDoanhThu = UiTheme.taoNhanTrai("0 đ", 21, Font.BOLD, UiTheme.TEXT_PRIMARY);
    private final JLabel lblKpiTienHoan = UiTheme.taoNhanTrai("0 đ", 21, Font.BOLD, UiTheme.DANGER_RED);
    private final JLabel lblKpiThuan = UiTheme.taoNhanTrai("0 đ", 21, Font.BOLD, UiTheme.BRAND_EMERALD);
    private final JLabel lblKpiSoHD = UiTheme.taoNhanTrai("0", 21, Font.BOLD, UiTheme.WARN_AMBER);
    private final JLabel lblSoChoDuyet = UiTheme.taoNhanTrai("0", 15, Font.BOLD, UiTheme.WARN_AMBER_TEXT);
    private final JLabel lblSoSapHet = UiTheme.taoNhanTrai("0", 15, Font.BOLD, UiTheme.DANGER_RED);
    private final JLabel lblSoSapHetNV = UiTheme.taoNhanTrai("0", 15, Font.BOLD, UiTheme.WARN_AMBER_TEXT);
    private final JLabel lblSoHetHangNV = UiTheme.taoNhanTrai("0", 15, Font.BOLD, UiTheme.DANGER_RED);
    private final JLabel lblTrangThaiTongQuan;

    private final SalesChart pnlBieuDoTongQuan = new SalesChart();
    private final DefaultTableModel mdlGiaoDich = UiTheme.taoModelBang(
            "Hóa đơn", "Khách hàng", "Thực thanh toán", "Thời gian");
    private final JTable tblGiaoDich = new JTable(mdlGiaoDich);
    private final JPanel pnlLichSapToi = UiTheme.taoBoxDoc();
    private volatile boolean dangTaiDuLieu;

    public TongQuanPanel(String tenNguoiDung, boolean laQuanLy, ThongKeBUS thongKeBUS,
                         Runnable dieuHuongBanHang, Runnable dieuHuongHoaDon,
                         Runnable dieuHuongThongKe, Runnable dieuHuongDoiTra,
                         Runnable dieuHuongLich, Runnable dieuHuongSanPhamSapHet,
                         Runnable dieuHuongSanPhamHetHang, Runnable dieuHuongKhoSanPham) {
        this.tenNguoiDung = tenNguoiDung;
        this.laQuanLy = laQuanLy;
        this.thongKeBUS = thongKeBUS != null ? thongKeBUS : new ThongKeBUS();
        this.dieuHuongBanHang = dieuHuongBanHang;
        this.dieuHuongHoaDon = dieuHuongHoaDon;
        this.dieuHuongThongKe = dieuHuongThongKe;
        this.dieuHuongDoiTra = dieuHuongDoiTra;
        this.dieuHuongLich = dieuHuongLich;
        this.dieuHuongSanPhamSapHet = dieuHuongSanPhamSapHet;
        this.dieuHuongSanPhamHetHang = dieuHuongSanPhamHetHang;
        this.dieuHuongKhoSanPham = dieuHuongKhoSanPham;
        this.lblTrangThaiTongQuan = UiTheme.taoNhanTrai(moTaPhamViMacDinh(), 12, Font.PLAIN, UiTheme.TEXT_SUBTLE);

        setLayout(new BorderLayout());
        setBackground(UiTheme.BG_APP);
        taoGiaoDien();
        taiDuLieuTongQuan();
    }

    public TongQuanPanel(String tenNguoiDung, boolean laQuanLy, ThongKeBUS thongKeBUS,
                         Runnable dieuHuongBanHang, Runnable dieuHuongHoaDon,
                         Runnable dieuHuongThongKe, Runnable dieuHuongDoiTra, Runnable dieuHuongLich) {
        this(tenNguoiDung, laQuanLy, thongKeBUS, dieuHuongBanHang, dieuHuongHoaDon,
                dieuHuongThongKe, dieuHuongDoiTra, dieuHuongLich, null, null, null);
    }

    private String moTaPhamViMacDinh() {
        return laQuanLy
                ? "Số liệu toàn cửa hàng theo thời gian thực từ SQL Server (7 ngày gần nhất)"
                : "Số liệu bán hàng cá nhân của bạn từ SQL Server (7 ngày gần nhất)";
    }

    private void taoGiaoDien() {
        JPanel pnlNoiDung = UiTheme.taoBoxDoc();
        pnlNoiDung.setBorder(new EmptyBorder(24, 28, 24, 28));

        pnlNoiDung.add(taoPhanChao());
        pnlNoiDung.add(Box.createVerticalStrut(8));
        pnlNoiDung.add(lblTrangThaiTongQuan);
        pnlNoiDung.add(Box.createVerticalStrut(14));
        pnlNoiDung.add(taoHangKpi());
        pnlNoiDung.add(Box.createVerticalStrut(16));

        JPanel pnlCotPhaiHang1 = laQuanLy ? taoCardCanXuLy() : taoCardCanhBaoVaThaoTacNV();
        JPanel pnlHang1 = taoHangHaiCot(taoCardBieuDo(), pnlCotPhaiHang1, 0.63);
        pnlHang1.setPreferredSize(new Dimension(850, 286));
        pnlHang1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 286));
        pnlHang1.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlNoiDung.add(pnlHang1);
        pnlNoiDung.add(Box.createVerticalStrut(16));

        JPanel pnlHang2 = taoHangHaiCot(taoCardGiaoDichGanDay(), taoCardLichSapToi(), 0.63);
        pnlHang2.setPreferredSize(new Dimension(850, 248));
        pnlHang2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 248));
        pnlHang2.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlNoiDung.add(pnlHang2);
        pnlNoiDung.add(Box.createVerticalStrut(14));

        JPanel pnlChan = new JPanel(new BorderLayout());
        pnlChan.setOpaque(false);
        pnlChan.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlChan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        pnlChan.add(UiTheme.taoNhanTrai("Green Home · Hệ thống quản lý bán hàng tại quầy", 12, Font.PLAIN, UiTheme.TEXT_SUBTLE), BorderLayout.WEST);
        pnlChan.add(UiTheme.taoNhanTrai("Nhấn F1 xem hướng dẫn · F5 làm mới dữ liệu", 12, Font.PLAIN, UiTheme.TEXT_SUBTLE), BorderLayout.EAST);
        pnlNoiDung.add(pnlChan);

        JPanel pnlCanGiua = new JPanel(new GridBagLayout());
        pnlCanGiua.setBackground(UiTheme.BG_APP);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTH;
        pnlCanGiua.add(pnlNoiDung, gbc);

        JScrollPane scrTrang = new JScrollPane(pnlCanGiua);
        scrTrang.setBorder(null);
        scrTrang.getViewport().setBackground(UiTheme.BG_APP);
        scrTrang.getVerticalScrollBar().setUnitIncrement(18);
        scrTrang.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrTrang, BorderLayout.CENTER);
    }

    private JPanel taoPhanChao() {
        JPanel pnlChao = new JPanel(new BorderLayout(12, 0));
        pnlChao.setOpaque(false);
        pnlChao.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel pnlChu = UiTheme.taoBoxDoc();
        pnlChu.add(UiTheme.taoNhanTrai("Xin chào, " + tenNguoiDung, 22, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlChu.add(Box.createVerticalStrut(5));
        pnlChu.add(UiTheme.taoNhanTrai(
                laQuanLy ? "Theo dõi hoạt động toàn cửa hàng và các công việc cần phê duyệt."
                         : "Theo dõi doanh số cá nhân, ca trực và cảnh báo tồn kho tại quầy.",
                13, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlChao.add(pnlChu, BorderLayout.WEST);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");
        btnLamMoi.addActionListener(e -> taiDuLieuTongQuan());
        JButton btnBanHang = UiTheme.taoNutChinh("Bán hàng", new UiIcon("cart", UiTheme.WHITE, 14));
        btnBanHang.addActionListener(e -> {
            if (dieuHuongBanHang != null) {
                dieuHuongBanHang.run();
            }
        });
        pnlNut.add(btnLamMoi);
        pnlNut.add(btnBanHang);
        pnlChao.add(pnlNut, BorderLayout.EAST);
        return pnlChao;
    }

    private JPanel taoHangKpi() {
        JPanel pnlKpis = new JPanel(new GridLayout(1, 4, 14, 0));
        pnlKpis.setOpaque(false);
        pnlKpis.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlKpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));
        if (laQuanLy) {
            pnlKpis.add(taoTheKpi("Doanh thu 7 ngày", lblKpiDoanhThu, "Toàn cửa hàng đã thanh toán", "wallet", UiTheme.ACCENT_BLUE));
            pnlKpis.add(taoTheKpi("Tiền hoàn 7 ngày", lblKpiTienHoan, "Phiếu đổi/trả đã duyệt", "return", UiTheme.DANGER_RED));
            pnlKpis.add(taoTheKpi("Doanh thu thuần", lblKpiThuan, "Doanh thu sau hoàn trả", "chart", UiTheme.BRAND_EMERALD));
            pnlKpis.add(taoTheKpi("Hóa đơn 7 ngày", lblKpiSoHD, "Giao dịch toàn cửa hàng", "clipboard", UiTheme.WARN_AMBER));
        } else {
            pnlKpis.add(taoTheKpi("Doanh số của tôi (7 ngày)", lblKpiDoanhThu, "Hóa đơn do bạn lập", "wallet", UiTheme.ACCENT_BLUE));
            pnlKpis.add(taoTheKpi("Tiền hoàn đã duyệt", lblKpiTienHoan, "Từ phiếu đổi/trả bạn lập", "return", UiTheme.DANGER_RED));
            pnlKpis.add(taoTheKpi("Doanh số thuần của tôi", lblKpiThuan, "Doanh số sau hoàn trả", "chart", UiTheme.BRAND_EMERALD));
            pnlKpis.add(taoTheKpi("Hóa đơn của tôi (7 ngày)", lblKpiSoHD, "Giao dịch bạn đã chốt", "clipboard", UiTheme.WARN_AMBER));
        }
        return pnlKpis;
    }

    /** Tải số liệu thực từ BUS trên luồng nền để không bao giờ làm đứng giao diện khi chuyển tab Tổng quan. */
    public void taiDuLieuTongQuan() {
        if (dangTaiDuLieu) {
            return;
        }
        dangTaiDuLieu = true;
        lblTrangThaiTongQuan.setText("Đang tải số liệu từ SQL Server...");
        String maNV = PhienDangNhap.maNVAnToan();

        Thread luongTai = new Thread(() -> {
            try {
                ThongKeDTO.TongQuan dto = thongKeBUS.taiTongQuan(maNV, laQuanLy);
                SwingUtilities.invokeLater(() -> {
                    capNhatGiaoDienTongQuan(dto);
                    dangTaiDuLieu = false;
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    lblTrangThaiTongQuan.setText("Chưa kết nối được SQL Server: " + ex.getMessage());
                    dangTaiDuLieu = false;
                });
            }
        }, "TongQuan-Loader");
        luongTai.setDaemon(true);
        luongTai.start();
    }

    private void capNhatGiaoDienTongQuan(ThongKeDTO.TongQuan dto) {
        lblKpiDoanhThu.setText(UiTheme.dinhDangTien(dto.getTienBan7Ngay()));
        lblKpiTienHoan.setText(UiTheme.dinhDangTien(dto.getTienHoan7Ngay()));
        lblKpiThuan.setText(UiTheme.dinhDangTien(dto.getDoanhThuThuan7Ngay()));
        lblKpiSoHD.setText(String.valueOf(dto.getSoGiaoDich7Ngay()));
        lblSoChoDuyet.setText(String.valueOf(dto.getSoPhieuChoDuyet()));
        lblSoSapHet.setText(String.valueOf(dto.getSoSanPhamSapHet()));
        lblSoSapHetNV.setText(String.valueOf(dto.getSoSanPhamSapHet()));
        lblSoHetHangNV.setText(String.valueOf(dto.getSoSanPhamHetHang()));
        lblTrangThaiTongQuan.setText(moTaPhamViMacDinh());

        pnlBieuDoTongQuan.capNhatDuLieu(dto.getDoanhThuTheoNgay());

        mdlGiaoDich.setRowCount(0);
        if (dto.getGiaoDichGanDay().isEmpty()) {
            mdlGiaoDich.addRow(new Object[]{"—", "Chưa có giao dịch gần đây", "0 đ", "—"});
        } else {
            for (String[] row : dto.getGiaoDichGanDay()) {
                mdlGiaoDich.addRow(new Object[]{
                    row[0], row[1], UiTheme.dinhDangTien(parseTienAnToan(row[2])), row[3]
                });
            }
        }

        pnlLichSapToi.removeAll();
        if (dto.getLichLamViecSapToi().isEmpty()) {
            pnlLichSapToi.add(UiTheme.taoNhanTrai(
                    laQuanLy ? "Chưa có ca làm việc sắp tới." : "Bạn chưa có ca trực nào được phân công sắp tới.",
                    12, Font.PLAIN, UiTheme.TEXT_MUTED));
        } else {
            Color[] mauCa = {UiTheme.ACCENT_BLUE, UiTheme.WARN_AMBER, UiTheme.BRAND_EMERALD};
            int idx = 0;
            for (String[] ca : dto.getLichLamViecSapToi()) {
                if (idx > 0) {
                    pnlLichSapToi.add(UiTheme.taoDuongKe());
                }
                String ngayNgan = ca[0].length() >= 5 ? ca[0].substring(0, 5) : ca[0];
                pnlLichSapToi.add(taoDongLich(ngayNgan, ca[1], ca[2] + " · " + ca[3], mauCa[idx % mauCa.length]));
                idx++;
            }
        }
        pnlLichSapToi.revalidate();
        pnlLichSapToi.repaint();
    }

    private static BigDecimal parseTienAnToan(String chuoiTien) {
        if (chuoiTien == null || chuoiTien.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(chuoiTien.trim());
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    private JPanel taoTheKpi(String tieuDe, JLabel lblGiaTri, String moTa, String icon, Color mauNhan) {
        UiTheme.RoundedPanel pnlCard = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12, mauNhan);
        pnlCard.setLayout(new BorderLayout(8, 0));
        pnlCard.setBorder(new EmptyBorder(16, 16, 14, 14));

        JPanel pnlChu = UiTheme.taoBoxDoc();
        pnlChu.add(UiTheme.taoNhanTrai(tieuDe, 12, Font.BOLD, UiTheme.TEXT_MUTED));
        pnlChu.add(Box.createVerticalStrut(8));
        pnlChu.add(lblGiaTri);
        pnlChu.add(Box.createVerticalStrut(6));
        pnlChu.add(UiTheme.taoNhanTrai(moTa, 12, Font.PLAIN, UiTheme.TEXT_SUBTLE));
        pnlCard.add(pnlChu, BorderLayout.CENTER);

        JLabel lblIcon = new JLabel(new UiIcon(icon, mauNhan, 17));
        lblIcon.setVerticalAlignment(SwingConstants.TOP);
        pnlCard.add(lblIcon, BorderLayout.EAST);
        return pnlCard;
    }

    private JPanel taoHangHaiCot(JPanel pnlTrai, JPanel pnlPhai, double tiLeTrai) {
        JPanel pnlHang = new JPanel(new GridBagLayout());
        pnlHang.setOpaque(false);
        pnlTrai.setPreferredSize(new Dimension(0, 220));
        pnlPhai.setPreferredSize(new Dimension(0, 220));
        pnlTrai.setMinimumSize(new Dimension(0, 0));
        pnlPhai.setMinimumSize(new Dimension(0, 0));

        GridBagConstraints gbcTrai = new GridBagConstraints();
        gbcTrai.gridx = 0;
        gbcTrai.gridy = 0;
        gbcTrai.weightx = tiLeTrai;
        gbcTrai.weighty = 1;
        gbcTrai.fill = GridBagConstraints.BOTH;
        gbcTrai.insets = new Insets(0, 0, 0, 8);
        pnlHang.add(pnlTrai, gbcTrai);

        GridBagConstraints gbcPhai = new GridBagConstraints();
        gbcPhai.gridx = 1;
        gbcPhai.gridy = 0;
        gbcPhai.weightx = 1 - tiLeTrai;
        gbcPhai.weighty = 1;
        gbcPhai.fill = GridBagConstraints.BOTH;
        gbcPhai.insets = new Insets(0, 8, 0, 0);
        pnlHang.add(pnlPhai, gbcPhai);
        return pnlHang;
    }

    private JPanel taoCardBieuDo() {
        UiTheme.RoundedPanel pnlCard = laQuanLy
                ? taoSection("Doanh thu 7 ngày gần nhất", "Tổng giá trị hóa đơn toàn cửa hàng theo ngày",
                        "Chi tiết", () -> { if (dieuHuongThongKe != null) dieuHuongThongKe.run(); })
                : taoSection("Doanh số cá nhân 7 ngày gần nhất", "Tổng giá trị hóa đơn do bạn lập theo ngày",
                        null, null);
        pnlCard.add(pnlBieuDoTongQuan, BorderLayout.CENTER);
        return pnlCard;
    }

    private JPanel taoCardCanXuLy() {
        UiTheme.RoundedPanel pnlCard = taoSection("Cần xử lý", "Công việc đang chờ Quản lý", "Xem tất cả",
                () -> { if (dieuHuongDoiTra != null) dieuHuongDoiTra.run(); });
        JPanel pnlDanhSach = UiTheme.taoBoxDoc();
        pnlDanhSach.setBorder(new EmptyBorder(6, 0, 0, 0));
        pnlDanhSach.add(taoMucCanXuLy("Phiếu đổi / trả chờ duyệt", "Cần Quản lý kiểm tra và phê duyệt",
                "clipboard", UiTheme.WARN_AMBER, lblSoChoDuyet,
                () -> { if (dieuHuongDoiTra != null) dieuHuongDoiTra.run(); }));
        pnlDanhSach.add(UiTheme.taoDuongKe());
        pnlDanhSach.add(taoMucCanXuLy("Sản phẩm sắp hết hàng", "Tồn sẵn bán chạm ngưỡng cảnh báo",
                "box", UiTheme.DANGER_RED, lblSoSapHet, dieuHuongSanPhamSapHet));
        pnlCard.add(pnlDanhSach, BorderLayout.CENTER);
        return pnlCard;
    }

    private JPanel taoCardCanhBaoVaThaoTacNV() {
        UiTheme.RoundedPanel pnlCard = taoSection("Cảnh báo tồn kho & Thao tác nhanh",
                "Bấm vào cảnh báo để lọc nhanh danh sách sản phẩm", "Kho SP", dieuHuongKhoSanPham);
        JPanel pnlDanhSach = UiTheme.taoBoxDoc();
        pnlDanhSach.setBorder(new EmptyBorder(2, 0, 0, 0));

        pnlDanhSach.add(taoMucCanXuLyNho("Sản phẩm sắp hết hàng", "Chạm ngưỡng tồn tối thiểu",
                "box", UiTheme.WARN_AMBER, lblSoSapHetNV, dieuHuongSanPhamSapHet));
        pnlDanhSach.add(UiTheme.taoDuongKe());
        pnlDanhSach.add(taoMucCanXuLyNho("Sản phẩm đã hết hàng", "Tồn sẵn bán = 0, báo khách khi hỏi",
                "box", UiTheme.DANGER_RED, lblSoHetHangNV, dieuHuongSanPhamHetHang));
        pnlDanhSach.add(Box.createVerticalStrut(6));
        pnlDanhSach.add(taoNutThaoTacNhanh("Tiếp nhận / Tra cứu đổi trả", "Lập phiếu đổi trả trong hạn 7 ngày",
                "return", UiTheme.BRAND_EMERALD, dieuHuongDoiTra));
        pnlDanhSach.add(Box.createVerticalStrut(6));
        pnlDanhSach.add(taoNutThaoTacNhanh("Tra cứu hóa đơn đã lập", "Xem chi tiết và in lại hóa đơn",
                "clipboard", UiTheme.ACCENT_BLUE, dieuHuongHoaDon));

        pnlCard.add(pnlDanhSach, BorderLayout.CENTER);
        return pnlCard;
    }

    private JPanel taoMucCanXuLyNho(String tieuDe, String moTa, String icon, Color mau, JLabel lblDem, Runnable khiClick) {
        JPanel pnlMuc = new JPanel(new BorderLayout(10, 0));
        pnlMuc.setOpaque(false);
        pnlMuc.setBorder(new EmptyBorder(6, 4, 6, 4));
        pnlMuc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        ganSuKienClick(pnlMuc, khiClick);
        pnlMuc.add(new JLabel(new UiIcon(icon, mau, 16)), BorderLayout.WEST);

        JPanel pnlGiua = UiTheme.taoBoxDoc();
        pnlGiua.add(UiTheme.taoNhanTrai(tieuDe, 12, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlGiua.add(UiTheme.taoNhanTrai(moTa, 11, Font.PLAIN, UiTheme.TEXT_SUBTLE));
        pnlMuc.add(pnlGiua, BorderLayout.CENTER);
        pnlMuc.add(lblDem, BorderLayout.EAST);
        return pnlMuc;
    }

    private JPanel taoNutThaoTacNhanh(String tieuDe, String moTa, String icon, Color mau, Runnable hanhDong) {
        UiTheme.RoundedPanel pnlItem = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE_ALT, UiTheme.BORDER, 8);
        pnlItem.setLayout(new BorderLayout(10, 0));
        pnlItem.setBorder(new EmptyBorder(6, 10, 6, 10));
        pnlItem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pnlItem.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pnlItem.add(new JLabel(new UiIcon(icon, mau, 16)), BorderLayout.WEST);

        JPanel pnlChu = UiTheme.taoBoxDoc();
        pnlChu.add(UiTheme.taoNhanTrai(tieuDe, 12, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlChu.add(UiTheme.taoNhanTrai(moTa, 11, Font.PLAIN, UiTheme.TEXT_SUBTLE));
        pnlItem.add(pnlChu, BorderLayout.CENTER);
        pnlItem.add(new JLabel(new UiIcon("arrow", UiTheme.TEXT_MUTED, 12)), BorderLayout.EAST);

        pnlItem.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                pnlItem.setNen(UiTheme.BG_ROW_SELECTED);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                pnlItem.setNen(UiTheme.BG_SURFACE_ALT);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (hanhDong != null) {
                    hanhDong.run();
                }
            }
        });
        return pnlItem;
    }

    private JPanel taoMucCanXuLy(String tieuDe, String moTa, String icon, Color mau, JLabel lblDem, Runnable khiClick) {
        JPanel pnlMuc = new JPanel(new BorderLayout(10, 0));
        pnlMuc.setOpaque(false);
        pnlMuc.setBorder(new EmptyBorder(12, 4, 12, 4));
        pnlMuc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        ganSuKienClick(pnlMuc, khiClick);
        pnlMuc.add(new JLabel(new UiIcon(icon, mau, 18)), BorderLayout.WEST);

        JPanel pnlGiua = UiTheme.taoBoxDoc();
        pnlGiua.add(UiTheme.taoNhanTrai(tieuDe, 13, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlGiua.add(Box.createVerticalStrut(4));
        pnlGiua.add(UiTheme.taoNhanTrai(moTa, 12, Font.PLAIN, UiTheme.TEXT_SUBTLE));
        pnlMuc.add(pnlGiua, BorderLayout.CENTER);
        pnlMuc.add(lblDem, BorderLayout.EAST);
        return pnlMuc;
    }

    private static void ganSuKienClick(JPanel pnl, Runnable khiClick) {
        if (khiClick == null) {
            return;
        }
        pnl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pnl.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                khiClick.run();
            }
        });
    }

    private JPanel taoCardGiaoDichGanDay() {
        String moTa = laQuanLy ? "5 hóa đơn mới nhất toàn cửa hàng" : "5 hóa đơn mới nhất của bạn";
        UiTheme.RoundedPanel pnlCard = taoSection("Giao dịch gần đây", moTa,
                "Tra cứu", () -> { if (dieuHuongHoaDon != null) dieuHuongHoaDon.run(); });
        UiTheme.dinhDangBang(tblGiaoDich);
        tblGiaoDich.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int r = tblGiaoDich.getSelectedRow();
                    if (r >= 0) {
                        String maHD = String.valueOf(mdlGiaoDich.getValueAt(tblGiaoDich.convertRowIndexToModel(r), 0));
                        if (maHD != null && !maHD.isBlank()) {
                            MainFrame.thucHienTaiTrang(TongQuanPanel.this, "Hóa đơn", page -> {
                                ((HoaDonPanel) page).moHoaDonTheoMa(maHD);
                                return null;
                            });
                        }
                    }
                }
            }
        });
        pnlCard.add(UiTheme.bocScrollPane(tblGiaoDich), BorderLayout.CENTER);
        return pnlCard;
    }

    private JPanel taoCardLichSapToi() {
        String tieuDe = laQuanLy ? "Lịch làm việc sắp tới" : "Ca làm việc sắp tới của tôi";
        String moTa = laQuanLy ? "Các ca đã phân công từ hôm nay" : "Lịch trực của bạn từ hôm nay";
        UiTheme.RoundedPanel pnlCard = taoSection(tieuDe, moTa,
                "Xem lịch", () -> { if (dieuHuongLich != null) dieuHuongLich.run(); });
        pnlLichSapToi.setBorder(new EmptyBorder(4, 0, 0, 0));
        pnlCard.add(pnlLichSapToi, BorderLayout.CENTER);
        return pnlCard;
    }

    private JPanel taoDongLich(String ngay, String nhanVien, String ca, Color mau) {
        JPanel pnlDong = new JPanel(new BorderLayout(10, 0));
        pnlDong.setOpaque(false);
        pnlDong.setBorder(new EmptyBorder(8, 0, 8, 0));
        pnlDong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JLabel lblNgay = UiTheme.taoNhanTrai("<html><center>" + ngay.replace("/", "<br>") + "</center></html>",
                12, Font.BOLD, UiTheme.DATE_BADGE_FG);
        lblNgay.setHorizontalAlignment(SwingConstants.CENTER);
        lblNgay.setPreferredSize(new Dimension(42, 44));
        lblNgay.setOpaque(true);
        lblNgay.setBackground(UiTheme.DATE_BADGE_BG);
        lblNgay.setBorder(new LineBorder(UiTheme.DATE_BADGE_BORDER, 1, true));
        pnlDong.add(lblNgay, BorderLayout.WEST);

        JPanel pnlThongTin = UiTheme.taoBoxDoc();
        pnlThongTin.add(UiTheme.taoNhanTrai(nhanVien, 13, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlThongTin.add(Box.createVerticalStrut(4));
        pnlThongTin.add(UiTheme.taoNhanTrai(ca, 12, Font.PLAIN, UiTheme.TEXT_MUTED));
        pnlDong.add(pnlThongTin, BorderLayout.CENTER);
        pnlDong.add(UiTheme.taoNhanTrai("●", 13, Font.BOLD, mau), BorderLayout.EAST);
        return pnlDong;
    }

    private UiTheme.RoundedPanel taoSection(String tieuDe, String moTa, String tenNut, Runnable hanhDong) {
        UiTheme.RoundedPanel pnlCard = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlCard.setLayout(new BorderLayout(0, 10));
        pnlCard.setBorder(new EmptyBorder(16, 16, 14, 16));

        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setOpaque(false);
        JPanel pnlNhan = UiTheme.taoBoxDoc();
        pnlNhan.add(UiTheme.taoNhanTrai(tieuDe, 14, Font.BOLD, UiTheme.TEXT_PRIMARY));
        pnlNhan.add(Box.createVerticalStrut(3));
        pnlNhan.add(UiTheme.taoNhanTrai(moTa, 12, Font.PLAIN, UiTheme.TEXT_SUBTLE));
        pnlDau.add(pnlNhan, BorderLayout.WEST);

        if (tenNut != null && hanhDong != null) {
            JButton btnNho = UiTheme.taoNutNho(tenNut, new UiIcon("arrow", UiTheme.TEXT_HEADER, 12));
            btnNho.addActionListener(e -> hanhDong.run());
            pnlDau.add(btnNho, BorderLayout.EAST);
        }

        pnlCard.add(pnlDau, BorderLayout.NORTH);
        return pnlCard;
    }

    /** Bieu do doanh thu cot + duong xu huong ve tren nen trang Studio Light Mode. */
    private static class SalesChart extends JPanel {
        private Map<String, Long> duLieu = new LinkedHashMap<>();

        SalesChart() {
            setOpaque(true);
            setBackground(UiTheme.BG_SURFACE);
        }

        void capNhatDuLieu(Map<String, Long> moi) {
            this.duLieu = new LinkedHashMap<>(moi);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D p = (Graphics2D) g.create();
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int left = 56;
            int top = 22;
            int right = getWidth() - 18;
            int bottom = getHeight() - 32;
            if (right <= left || bottom <= top) {
                p.dispose();
                return;
            }
            long maxVal = 1_000_000L;
            for (Long v : duLieu.values()) {
                if (v != null && v > maxVal) maxVal = v;
            }
            p.setFont(UiTheme.font(11, Font.PLAIN));
            for (int i = 0; i <= 4; i++) {
                int y = bottom - (bottom - top) * i / 4;
                p.setColor(UiTheme.BORDER);
                p.drawLine(left, y, right, y);
                p.setColor(UiTheme.TEXT_MUTED);
                long moc = maxVal * i / 4;
                String nhan = (moc >= 1_000_000) ? String.format("%.1f tr", moc / 1_000_000.0) : (moc / 1000 + "k");
                p.drawString(i == 0 ? "0" : nhan, 4, y + 4);
            }
            if (!duLieu.isEmpty()) {
                int width = right - left;
                int count = duLieu.size();
                int[] xs = new int[count];
                int[] ys = new int[count];
                int idx = 0;
                for (Map.Entry<String, Long> entry : duLieu.entrySet()) {
                    int x = left + (int) ((idx + 0.5) * width / count);
                    long val = entry.getValue() == null ? 0L : entry.getValue();
                    int height = (int) ((bottom - top) * ((double) val / maxVal));
                    xs[idx] = x;
                    ys[idx] = bottom - height;
                    if (height > 0) {
                        p.setColor(UiTheme.BRAND_EMERALD);
                        p.fillRoundRect(x - 13, bottom - height, 26, height, 6, 6);
                    }
                    p.setColor(UiTheme.TEXT_MUTED);
                    int textWidth = p.getFontMetrics().stringWidth(entry.getKey());
                    p.drawString(entry.getKey(), x - textWidth / 2, bottom + 18);
                    idx++;
                }
                if (count > 1) {
                    Path2D line = new Path2D.Double();
                    line.moveTo(xs[0], ys[0]);
                    for (int i = 1; i < count; i++) line.lineTo(xs[i], ys[i]);
                    p.setColor(UiTheme.ACCENT_BLUE);
                    p.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    p.draw(line);
                    for (int i = 0; i < count; i++) {
                        p.setColor(UiTheme.WHITE);
                        p.fillOval(xs[i] - 4, ys[i] - 4, 8, 8);
                        p.setColor(UiTheme.ACCENT_BLUE);
                        p.drawOval(xs[i] - 4, ys[i] - 4, 8, 8);
                    }
                }
            }
            p.dispose();
        }
    }
}
