package ui;

import bus.BanHangBUS;
import dto.GioHangDTO;
import entity.KhachHang;
import entity.SanPham;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import ui.theme.UiTheme;
import util.HoTroPhimTat;

/**
 * Khung chứa 3 màn hình Bán hàng tại quầy bằng CardLayout (UC001 - Studio Light Mode):
 * Bước 1: Chọn sản phẩm -> Bước 2: Khách hàng & Khuyến mãi -> Bước 3: Thanh toán.
 */
public class BanHangPanel extends JPanel implements HoTroPhimTat {

    private static final String CARD_CHON_SP = "BUOC_1";
    private static final String CARD_KHACH_KM = "BUOC_2";
    private static final String CARD_THANH_TOAN = "BUOC_3";

    private final BanHangBUS banHangBUS = new BanHangBUS();
    private final GioHangDTO gioHang = new GioHangDTO();
    private final List<SanPham> dsTatCaSanPham = new ArrayList<>();
    private final List<KhachHang> dsTatCaKhachHang = new ArrayList<>();

    private final CardLayout crdBuoc = new CardLayout();
    private final JPanel pnlNoiDungBuoc = new JPanel(crdBuoc);
    private final JLabel lblBuoc1 = UiTheme.taoNhan("1. Chọn sản phẩm", 13, Font.BOLD, UiTheme.ACCENT_BLUE);
    private final JLabel lblBuoc2 = UiTheme.taoNhan("2. Khách hàng & Khuyến mãi", 13, Font.PLAIN, UiTheme.TEXT_MUTED);
    private final JLabel lblBuoc3 = UiTheme.taoNhan("3. Thanh toán", 13, Font.PLAIN, UiTheme.TEXT_MUTED);

    private final ChonSanPhamPanel pnlChonSanPham;
    private final KhachHangKhuyenMaiPanel pnlKhachHangKhuyenMai;
    private final ThanhToanPanel pnlThanhToan;
    private String buocHienTai = CARD_CHON_SP;

    public BanHangPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_APP);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        pnlChonSanPham = new ChonSanPhamPanel(gioHang, dsTatCaSanPham, this::moBuoc2);
        pnlKhachHangKhuyenMai = new KhachHangKhuyenMaiPanel(
                banHangBUS, gioHang, dsTatCaSanPham, dsTatCaKhachHang, this::moBuoc1, this::moBuoc3);
        pnlThanhToan = new ThanhToanPanel(banHangBUS, gioHang, this::moBuoc2, this::xuLyThanhToanXong);

        taoGiaoDien();
        lamMoiDuLieu();
    }

    @Override
    public void phimThemMoi() {
        if (CARD_CHON_SP.equals(buocHienTai)) {
            pnlChonSanPham.themSanPhamDangChonVaoGio();
        }
    }

    @Override
    public void phimTimKiem() {
        if (CARD_CHON_SP.equals(buocHienTai)) {
            pnlChonSanPham.duaConTroVeOQuetMa();
        }
    }

    @Override
    public void phimLamMoi() {
        lamMoiToanBoDon();
    }

    @Override
    public void phimXoa() {
        if (CARD_CHON_SP.equals(buocHienTai)) {
            pnlChonSanPham.xoaMonDangChon();
        }
    }

    @Override
    public void phimLuuHoacThanhToan() {
        if (CARD_CHON_SP.equals(buocHienTai) && !gioHang.isRong()) {
            moBuoc2();
        } else if (CARD_KHACH_KM.equals(buocHienTai)) {
            moBuoc3();
        } else if (CARD_THANH_TOAN.equals(buocHienTai)) {
            pnlThanhToan.xacNhanThanhToan();
        }
    }

    private void taoGiaoDien() {
        JPanel pnlDau = new JPanel(new BorderLayout(0, 8));
        pnlDau.setOpaque(false);

        JPanel pnlTren = new JPanel(new BorderLayout());
        pnlTren.setOpaque(false);
        pnlTren.add(UiTheme.taoNhan("Bán hàng tại quầy", 22, Font.BOLD, UiTheme.TEXT_PRIMARY), BorderLayout.WEST);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnHuyDon = UiTheme.taoNutNguyHiem("Hủy đơn");
        JButton btnLamMoi = UiTheme.taoNutPhu("Làm mới");
        btnHuyDon.addActionListener(e -> huyDonHienTai());
        btnLamMoi.addActionListener(e -> lamMoiToanBoDon());
        pnlNut.add(btnHuyDon);
        pnlNut.add(btnLamMoi);
        pnlTren.add(pnlNut, BorderLayout.EAST);
        pnlDau.add(pnlTren, BorderLayout.NORTH);

        UiTheme.RoundedPanel pnlBuoc = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 10);
        pnlBuoc.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 8));
        pnlBuoc.add(lblBuoc1);
        pnlBuoc.add(UiTheme.taoNhan("›", 14, Font.BOLD, UiTheme.TEXT_SUBTLE));
        pnlBuoc.add(lblBuoc2);
        pnlBuoc.add(UiTheme.taoNhan("›", 14, Font.BOLD, UiTheme.TEXT_SUBTLE));
        pnlBuoc.add(lblBuoc3);
        pnlDau.add(pnlBuoc, BorderLayout.SOUTH);

        add(pnlDau, BorderLayout.NORTH);

        pnlNoiDungBuoc.setOpaque(false);
        pnlNoiDungBuoc.add(pnlChonSanPham, CARD_CHON_SP);
        pnlNoiDungBuoc.add(pnlKhachHangKhuyenMai, CARD_KHACH_KM);
        pnlNoiDungBuoc.add(pnlThanhToan, CARD_THANH_TOAN);
        add(pnlNoiDungBuoc, BorderLayout.CENTER);
    }

    /** Tải lại danh mục sản phẩm và khách hàng từ CSDL (không xóa giỏ hàng khi vừa chuyển tab). */
    public void lamMoiDuLieu() {
        try {
            dsTatCaSanPham.clear();
            dsTatCaSanPham.addAll(banHangBUS.layDanhSachSanPham());
            dsTatCaKhachHang.clear();
            dsTatCaKhachHang.addAll(banHangBUS.layDanhSachKhachHang());
            if (gioHang.getKhachHang() == null) {
                gioHang.setKhachHang(banHangBUS.layKhachVangLai());
            }
            if (CARD_CHON_SP.equals(buocHienTai)) {
                pnlChonSanPham.taiLaiHienThi();
            } else if (CARD_KHACH_KM.equals(buocHienTai)) {
                pnlKhachHangKhuyenMai.lamMoiSauChuyenTrang();
            }
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    /** Nút Làm mới: xóa sạch giỏ hàng, tải lại CSDL và đưa về Màn hình 1. */
    private void lamMoiToanBoDon() {
        try {
            pnlThanhToan.xoaMaHoaDonTam();
            gioHang.xoaSach(banHangBUS.layKhachVangLai());
            dsTatCaSanPham.clear();
            dsTatCaSanPham.addAll(banHangBUS.layDanhSachSanPham());
            dsTatCaKhachHang.clear();
            dsTatCaKhachHang.addAll(banHangBUS.layDanhSachKhachHang());
            moBuoc1();
        } catch (Exception ex) {
            UiTheme.hienThiLoi(this, ex);
        }
    }

    private void huyDonHienTai() {
        if (!gioHang.isRong()) {
            int chon = JOptionPane.showConfirmDialog(this,
                    "Bạn có chắc muốn hủy đơn hàng đang lập?",
                    "Xác nhận hủy đơn", JOptionPane.YES_NO_OPTION);
            if (chon != JOptionPane.YES_OPTION) {
                return;
            }
        }
        lamMoiToanBoDon();
    }

    private void moBuoc1() {
        buocHienTai = CARD_CHON_SP;
        crdBuoc.show(pnlNoiDungBuoc, CARD_CHON_SP);
        capNhatThanhBuoc(1);
        pnlChonSanPham.taiLaiHienThi();
    }

    /** Đóng cửa sổ Camera quét mã (nếu đang mở) khi rời màn hình Bán hàng hoặc sang bước khác. */
    public void dongCameraNeuDangMo() {
        pnlChonSanPham.dongCamera();
    }

    private void moBuoc2() {
        if (gioHang.isRong()) {
            UiTheme.hienThiThongBao(this, "Giỏ hàng đang trống.");
            return;
        }
        try {
            // Bắt buộc mỗi đơn vị sản phẩm trong giỏ phải có một Serial/IMEI trước khi sang bước 2.
            BanHangBUS.kiemTraDuSerial(gioHang.getSoLuongMap(), gioHang.getSerialMap());
        } catch (IllegalArgumentException ex) {
            UiTheme.hienThiCanhBao(this, ex.getMessage());
            return; // Giữ nguyên bước 1 và không đóng camera để nhân viên tiếp tục quét.
        }
        pnlChonSanPham.dongCamera();
        buocHienTai = CARD_KHACH_KM;
        crdBuoc.show(pnlNoiDungBuoc, CARD_KHACH_KM);
        capNhatThanhBuoc(2);
        pnlKhachHangKhuyenMai.taiLaiHienThi();
    }

    private void moBuoc3() {
        if (gioHang.isRong()) {
            UiTheme.hienThiThongBao(this, "Giỏ hàng đang trống.");
            return;
        }
        if (!pnlThanhToan.taiBaoGiaChot()) {
            return;
        }
        buocHienTai = CARD_THANH_TOAN;
        crdBuoc.show(pnlNoiDungBuoc, CARD_THANH_TOAN);
        capNhatThanhBuoc(3);
    }

    private void xuLyThanhToanXong(String maHD) {
        // Đơn đã lưu: xóa giỏ về Bước 1 trước khi mở bản in tại trang Hóa đơn để tránh thanh toán lại.
        lamMoiToanBoDon();
        MainFrame.thucHienTaiTrang(this, "Hóa đơn", page -> {
            ((HoaDonPanel) page).moHoaDonTheoMa(maHD);
            return null;
        });
    }

    private void capNhatThanhBuoc(int buoc) {
        dinhDangNhanBuoc(lblBuoc1, buoc == 1);
        dinhDangNhanBuoc(lblBuoc2, buoc == 2);
        dinhDangNhanBuoc(lblBuoc3, buoc == 3);
    }

    private static void dinhDangNhanBuoc(JLabel lbl, boolean dangMo) {
        lbl.setFont(UiTheme.font(13, dangMo ? Font.BOLD : Font.PLAIN));
        lbl.setForeground(dangMo ? UiTheme.ACCENT_BLUE : UiTheme.TEXT_MUTED);
    }
}
