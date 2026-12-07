package entity;

import java.util.Objects;

/**
 * Thực thể liên kết Sản phẩm và Khuyến mãi (Bảng dbo.SanPhamKhuyenMai).
 */
public class SanPhamKhuyenMai {
    private SanPham sanPham;
    private KhuyenMai khuyenMai;

    /** Khởi tạo liên kết rỗng. */
    public SanPhamKhuyenMai() {
    }

    /** Khởi tạo liên kết đầy đủ sản phẩm và khuyến mãi. */
    public SanPhamKhuyenMai(SanPham sanPham, KhuyenMai khuyenMai) {
        setSanPham(sanPham);
        setKhuyenMai(khuyenMai);
    }

    /** Sao chép liên kết sản phẩm - khuyến mãi. */
    public SanPhamKhuyenMai(SanPhamKhuyenMai goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Liên kết sản phẩm khuyến mãi không được null.");
        }
        this.sanPham = goc.sanPham;
        this.khuyenMai = goc.khuyenMai;
    }

    public SanPham getSanPham() {
        return sanPham;
    }

    public void setSanPham(SanPham sanPham) {
        if (sanPham == null) {
            throw new IllegalArgumentException("Sản phẩm không được null.");
        }
        this.sanPham = sanPham;
    }

    public KhuyenMai getKhuyenMai() {
        return khuyenMai;
    }

    public void setKhuyenMai(KhuyenMai khuyenMai) {
        if (khuyenMai == null) {
            throw new IllegalArgumentException("Khuyến mãi không được null.");
        }
        this.khuyenMai = khuyenMai;
    }

    public String getMaSP() {
        return sanPham == null ? null : sanPham.getMaSP();
    }

    public String getMaKM() {
        return khuyenMai == null ? null : khuyenMai.getMaKM();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SanPhamKhuyenMai other)) return false;
        return Objects.equals(getMaSP(), other.getMaSP())
                && Objects.equals(getMaKM(), other.getMaKM());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getMaSP(), getMaKM());
    }

    @Override
    public String toString() {
        return "SanPhamKhuyenMai{maSP='" + getMaSP() + "', maKM='" + getMaKM() + "'}";
    }
}
