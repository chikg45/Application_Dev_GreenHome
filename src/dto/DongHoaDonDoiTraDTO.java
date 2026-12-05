package dto;

import java.math.BigDecimal;

/**
 * Thong tin mot dong san pham trong hoa don goc phuc vu quy trinh doi/tra 3 buoc.
 */
public class DongHoaDonDoiTraDTO {
    private int idChiTietHD;
    private String maSP;
    private String tenSP;
    private int soLuong;
    private BigDecimal donGiaGoc;
    private BigDecimal giaThucTra;
    private String serialIMEI;
    private int soLuongDaYeuCau;

    public DongHoaDonDoiTraDTO(int idChiTietHD, String maSP, String tenSP,
                               int soLuong, BigDecimal giaThucTra,
                               String serialIMEI, int soLuongDaYeuCau) {
        this(idChiTietHD, maSP, tenSP, soLuong, giaThucTra, giaThucTra, serialIMEI, soLuongDaYeuCau);
    }

    public DongHoaDonDoiTraDTO(int idChiTietHD, String maSP, String tenSP,
                               int soLuong, BigDecimal donGiaGoc, BigDecimal giaThucTra,
                               String serialIMEI, int soLuongDaYeuCau) {
        this.idChiTietHD = idChiTietHD;
        this.maSP = maSP;
        this.tenSP = tenSP;
        this.soLuong = soLuong;
        this.donGiaGoc = donGiaGoc == null ? giaThucTra : donGiaGoc;
        this.giaThucTra = giaThucTra;
        this.serialIMEI = serialIMEI == null ? "" : serialIMEI.trim();
        this.soLuongDaYeuCau = Math.max(0, soLuongDaYeuCau);
    }

    public int getIdChiTietHD() {
        return idChiTietHD;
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

    public BigDecimal getDonGiaGoc() {
        return donGiaGoc;
    }

    public BigDecimal getGiaThucTra() {
        return giaThucTra;
    }

    public String getSerialIMEI() {
        return serialIMEI;
    }

    public int getSoLuongDaYeuCau() {
        return soLuongDaYeuCau;
    }

    public int getSoLuongConLai() {
        return Math.max(0, soLuong - soLuongDaYeuCau);
    }
}
