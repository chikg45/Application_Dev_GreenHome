package dto;

/**
 * Mot o chi so KPI hien thi tren man hinh Thong ke va Tong quan.
 */
public class KpiDTO {
    private String ten;
    private String giaTri;
    private String moTa;

    public KpiDTO(String ten, String giaTri, String moTa) {
        this.ten = ten;
        this.giaTri = giaTri;
        this.moTa = moTa;
    }

    public String getTen() { return ten; }
    public String getGiaTri() { return giaTri; }
    public String getMoTa() { return moTa; }
}
