package dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Thong tin mot phieu doi/tra dung cho bao cao thong ke.
 */
public class PhieuTraThongKeDTO {
    private String maPhieu;
    private LocalDate ngay;
    private String trangThai;
    private BigDecimal tienHoan;

    public PhieuTraThongKeDTO(String maPhieu, LocalDate ngay, String trangThai, BigDecimal tienHoan) {
        this.maPhieu = maPhieu;
        this.ngay = ngay;
        this.trangThai = trangThai;
        this.tienHoan = tienHoan;
    }

    public String getMaPhieu() { return maPhieu; }
    public LocalDate getNgay() { return ngay; }
    public String getTrangThai() { return trangThai; }
    public BigDecimal getTienHoan() { return tienHoan; }
}
