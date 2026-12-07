package entity;

import java.util.Objects;

/**
 * Thực thể Chi tiết đơn hàng (Bảng dbo.ChiTietDonHang).
 */
public class ChiTietDonHang {
    private int soLuong;
    private double donGia;
    private String serialIMEI;
    private SanPham sanPham;
    private DonHang donHang;

    /** Khởi tạo chi tiết đơn hàng rỗng. */
    public ChiTietDonHang() {
    }

    /** Khởi tạo chi tiết đơn hàng đầy đủ thông tin. */
    public ChiTietDonHang(int soLuong, double donGia, String serialIMEI,
                          SanPham sanPham, DonHang donHang) {
        setSoLuong(soLuong);
        setDonGia(donGia);
        setSerialIMEI(serialIMEI);
        setSanPham(sanPham);
        setDonHang(donHang);
    }

    /** Sao chép chi tiết đơn hàng. */
    public ChiTietDonHang(ChiTietDonHang goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Chi tiết đơn hàng sao chép không được null.");
        }
        this.soLuong = goc.soLuong;
        this.donGia = goc.donGia;
        this.serialIMEI = goc.serialIMEI;
        this.sanPham = goc.sanPham;
        this.donHang = goc.donHang;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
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
        this.donGia = donGia;
    }

    public String getSerialIMEI() {
        return serialIMEI;
    }

    public void setSerialIMEI(String serialIMEI) {
        this.serialIMEI = serialIMEI;
    }

    public SanPham getSanPham() {
        return sanPham;
    }

    public void setSanPham(SanPham sanPham) {
        this.sanPham = Objects.requireNonNull(sanPham, "Sản phẩm không được null.");
    }

    public DonHang getDonHang() {
        return donHang;
    }

    public void setDonHang(DonHang donHang) {
        Objects.requireNonNull(donHang, "Đơn hàng không được null.");
        if (this.donHang != null && this.donHang != donHang) {
            throw new IllegalStateException("Chi tiết đã thuộc đơn hàng khác.");
        }
        this.donHang = donHang;
        if (!donHang.getDanhSachChiTietDonHang().contains(this)) {
            donHang.themChiTietDonHang(this);
        }
    }

    void ganDonHangNoiBo(DonHang donHang) {
        this.donHang = donHang;
    }

    /** Cập nhật số lượng sản phẩm đặt hàng. */
    public void capNhatSoLuong(int slMoi) {
        setSoLuong(slMoi);
    }

    /** Tính thành tiền chi tiết đơn hàng (số lượng * đơn giá). */
    public double getThanhTienDonHang() {
        return soLuong * donGia;
    }

    @Override
    public String toString() {
        return "ChiTietDonHang{maDH='" + (donHang != null ? donHang.getMaDH() : null)
                + "', maSP='" + (sanPham != null ? sanPham.getMaSP() : null)
                + "', soLuong=" + soLuong + ", donGia=" + donGia
                + ", serialIMEI='" + serialIMEI + "'}";
    }
}
