package report;

/**
 * Bean đại diện 1 dòng kiểm định trên mẫu PhieuDoiTra.jrxml (dùng cho JRBeanCollectionDataSource).
 */
public class DongDoiTraIn {
    private String mucKiemDinh;
    private String noiDung;

    public DongDoiTraIn(String mucKiemDinh, String noiDung) {
        this.mucKiemDinh = mucKiemDinh;
        this.noiDung = noiDung;
    }

    public String getMucKiemDinh() {
        return mucKiemDinh;
    }

    public String getNoiDung() {
        return noiDung;
    }
}
