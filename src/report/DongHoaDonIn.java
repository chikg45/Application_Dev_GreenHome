package report;

import java.math.BigDecimal;

/**
 * Bean đại diện 1 dòng sản phẩm trên mẫu HoaDon.jrxml (dùng cho JRBeanCollectionDataSource).
 */
public class DongHoaDonIn {
    private int stt;
    private String sanPhamVaSerial;
    private int soLuong;
    private BigDecimal donGia;
    private BigDecimal giamGia;
    private BigDecimal thanhTien;

    public DongHoaDonIn(int stt, String sanPhamVaSerial, int soLuong,
                        BigDecimal donGia, BigDecimal giamGia, BigDecimal thanhTien) {
        this.stt = stt;
        this.sanPhamVaSerial = sanPhamVaSerial;
        this.soLuong = soLuong;
        this.donGia = donGia;
        this.giamGia = giamGia;
        this.thanhTien = thanhTien;
    }

    public int getStt() {
        return stt;
    }

    public String getSanPhamVaSerial() {
        return sanPhamVaSerial;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public BigDecimal getDonGia() {
        return donGia;
    }

    public BigDecimal getGiamGia() {
        return giamGia;
    }

    public BigDecimal getThanhTien() {
        return thanhTien;
    }
}
