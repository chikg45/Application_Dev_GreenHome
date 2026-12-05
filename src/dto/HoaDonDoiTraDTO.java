package dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Thong tin hoa don goc de tra cuu khi tiep nhan yeu cau doi/tra.
 */
public class HoaDonDoiTraDTO {
    private String maHD;
    private String tenKhachHang;
    private String soDienThoai;
    private LocalDate ngayMua;
    private int diemSuDung;
    private List<DongHoaDonDoiTraDTO> danhSachDong;

    public HoaDonDoiTraDTO(String maHD, String tenKhachHang, String soDienThoai,
                           LocalDate ngayMua, List<DongHoaDonDoiTraDTO> danhSachDong) {
        this(maHD, tenKhachHang, soDienThoai, ngayMua, 0, danhSachDong);
    }

    public HoaDonDoiTraDTO(String maHD, String tenKhachHang, String soDienThoai,
                           LocalDate ngayMua, int diemSuDung, List<DongHoaDonDoiTraDTO> danhSachDong) {
        this.maHD = maHD;
        this.tenKhachHang = tenKhachHang;
        this.soDienThoai = soDienThoai;
        this.ngayMua = ngayMua;
        this.diemSuDung = Math.max(0, diemSuDung);
        this.danhSachDong = new ArrayList<>(danhSachDong);
    }

    public int getDiemSuDung() {
        return diemSuDung;
    }

    public String getMaHD() {
        return maHD;
    }

    public String getTenKhachHang() {
        return tenKhachHang;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public LocalDate getNgayMua() {
        return ngayMua;
    }

    public List<DongHoaDonDoiTraDTO> getDanhSachDong() {
        return danhSachDong;
    }
}
