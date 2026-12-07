package ui;

import bus.KhuyenMaiBUS;
import entity.SanPham;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import ui.theme.UiTheme;

/**
 * Bo loc tieu chi va chon san pham ap dung khuyen mai (Studio Light Mode).
 * Ho tro chon theo Danh muc, Thuong hieu, Khoang gia niem yet, Ton kha dung toi thieu.
 */
public class BoChonSanPhamKMPanel extends JPanel {

    private final KhuyenMaiBUS khuyenMaiBUS;
    private final List<SanPham> dsSanPhamGoc = new ArrayList<>();
    private final Map<String, String> tenSanPham = new LinkedHashMap<>();
    private final Set<String> tapMaDaChon = new LinkedHashSet<>();
    private final List<String> dsMaKetQua = new ArrayList<>();
    private final List<String> dsMaHienTai = new ArrayList<>();
    private final List<String> dsMaDanhMuc = new ArrayList<>();
    private final List<String> dsMaThuongHieu = new ArrayList<>();

    private final JTextField txtTuKhoa = new JTextField();
    private final JComboBox<String> cmbDanhMuc = new JComboBox<>();
    private final JComboBox<String> cmbThuongHieu = new JComboBox<>();
    private final JTextField txtGiaTu = new JTextField();
    private final JTextField txtGiaDen = new JTextField();
    private final JTextField txtTonToiThieu = new JTextField();
    private final JLabel lblGiaTu = UiTheme.taoNhan("Giá niêm yết từ (đ)", 11, Font.BOLD, UiTheme.TEXT_MUTED);
    private final JLabel lblGiaDen = UiTheme.taoNhan("Đến giá (đ)", 11, Font.BOLD, UiTheme.TEXT_MUTED);
    private final JLabel lblTonToiThieu = UiTheme.taoNhan("Tồn kho sẵn >=", 11, Font.BOLD, UiTheme.TEXT_MUTED);
    private Runnable khiThayDoiChon;

    private final DefaultListModel<String> mdlKetQua = new DefaultListModel<>();
    private final DefaultListModel<String> mdlDaChon = new DefaultListModel<>();
    private final JList<String> lstKetQua = new JList<>(mdlKetQua);
    private final JList<String> lstDaChon = new JList<>(mdlDaChon);
    private final JLabel lblKetQua = UiTheme.taoNhan("Kết quả khớp tiêu chí (0)", 12, Font.BOLD, UiTheme.TEXT_MUTED);
    private final JLabel lblSoDaChon = UiTheme.taoNhan("Đã chọn áp dụng: 0", 12, Font.BOLD, UiTheme.BRAND_EMERALD_DARK);

    public BoChonSanPhamKMPanel(KhuyenMaiBUS khuyenMaiBUS, Map<String, String> danhMuc,
                                Map<String, String> thuongHieu, List<String> banDau) {
        super(new BorderLayout(0, 8));
        setOpaque(false);
        this.khuyenMaiBUS = khuyenMaiBUS;
        if (banDau != null) {
            tapMaDaChon.addAll(banDau);
        }

        cmbDanhMuc.addItem("Tất cả danh mục");
        dsMaDanhMuc.add(null);
        for (Map.Entry<String, String> entry : danhMuc.entrySet()) {
            dsMaDanhMuc.add(entry.getKey());
            cmbDanhMuc.addItem(entry.getValue());
        }

        cmbThuongHieu.addItem("Tất cả thương hiệu");
        dsMaThuongHieu.add(null);
        for (Map.Entry<String, String> entry : thuongHieu.entrySet()) {
            dsMaThuongHieu.add(entry.getKey());
            cmbThuongHieu.addItem(entry.getValue());
        }

        add(taoKhungTieuChi(), BorderLayout.NORTH);

        lstKetQua.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        lstDaChon.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        UiTheme.dinhDangDanhSach(lstKetQua);
        UiTheme.dinhDangDanhSach(lstDaChon);

        JPanel pnlHaiCot = new JPanel(new GridLayout(1, 2, 10, 0));
        pnlHaiCot.setOpaque(false);
        pnlHaiCot.add(taoCotDanhSach(lblKetQua, lstKetQua));
        pnlHaiCot.add(taoCotDanhSach(lblSoDaChon, lstDaChon));
        add(pnlHaiCot, BorderLayout.CENTER);

        JButton btnThem = UiTheme.taoNutPhu("Thêm dòng →");
        JButton btnGo = UiTheme.taoNutPhu("← Gỡ dòng");
        JButton btnBoHet = UiTheme.taoNutNguyHiem("Bỏ chọn hết");
        btnThem.addActionListener(e -> themDaChon());
        btnGo.addActionListener(e -> goDaChon());
        btnBoHet.addActionListener(e -> {
            tapMaDaChon.clear();
            capNhatDanhSachDaChon();
        });

        JPanel pnlDieuKhien = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlDieuKhien.setOpaque(false);
        pnlDieuKhien.add(btnThem);
        pnlDieuKhien.add(btnGo);
        pnlDieuKhien.add(btnBoHet);
        add(pnlDieuKhien, BorderLayout.SOUTH);

        lstKetQua.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    themDaChon();
                }
            }
        });
        lstDaChon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    goDaChon();
                }
            }
        });

        try {
            dsSanPhamGoc.addAll(khuyenMaiBUS.layDanhSachSanPhamGoc());
            for (SanPham sp : dsSanPhamGoc) {
                tenSanPham.put(sp.getMaSP(), sp.getTenSP());
            }
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
        }
        capNhatDanhSachDaChon();
        taiLaiKetQua();
    }

    private JPanel taoKhungTieuChi() {
        UiTheme.RoundedPanel pnlKhung = new UiTheme.RoundedPanel(UiTheme.BG_HEADER, UiTheme.BORDER, 10);
        pnlKhung.setLayout(new BorderLayout(0, 8));
        pnlKhung.setBorder(new EmptyBorder(10, 12, 10, 12));

        UiTheme.dinhDangInput(txtTuKhoa);
        UiTheme.dinhDangComboBox(cmbDanhMuc);
        UiTheme.dinhDangComboBox(cmbThuongHieu);
        UiTheme.dinhDangInput(txtGiaTu);
        UiTheme.dinhDangInput(txtGiaDen);
        UiTheme.dinhDangInput(txtTonToiThieu);
        txtTuKhoa.setToolTipText("Từ khóa tên, mã hoặc model SP");
        txtGiaTu.setToolTipText("Giá niêm yết từ (VNĐ), bỏ trống nếu không giới hạn");
        txtGiaDen.setToolTipText("Giá niêm yết đến (VNĐ), bỏ trống nếu không giới hạn");
        txtTonToiThieu.setToolTipText("Tồn kho sẵn bán >= số này (vd: 10 để xả hàng tồn nhiều)");

        JPanel pnlHang1 = new JPanel(new GridLayout(1, 3, 8, 0));
        pnlHang1.setOpaque(false);
        pnlHang1.add(taoTruongNho("Từ khóa SP", txtTuKhoa));
        pnlHang1.add(taoTruongNho("Danh mục", cmbDanhMuc));
        pnlHang1.add(taoTruongNho("Thương hiệu", cmbThuongHieu));

        JPanel pnlHang2 = new JPanel(new GridLayout(1, 3, 8, 0));
        pnlHang2.setOpaque(false);
        pnlHang2.add(taoTruongNho(lblGiaTu, txtGiaTu));
        pnlHang2.add(taoTruongNho(lblGiaDen, txtGiaDen));
        pnlHang2.add(taoTruongNho(lblTonToiThieu, txtTonToiThieu));

        UiTheme.khiThayDoiText(txtGiaTu, this::kiemTraBoLocTrucTiep);
        UiTheme.khiThayDoiText(txtGiaDen, this::kiemTraBoLocTrucTiep);
        UiTheme.khiThayDoiText(txtTonToiThieu, this::kiemTraBoLocTrucTiep);

        JPanel pnlNutTieuChi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutTieuChi.setOpaque(false);
        JButton btnDatLai = UiTheme.taoNutPhu("Đặt lại");
        JButton btnLoc = UiTheme.taoNutChinh("Lọc danh sách");

        btnDatLai.addActionListener(e -> {
            txtTuKhoa.setText("");
            cmbDanhMuc.setSelectedIndex(0);
            cmbThuongHieu.setSelectedIndex(0);
            txtGiaTu.setText("");
            txtGiaDen.setText("");
            txtTonToiThieu.setText("");
            kiemTraBoLocTrucTiep();
            taiLaiKetQua();
        });
        btnLoc.addActionListener(e -> taiLaiKetQua());

        cmbDanhMuc.addActionListener(e -> taiLaiKetQua());
        cmbThuongHieu.addActionListener(e -> taiLaiKetQua());

        pnlNutTieuChi.add(btnDatLai);
        pnlNutTieuChi.add(btnLoc);

        JPanel pnlNoi = new JPanel(new GridLayout(2, 1, 0, 6));
        pnlNoi.setOpaque(false);
        pnlNoi.add(pnlHang1);
        pnlNoi.add(pnlHang2);

        pnlKhung.add(UiTheme.taoNhan("Bộ lọc tìm sản phẩm (lọc rồi tự chọn sản phẩm bên dưới để thêm):",
                12, Font.BOLD, UiTheme.BRAND_EMERALD_DARK), BorderLayout.NORTH);
        pnlKhung.add(pnlNoi, BorderLayout.CENTER);
        pnlKhung.add(pnlNutTieuChi, BorderLayout.SOUTH);
        return pnlKhung;
    }

    private JPanel taoTruongNho(String nhan, java.awt.Component comp) {
        return taoTruongNho(UiTheme.taoNhan(nhan, 11, Font.BOLD, UiTheme.TEXT_MUTED), comp);
    }

    private JPanel taoTruongNho(JLabel lblNhan, java.awt.Component comp) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setOpaque(false);
        p.add(lblNhan, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private JPanel taoCotDanhSach(JLabel lblTieuDe, JList<String> lst) {
        JPanel pnl = new JPanel(new BorderLayout(0, 4));
        pnl.setOpaque(false);
        pnl.add(lblTieuDe, BorderLayout.NORTH);
        JScrollPane scr = UiTheme.bocScrollPane(lst);
        scr.setPreferredSize(new Dimension(260, 155));
        pnl.add(scr, BorderLayout.CENTER);
        return pnl;
    }

    private boolean kiemTraBoLocTrucTiep() {
        String loiGiaTu = KhuyenMaiBUS.kiemTraGiaLoc(txtGiaTu.getText());
        String loiGiaDen = KhuyenMaiBUS.kiemTraGiaLoc(txtGiaDen.getText());
        if (loiGiaDen == null) {
            loiGiaDen = KhuyenMaiBUS.kiemTraKhoangGiaLoc(txtGiaTu.getText(), txtGiaDen.getText());
        }
        String loiTon = KhuyenMaiBUS.kiemTraTonLoc(txtTonToiThieu.getText());

        UiTheme.datTrangThaiLoi(txtGiaTu, lblGiaTu, "Giá niêm yết từ (đ)", loiGiaTu);
        UiTheme.datTrangThaiLoi(txtGiaDen, lblGiaDen, "Đến giá (đ)", loiGiaDen);
        UiTheme.datTrangThaiLoi(txtTonToiThieu, lblTonToiThieu, "Tồn kho sẵn >=", loiTon);
        return loiGiaTu == null && loiGiaDen == null && loiTon == null;
    }

    private boolean taiLaiKetQua() {
        if (!kiemTraBoLocTrucTiep()) {
            return false;
        }
        try {
            String maDM = dsMaDanhMuc.get(cmbDanhMuc.getSelectedIndex());
            String maTH = dsMaThuongHieu.get(cmbThuongHieu.getSelectedIndex());
            Double giaTu = docSoThucTuyChon(txtGiaTu.getText(), "Giá từ");
            Double giaDen = docSoThucTuyChon(txtGiaDen.getText(), "Giá đến");
            Integer tonMin = docSoNguyenTuyChon(txtTonToiThieu.getText(), "Tồn kho tối thiểu");

            List<SanPham> dsKhop = khuyenMaiBUS.locTrenNguonSanPham(
                    dsSanPhamGoc, txtTuKhoa.getText(), maDM, maTH, giaTu, giaDen, tonMin);
            dsMaKetQua.clear();
            mdlKetQua.clear();
            for (SanPham sp : dsKhop) {
                tenSanPham.put(sp.getMaSP(), sp.getTenSP());
                dsMaKetQua.add(sp.getMaSP());
                mdlKetQua.addElement(sp.getMaSP() + " — " + sp.getTenSP()
                        + " (" + UiTheme.dinhDangTien(sp.getGiaNiemYet())
                        + " | Tồn: " + sp.getSoLuongCoTheBan() + ")");
            }
            lblKetQua.setText("Kết quả khớp tiêu chí (" + dsKhop.size() + ")");
            return true;
        } catch (RuntimeException ex) {
            UiTheme.hienThiLoi(this, ex);
            return false;
        }
    }

    private Double docSoThucTuyChon(String text, String tenTruong) {
        String s = text == null ? "" : text.trim().replace(",", "").replace(".", "");
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(tenTruong + " phải là số nguyên dương (vd: 5000000).");
        }
    }

    private Integer docSoNguyenTuyChon(String text, String tenTruong) {
        String s = text == null ? "" : text.trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(tenTruong + " phải là số nguyên không âm.");
        }
    }

    private void themDaChon() {
        for (int index : lstKetQua.getSelectedIndices()) {
            tapMaDaChon.add(dsMaKetQua.get(index));
        }
        capNhatDanhSachDaChon();
    }

    private void goDaChon() {
        for (int index : lstDaChon.getSelectedIndices()) {
            tapMaDaChon.remove(dsMaHienTai.get(index));
        }
        capNhatDanhSachDaChon();
    }

    private void capNhatDanhSachDaChon() {
        dsMaHienTai.clear();
        mdlDaChon.clear();
        for (String id : tapMaDaChon) {
            dsMaHienTai.add(id);
            mdlDaChon.addElement(id + " — " + tenSanPham.getOrDefault(id, "(chưa có tên)"));
        }
        lblSoDaChon.setText("Đã chọn áp dụng (" + tapMaDaChon.size() + ")");
        if (khiThayDoiChon != null) {
            khiThayDoiChon.run();
        }
    }

    public void setKhiThayDoiChon(Runnable khiThayDoiChon) {
        this.khiThayDoiChon = khiThayDoiChon;
    }

    public List<String> layDanhSachMaDaChon() {
        return new ArrayList<>(tapMaDaChon);
    }
}
