package dto;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Mot dong san pham trong bao gia tam tinh khi ban hang tai quay.
 */
public class DongBaoGiaDTO {
    private String maSP;
    private String tenSP;
    private int soLuong;
    private BigDecimal donGia;
    private BigDecimal giamKhuyenMai;
    private BigDecimal giamDiem;
    private String maKM;

    public DongBaoGiaDTO(String maSP, String tenSP, int soLuong, BigDecimal donGia,
                         BigDecimal giamKhuyenMai, BigDecimal giamDiem, String maKM) {
        this.maSP = maSP;
        this.tenSP = tenSP;
        this.soLuong = soLuong;
        this.donGia = donGia;
        this.giamKhuyenMai = giamKhuyenMai;
        this.giamDiem = giamDiem;
        this.maKM = maKM;
    }

    public String getMaSP() {
        return maSP;
    }

    public String getTenSP() {
        return tenSP;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public BigDecimal getDonGia() {
        return donGia;
    }

    public BigDecimal getGiamKhuyenMai() {
        return giamKhuyenMai;
    }

    public BigDecimal getGiamDiem() {
        return giamDiem;
    }

    public String getMaKM() {
        return maKM;
    }

    /** Tong tien hang cua dong truoc khi tru giam gia. */
    public BigDecimal getTongTienHang() {
        return donGia.multiply(BigDecimal.valueOf(soLuong));
    }

    /** So tien khach thuc tra cho dong nay sau khuyen mai va diem. */
    public BigDecimal getTienThucTra() {
        return getTongTienHang().subtract(giamKhuyenMai).subtract(giamDiem);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DongBaoGiaDTO other)) return false;
        return soLuong == other.soLuong
                && Objects.equals(maSP, other.maSP)
                && Objects.equals(tenSP, other.tenSP)
                && Objects.equals(donGia, other.donGia)
                && Objects.equals(giamKhuyenMai, other.giamKhuyenMai)
                && Objects.equals(giamDiem, other.giamDiem)
                && Objects.equals(maKM, other.maKM);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maSP, tenSP, soLuong, donGia, giamKhuyenMai, giamDiem, maKM);
    }
}
