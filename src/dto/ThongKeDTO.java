package dto;

import enums.TrangThaiDuyet;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bộ đối tượng truyền dữ liệu (DTO) thống nhất cho phân hệ Báo cáo Thống kê (UC003) và Tổng quan (Dashboard).
 */
public final class ThongKeDTO {

    private ThongKeDTO() {
    }

    /** Một ô chỉ số KPI hiển thị trên màn hình Thống kê. */
    public static class Kpi {
        private final String ten;
        private final String giaTri;
        private final String moTa;

        public Kpi(String ten, String giaTri, String moTa) {
            this.ten = ten;
            this.giaTri = giaTri;
            this.moTa = moTa;
        }

        public String getTen() { return ten; }
        public String getGiaTri() { return giaTri; }
        public String getMoTa() { return moTa; }
    }

    /** Một dòng dữ liệu bán hàng phục vụ thống kê doanh thu, sản phẩm, khách hàng. */
    public static class DongBan {
        private final String maHD;
        private final LocalDate ngay;
        private final String maKH;
        private final String tenKH;
        private final String maSP;
        private final String tenSP;
        private final int soLuong;
        private final BigDecimal tien;

        public DongBan(String maHD, LocalDate ngay, String maKH, String tenKH,
                       String maSP, String tenSP, int soLuong, BigDecimal tien) {
            this.maHD = maHD;
            this.ngay = ngay;
            this.maKH = maKH;
            this.tenKH = tenKH;
            this.maSP = maSP;
            this.tenSP = tenSP;
            this.soLuong = soLuong;
            this.tien = tien;
        }

        public String getMaHD() { return maHD; }
        public LocalDate getNgay() { return ngay; }
        public String getMaKH() { return maKH; }
        public String getTenKH() { return tenKH; }
        public String getMaSP() { return maSP; }
        public String getTenSP() { return tenSP; }
        public int getSoLuong() { return soLuong; }
        public BigDecimal getTien() { return tien; }
    }

    /** Thông tin một phiếu đổi/trả dùng cho báo cáo thống kê. */
    public static class PhieuTra {
        private final String maPhieu;
        private final LocalDate ngay;
        private final TrangThaiDuyet trangThai;
        private final BigDecimal tienHoan;

        public PhieuTra(String maPhieu, LocalDate ngay, TrangThaiDuyet trangThai, BigDecimal tienHoan) {
            this.maPhieu = maPhieu;
            this.ngay = ngay;
            this.trangThai = trangThai;
            this.tienHoan = tienHoan;
        }

        public String getMaPhieu() { return maPhieu; }
        public LocalDate getNgay() { return ngay; }
        public TrangThaiDuyet getTrangThai() { return trangThai; }
        public BigDecimal getTienHoan() { return tienHoan; }
    }

    /** Gói dữ liệu thô bán hàng và đổi/trả lấy từ CSDL để tổng hợp báo cáo. */
    public static class DuLieu {
        private final List<DongBan> danhSachBan;
        private final List<PhieuTra> danhSachTra;

        public DuLieu(List<DongBan> danhSachBan, List<PhieuTra> danhSachTra) {
            this.danhSachBan = new ArrayList<>(danhSachBan);
            this.danhSachTra = new ArrayList<>(danhSachTra);
        }

        public List<DongBan> getDanhSachBan() { return new ArrayList<>(danhSachBan); }
        public List<PhieuTra> getDanhSachTra() { return new ArrayList<>(danhSachTra); }
    }

    /** Kết quả tổng hợp báo cáo thống kê để hiển thị lên Bảng và Biểu đồ. */
    public static class BaoCao {
        private final List<Kpi> danhSachKpi;
        private final String tieuDe;
        private final String[] cot;
        private final List<String[]> danhSachDong;
        private final Map<String, Long> bieuDo;
        private final boolean hienThiTien;
        private final String ghiChu;

        public BaoCao(List<Kpi> danhSachKpi, String tieuDe, String[] cot,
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

        public List<Kpi> getDanhSachKpi() { return new ArrayList<>(danhSachKpi); }
        public String getTieuDe() { return tieuDe; }
        public String[] getCot() { return cot; }
        public List<String[]> getDanhSachDong() { return new ArrayList<>(danhSachDong); }
        public Map<String, Long> getBieuDo() { return new LinkedHashMap<>(bieuDo); }
        public boolean isHienThiTien() { return hienThiTien; }
        public String getGhiChu() { return ghiChu; }
    }

    /** Dữ liệu thực 7 ngày gần nhất từ SQL Server hiển thị trên màn hình Tổng quan (Dashboard). */
    public static class TongQuan {
        private final BigDecimal tienBan7Ngay;
        private final BigDecimal tienHoan7Ngay;
        private final int soGiaoDich7Ngay;
        private final int soPhieuChoDuyet;
        private final int soSanPhamSapHet;
        private final int soSanPhamHetHang;
        private final Map<String, Long> doanhThuTheoNgay;
        private final List<String[]> giaoDichGanDay;
        private final List<String[]> lichLamViecSapToi;

        public TongQuan(BigDecimal tienBan7Ngay, BigDecimal tienHoan7Ngay, int soGiaoDich7Ngay,
                        int soPhieuChoDuyet, int soSanPhamSapHet,
                        Map<String, Long> doanhThuTheoNgay,
                        List<String[]> giaoDichGanDay,
                        List<String[]> lichLamViecSapToi) {
            this(tienBan7Ngay, tienHoan7Ngay, soGiaoDich7Ngay, soPhieuChoDuyet,
                    soSanPhamSapHet, 0, doanhThuTheoNgay, giaoDichGanDay, lichLamViecSapToi);
        }

        public TongQuan(BigDecimal tienBan7Ngay, BigDecimal tienHoan7Ngay, int soGiaoDich7Ngay,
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
}
