package dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ket qua tong hop bao cao thong ke de hien thi len Bang va Bieu do.
 */
public class BaoCaoThongKeDTO {
    private List<KpiDTO> danhSachKpi;
    private String tieuDe;
    private String[] cot;
    private List<String[]> danhSachDong;
    private Map<String, Long> bieuDo;
    private boolean hienThiTien;
    private String ghiChu;

    public BaoCaoThongKeDTO(List<KpiDTO> danhSachKpi, String tieuDe, String[] cot,
                            List<String[]> danhSachDong, Map<String, Long> bieuDo,
                            boolean hienThiTien, String ghiChu) {
        this.danhSachKpi = new ArrayList<>(danhSachKpi);
        this.tieuDe = tieuDe;
        this.cot = cot;
        this.danhSachDong = new ArrayList<>(danhSachDong);
        this.bieuDo = new LinkedHashMap<>(bieuDo);
        this.hienThiTien = hienThiTien;
        this.ghiChu = ghiChu;
    }

    public List<KpiDTO> getDanhSachKpi() { return new ArrayList<>(danhSachKpi); }
    public String getTieuDe() { return tieuDe; }
    public String[] getCot() { return cot; }
    public List<String[]> getDanhSachDong() { return new ArrayList<>(danhSachDong); }
    public Map<String, Long> getBieuDo() { return new LinkedHashMap<>(bieuDo); }
    public boolean isHienThiTien() { return hienThiTien; }
    public String getGhiChu() { return ghiChu; }
}
