package entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Thực thể Thương hiệu (Bảng dbo.ThuongHieu), mã dạng TH + 3 chữ số.
 */
public class ThuongHieu {
    private String maThuongHieu;
    private String tenThuongHieu;
    private String moTaThuongHieu;
    private final List<SanPham> danhSachSanPham = new ArrayList<>();

    /** Khởi tạo thương hiệu rỗng. */
    public ThuongHieu() {
    }

    /** Khởi tạo thương hiệu với mã và tên. */
    public ThuongHieu(String maThuongHieu, String tenThuongHieu) {
        setMaThuongHieu(maThuongHieu);
        setTenThuongHieu(tenThuongHieu);
    }

    /** Sao chép thông tin thương hiệu. */
    public ThuongHieu(ThuongHieu goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Thương hiệu sao chép không được null.");
        }
        this.maThuongHieu = goc.maThuongHieu;
        this.tenThuongHieu = goc.tenThuongHieu;
        this.moTaThuongHieu = goc.moTaThuongHieu;
    }

    public String getMaThuongHieu() {
        return maThuongHieu;
    }

    public void setMaThuongHieu(String maThuongHieu) {
        if (maThuongHieu == null || !maThuongHieu.matches("TH\\d{3}")) {
            throw new IllegalArgumentException("Mã thương hiệu phải có dạng TH001 (TH + 3 chữ số).");
        }
        if (this.maThuongHieu != null && !this.maThuongHieu.equals(maThuongHieu)) {
            throw new IllegalArgumentException("Mã thương hiệu không được thay đổi.");
        }
        this.maThuongHieu = maThuongHieu;
    }

    public String getTenThuongHieu() {
        return tenThuongHieu;
    }

    public void setTenThuongHieu(String tenThuongHieu) {
        if (tenThuongHieu == null || tenThuongHieu.trim().length() < 2
                || tenThuongHieu.trim().length() > 50) {
            throw new IllegalArgumentException("Tên thương hiệu phải từ 2 đến 50 ký tự.");
        }
        this.tenThuongHieu = tenThuongHieu.trim();
    }

    public String getMoTaThuongHieu() {
        return moTaThuongHieu;
    }

    public void setMoTaThuongHieu(String moTaThuongHieu) {
        this.moTaThuongHieu = moTaThuongHieu;
    }

    public List<SanPham> getDanhSachSanPham() {
        return new ArrayList<>(danhSachSanPham);
    }

    public void themSanPham(SanPham sanPham) {
        if (sanPham == null) {
            throw new IllegalArgumentException("Sản phẩm không được null.");
        }
        sanPham.setThuongHieu(this);
    }

    void themVaoDanhSach(SanPham sanPham) {
        if (!danhSachSanPham.contains(sanPham)) {
            danhSachSanPham.add(sanPham);
        }
    }

    void xoaKhoiDanhSach(SanPham sanPham) {
        danhSachSanPham.remove(sanPham);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ThuongHieu other)) return false;
        return Objects.equals(maThuongHieu, other.maThuongHieu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maThuongHieu);
    }

    @Override
    public String toString() {
        return maThuongHieu + " - " + tenThuongHieu;
    }
}
