package dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Bộ đối tượng truyền dữ liệu (DTO) dùng chung cho quy trình Đổi / Trả sản phẩm 3 bước (UC007, UC008).
 */
public final class DoiTraDTO {

    private DoiTraDTO() {
    }

    /** Một dòng sản phẩm khách hàng yêu cầu đổi/trả (gắn với idChiTietHD gốc). */
    public static class DongYeuCau {
        private final int idChiTietHD;
        private final int soLuong;

        public DongYeuCau(int idChiTietHD, int soLuong) {
            this.idChiTietHD = idChiTietHD;
            this.soLuong = soLuong;
        }

        public int getIdChiTietHD() { return idChiTietHD; }
        public int getSoLuong() { return soLuong; }
    }

    /** Thông tin một dòng sản phẩm trong hóa đơn gốc phục vụ tra cứu đổi/trả. */
    public static class DongHoaDon {
        private final int idChiTietHD;
        private final String maSP;
        private final String tenSP;
        private final int soLuong;
        private final BigDecimal donGiaGoc;
        private final BigDecimal giaThucTra;
        private final String serialIMEI;
        private final int soLuongDaYeuCau;

        public DongHoaDon(int idChiTietHD, String maSP, String tenSP,
                          int soLuong, BigDecimal giaThucTra,
                          String serialIMEI, int soLuongDaYeuCau) {
            this(idChiTietHD, maSP, tenSP, soLuong, giaThucTra, giaThucTra, serialIMEI, soLuongDaYeuCau);
        }

        public DongHoaDon(int idChiTietHD, String maSP, String tenSP,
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

        public int getIdChiTietHD() { return idChiTietHD; }
        public String getMaSP() { return maSP; }
        public String getTenSP() { return tenSP; }
        public int getSoLuong() { return soLuong; }
        public BigDecimal getDonGiaGoc() { return donGiaGoc; }
        public BigDecimal getGiaThucTra() { return giaThucTra; }
        public String getSerialIMEI() { return serialIMEI; }
        public int getSoLuongDaYeuCau() { return soLuongDaYeuCau; }
        public int getSoLuongConLai() { return Math.max(0, soLuong - soLuongDaYeuCau); }
    }

    /** Thông tin hóa đơn gốc để tra cứu khi tiếp nhận yêu cầu đổi/trả. */
    public static class HoaDonGoc {
        private final String maHD;
        private final String tenKhachHang;
        private final String soDienThoai;
        private final LocalDate ngayMua;
        private final int diemSuDung;
        private final List<DongHoaDon> danhSachDong;

        public HoaDonGoc(String maHD, String tenKhachHang, String soDienThoai,
                         LocalDate ngayMua, List<DongHoaDon> danhSachDong) {
            this(maHD, tenKhachHang, soDienThoai, ngayMua, 0, danhSachDong);
        }

        public HoaDonGoc(String maHD, String tenKhachHang, String soDienThoai,
                         LocalDate ngayMua, int diemSuDung, List<DongHoaDon> danhSachDong) {
            this.maHD = maHD;
            this.tenKhachHang = tenKhachHang;
            this.soDienThoai = soDienThoai;
            this.ngayMua = ngayMua;
            this.diemSuDung = Math.max(0, diemSuDung);
            this.danhSachDong = new ArrayList<>(danhSachDong);
        }

        public String getMaHD() { return maHD; }
        public String getTenKhachHang() { return tenKhachHang; }
        public String getSoDienThoai() { return soDienThoai; }
        public LocalDate getNgayMua() { return ngayMua; }
        public int getDiemSuDung() { return diemSuDung; }
        public List<DongHoaDon> getDanhSachDong() { return danhSachDong; }
    }

    /** Thông tin tổng hợp của một phiếu đổi/trả dùng truyền giữa DAO → BUS → UI & JasperReports. */
    public static class Phieu {
        private final String maPhieu;
        private final String maHD;
        private final String maNV;
        private final String tenNguoiLap;
        private final String tenNguoiDuyet;
        private final String tenLienHe;
        private final String sdtLienHe;
        private final String lyDo;
        private final String hienTrang;
        private final String phuKien;
        private final String huongXuLy;
        private final String tinhTrangSP;
        private final String trangThai;
        private final LocalDateTime ngayLap;
        private final List<DongYeuCau> chiTiet;
        private final BigDecimal tongTienHoan;
        private final int diemHoanLaiDuKien;
        private final String tomTatSanPham;

        public Phieu(String maPhieu, String maHD, String maNV, String tenNguoiLap,
                     String tenNguoiDuyet, String tenLienHe, String sdtLienHe,
                     String lyDo, String hienTrang, String phuKien, String huongXuLy,
                     String tinhTrangSP, String trangThai, LocalDateTime ngayLap,
                     List<DongYeuCau> chiTiet, BigDecimal tongTienHoan,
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
        public List<DongYeuCau> getChiTiet() { return new ArrayList<>(chiTiet); }
        public BigDecimal getTongTienHoan() { return tongTienHoan; }
        public int getDiemHoanLaiDuKien() { return diemHoanLaiDuKien; }
        public String getTomTatSanPham() { return tomTatSanPham; }
    }
}
