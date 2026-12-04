package bus;

import dao.NhanVienDAO;
import dao.ThongKeDAO;
import dto.BaoCaoThongKeDTO;
import dto.DongBanThongKeDTO;
import dto.DuLieuThongKeDTO;
import dto.KpiDTO;
import dto.PhieuTraThongKeDTO;
import dto.TongQuanDTO;
import entity.KhachHang;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Lớp nghiệp vụ báo cáo thống kê (UC003, BC-01..BC-04) và màn hình Tổng quan.
 */
public class ThongKeBUS {

    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DINH_DANG_THANG = DateTimeFormatter.ofPattern("MM/yyyy");

    private final ThongKeDAO thongKeDAO = new ThongKeDAO();
    private final NhanVienDAO nhanVienDAO = new NhanVienDAO();

    /** Tải dữ liệu thống kê từ CSDL trong khoảng thời gian (chỉ Quản lý). */
    public DuLieuThongKeDTO taiDuLieu(String maNV, LocalDate tuNgay, LocalDate denNgay) {
        if (tuNgay == null || denNgay == null || tuNgay.isAfter(denNgay)) {
            throw new IllegalArgumentException("Khoảng thời gian không hợp lệ (Từ ngày phải <= Đến ngày).");
        }
        if (maNV == null || maNV.isBlank() || !nhanVienDAO.laQuanLyHoatDong(maNV)) {
            throw new IllegalStateException("Chỉ Quản lý được xem báo cáo thống kê.");
        }
        return thongKeDAO.tai(tuNgay, denNgay);
    }

    /** Tải số liệu thực 7 ngày gần nhất cho màn hình Tổng quan (Dashboard). */
    public TongQuanDTO taiTongQuan(String maNV, boolean laQuanLy) {
        return thongKeDAO.taiTongQuan(maNV, laQuanLy);
    }

    /** Định dạng số tiền kiểu Việt Nam (VD: 18.990.000 đ). */
    public String dinhDangTien(BigDecimal soTien) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(soTien == null ? BigDecimal.ZERO : soTien) + " đ";
    }

    /** Tổng hợp số liệu báo cáo theo tab (Doanh thu / Sản phẩm / Khách hàng / Đổi trả). */
    public BaoCaoThongKeDTO tongHop(DuLieuThongKeDTO duLieu, String tab, String nhomThoiGian) {
        Map<String, NhomTongHop> theoHoaDon = new LinkedHashMap<>();
        Map<String, NhomTongHop> theoSanPham = new LinkedHashMap<>();
        Map<String, NhomTongHop> theoKhachHang = new LinkedHashMap<>();

        BigDecimal tongDoanhThu = BigDecimal.ZERO;
        BigDecimal tongHoanDuyet = BigDecimal.ZERO;
        long tongSoLuong = 0;

        for (DongBanThongKeDTO d : duLieu.getDanhSachBan()) {
            tongDoanhThu = tongDoanhThu.add(d.getTien());
            tongSoLuong += d.getSoLuong();

            NhomTongHop nhomHD = layHoacTaoNhom(theoHoaDon, d.getMaHD(), d.getTenKH(), d.getNgay());
            nhomHD.congThem(d);

            NhomTongHop nhomSP = layHoacTaoNhom(theoSanPham, d.getMaSP(), d.getTenSP(), null);
            nhomSP.congThem(d);

            NhomTongHop nhomKH = layHoacTaoNhom(theoKhachHang, d.getMaKH(), d.getTenKH(), null);
            nhomKH.congThem(d);
        }

        for (PhieuTraThongKeDTO p : duLieu.getDanhSachTra()) {
            if ("DA_DUYET".equals(p.getTrangThai())) {
                tongHoanDuyet = tongHoanDuyet.add(p.getTienHoan());
            }
        }

        if ("Doanh thu".equals(tab)) {
            return taoBaoCaoDoanhThu(theoHoaDon, tongDoanhThu, tongHoanDuyet, tongSoLuong, nhomThoiGian);
        }
        if ("Sản phẩm".equals(tab)) {
            return taoBaoCaoSanPham(theoSanPham, theoHoaDon.size(), tongDoanhThu, tongSoLuong);
        }
        if ("Khách hàng".equals(tab)) {
            return taoBaoCaoKhachHang(theoKhachHang);
        }
        return taoBaoCaoDoiTra(duLieu.getDanhSachTra(), tongHoanDuyet);
    }

    private BaoCaoThongKeDTO taoBaoCaoDoanhThu(Map<String, NhomTongHop> theoHoaDon,
                                               BigDecimal tongDoanhThu,
                                               BigDecimal tongHoanDuyet,
                                               long tongSoLuong,
                                               String nhomThoiGian) {
        List<KpiDTO> kpis = new ArrayList<>();
        kpis.add(new KpiDTO("Tổng bán hàng", dinhDangTien(tongDoanhThu), theoHoaDon.size() + " hóa đơn đã thanh toán"));
        kpis.add(new KpiDTO("Hoàn tiền đã duyệt", dinhDangTien(tongHoanDuyet), "Phiếu đã duyệt, hoàn tiền"));
        kpis.add(new KpiDTO("Doanh thu thuần", dinhDangTien(tongDoanhThu.subtract(tongHoanDuyet)), "Doanh thu - Tiền hoàn"));
        kpis.add(new KpiDTO("Sản phẩm đã bán", String.valueOf(tongSoLuong), "Tổng số lượng bán ra"));

        String[] cot = {"Ngày", "Mã hóa đơn", "Khách hàng", "Số lượng", "Tiền bán"};
        List<String[]> danhSachDong = new ArrayList<>();
        Map<LocalDate, BigDecimal> theoNgay = new TreeMap<>();

        for (NhomTongHop h : theoHoaDon.values()) {
            LocalDate moc = h.ngay;
            if ("Theo tháng".equals(nhomThoiGian)) {
                moc = moc.withDayOfMonth(1);
            } else if ("Theo tuần".equals(nhomThoiGian)) {
                moc = moc.minusDays(moc.getDayOfWeek().getValue() - 1);
            }
            BigDecimal cu = theoNgay.getOrDefault(moc, BigDecimal.ZERO);
            theoNgay.put(moc, cu.add(h.tien));

            danhSachDong.add(new String[]{
                h.ngay.format(DINH_DANG_NGAY),
                h.ma,
                h.ten,
                String.valueOf(h.soLuong),
                dinhDangTien(h.tien)
            });
        }

        Map<String, Long> bieuDo = new LinkedHashMap<>();
        for (Map.Entry<LocalDate, BigDecimal> entry : theoNgay.entrySet()) {
            String nhan;
            if ("Theo tháng".equals(nhomThoiGian)) {
                nhan = entry.getKey().format(DINH_DANG_THANG);
            } else if ("Theo tuần".equals(nhomThoiGian)) {
                nhan = "Tuần " + entry.getKey().format(DINH_DANG_NGAY);
            } else {
                nhan = entry.getKey().format(DINH_DANG_NGAY);
            }
            bieuDo.put(nhan, entry.getValue().longValue());
        }

        return new BaoCaoThongKeDTO(kpis, "Doanh thu bán hàng theo thời gian", cot, danhSachDong,
                bieuDo, true, "Số liệu tổng hợp từ hóa đơn và phiếu đổi/trả đã duyệt trong SQL Server.");
    }

    private BaoCaoThongKeDTO taoBaoCaoSanPham(Map<String, NhomTongHop> theoSanPham,
                                              int soHoaDon, BigDecimal tongDoanhThu, long tongSoLuong) {
        List<KpiDTO> kpis = new ArrayList<>();
        kpis.add(new KpiDTO("Mẫu hàng đã bán", String.valueOf(theoSanPham.size()), "Phân biệt theo mã sản phẩm"));
        kpis.add(new KpiDTO("Số lượng bán", String.valueOf(tongSoLuong), "Tổng số đơn vị"));
        kpis.add(new KpiDTO("Doanh thu sản phẩm", dinhDangTien(tongDoanhThu), "Sau khuyến mãi và điểm"));
        kpis.add(new KpiDTO("Số hóa đơn", String.valueOf(soHoaDon), "Hóa đơn đã thanh toán"));

        List<NhomTongHop> sapXep = new ArrayList<>(theoSanPham.values());
        sapXep.sort(new Comparator<NhomTongHop>() {
            @Override
            public int compare(NhomTongHop a, NhomTongHop b) {
                int cmp = Long.compare(b.soLuong, a.soLuong);
                return cmp != 0 ? cmp : a.ma.compareTo(b.ma);
            }
        });

        String[] cot = {"Mã SP", "Sản phẩm", "Số lượng", "Doanh thu", "Số hóa đơn"};
        List<String[]> danhSachDong = new ArrayList<>();
        Map<String, Long> bieuDo = new LinkedHashMap<>();
        for (NhomTongHop n : sapXep) {
            danhSachDong.add(new String[]{
                n.ma, n.ten, String.valueOf(n.soLuong), dinhDangTien(n.tien), String.valueOf(n.hoaDons.size())
            });
            if (bieuDo.size() < 10) {
                bieuDo.put(n.ma + " - " + n.ten, n.soLuong);
            }
        }

        return new BaoCaoThongKeDTO(kpis, "Top sản phẩm bán chạy theo số lượng", cot, danhSachDong,
                bieuDo, false, "Sắp xếp theo số lượng bán giảm dần.");
    }

    private BaoCaoThongKeDTO taoBaoCaoKhachHang(Map<String, NhomTongHop> theoKhachHang) {
        List<NhomTongHop> thanhVien = new ArrayList<>();
        int soHoaDonTV = 0;
        BigDecimal tongChiTieuTV = BigDecimal.ZERO;
        int soHoaDonVL = 0;
        BigDecimal tongChiTieuVL = BigDecimal.ZERO;

        for (NhomTongHop n : theoKhachHang.values()) {
            if (KhachHang.MA_KHACH_VANG_LAI.equals(n.ma)) {
                soHoaDonVL += n.hoaDons.size();
                tongChiTieuVL = tongChiTieuVL.add(n.tien);
            } else {
                thanhVien.add(n);
                soHoaDonTV += n.hoaDons.size();
                tongChiTieuTV = tongChiTieuTV.add(n.tien);
            }
        }

        BigDecimal tongBanHang = tongChiTieuTV.add(tongChiTieuVL);
        BigDecimal tyTrongTV = tinhPhanTram(tongChiTieuTV, tongBanHang);
        BigDecimal tyTrongVL = (tongBanHang.compareTo(BigDecimal.ZERO) > 0)
                ? new BigDecimal("100.0").subtract(tyTrongTV)
                : BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);

        String moTaTyTrongTV = (tongBanHang.compareTo(BigDecimal.ZERO) > 0)
                ? "Chiếm " + tyTrongTV.toPlainString() + "% tổng bán hàng"
                : "Chưa có giao dịch";
        String moTaTyTrongVL = (tongBanHang.compareTo(BigDecimal.ZERO) > 0)
                ? "Chiếm " + tyTrongVL.toPlainString() + "% tổng bán hàng"
                : "Chưa có giao dịch";

        List<KpiDTO> kpis = new ArrayList<>();
        kpis.add(new KpiDTO("Khách thành viên", String.valueOf(thanhVien.size()),
                soHoaDonTV + " hóa đơn thành viên"));
        kpis.add(new KpiDTO("Doanh thu thành viên", dinhDangTien(tongChiTieuTV), moTaTyTrongTV));
        kpis.add(new KpiDTO("Lượt khách vãng lai", String.valueOf(soHoaDonVL),
                "Tính theo lượt hóa đơn (không gộp Top KH)"));
        kpis.add(new KpiDTO("Doanh thu vãng lai", dinhDangTien(tongChiTieuVL), moTaTyTrongVL));

        thanhVien.sort(new Comparator<NhomTongHop>() {
            @Override
            public int compare(NhomTongHop a, NhomTongHop b) {
                int cmp = b.tien.compareTo(a.tien);
                return cmp != 0 ? cmp : a.ma.compareTo(b.ma);
            }
        });

        String[] cot = {"Mã KH", "Khách hàng", "Số hóa đơn", "Tổng chi tiêu"};
        List<String[]> danhSachDong = new ArrayList<>();
        Map<String, Long> bieuDo = new LinkedHashMap<>();
        for (NhomTongHop n : thanhVien) {
            danhSachDong.add(new String[]{
                n.ma, n.ten, String.valueOf(n.hoaDons.size()), dinhDangTien(n.tien)
            });
            if (bieuDo.size() < 10) {
                bieuDo.put(n.ma + " - " + n.ten, n.tien.longValue());
            }
        }

        String ghiChu = "Tách riêng thành viên & vãng lai (" + KhachHang.MA_KHACH_VANG_LAI + "): "
                + dinhDangTien(tongChiTieuTV) + " + " + dinhDangTien(tongChiTieuVL)
                + " = " + dinhDangTien(tongBanHang) + " (khớp 100% Tab Doanh thu).";
        return new BaoCaoThongKeDTO(kpis, "Top khách hàng thành viên theo tổng chi tiêu giảm dần",
                cot, danhSachDong, bieuDo, true, ghiChu);
    }

    private BigDecimal tinhPhanTram(BigDecimal phan, BigDecimal tong) {
        if (tong == null || tong.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return phan.multiply(BigDecimal.valueOf(100)).divide(tong, 1, RoundingMode.HALF_UP);
    }

    private BaoCaoThongKeDTO taoBaoCaoDoiTra(List<PhieuTraThongKeDTO> dsTra, BigDecimal tongHoanDuyet) {
        long choDuyet = 0;
        long daDuyet = 0;
        long tuChoi = 0;
        List<String[]> danhSachDong = new ArrayList<>();

        for (PhieuTraThongKeDTO p : dsTra) {
            String trangThaiHienThi;
            if ("CHO_DUYET".equals(p.getTrangThai())) {
                choDuyet++;
                trangThaiHienThi = "Chờ duyệt";
            } else if ("DA_DUYET".equals(p.getTrangThai())) {
                daDuyet++;
                trangThaiHienThi = "Đã duyệt";
            } else {
                tuChoi++;
                trangThaiHienThi = "Từ chối";
            }
            danhSachDong.add(new String[]{
                p.getMaPhieu(), p.getNgay().format(DINH_DANG_NGAY),
                trangThaiHienThi, dinhDangTien(p.getTienHoan())
            });
        }

        List<KpiDTO> kpis = new ArrayList<>();
        kpis.add(new KpiDTO("Chờ duyệt", String.valueOf(choDuyet), "Yêu cầu chưa xét duyệt"));
        kpis.add(new KpiDTO("Đã duyệt", String.valueOf(daDuyet), "Phiếu đã được Quản lý duyệt"));
        kpis.add(new KpiDTO("Từ chối", String.valueOf(tuChoi), "Phiếu bị từ chối"));
        kpis.add(new KpiDTO("Hoàn tiền đã duyệt", dinhDangTien(tongHoanDuyet), "Tổng tiền hoàn đã duyệt"));

        Map<String, Long> bieuDo = new LinkedHashMap<>();
        bieuDo.put("Chờ duyệt", choDuyet);
        bieuDo.put("Đã duyệt", daDuyet);
        bieuDo.put("Từ chối", tuChoi);

        String[] cot = {"Mã phiếu", "Ngày lập", "Trạng thái", "Giá trị yêu cầu hoàn"};
        return new BaoCaoThongKeDTO(kpis, "Thống kê phiếu đổi/trả theo trạng thái", cot, danhSachDong,
                bieuDo, false, "Tổng hợp các phiếu đổi/trả trong khoảng thời gian đã chọn.");
    }

    private NhomTongHop layHoacTaoNhom(Map<String, NhomTongHop> map, String ma, String ten, LocalDate ngay) {
        NhomTongHop nhom = map.get(ma);
        if (nhom == null) {
            nhom = new NhomTongHop();
            nhom.ma = ma;
            nhom.ten = ten;
            nhom.ngay = ngay;
            map.put(ma, nhom);
        }
        return nhom;
    }

    private static class NhomTongHop {
        String ma;
        String ten;
        LocalDate ngay;
        long soLuong = 0;
        BigDecimal tien = BigDecimal.ZERO;
        Set<String> hoaDons = new HashSet<>();

        void congThem(DongBanThongKeDTO d) {
            soLuong += d.getSoLuong();
            tien = tien.add(d.getTien());
            hoaDons.add(d.getMaHD());
        }
    }
}
