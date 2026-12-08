package dto;

import enums.HinhThucXuLy;
import enums.TinhTrangKhiDoiTra;
import enums.TrangThaiDuyet;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import util.SerialUtils;

/**
 * Bộ đối tượng truyền dữ liệu (DTO) dùng chung cho quy trình Đổi / Trả sản phẩm 3 bước (UC007, UC008).
 */
public final class DoiTraDTO {

    private DoiTraDTO() {
    }

    /** Kết quả tách phiếu và số điểm thực tế vừa cộng cho khách. */
    public record KetQuaDuyet(Map<TrangThaiDuyet, String> maPhieuTheoTrangThai, int diemDaHoan) {
        public KetQuaDuyet {
            maPhieuTheoTrangThai = Map.copyOf(maPhieuTheoTrangThai);
        }
    }

    /** Lịch sử Serial đã được giữ chỗ bởi phiếu Chờ duyệt hoặc Đã duyệt. */
    public static class LichSuSerial {
        private final int soLuongDaYeuCau;
        private final List<String> danhSachSerialDaYeuCau;
        private final boolean khongRoRang;

        public LichSuSerial(int soLuongDaYeuCau, List<String> danhSachSerialDaYeuCau,
                            boolean khongRoRang) {
            this.soLuongDaYeuCau = Math.max(0, soLuongDaYeuCau);
            this.danhSachSerialDaYeuCau = danhSachSerialDaYeuCau == null
                    ? new ArrayList<>() : new ArrayList<>(danhSachSerialDaYeuCau);
            this.khongRoRang = khongRoRang;
        }

        public int getSoLuongDaYeuCau() { return soLuongDaYeuCau; }
        public List<String> getDanhSachSerialDaYeuCau() {
            return new ArrayList<>(danhSachSerialDaYeuCau);
        }
        public boolean isKhongRoRang() { return khongRoRang; }
    }

    /** Một dòng sản phẩm khách hàng yêu cầu đổi/trả, kèm chính xác Serial của từng thiết bị. */
    public static class DongYeuCau {
        private final int idChiTietHD;
        private final int soLuong;
        private final List<String> danhSachSerial;
        private HinhThucXuLy huongXuLy;
        private TinhTrangKhiDoiTra tinhTrang;
        private String lyDo;

        /** Constructor tương thích với dữ liệu tổng hợp phiếu cũ; không dùng để gửi yêu cầu mới. */
        public DongYeuCau(int idChiTietHD, int soLuong) {
            this(idChiTietHD, soLuong, Collections.emptyList());
        }

        public DongYeuCau(int idChiTietHD, List<String> danhSachSerial) {
            this(idChiTietHD, danhSachSerial == null ? 0 : danhSachSerial.size(), danhSachSerial);
        }

        public DongYeuCau(int idChiTietHD, int soLuong, List<String> danhSachSerial) {
            this.idChiTietHD = idChiTietHD;
            this.soLuong = soLuong;
            this.danhSachSerial = danhSachSerial == null
                    ? new ArrayList<>() : new ArrayList<>(danhSachSerial);
        }

        public DongYeuCau(int id, List<String> serials, HinhThucXuLy huong, TinhTrangKhiDoiTra tt, String lyDo) {
            this(id, serials == null ? 0 : serials.size(), serials, huong, tt, lyDo);
        }
        public DongYeuCau(int id, int sl, List<String> serials, HinhThucXuLy huong, TinhTrangKhiDoiTra tt, String lyDo) {
            this(id, sl, serials);
            this.huongXuLy = huong;
            this.tinhTrang = tt;
            this.lyDo = lyDo;
        }
        public HinhThucXuLy getHuongXuLy() { return huongXuLy; }
        public TinhTrangKhiDoiTra getTinhTrang() { return tinhTrang; }
        public String getLyDo() { return lyDo; }

        public int getIdChiTietHD() { return idChiTietHD; }
        public int getSoLuong() { return soLuong; }
        public List<String> getDanhSachSerial() { return new ArrayList<>(danhSachSerial); }
    }

    /** Thông tin một dòng sản phẩm trong hóa đơn gốc phục vụ tra cứu đổi/trả. */
    public static class DongHoaDon {
        private final int idChiTietHD;
        private final String maSP;
        private final String tenSP;
        private final int soLuong;
        private final BigDecimal donGiaGoc;
        private final BigDecimal soTienGiam;
        private final BigDecimal giaThucTra;
        private final String serialIMEI;
        private final int soLuongDaYeuCau;
        private final List<String> danhSachSerialDaYeuCau;
        private final boolean lichSuSerialKhongRoRang;

        public DongHoaDon(int idChiTietHD, String maSP, String tenSP,
                          int soLuong, BigDecimal donGiaGoc, BigDecimal soTienGiam,
                          BigDecimal giaThucTra, String serialIMEI, int soLuongDaYeuCau) {
            this(idChiTietHD, maSP, tenSP, soLuong, donGiaGoc, soTienGiam, giaThucTra,
                    serialIMEI, soLuongDaYeuCau, Collections.emptyList(), false);
        }

        public DongHoaDon(int idChiTietHD, String maSP, String tenSP,
                          int soLuong, BigDecimal donGiaGoc, BigDecimal soTienGiam,
                          BigDecimal giaThucTra, String serialIMEI, int soLuongDaYeuCau,
                          List<String> danhSachSerialDaYeuCau, boolean lichSuSerialKhongRoRang) {
            this.idChiTietHD = idChiTietHD;
            this.maSP = maSP;
            this.tenSP = tenSP;
            this.soLuong = soLuong;
            this.donGiaGoc = donGiaGoc == null ? BigDecimal.ZERO : donGiaGoc;
            this.soTienGiam = soTienGiam == null ? BigDecimal.ZERO : soTienGiam;
            this.giaThucTra = giaThucTra == null ? this.donGiaGoc : giaThucTra;
            this.serialIMEI = serialIMEI == null ? "" : serialIMEI.trim();
            this.soLuongDaYeuCau = Math.max(0, soLuongDaYeuCau);
            this.danhSachSerialDaYeuCau = danhSachSerialDaYeuCau == null
                    ? new ArrayList<>() : new ArrayList<>(danhSachSerialDaYeuCau);
            this.lichSuSerialKhongRoRang = lichSuSerialKhongRoRang;
        }

        public int getIdChiTietHD() { return idChiTietHD; }
        public String getMaSP() { return maSP; }
        public String getTenSP() { return tenSP; }
        public int getSoLuong() { return soLuong; }
        public BigDecimal getDonGiaGoc() { return donGiaGoc; }
        public BigDecimal getSoTienGiam() { return soTienGiam; }
        public BigDecimal getGiaThucTra() { return giaThucTra; }
        public String getSerialIMEI() { return serialIMEI; }
        public int getSoLuongDaYeuCau() { return soLuongDaYeuCau; }
        public int getSoLuongConLai() { return Math.max(0, soLuong - soLuongDaYeuCau); }
        public List<String> getDanhSachSerialGoc() { return SerialUtils.tachDanhSach(serialIMEI); }
        public List<String> getDanhSachSerialDaYeuCau() { return new ArrayList<>(danhSachSerialDaYeuCau); }
        public boolean isLichSuSerialKhongRoRang() { return lichSuSerialKhongRoRang; }

        public boolean isSerialGocHopLe() {
            List<String> serials = getDanhSachSerialGoc();
            if (serials.size() != soLuong) {
                return false;
            }
            Set<String> unique = new HashSet<>();
            for (String serial : serials) {
                if (!unique.add(SerialUtils.chuanHoa(serial))) {
                    return false;
                }
            }
            return true;
        }

        public boolean isLichSuSerialHopLe() {
            if (lichSuSerialKhongRoRang) {
                return false;
            }
            Set<String> serialGoc = new HashSet<>();
            for (String serial : getDanhSachSerialGoc()) {
                serialGoc.add(SerialUtils.chuanHoa(serial));
            }
            Set<String> serialDaYeuCau = new HashSet<>();
            for (String serial : danhSachSerialDaYeuCau) {
                String normalized = SerialUtils.chuanHoa(serial);
                if (!serialGoc.contains(normalized) || !serialDaYeuCau.add(normalized)) {
                    return false;
                }
            }
            return serialDaYeuCau.size() == soLuongDaYeuCau;
        }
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

    /** Dữ liệu một dòng chi tiết phiếu đổi/trả đọc thô từ DAO để BUS tổng hợp nghiệp vụ. */
    public static class DongPhieuTho {
        private final int idChiTietHD;
        private final String maSP;
        private final String tenSP;
        private final int soLuong;
        private final double donGia;
        private final double donGiaGoc;
        private final String serialIMEI;
        private final String lyDo;
        private final HinhThucXuLy hinhThucXuLy;
        private final TinhTrangKhiDoiTra tinhTrangKhiDoiTra;

        public DongPhieuTho(int idChiTietHD, String maSP, String tenSP, int soLuong,
                            double donGia, double donGiaGoc, String serialIMEI, String lyDo,
                            HinhThucXuLy hinhThucXuLy, TinhTrangKhiDoiTra tinhTrangKhiDoiTra) {
            this.idChiTietHD = idChiTietHD;
            this.maSP = maSP == null ? "" : maSP;
            this.tenSP = tenSP == null ? "" : tenSP;
            this.soLuong = soLuong;
            this.donGia = donGia;
            this.donGiaGoc = donGiaGoc;
            this.serialIMEI = serialIMEI == null ? "" : serialIMEI.trim();
            this.lyDo = lyDo == null ? "" : lyDo;
            this.hinhThucXuLy = hinhThucXuLy;
            this.tinhTrangKhiDoiTra = tinhTrangKhiDoiTra;
        }

        public int getIdChiTietHD() { return idChiTietHD; }
        public String getMaSP() { return maSP; }
        public String getTenSP() { return tenSP; }
        public int getSoLuong() { return soLuong; }
        public double getDonGia() { return donGia; }
        public double getDonGiaGoc() { return donGiaGoc; }
        public String getSerialIMEI() { return serialIMEI; }
        public String getLyDo() { return lyDo; }
        public HinhThucXuLy getHinhThucXuLy() { return hinhThucXuLy; }
        public TinhTrangKhiDoiTra getTinhTrangKhiDoiTra() { return tinhTrangKhiDoiTra; }
    }

    /** Dữ liệu thô của một phiếu đổi/trả từ DAO (chưa tính tiền hoàn / điểm hoàn ở tầng BUS). */
    public static class PhieuTho {
        private final String maPhieu;
        private final String maHD;
        private final String maNV;
        private final String tenNguoiLap;
        private final String tenNguoiDuyet;
        private final String tenLienHe;
        private final String sdtLienHe;
        private final boolean laKhachVangLai;
        private final int diemSuDungHD;
        private final double tongHangHD;
        private final String hienTrang;
        private final String phuKien;
        private final TrangThaiDuyet trangThai;
        private final LocalDateTime ngayLap;
        private final List<DongPhieuTho> danhSachDong = new ArrayList<>();

        public PhieuTho(String maPhieu, String maHD, String maNV, String tenNguoiLap,
                        String tenNguoiDuyet, String tenLienHe, String sdtLienHe,
                        boolean laKhachVangLai, int diemSuDungHD, double tongHangHD,
                        String hienTrang, String phuKien, TrangThaiDuyet trangThai,
                        LocalDateTime ngayLap) {
            this.maPhieu = maPhieu;
            this.maHD = maHD;
            this.maNV = maNV;
            this.tenNguoiLap = tenNguoiLap;
            this.tenNguoiDuyet = tenNguoiDuyet == null ? "" : tenNguoiDuyet;
            this.tenLienHe = tenLienHe == null ? "" : tenLienHe;
            this.sdtLienHe = sdtLienHe == null ? "" : sdtLienHe;
            this.laKhachVangLai = laKhachVangLai;
            this.diemSuDungHD = Math.max(0, diemSuDungHD);
            this.tongHangHD = Math.max(0, tongHangHD);
            this.hienTrang = hienTrang == null ? "" : hienTrang;
            this.phuKien = phuKien == null ? "" : phuKien;
            this.trangThai = trangThai;
            this.ngayLap = ngayLap;
        }

        public String getMaPhieu() { return maPhieu; }
        public String getMaHD() { return maHD; }
        public String getMaNV() { return maNV; }
        public String getTenNguoiLap() { return tenNguoiLap; }
        public String getTenNguoiDuyet() { return tenNguoiDuyet; }
        public String getTenLienHe() { return tenLienHe; }
        public String getSdtLienHe() { return sdtLienHe; }
        public boolean isLaKhachVangLai() { return laKhachVangLai; }
        public int getDiemSuDungHD() { return diemSuDungHD; }
        public double getTongHangHD() { return tongHangHD; }
        public String getHienTrang() { return hienTrang; }
        public String getPhuKien() { return phuKien; }
        public TrangThaiDuyet getTrangThai() { return trangThai; }
        public LocalDateTime getNgayLap() { return ngayLap; }
        public List<DongPhieuTho> getDanhSachDong() { return danhSachDong; }
    }

    /** Thông tin tổng hợp của một phiếu đổi/trả dùng truyền từ BUS → UI & JasperReports. */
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
        private final HinhThucXuLy huongXuLy;
        private final TinhTrangKhiDoiTra tinhTrangSP;
        private final TrangThaiDuyet trangThai;
        private final LocalDateTime ngayLap;
        private final List<DongYeuCau> chiTiet;
        private final BigDecimal tongTienHoan;
        private final int diemHoanLaiDuKien;
        private final String tomTatSanPham;

        public Phieu(String maPhieu, String maHD, String maNV, String tenNguoiLap,
                     String tenNguoiDuyet, String tenLienHe, String sdtLienHe,
                     String lyDo, String hienTrang, String phuKien,
                     HinhThucXuLy huongXuLy, TinhTrangKhiDoiTra tinhTrangSP,
                     TrangThaiDuyet trangThai, LocalDateTime ngayLap,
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
            this.huongXuLy = huongXuLy != null ? huongXuLy : HinhThucXuLy.HOAN_TIEN;
            this.tinhTrangSP = tinhTrangSP != null ? tinhTrangSP : TinhTrangKhiDoiTra.CON_NGUYEN_VEN;
            this.trangThai = trangThai != null ? trangThai : TrangThaiDuyet.CHO_DUYET;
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
        public HinhThucXuLy getHuongXuLy() { return huongXuLy; }
        public TinhTrangKhiDoiTra getTinhTrangSP() { return tinhTrangSP; }
        public TrangThaiDuyet getTrangThai() { return trangThai; }
        public LocalDateTime getNgayLap() { return ngayLap; }
        public List<DongYeuCau> getChiTiet() { return new ArrayList<>(chiTiet); }
        public BigDecimal getTongTienHoan() { return tongTienHoan; }
        public int getDiemHoanLaiDuKien() { return diemHoanLaiDuKien; }
        public boolean coHuongXuLy(HinhThucXuLy h) {
            return chiTiet.stream().anyMatch(d -> (d.getHuongXuLy() == null ? huongXuLy : d.getHuongXuLy()) == h);
        }
        public boolean coTinhTrang(TinhTrangKhiDoiTra t) {
            return chiTiet.stream().anyMatch(d -> (d.getTinhTrang() == null ? tinhTrangSP : d.getTinhTrang()) == t);
        }
        public String getMoTaHuongXuLy() {
            return coHuongXuLy(HinhThucXuLy.HOAN_TIEN) && coHuongXuLy(HinhThucXuLy.DOI_SAN_PHAM)
                    ? "Đổi mới và hoàn tiền" : huongXuLy.getTenHienThi();
        }
        public String getMoTaTinhTrang() {
            long n = java.util.Arrays.stream(TinhTrangKhiDoiTra.values()).filter(this::coTinhTrang).count();
            return n > 1 ? "Nhiều tình trạng" : tinhTrangSP.getTenHienThi();
        }
        public String getTomTatSanPham() { return tomTatSanPham; }
    }
}
