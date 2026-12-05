package dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Kết quả báo giá tạm tính đơn hàng bán tại quầy (tổng tiền, khuyến mãi, điểm, tiền cần trả và chi tiết từng dòng).
 */
public class BaoGiaDTO {
    private final String maKH;
    private final int diemHienTai;
    private final String maKM;
    private final boolean dungDiem;
    private final List<DongBaoGia> danhSachDong;
    private final BigDecimal tongTienHang;
    private final BigDecimal tongGiamKhuyenMai;
    private final int diemSuDung;
    private final int diemDuocCong;
    private final BigDecimal tienCanThanhToan;

    public BaoGiaDTO(String maKH, int diemHienTai, String maKM, boolean dungDiem,
                     List<DongBaoGia> danhSachDong, BigDecimal tongTienHang,
                     BigDecimal tongGiamKhuyenMai, int diemSuDung, int diemDuocCong,
                     BigDecimal tienCanThanhToan) {
        this.maKH = maKH;
        this.diemHienTai = diemHienTai;
        this.maKM = maKM;
        this.dungDiem = dungDiem;
        this.danhSachDong = new ArrayList<>(danhSachDong);
        this.tongTienHang = tongTienHang;
        this.tongGiamKhuyenMai = tongGiamKhuyenMai;
        this.diemSuDung = diemSuDung;
        this.diemDuocCong = diemDuocCong;
        this.tienCanThanhToan = tienCanThanhToan;
    }

    public String getMaKH() { return maKH; }
    public int getDiemHienTai() { return diemHienTai; }
    public String getMaKM() { return maKM; }
    public boolean isDungDiem() { return dungDiem; }
    public List<DongBaoGia> getDanhSachDong() { return new ArrayList<>(danhSachDong); }
    public BigDecimal getTongTienHang() { return tongTienHang; }
    public BigDecimal getTongGiamKhuyenMai() { return tongGiamKhuyenMai; }
    public int getDiemSuDung() { return diemSuDung; }
    public int getDiemDuocCong() { return diemDuocCong; }
    public BigDecimal getTienCanThanhToan() { return tienCanThanhToan; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BaoGiaDTO other)) return false;
        return diemHienTai == other.diemHienTai
                && dungDiem == other.dungDiem
                && diemSuDung == other.diemSuDung
                && diemDuocCong == other.diemDuocCong
                && Objects.equals(maKH, other.maKH)
                && Objects.equals(maKM, other.maKM)
                && Objects.equals(danhSachDong, other.danhSachDong)
                && Objects.equals(tongTienHang, other.tongTienHang)
                && Objects.equals(tongGiamKhuyenMai, other.tongGiamKhuyenMai)
                && Objects.equals(tienCanThanhToan, other.tienCanThanhToan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maKH, diemHienTai, maKM, dungDiem, danhSachDong,
                tongTienHang, tongGiamKhuyenMai, diemSuDung, diemDuocCong, tienCanThanhToan);
    }

    /** Một dòng sản phẩm trong báo giá tạm tính khi bán hàng tại quầy. */
    public static class DongBaoGia {
        private final String maSP;
        private final String tenSP;
        private final int soLuong;
        private final BigDecimal donGia;
        private final BigDecimal giamKhuyenMai;
        private final BigDecimal giamDiem;
        private final String maKM;

        public DongBaoGia(String maSP, String tenSP, int soLuong, BigDecimal donGia,
                          BigDecimal giamKhuyenMai, BigDecimal giamDiem, String maKM) {
            this.maSP = maSP;
            this.tenSP = tenSP;
            this.soLuong = soLuong;
            this.donGia = donGia;
            this.giamKhuyenMai = giamKhuyenMai;
            this.giamDiem = giamDiem;
            this.maKM = maKM;
        }

        public String getMaSP() { return maSP; }
        public String getTenSP() { return tenSP; }
        public int getSoLuong() { return soLuong; }
        public BigDecimal getDonGia() { return donGia; }
        public BigDecimal getGiamKhuyenMai() { return giamKhuyenMai; }
        public BigDecimal getGiamDiem() { return giamDiem; }
        public String getMaKM() { return maKM; }

        /** Tổng tiền hàng của dòng trước khi trừ giảm giá. */
        public BigDecimal getTongTienHang() {
            return donGia.multiply(BigDecimal.valueOf(soLuong));
        }

        /** Số tiền khách thực trả cho dòng này sau khuyến mãi và điểm. */
        public BigDecimal getTienThucTra() {
            return getTongTienHang().subtract(giamKhuyenMai).subtract(giamDiem);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof DongBaoGia other)) return false;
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
}
