package entity;

import enums.TrangThaiDonHang;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thực thể Đơn hàng (Bảng dbo.DonHang), lưu thông tin đơn hàng trước/khi thanh toán.
 */
public class DonHang {
    private String maDH;
    private LocalDateTime ngayDat;
    private TrangThaiDonHang trangThaiDH;
    private String ghiChu;
    private KhachHang khachHang;
    private NhanVien nhanVien;
    private HoaDon hoaDon;
    private final List<ChiTietDonHang> danhSachChiTietDonHang = new ArrayList<>();

    /** Khởi tạo đơn hàng rỗng. */
    public DonHang() {
    }

    /** Khởi tạo đơn hàng đầy đủ thông tin cơ bản. */
    public DonHang(String maDH, LocalDateTime ngayDat, TrangThaiDonHang trangThaiDH,
                   String ghiChu, KhachHang khachHang, NhanVien nhanVien) {
        setMaDH(maDH);
        setNgayDat(ngayDat);
        setTrangThaiDH(trangThaiDH);
        setGhiChu(ghiChu);
        setKhachHang(khachHang);
        setNhanVien(nhanVien);
    }

    /** Sao chép thông tin cơ bản của đơn hàng. */
    public DonHang(DonHang goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Đơn hàng sao chép không được null.");
        }
        this.maDH = goc.maDH;
        this.ngayDat = goc.ngayDat;
        this.trangThaiDH = goc.trangThaiDH;
        this.ghiChu = goc.ghiChu;
        this.khachHang = goc.khachHang;
        this.nhanVien = goc.nhanVien;
        this.hoaDon = goc.hoaDon;
    }

    public String getMaDH() {
        return maDH;
    }

    public void setMaDH(String maDH) {
        if (maDH == null || !maDH.matches("DH[0-9]{8}")) {
            throw new IllegalArgumentException("Mã đơn hàng phải có dạng DH00000001 (DH + 8 chữ số).");
        }
        if (this.maDH != null && !this.maDH.equals(maDH)) {
            throw new IllegalArgumentException("Không được thay đổi mã đơn hàng.");
        }
        this.maDH = maDH;
    }

    public LocalDateTime getNgayDat() {
        return ngayDat;
    }

    public void setNgayDat(LocalDateTime ngayDat) {
        if (ngayDat == null || ngayDat.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Ngày đặt không được null hoặc trong tương lai.");
        }
        this.ngayDat = ngayDat;
    }

    public TrangThaiDonHang getTrangThaiDH() {
        return trangThaiDH;
    }

    public void setTrangThaiDH(TrangThaiDonHang trangThaiDH) {
        this.trangThaiDH = Objects.requireNonNull(trangThaiDH, "Trạng thái đơn hàng không được null.");
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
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

    public HoaDon getHoaDon() {
        return hoaDon;
    }

    public void setHoaDon(HoaDon hoaDon) {
        this.hoaDon = hoaDon;
    }

    public List<ChiTietDonHang> getDanhSachChiTietDonHang() {
        return Collections.unmodifiableList(danhSachChiTietDonHang);
    }

    /** Thêm một dòng chi tiết vào đơn hàng. */
    public void themChiTietDonHang(ChiTietDonHang chiTiet) {
        if (chiTiet == null) {
            throw new IllegalArgumentException("Chi tiết đơn hàng không được null.");
        }
        if (chiTiet.getDonHang() != null && chiTiet.getDonHang() != this) {
            throw new IllegalArgumentException("Chi tiết đã thuộc đơn hàng khác.");
        }
        if (!danhSachChiTietDonHang.contains(chiTiet)) {
            chiTiet.ganDonHangNoiBo(this);
            danhSachChiTietDonHang.add(chiTiet);
        }
    }

    /** Xóa một dòng chi tiết khỏi đơn hàng (luôn giữ lại ít nhất 1 chi tiết). */
    public void xoaChiTietDonHang(ChiTietDonHang chiTiet) {
        if (chiTiet == null || !danhSachChiTietDonHang.contains(chiTiet)) {
            return;
        }
        if (danhSachChiTietDonHang.size() <= 1) {
            throw new IllegalStateException("Đơn hàng phải có ít nhất một chi tiết.");
        }
        danhSachChiTietDonHang.remove(chiTiet);
        chiTiet.ganDonHangNoiBo(null);
    }

    /** Kiểm tra đơn hàng đã đủ thông tin bắt buộc để xác nhận hay chưa. */
    public boolean hopLeDeXacNhan() {
        return maDH != null && !maDH.isBlank()
                && ngayDat != null
                && trangThaiDH != null
                && khachHang != null
                && nhanVien != null
                && !danhSachChiTietDonHang.isEmpty();
    }

    /** Tính tổng tiền hàng trước giảm giá bằng tổng thành tiền các chi tiết. */
    public double tinhTongTienDonHang() {
        double tong = 0.0;
        for (ChiTietDonHang ct : danhSachChiTietDonHang) {
            tong += ct.getThanhTienDonHang();
        }
        return tong;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DonHang other)) return false;
        return Objects.equals(maDH, other.maDH);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maDH);
    }

    @Override
    public String toString() {
        return "DonHang{maDH='" + maDH + "', ngayDat=" + ngayDat
                + ", trangThaiDH=" + trangThaiDH
                + ", maKH=" + (khachHang != null ? khachHang.getMaKH() : null)
                + ", soChiTiet=" + danhSachChiTietDonHang.size() + "}";
    }
}
