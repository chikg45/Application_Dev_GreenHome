package dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Ket qua tinh tien don hang (tong tien, khuyen mai, diem, tien can tra).
 */
public class BaoGiaDTO {
    private String maKH;
    private int diemHienTai;
    private String maKM;
    private boolean dungDiem;
    private List<DongBaoGiaDTO> danhSachDong;
    private BigDecimal tongTienHang;
    private BigDecimal tongGiamKhuyenMai;
    private int diemSuDung;
    private int diemDuocCong;
    private BigDecimal tienCanThanhToan;

    public BaoGiaDTO(String maKH, int diemHienTai, String maKM, boolean dungDiem,
                     List<DongBaoGiaDTO> danhSachDong, BigDecimal tongTienHang,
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

    public String getMaKH() {
        return maKH;
    }

    public int getDiemHienTai() {
        return diemHienTai;
    }

    public String getMaKM() {
        return maKM;
    }

    public boolean isDungDiem() {
        return dungDiem;
    }

    public List<DongBaoGiaDTO> getDanhSachDong() {
        return new ArrayList<>(danhSachDong);
    }

    public BigDecimal getTongTienHang() {
        return tongTienHang;
    }

    public BigDecimal getTongGiamKhuyenMai() {
        return tongGiamKhuyenMai;
    }

    public int getDiemSuDung() {
        return diemSuDung;
    }

    public int getDiemDuocCong() {
        return diemDuocCong;
    }

    public BigDecimal getTienCanThanhToan() {
        return tienCanThanhToan;
    }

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
}
