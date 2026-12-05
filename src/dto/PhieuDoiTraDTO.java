package dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Thong tin tong hop cua mot phieu doi/tra dung truyen giua DAO -> BUS -> UI.
 */
public class PhieuDoiTraDTO {
    private String maPhieu;
    private String maHD;
    private String maNV;
    private String tenNguoiLap;
    private String tenNguoiDuyet;
    private String tenLienHe;
    private String sdtLienHe;
    private String lyDo;
    private String hienTrang;
    private String phuKien;
    private String huongXuLy;
    private String tinhTrangSP;
    private String trangThai;
    private LocalDateTime ngayLap;
    private List<DongDoiTraDTO> chiTiet;
    private BigDecimal tongTienHoan;
    private int diemHoanLaiDuKien;
    private String tomTatSanPham;

    public PhieuDoiTraDTO(String maPhieu, String maHD, String maNV, String tenNguoiLap,
                          String tenNguoiDuyet, String tenLienHe, String sdtLienHe,
                          String lyDo, String hienTrang, String phuKien, String huongXuLy,
                          String tinhTrangSP, String trangThai, LocalDateTime ngayLap,
                          List<DongDoiTraDTO> chiTiet, BigDecimal tongTienHoan,
                          int diemHoanLaiDuKien, String tomTatSanPham) {
        this.maPhieu = maPhieu;
        this.maHD = maHD;
        this.maNV = maNV;
        this.tenNguoiLap = tenNguoiLap;
        this.tenNguoiDuyet = tenNguoiDuyet;
        this.tenLienHe = tenLienHe;
        this.sdtLienHe = sdtLienHe;
        this.lyDo = lyDo;
        this.hienTrang = hienTrang;
        this.phuKien = phuKien;
        this.huongXuLy = huongXuLy;
        this.tinhTrangSP = tinhTrangSP;
        this.trangThai = trangThai;
        this.ngayLap = ngayLap;
        this.chiTiet = new ArrayList<>(chiTiet);
        this.tongTienHoan = tongTienHoan == null ? BigDecimal.ZERO : tongTienHoan;
        this.diemHoanLaiDuKien = Math.max(0, diemHoanLaiDuKien);
        this.tomTatSanPham = tomTatSanPham == null ? "" : tomTatSanPham;
    }

    public String getMaPhieu() { return maPhieu; }
    public String getMaHD() { return maHD; }
    public String getMaNV() { return maNV; }
    public String getTenNguoiLap() { return tenNguoiLap; }
    public String getTenNguoiDuyet() { return tenNguoiDuyet; }
    public String getTenLienHe() { return tenLienHe; }
    public String getSdtLienHe() { return sdtLienHe; }
    public String getLyDo() { return lyDo; }
    public String getHienTrang() { return hienTrang; }
    public String getPhuKien() { return phuKien; }
    public String getHuongXuLy() { return huongXuLy; }
    public String getTinhTrangSP() { return tinhTrangSP; }
    public String getTrangThai() { return trangThai; }
    public LocalDateTime getNgayLap() { return ngayLap; }
    public List<DongDoiTraDTO> getChiTiet() { return new ArrayList<>(chiTiet); }
    public BigDecimal getTongTienHoan() { return tongTienHoan; }
    public int getDiemHoanLaiDuKien() { return diemHoanLaiDuKien; }
    public String getTomTatSanPham() { return tomTatSanPham; }
}
