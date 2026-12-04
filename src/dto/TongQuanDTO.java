package dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Du lieu thuc tu SQL Server hien thi tren man hinh Tong quan (Dashboard).
 */
public class TongQuanDTO {
    private BigDecimal tienBan7Ngay;
    private BigDecimal tienHoan7Ngay;
    private int soGiaoDich7Ngay;
    private int soPhieuChoDuyet;
    private int soSanPhamSapHet;
    private int soSanPhamHetHang;
    private Map<String, Long> doanhThuTheoNgay;
    private List<String[]> giaoDichGanDay;
    private List<String[]> lichLamViecSapToi;

    public TongQuanDTO(BigDecimal tienBan7Ngay, BigDecimal tienHoan7Ngay, int soGiaoDich7Ngay,
                       int soPhieuChoDuyet, int soSanPhamSapHet,
                       Map<String, Long> doanhThuTheoNgay,
                       List<String[]> giaoDichGanDay,
                       List<String[]> lichLamViecSapToi) {
        this(tienBan7Ngay, tienHoan7Ngay, soGiaoDich7Ngay, soPhieuChoDuyet,
                soSanPhamSapHet, 0, doanhThuTheoNgay, giaoDichGanDay, lichLamViecSapToi);
    }

    public TongQuanDTO(BigDecimal tienBan7Ngay, BigDecimal tienHoan7Ngay, int soGiaoDich7Ngay,
                       int soPhieuChoDuyet, int soSanPhamSapHet, int soSanPhamHetHang,
                       Map<String, Long> doanhThuTheoNgay,
                       List<String[]> giaoDichGanDay,
                       List<String[]> lichLamViecSapToi) {
        this.tienBan7Ngay = tienBan7Ngay != null ? tienBan7Ngay : BigDecimal.ZERO;
        this.tienHoan7Ngay = tienHoan7Ngay != null ? tienHoan7Ngay : BigDecimal.ZERO;
        this.soGiaoDich7Ngay = soGiaoDich7Ngay;
        this.soPhieuChoDuyet = soPhieuChoDuyet;
        this.soSanPhamSapHet = soSanPhamSapHet;
        this.soSanPhamHetHang = soSanPhamHetHang;
        this.doanhThuTheoNgay = new LinkedHashMap<>(doanhThuTheoNgay);
        this.giaoDichGanDay = new ArrayList<>(giaoDichGanDay);
        this.lichLamViecSapToi = new ArrayList<>(lichLamViecSapToi);
    }

    public BigDecimal getTienBan7Ngay() { return tienBan7Ngay; }
    public BigDecimal getTienHoan7Ngay() { return tienHoan7Ngay; }
    public BigDecimal getDoanhThuThuan7Ngay() { return tienBan7Ngay.subtract(tienHoan7Ngay); }
    public int getSoGiaoDich7Ngay() { return soGiaoDich7Ngay; }
    public int getSoPhieuChoDuyet() { return soPhieuChoDuyet; }
    public int getSoSanPhamSapHet() { return soSanPhamSapHet; }
    public int getSoSanPhamHetHang() { return soSanPhamHetHang; }
    public Map<String, Long> getDoanhThuTheoNgay() { return new LinkedHashMap<>(doanhThuTheoNgay); }
    public List<String[]> getGiaoDichGanDay() { return new ArrayList<>(giaoDichGanDay); }
    public List<String[]> getLichLamViecSapToi() { return new ArrayList<>(lichLamViecSapToi); }
}
