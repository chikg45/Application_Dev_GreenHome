package entity;

import enums.PhuongThucThanhToan;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thực thể Hóa đơn (Bảng dbo.HoaDon), lưu chứng từ bán hàng đã thanh toán.
 */
public class HoaDon {
    private String maHD;
    private LocalDateTime ngayLap;
    private PhuongThucThanhToan phuongThucThanhToan;
    private KhachHang khachHang;
    private NhanVien nhanVien;
    private DonHang donHang;
    private BigDecimal tienKhachDua;
    private BigDecimal tienThoi;
    private BigDecimal soTienChuyenKhoan;
    private Integer diemSuDung;
    private final List<ChiTietHoaDon> danhSachChiTietHoaDon = new ArrayList<>();
    private final List<PhieuDoiTra> danhSachPhieuDoiTra = new ArrayList<>();

    /** Khởi tạo hóa đơn rỗng. */
    public HoaDon() {
    }

    /** Khởi tạo hóa đơn đầy đủ thông tin cơ bản. */
    public HoaDon(String maHD, LocalDateTime ngayLap, PhuongThucThanhToan phuongThucThanhToan,
                  KhachHang khachHang, NhanVien nhanVien, DonHang donHang) {
        setMaHD(maHD);
        setNgayLap(ngayLap);
        setPhuongThucThanhToan(phuongThucThanhToan);
        setKhachHang(khachHang);
        setNhanVien(nhanVien);
        setDonHang(donHang);
    }

    /** Sao chép thông tin cơ bản của hóa đơn. */
    public HoaDon(HoaDon goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Hóa đơn sao chép không được null.");
        }
        this.maHD = goc.maHD;
        this.ngayLap = goc.ngayLap;
        this.phuongThucThanhToan = goc.phuongThucThanhToan;
        this.khachHang = goc.khachHang;
        this.nhanVien = goc.nhanVien;
        this.donHang = goc.donHang;
        this.tienKhachDua = goc.tienKhachDua;
        this.tienThoi = goc.tienThoi;
        this.soTienChuyenKhoan = goc.soTienChuyenKhoan;
        this.diemSuDung = goc.diemSuDung;
    }

    public String getMaHD() {
        return maHD;
    }

    public void setMaHD(String maHD) {
        if (maHD == null || !maHD.matches("HD[0-9]{8}")) {
            throw new IllegalArgumentException("Mã hóa đơn phải có dạng HD00000001 (HD + 8 chữ số).");
        }
        if (this.maHD != null && !this.maHD.equals(maHD)) {
            throw new IllegalArgumentException("Không được thay đổi mã hóa đơn.");
        }
        this.maHD = maHD;
    }

    public LocalDateTime getNgayLap() {
        return ngayLap;
    }

    public void setNgayLap(LocalDateTime ngayLap) {
        if (ngayLap == null || ngayLap.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Ngày lập hóa đơn không được null hoặc trong tương lai.");
        }
        this.ngayLap = ngayLap;
    }

    public PhuongThucThanhToan getPhuongThucThanhToan() {
        return phuongThucThanhToan;
    }

    public void setPhuongThucThanhToan(PhuongThucThanhToan phuongThucThanhToan) {
        this.phuongThucThanhToan = Objects.requireNonNull(
                phuongThucThanhToan, "Phương thức thanh toán không được null.");
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public void setKhachHang(KhachHang khachHang) {
        this.khachHang = Objects.requireNonNull(khachHang, "Khách hàng không được null.");
    }

    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(NhanVien nhanVien) {
        this.nhanVien = Objects.requireNonNull(nhanVien, "Nhân viên không được null.");
    }

    public DonHang getDonHang() {
        return donHang;
    }

    public void setDonHang(DonHang donHang) {
        this.donHang = donHang;
    }

    public BigDecimal getTienKhachDua() {
        return tienKhachDua;
    }

    public void setTienKhachDua(BigDecimal tienKhachDua) {
        if (tienKhachDua != null && tienKhachDua.signum() < 0) {
            throw new IllegalArgumentException("Tiền khách đưa không được âm.");
        }
        this.tienKhachDua = tienKhachDua;
    }

    public BigDecimal getTienThoi() {
        return tienThoi;
    }

    public void setTienThoi(BigDecimal tienThoi) {
        if (tienThoi != null && tienThoi.signum() < 0) {
            throw new IllegalArgumentException("Tiền thối không được âm.");
        }
        this.tienThoi = tienThoi;
    }

    public BigDecimal getSoTienChuyenKhoan() {
        return soTienChuyenKhoan;
    }

    public void setSoTienChuyenKhoan(BigDecimal soTienChuyenKhoan) {
        if (soTienChuyenKhoan != null && soTienChuyenKhoan.signum() < 0) {
            throw new IllegalArgumentException("Số tiền chuyển khoản không được âm.");
        }
        this.soTienChuyenKhoan = soTienChuyenKhoan;
    }

    public Integer getDiemSuDung() {
        return diemSuDung;
    }

    public void setDiemSuDung(Integer diemSuDung) {
        if (diemSuDung != null && diemSuDung < 0) {
            throw new IllegalArgumentException("Số điểm sử dụng không được âm.");
        }
        this.diemSuDung = diemSuDung;
    }

    public List<ChiTietHoaDon> getDanhSachChiTietHoaDon() {
        return Collections.unmodifiableList(danhSachChiTietHoaDon);
    }

    /** Thêm một dòng chi tiết hóa đơn. */
    public void themChiTietHoaDon(ChiTietHoaDon chiTiet) {
        if (chiTiet == null) {
            throw new IllegalArgumentException("Chi tiết hóa đơn không được null.");
        }
        if (chiTiet.getHoaDon() != null && chiTiet.getHoaDon() != this) {
            throw new IllegalArgumentException("Chi tiết đã thuộc hóa đơn khác.");
        }
        if (!danhSachChiTietHoaDon.contains(chiTiet)) {
            chiTiet.ganHoaDonNoiBo(this);
            danhSachChiTietHoaDon.add(chiTiet);
        }
    }

    /** Xóa một dòng chi tiết hóa đơn (hóa đơn phải có ít nhất 1 chi tiết). */
    public void xoaChiTietHoaDon(ChiTietHoaDon chiTiet) {
        if (chiTiet == null || !danhSachChiTietHoaDon.contains(chiTiet)) {
            return;
        }
        if (danhSachChiTietHoaDon.size() <= 1) {
            throw new IllegalStateException("Hóa đơn phải có ít nhất một chi tiết.");
        }
        danhSachChiTietHoaDon.remove(chiTiet);
        chiTiet.ganHoaDonNoiBo(null);
    }

    public List<PhieuDoiTra> getDanhSachPhieuDoiTra() {
        return Collections.unmodifiableList(danhSachPhieuDoiTra);
    }

    public void themPhieuDoiTra(PhieuDoiTra phieu) {
        if (phieu == null) {
            throw new IllegalArgumentException("Phiếu đổi trả không được null.");
        }
        if (phieu.getHoaDon() != this) {
            throw new IllegalArgumentException("Phiếu đổi trả không thuộc hóa đơn này.");
        }
        if (!danhSachPhieuDoiTra.contains(phieu)) {
            danhSachPhieuDoiTra.add(phieu);
        }
    }

    public void xoaPhieuDoiTra(PhieuDoiTra phieu) {
        danhSachPhieuDoiTra.remove(phieu);
    }

    /** Tổng tiền hàng gốc (đã gồm VAT) trước khi trừ giảm giá. */
    public double tinhTongTienHang() {
        double tong = 0.0;
        for (ChiTietHoaDon ct : danhSachChiTietHoaDon) {
            tong += ct.tinhThanhTienGoc();
        }
        return tong;
    }

    /** Tổng số tiền giảm giá (khuyến mãi và điểm) trên các dòng hóa đơn. */
    public double tinhTongTienGiamGia() {
        double tong = 0.0;
        for (ChiTietHoaDon ct : danhSachChiTietHoaDon) {
            tong += ct.getSoTienGiam();
        }
        return tong;
    }

    /** Tên gọi ngắn cho tổng tiền giảm giá của hóa đơn. */
    public double tinhTongGiamGia() {
        return tinhTongTienGiamGia();
    }

    /** Tổng tiền khách thực thanh toán sau khi trừ giảm giá. */
    public double tinhTongTienThanhToan() {
        return Math.max(0.0, tinhTongTienHang() - tinhTongTienGiamGia());
    }

    /** Tên gọi ngắn cho tổng tiền thực thanh toán của hóa đơn. */
    public double tinhTongThanhToan() {
        return tinhTongTienThanhToan();
    }

    /** Giá trước thuế VAT 10% (giá bán đã gồm VAT nên giá chưa thuế = làm tròn(thực thanh toán / 1.1)). */
    public long tinhGiaChuaThueVAT() {
        double thucTra = tinhTongTienThanhToan();
        return Math.round(thucTra / 1.1);
    }

    /** Tiền thuế VAT 10% tách từ tổng tiền thực thanh toán. */
    public long tinhTienVAT() {
        long tongLamTron = Math.round(tinhTongTienThanhToan());
        return tongLamTron - tinhGiaChuaThueVAT();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HoaDon other)) return false;
        return Objects.equals(maHD, other.maHD);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maHD);
    }

    @Override
    public String toString() {
        return "HoaDon{maHD='" + maHD + "', ngayLap=" + ngayLap
                + ", phuongThucThanhToan=" + phuongThucThanhToan
                + ", maKH=" + (khachHang != null ? khachHang.getMaKH() : null)
                + ", soChiTiet=" + danhSachChiTietHoaDon.size() + "}";
    }
}
