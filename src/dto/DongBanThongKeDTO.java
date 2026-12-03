package dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Mot dong du lieu ban hang phuc vu thong ke doanh thu, san pham, khach hang.
 */
public class DongBanThongKeDTO {
    private String maHD;
    private LocalDate ngay;
    private String maKH;
    private String tenKH;
    private String maSP;
    private String tenSP;
    private int soLuong;
    private BigDecimal tien;

    public DongBanThongKeDTO(String maHD, LocalDate ngay, String maKH, String tenKH,
                             String maSP, String tenSP, int soLuong, BigDecimal tien) {
        this.maHD = maHD;
        this.ngay = ngay;
        this.maKH = maKH;
        this.tenKH = tenKH;
        this.maSP = maSP;
        this.tenSP = tenSP;
        this.soLuong = soLuong;
        this.tien = tien;
    }

    public String getMaHD() { return maHD; }
    public LocalDate getNgay() { return ngay; }
    public String getMaKH() { return maKH; }
    public String getTenKH() { return tenKH; }
    public String getMaSP() { return maSP; }
    public String getTenSP() { return tenSP; }
    public int getSoLuong() { return soLuong; }
    public BigDecimal getTien() { return tien; }
}
