package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thực thể Chi tiết hóa đơn (Bảng dbo.ChiTietHoaDon).
 */
public class ChiTietHoaDon {
    private int idChiTietHD;
    private int soLuong;
    private double donGia;
    private String serialIMEI;
    private double soTienGiam;
    private String tenSP;
    private SanPham sanPham;
    private HoaDon hoaDon;
    private KhuyenMai khuyenMai;
    private final List<ChiTietPhieuDoiTra> danhSachChiTietPhieuDoiTra = new ArrayList<>();

    /** Khởi tạo chi tiết hóa đơn rỗng. */
    public ChiTietHoaDon() {
    }

    /** Khởi tạo chi tiết hóa đơn đầy đủ thông tin. */
    public ChiTietHoaDon(int soLuong, double donGia, String serialIMEI, double soTienGiam,
                         SanPham sanPham, HoaDon hoaDon, KhuyenMai khuyenMai) {
        setSoLuong(soLuong);
        setDonGia(donGia);
        setSerialIMEI(serialIMEI);
        setSoTienGiam(soTienGiam);
        setSanPham(sanPham);
        setHoaDon(hoaDon);
        setKhuyenMai(khuyenMai);
    }

    /** Sao chép thông tin chi tiết hóa đơn. */
    public ChiTietHoaDon(ChiTietHoaDon goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Chi tiết hóa đơn sao chép không được null.");
        }
        this.idChiTietHD = goc.idChiTietHD;
        this.soLuong = goc.soLuong;
        this.donGia = goc.donGia;
        this.serialIMEI = goc.serialIMEI;
        this.soTienGiam = goc.soTienGiam;
        this.tenSP = goc.tenSP;
        this.sanPham = goc.sanPham;
        this.hoaDon = goc.hoaDon;
        this.khuyenMai = goc.khuyenMai;
    }

    public int getIdChiTietHD() {
        return idChiTietHD;
    }

    public void setIdChiTietHD(int idChiTietHD) {
        if (idChiTietHD < 0) {
            throw new IllegalArgumentException("Mã chi tiết hóa đơn không được âm.");
        }
        this.idChiTietHD = idChiTietHD;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        }
        if (soTienGiam > soLuong * donGia && donGia > 0) {
            throw new IllegalArgumentException("Tiền giảm không được vượt thành tiền dòng.");
        }
        this.soLuong = soLuong;
    }

    public double getDonGia() {
        return donGia;
    }

    public void setDonGia(double donGia) {
        if (!Double.isFinite(donGia) || donGia <= 0) {
            throw new IllegalArgumentException("Đơn giá phải lớn hơn 0 và hữu hạn.");
        }
        if (soLuong > 0 && soTienGiam > soLuong * donGia) {
            throw new IllegalArgumentException("Tiền giảm không được vượt thành tiền dòng.");
        }
        this.donGia = donGia;
    }

    public String getSerialIMEI() {
        return serialIMEI;
    }

    public void setSerialIMEI(String serialIMEI) {
        this.serialIMEI = serialIMEI;
    }

    public double getSoTienGiam() {
        return soTienGiam;
    }

    public void setSoTienGiam(double soTienGiam) {
        if (!Double.isFinite(soTienGiam) || soTienGiam < 0) {
            throw new IllegalArgumentException("Số tiền giảm phải là số không âm và hữu hạn.");
        }
        if (soTienGiam > 0 && (soLuong <= 0 || donGia <= 0 || soTienGiam > soLuong * donGia)) {
            throw new IllegalArgumentException(
                    "Tiền giảm chỉ được nhập sau số lượng/đơn giá hợp lệ và không vượt thành tiền dòng.");
        }
        this.soTienGiam = soTienGiam;
    }

    public SanPham getSanPham() {
        return sanPham;
    }

    public void setSanPham(SanPham sanPham) {
        this.sanPham = Objects.requireNonNull(sanPham, "Sản phẩm không được null.");
        if (this.tenSP == null) {
            this.tenSP = sanPham.getTenSP();
        }
    }

    public String getTenSP() {
        return tenSP;
    }

    /** Thành tiền gốc của dòng (số lượng * đơn giá, chưa trừ giảm giá). */
    public double tinhThanhTienGoc() {
        return soLuong * donGia;
    }

    /** Thành tiền thực trả của dòng sau khi trừ số tiền giảm. */
    public double tinhThanhTienThucTra() {
        return Math.max(0.0, soLuong * donGia - soTienGiam);
    }

    /** Thành tiền chuẩn theo Bảng 4.5 (bằng thành tiền gốc). */
    public double getThanhTien() {
        return tinhThanhTienGoc();
    }

    public HoaDon getHoaDon() {
        return hoaDon;
    }

    public void setHoaDon(HoaDon hoaDon) {
        Objects.requireNonNull(hoaDon, "Hóa đơn không được null.");
        if (this.hoaDon != null && this.hoaDon != hoaDon) {
            throw new IllegalStateException("Chi tiết đã thuộc hóa đơn khác.");
        }
        this.hoaDon = hoaDon;
        if (!hoaDon.getDanhSachChiTietHoaDon().contains(this)) {
            hoaDon.themChiTietHoaDon(this);
        }
    }

    void ganHoaDonNoiBo(HoaDon hoaDon) {
        this.hoaDon = hoaDon;
    }

    public KhuyenMai getKhuyenMai() {
        return khuyenMai;
    }

    public void setKhuyenMai(KhuyenMai khuyenMai) {
        this.khuyenMai = khuyenMai;
    }

    public List<ChiTietPhieuDoiTra> getDanhSachChiTietPhieuDoiTra() {
        return Collections.unmodifiableList(danhSachChiTietPhieuDoiTra);
    }

    public void themChiTietPhieuDoiTra(ChiTietPhieuDoiTra chiTiet) {
        if (chiTiet == null) {
            throw new IllegalArgumentException("Chi tiết phiếu đổi trả không được null.");
        }
        if (chiTiet.getChiTietHoaDon() != this) {
            throw new IllegalArgumentException("Chi tiết đổi trả không thuộc dòng hóa đơn này.");
        }
        if (!danhSachChiTietPhieuDoiTra.contains(chiTiet)) {
            danhSachChiTietPhieuDoiTra.add(chiTiet);
        }
    }

    public void xoaChiTietPhieuDoiTra(ChiTietPhieuDoiTra chiTiet) {
        danhSachChiTietPhieuDoiTra.remove(chiTiet);
    }

    @Override
    public String toString() {
        return "ChiTietHoaDon{maHD='" + (hoaDon != null ? hoaDon.getMaHD() : null)
                + "', maSP='" + (sanPham != null ? sanPham.getMaSP() : null)
                + "', soLuong=" + soLuong + ", donGia=" + donGia
                + ", soTienGiam=" + soTienGiam + "}";
    }
}
