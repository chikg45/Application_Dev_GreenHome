package bus;

import dao.DoiTraDAO;
import dao.NhanVienDAO;
import dto.DoiTraDTO;
import entity.ChiTietHoaDon;
import entity.ChiTietPhieuDoiTra;
import entity.HoaDon;
import entity.KhachHang;
import entity.PhieuDoiTra;
import enums.HinhThucXuLy;
import enums.TinhTrangKhiDoiTra;
import enums.TrangThaiDuyet;
import enums.VaiTro;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import util.SerialUtils;

/**
 * Lớp nghiệp vụ xử lý Đổi/Trả sản phẩm (UC007, UC008, DT-01..DT-07, TD-06).
 * Chỉ sử dụng Enum chuẩn (TinhTrangKhiDoiTra, HinhThucXuLy, TrangThaiDuyet) và phép toán cơ bản dễ hiểu.
 */
public class DoiTraBUS {

    private static final int SO_NGAY_HAN_DOI_TRA = 7;

    private final DoiTraDAO doiTraDAO = new DoiTraDAO();
    private final NhanVienDAO nhanVienDAO = new NhanVienDAO();

    /** Kiểm tra ngày lập phiếu có nằm trong hạn 7 ngày kể từ ngày mua hay không (DT-01). */
    public boolean kiemTraTrongHan7Ngay(PhieuDoiTra phieu, LocalDateTime ngayMua) {
        if (phieu == null || ngayMua == null) {
            return false;
        }
        return phieu.kiemTraTrongHan7Ngay(ngayMua);
    }

    /** Tính số ngày đã trôi qua từ ngày mua đến hôm nay (dùng cho màn hình tra cứu hóa đơn). */
    public long tinhSoNgayTuKhiMua(LocalDate ngayMua) {
        if (ngayMua == null) {
            return -1;
        }
        return ChronoUnit.DAYS.between(ngayMua, LocalDate.now());
    }

    /** Kiểm tra hóa đơn có còn trong hạn đổi/trả 7 ngày tính đến hôm nay hay không (DT-01). */
    public boolean kiemTraConHanDoiTra(LocalDate ngayMua) {
        long soNgay = tinhSoNgayTuKhiMua(ngayMua);
        return soNgay >= 0 && soNgay <= SO_NGAY_HAN_DOI_TRA;
    }

    /** Tính đơn giá thực trả của 1 sản phẩm trên dòng hóa đơn gốc (đơn giá gốc - giảm giá / số lượng). */
    public static BigDecimal tinhDonGiaThucTra(ChiTietHoaDon ctGoc) {
        if (ctGoc == null || ctGoc.getSoLuong() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return tinhDonGiaThucTra(ctGoc.getDonGia(), ctGoc.getSoTienGiam(), ctGoc.getSoLuong());
    }

    /** Tính đơn giá thực trả của 1 sản phẩm trên hóa đơn gốc (soTienGiam đã gồm khuyến mãi + điểm). */
    public static BigDecimal tinhDonGiaThucTra(HoaDon hdGoc, ChiTietHoaDon ctGoc) {
        return tinhDonGiaThucTra(ctGoc);
    }

    /** Phép tính đơn giản: đơn giá thực trả = đơn giá gốc - (tổng giảm giá dòng / số lượng). */
    public static BigDecimal tinhDonGiaThucTra(double donGiaGoc, double soTienGiam, int soLuong) {
        if (soLuong <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        double giaThucTra = donGiaGoc - (soTienGiam / soLuong);
        if (giaThucTra < 0) {
            giaThucTra = 0;
        }
        return BigDecimal.valueOf(giaThucTra).setScale(2, RoundingMode.HALF_UP);
    }

    /** Tính tiền hoàn của một dòng chi tiết đổi/trả (chỉ hoàn tiền khi hình thức là HOAN_TIEN). */
    public BigDecimal tinhThanhTienHoan(ChiTietPhieuDoiTra chiTiet) {
        if (chiTiet == null) {
            throw new IllegalArgumentException("Chi tiết phiếu đổi trả không được null.");
        }
        if (chiTiet.getHinhThucXuLy() == null) {
            throw new IllegalStateException("Chưa chọn hình thức xử lý.");
        }
        return BigDecimal.valueOf(chiTiet.getThanhTienHoan()).setScale(2, RoundingMode.HALF_UP);
    }

    /** Tính tổng tiền hoàn của toàn bộ chi tiết trong phiếu đổi/trả. */
    public BigDecimal tinhTongTienHoan(PhieuDoiTra phieu) {
        if (phieu == null) {
            throw new IllegalArgumentException("Phiếu đổi trả không được null.");
        }
        double tong = 0;
        for (ChiTietPhieuDoiTra ct : phieu.getDanhSachChiTiet()) {
            tong += tinhThanhTienHoan(ct).doubleValue();
        }
        return BigDecimal.valueOf(tong).setScale(2, RoundingMode.HALF_UP);
    }

    /** Tính trước số tiền hoàn dự kiến ở Bước 2 dựa trên hình thức xử lý và đơn giá thực trả (DT-05). */
    public static BigDecimal tinhTienHoanDuKien(HinhThucXuLy huongXuLy, BigDecimal giaThucTra, int soLuong) {
        if (huongXuLy != HinhThucXuLy.HOAN_TIEN || giaThucTra == null || soLuong <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        double tienHoan = giaThucTra.doubleValue() * soLuong;
        return BigDecimal.valueOf(Math.max(0.0, tienHoan)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Tính số điểm tích lũy được hoàn trả lại cho khách hàng (TD-06):
     * Chỉ hoàn trả khi hình thức là HOAN_TIEN, khách là thành viên và hóa đơn gốc CÓ DÙNG ĐIỂM.
     * Nếu trả một phần hóa đơn sẽ phân bổ theo tỷ lệ: điểm hoàn = làm tròn(điểm đã dùng * tiền hàng trả / tổng tiền hàng).
     */
    public static int tinhDiemHoanLaiDuKien(HinhThucXuLy huongXuLy, int diemSuDungHoaDon,
                                            double giaTriTraGoc, double tongTienHangHoaDon,
                                            boolean laKhachVangLai) {
        if (laKhachVangLai || huongXuLy != HinhThucXuLy.HOAN_TIEN
                || diemSuDungHoaDon <= 0
                || giaTriTraGoc <= 0 || tongTienHangHoaDon <= 0) {
            return 0;
        }
        if (giaTriTraGoc >= tongTienHangHoaDon) {
            return diemSuDungHoaDon;
        }
        double tyLeTra = giaTriTraGoc / tongTienHangHoaDon;
        int diemHoan = (int) Math.round(diemSuDungHoaDon * tyLeTra);
        return Math.min(diemSuDungHoaDon, diemHoan);
    }

    /** Lấy danh sách hóa đơn gốc phục vụ tra cứu lập phiếu (tính đơn giá thực trả tại tầng BUS). */
    public List<DoiTraDTO.HoaDonGoc> layDanhSachHoaDon() {
        List<DoiTraDTO.HoaDonGoc> dsTho = doiTraDAO.layDanhSachHoaDonTho();
        List<DoiTraDTO.HoaDonGoc> ketQua = new ArrayList<>();
        for (DoiTraDTO.HoaDonGoc hdTho : dsTho) {
            List<DoiTraDTO.DongHoaDon> dsDong = new ArrayList<>();
            for (DoiTraDTO.DongHoaDon d : hdTho.getDanhSachDong()) {
                BigDecimal giaThucTra = tinhDonGiaThucTra(
                        d.getDonGiaGoc().doubleValue(), d.getSoTienGiam().doubleValue(), d.getSoLuong());
                dsDong.add(new DoiTraDTO.DongHoaDon(
                        d.getIdChiTietHD(), d.getMaSP(), d.getTenSP(), d.getSoLuong(),
                        d.getDonGiaGoc(), d.getSoTienGiam(), giaThucTra,
                        d.getSerialIMEI(), d.getSoLuongDaYeuCau(),
                        d.getDanhSachSerialDaYeuCau(), d.isLichSuSerialKhongRoRang()));
            }
            ketQua.add(new DoiTraDTO.HoaDonGoc(
                    hdTho.getMaHD(), hdTho.getTenKhachHang(), hdTho.getSoDienThoai(),
                    hdTho.getNgayMua(), hdTho.getDiemSuDung(), dsDong));
        }
        return ketQua;
    }

    /** Lấy danh sách toàn bộ phiếu đổi/trả (tổng hợp tiền hoàn, điểm hoàn và tóm tắt SP tại tầng BUS). */
    public List<DoiTraDTO.Phieu> layDanhSachPhieu() {
        List<DoiTraDTO.PhieuTho> dsTho = doiTraDAO.layDanhSachPhieuTho();
        List<DoiTraDTO.Phieu> ketQua = new ArrayList<>();
        for (DoiTraDTO.PhieuTho p : dsTho) {
            double tongTienHoan = 0;
            double giaTriHoanGoc = 0;
            String lyDo = "";
            HinhThucXuLy huongXuLy = HinhThucXuLy.HOAN_TIEN;
            TinhTrangKhiDoiTra tinhTrangSP = TinhTrangKhiDoiTra.CON_NGUYEN_VEN;
            List<DoiTraDTO.DongYeuCau> chiTiet = new ArrayList<>();
            StringBuilder tomTat = new StringBuilder();

            for (int i = 0; i < p.getDanhSachDong().size(); i++) {
                DoiTraDTO.DongPhieuTho d = p.getDanhSachDong().get(i);
                chiTiet.add(new DoiTraDTO.DongYeuCau(
                        d.getIdChiTietHD(), d.getSoLuong(), SerialUtils.tachDanhSach(d.getSerialIMEI()),
                        d.getHinhThucXuLy(), d.getTinhTrangKhiDoiTra(), d.getLyDo()));
                if (i == 0) {
                    lyDo = d.getLyDo();
                    huongXuLy = d.getHinhThucXuLy();
                    tinhTrangSP = d.getTinhTrangKhiDoiTra();
                }
                if (d.getHinhThucXuLy() == HinhThucXuLy.HOAN_TIEN) {
                    tongTienHoan += d.getDonGia() * d.getSoLuong();
                    giaTriHoanGoc += d.getDonGiaGoc() * d.getSoLuong();
                }
                if (!tomTat.isEmpty()) {
                    tomTat.append("; ");
                }
                tomTat.append(d.getMaSP()).append(" - ").append(d.getTenSP()).append(" × ").append(d.getSoLuong());
                tomTat.append(" | ").append(d.getHinhThucXuLy().getTenHienThi())
                        .append(" | ").append(d.getTinhTrangKhiDoiTra().getTenHienThi())
                        .append(" | Lý do: ").append(d.getLyDo());
                List<String> serialPhieu = SerialUtils.tachDanhSach(d.getSerialIMEI());
                if (!serialPhieu.isEmpty()) {
                    if (serialPhieu.size() == d.getSoLuong()) {
                        tomTat.append(" [Serial đã chọn: ").append(String.join(", ", serialPhieu)).append("]");
                    } else {
                        tomTat.append(" [Serial phiếu cũ chưa xác định thiết bị: ")
                                .append(String.join(", ", serialPhieu)).append("]");
                    }
                }
            }

            int diemHoanLai = 0;
            if (p.getTrangThai() != TrangThaiDuyet.TU_CHOI && giaTriHoanGoc > 0) {
                diemHoanLai = tinhDiemHoanLaiDuKien(
                        HinhThucXuLy.HOAN_TIEN, p.getDiemSuDungHD(),
                        giaTriHoanGoc, p.getTongHangHD(), p.isLaKhachVangLai());
            }

            ketQua.add(new DoiTraDTO.Phieu(
                    p.getMaPhieu(), p.getMaHD(), p.getMaNV(), p.getTenNguoiLap(),
                    p.getTenNguoiDuyet(), p.getTenLienHe(), p.getSdtLienHe(),
                    chiTiet.size() > 1 ? "Xem lý do từng dòng chi tiết" : lyDo, p.getHienTrang(), p.getPhuKien(),
                    huongXuLy, tinhTrangSP, p.getTrangThai(), p.getNgayLap(),
                    chiTiet, BigDecimal.valueOf(tongTienHoan).setScale(2, RoundingMode.HALF_UP),
                    diemHoanLai, tomTat.toString()));
        }
        return ketQua;
    }

    /** Kiểm tra vai trò, điều kiện 7 ngày, số lượng còn lại và gửi phiếu lên Quản lý duyệt. */
    public String guiPhieu(String maHD, String maNV,
                           String tenLienHe, String sdt, String lyDo,
                           String hienTrang, String phuKien,
                           HinhThucXuLy huongXuLy, TinhTrangKhiDoiTra tinhTrangSP,
                           List<DoiTraDTO.DongYeuCau> dongs) {
        if (dongs == null) throw new IllegalArgumentException("Vui lòng chọn thiết bị.");
        List<DoiTraDTO.DongYeuCau> moi = new ArrayList<>();
        for (DoiTraDTO.DongYeuCau d : dongs) {
            moi.add(new DoiTraDTO.DongYeuCau(d.getIdChiTietHD(), d.getSoLuong(), d.getDanhSachSerial(),
                    huongXuLy, tinhTrangSP, lyDo));
        }
        return guiPhieu(maHD, maNV, tenLienHe, sdt, hienTrang, phuKien, moi);
    }

    /** Một phiếu, mỗi dòng hóa đơn có hướng xử lý, tình trạng và lý do riêng. */
    public String guiPhieu(String maHD, String maNV, String tenLienHe, String sdt,
                           String hienTrang, String phuKien, List<DoiTraDTO.DongYeuCau> dongs) {
        kiemTraVaiTro(maNV, false);
        if (dongs == null || dongs.isEmpty()) throw new IllegalArgumentException("Vui lòng chọn thiết bị.");
        for (DoiTraDTO.DongYeuCau d : dongs) {
            kiemTraThongTinPhieu(maHD, tenLienHe, sdt, d.getLyDo(), hienTrang, phuKien,
                    d.getHuongXuLy(), d.getTinhTrang(), dongs);
        }


        HoaDon hdGoc = doiTraDAO.timHoaDonGoc(maHD);
        if (hdGoc == null) {
            throw new IllegalArgumentException("Hóa đơn gốc " + maHD + " không tồn tại.");
        }

        PhieuDoiTra phieuKiemTra = new PhieuDoiTra();
        phieuKiemTra.setNgayLap(LocalDateTime.now());
        if (!phieuKiemTra.kiemTraTrongHan7Ngay(hdGoc.getNgayLap())) {
            throw new IllegalArgumentException(
                    "Hóa đơn " + maHD + " đã quá hạn đổi/trả 7 ngày (ngày mua: "
                    + hdGoc.getNgayLap().toLocalDate() + ").");
        }

        Map<Integer, ChiTietHoaDon> mapCTHD = new HashMap<>();
        for (ChiTietHoaDon ct : hdGoc.getDanhSachChiTietHoaDon()) {
            mapCTHD.put(ct.getIdChiTietHD(), ct);
        }

        List<ChiTietPhieuDoiTra> danhSachChiTiet = new ArrayList<>();
        Set<Integer> daChon = new HashSet<>();
        Set<String> serialTrongPhieu = new HashSet<>();
        for (DoiTraDTO.DongYeuCau dong : dongs) {
            if (dong.getSoLuong() <= 0 || !daChon.add(dong.getIdChiTietHD())) {
                throw new IllegalArgumentException(
                        "Số lượng đổi/trả phải > 0 và mỗi dòng hóa đơn chỉ chọn 1 lần.");
            }
            ChiTietHoaDon ctGoc = mapCTHD.get(dong.getIdChiTietHD());
            if (ctGoc == null) {
                throw new IllegalArgumentException(
                        "Dòng hóa đơn " + dong.getIdChiTietHD() + " không thuộc hóa đơn " + maHD + ".");
            }

            List<String> serialChon = dong.getDanhSachSerial();
            if (serialChon.size() != dong.getSoLuong()) {
                throw new IllegalArgumentException("Số lượng đổi/trả phải bằng số Serial/IMEI được chọn.");
            }

            DoiTraDTO.LichSuSerial lichSu = doiTraDAO.layLichSuSerialDaYeuCau(dong.getIdChiTietHD());
            String loiSerial = SerialUtils.loiKiemTraDoiTra(
                    ctGoc.getSerialIMEI(), ctGoc.getSoLuong(), serialChon,
                    lichSu.getDanhSachSerialDaYeuCau(), lichSu.isKhongRoRang());
            if (loiSerial != null) {
                throw new IllegalArgumentException(loiSerial);
            }

            int conLai = ctGoc.getSoLuong() - lichSu.getSoLuongDaYeuCau();
            if (dong.getSoLuong() > conLai) {
                throw new IllegalArgumentException(
                        "Sản phẩm " + ctGoc.getSanPham().getMaSP()
                        + " chỉ còn tối đa " + conLai + " thiết bị có thể đổi/trả.");
            }

            for (String sn : serialChon) {
                if (!serialTrongPhieu.add(SerialUtils.chuanHoa(sn))) throw new IllegalArgumentException("Serial trùng trong phiếu: " + sn);
            }
            ChiTietPhieuDoiTra ctPhieu = new ChiTietPhieuDoiTra();
            ctPhieu.setSanPham(ctGoc.getSanPham());
            ctPhieu.setChiTietHoaDon(ctGoc);
            ctPhieu.setSerialIMEI(String.join(", ", serialChon));
            ctPhieu.setSoLuong(serialChon.size());
            ctPhieu.setDonGia(tinhDonGiaThucTra(ctGoc).doubleValue());
            ctPhieu.setLyDo(dong.getLyDo().trim());
            ctPhieu.setTinhTrangKhiDoiTra(dong.getTinhTrang());
            ctPhieu.setHinhThucXuLy(dong.getHuongXuLy());
            danhSachChiTiet.add(ctPhieu);
        }

        return doiTraDAO.luuPhieu(maHD, maNV,
                tenLienHe.trim(), sdt.trim(), hienTrang.trim(), phuKien.trim(), danhSachChiTiet);
    }

    /** Đọc lại chi tiết thiết bị cho màn hình xét duyệt, chỉ dành cho quản lý. */
    public PhieuDoiTra layPhieuXetDuyet(String maPhieu, String maNVQuanLy) {
        kiemTraMaPhieuVaVaiTro(maPhieu, maNVQuanLy);
        PhieuDoiTra phieu = doiTraDAO.timThongTinPhieu(maPhieu);
        if (phieu == null || phieu.getTrangThaiDuyet() != TrangThaiDuyet.CHO_DUYET)
            throw new IllegalArgumentException("Phiếu không còn ở trạng thái Chờ duyệt.");
        return phieu;
    }

    /** Xét duyệt riêng từng Serial; DAO đọc lại và kiểm tra dữ liệu trong transaction. */
    public DoiTraDTO.KetQuaDuyet xetDuyetTungThietBi(String maPhieu, String maNVQuanLy,
            Map<String, TrangThaiDuyet> luaChon) {
        kiemTraMaPhieuVaVaiTro(maPhieu, maNVQuanLy);
        if (luaChon == null || luaChon.isEmpty()) throw new IllegalArgumentException("Chưa chọn thiết bị.");
        Map<String, TrangThaiDuyet> chuan = new HashMap<>();
        for (Map.Entry<String, TrangThaiDuyet> e : luaChon.entrySet()) {
            String sn = SerialUtils.chuanHoa(e.getKey());
            if (sn.isEmpty() || e.getValue() == null || chuan.putIfAbsent(sn, e.getValue()) != null)
                throw new IllegalArgumentException("Lựa chọn Serial không hợp lệ hoặc trùng.");
        }
        return doiTraDAO.xetDuyetTheoSerial(maPhieu, maNVQuanLy,
                goc -> phanNhomSerial(goc, chuan, null), DoiTraBUS::tinhDiemHoanConLai);
    }

    /** Giữ tương thích chức năng duyệt/từ chối toàn phiếu. */
    public void xetDuyet(String maPhieu, String maNVQuanLy, boolean duyet) {
        kiemTraMaPhieuVaVaiTro(maPhieu, maNVQuanLy);
        TrangThaiDuyet trangThai = duyet ? TrangThaiDuyet.DA_DUYET : TrangThaiDuyet.TU_CHOI;
        doiTraDAO.xetDuyetTheoSerial(maPhieu, maNVQuanLy,
                goc -> phanNhomSerial(goc, Map.of(), trangThai), DoiTraBUS::tinhDiemHoanConLai);
    }

    /** Phân nhóm theo thiết bị vật lý; mỗi dòng hóa đơn chỉ xuất hiện một lần trong mỗi nhóm. */
    public static Map<TrangThaiDuyet, PhieuDoiTra> phanNhomSerial(PhieuDoiTra goc,
            Map<String, TrangThaiDuyet> luaChon, TrangThaiDuyet toanPhieu) {
        if (goc == null || !goc.coChiTiet())
            throw new IllegalArgumentException("Phiếu không có chi tiết.");
        if (toanPhieu == TrangThaiDuyet.TU_CHOI) {
            // Phiếu cũ thiếu Serial vẫn có thể bị từ chối toàn bộ, không tác động kho/điểm.
            return Map.of(TrangThaiDuyet.TU_CHOI, goc);
        }
        if (toanPhieu == null && (luaChon == null || luaChon.isEmpty()))
            throw new IllegalArgumentException("Chưa chọn thiết bị.");
        Map<TrangThaiDuyet, PhieuDoiTra> ketQua = new EnumMap<>(TrangThaiDuyet.class);
        Set<String> daGap = new HashSet<>();
        for (ChiTietPhieuDoiTra ct : goc.getDanhSachChiTiet()) {
            if (ct == null || ct.getChiTietHoaDon() == null)
                throw new IllegalArgumentException("Thiếu chi tiết hóa đơn gốc. Hãy đối chiếu trước khi xét duyệt.");
            List<String> ds = SerialUtils.tachDanhSach(ct.getSerialIMEI());
            String loi = SerialUtils.loiKiemTraDoiTra(ct.getChiTietHoaDon().getSerialIMEI(),
                    ct.getChiTietHoaDon().getSoLuong(), ds, List.of(), false);
            if (ds.size() != ct.getSoLuong() || loi != null) {
                throw new IllegalArgumentException("Dữ liệu Serial phiếu không rõ ràng. Hãy đối chiếu hóa đơn gốc.");
            }
            Map<TrangThaiDuyet, List<String>> phan = new EnumMap<>(TrangThaiDuyet.class);
            for (String sn : ds) {
                String key = SerialUtils.chuanHoa(sn);
                if (!daGap.add(key)) throw new IllegalArgumentException("Serial trùng trong phiếu: " + sn);
                TrangThaiDuyet tt = toanPhieu != null ? toanPhieu : luaChon.get(key);
                if (tt == null) throw new IllegalArgumentException("Thiếu lựa chọn cho Serial " + sn + ". Hãy tải lại phiếu.");
                phan.computeIfAbsent(tt, k -> new ArrayList<>()).add(sn);
            }
            for (Map.Entry<TrangThaiDuyet, List<String>> e : phan.entrySet()) {
                PhieuDoiTra phieu = ketQua.computeIfAbsent(e.getKey(), k -> new PhieuDoiTra(goc));
                ChiTietPhieuDoiTra moi = new ChiTietPhieuDoiTra(e.getValue().size(), ct.getDonGia(),
                        String.join(", ", e.getValue()), ct.getLyDo(), ct.getTinhTrangKhiDoiTra(),
                        ct.getHinhThucXuLy(), ct.getSanPham(), phieu, ct.getChiTietHoaDon());
                phieu.themChiTiet(moi);
            }
        }
        if (toanPhieu == null && !daGap.equals(luaChon.keySet()))
            throw new IllegalArgumentException("Danh sách Serial đã thay đổi. Hãy tải lại phiếu.");
        if (!ketQua.containsKey(TrangThaiDuyet.DA_DUYET) && !ketQua.containsKey(TrangThaiDuyet.TU_CHOI))
            throw new IllegalArgumentException("Phải duyệt hoặc từ chối ít nhất một thiết bị.");
        return ketQua;
    }

    /** Tính điểm hoàn còn lại từ dữ liệu hóa đơn và lịch sử do DAO đọc trong transaction. */
    public static int tinhDiemHoanConLai(PhieuDoiTra phieu, List<Double> giaTriDaHoan) {
        if (phieu == null) return 0;
        HoaDon hd = phieu.getHoaDon();
        if (hd == null || hd.getKhachHang() == null || hd.getKhachHang().laKhachVangLai()
                || hd.getDiemSuDung() == null || hd.getDiemSuDung() <= 0) return 0;
        double giaTri = 0;
        for (ChiTietPhieuDoiTra ct : phieu.getDanhSachChiTiet()) {
            if (ct == null || ct.getChiTietHoaDon() == null)
                throw new IllegalArgumentException("Thiếu chi tiết hóa đơn gốc khi tính điểm hoàn.");
            if (ct.getHinhThucXuLy() == HinhThucXuLy.HOAN_TIEN)
                giaTri += ct.getChiTietHoaDon().getDonGia() * ct.getSoLuong();
        }
        return tinhDiemHoanConLai(hd.getDiemSuDung(), giaTri, hd.tinhTongTienHang(), giaTriDaHoan);
    }

    /** Hàm thuần để kiểm thử: điểm danh nghĩa mỗi phiếu, giới hạn theo số điểm còn lại. */
    public static int tinhDiemHoanConLai(int diemDung, double giaTri, double tong,
            List<Double> giaTriDaHoan) {
        if (diemDung <= 0 || !Double.isFinite(tong) || tong <= 0
                || !Double.isFinite(giaTri) || giaTri <= 0) return 0;
        long daHoanUocTinh = 0;
        if (giaTriDaHoan != null) {
            for (Double giaTriCu : giaTriDaHoan) {
                if (giaTriCu == null || !Double.isFinite(giaTriCu) || giaTriCu <= 0) continue;
                daHoanUocTinh += tinhDiemHoanLaiDuKien(HinhThucXuLy.HOAN_TIEN,
                        diemDung, giaTriCu, tong, false);
                if (daHoanUocTinh >= diemDung) return 0;
            }
        }
        // Nếu giaTri >= tong, hàm dự kiến trả thẳng diemDung; không chia double.
        int diemPhieu = tinhDiemHoanLaiDuKien(HinhThucXuLy.HOAN_TIEN, diemDung, giaTri, tong, false);
        return (int) Math.min(diemDung - daHoanUocTinh, diemPhieu);
    }

    private void kiemTraMaPhieuVaVaiTro(String maPhieu, String maNVQuanLy) {
        if (maPhieu == null || !maPhieu.matches("DT[0-9]{8}"))
            throw new IllegalArgumentException("Mã phiếu đổi/trả phải có dạng DT00000001.");
        kiemTraVaiTro(maNVQuanLy, true);
    }

    private void kiemTraVaiTro(String maNV, boolean canQuanLy) {
        VaiTro vaiTro = nhanVienDAO.timVaiTroHoatDong(maNV);
        if (vaiTro == null) {
            throw new SecurityException("Tài khoản hiện tại đã bị khóa/nghỉ việc hoặc không tồn tại.");
        }
        if (canQuanLy && vaiTro != VaiTro.QUAN_LY) {
            throw new SecurityException("Chỉ Quản lý mới được phê duyệt hoặc từ chối phiếu.");
        }
        if (!canQuanLy && vaiTro != VaiTro.NHAN_VIEN_BAN_HANG) {
            throw new SecurityException(
                    "Chỉ Nhân viên bán hàng mới được lập phiếu đổi/trả. Quản lý chỉ thực hiện phê duyệt.");
        }
    }

    private void kiemTraThongTinPhieu(String maHD, String tenLienHe, String sdt, String lyDo,
                                     String hienTrang, String phuKien,
                                     HinhThucXuLy huongXuLy, TinhTrangKhiDoiTra tinhTrangSP,
                                     List<DoiTraDTO.DongYeuCau> dongs) {
        if (maHD == null || !maHD.matches("HD[0-9]{8}")) {
            throw new IllegalArgumentException("Mã hóa đơn gốc không hợp lệ.");
        }
        kiemTraChuoi(tenLienHe, "Người liên hệ", 2, 100);
        if (sdt == null || !sdt.trim().matches("0[0-9]{9}")) {
            throw new IllegalArgumentException("Số điện thoại phải gồm đúng 10 chữ số, bắt đầu bằng 0.");
        }
        kiemTraChuoi(lyDo, "Lý do đổi/trả", 10, 500);
        kiemTraChuoi(hienTrang, "Hiện trạng sản phẩm", 2, 500);
        kiemTraChuoi(phuKien, "Phụ kiện đi kèm", 2, 255);
        if (huongXuLy != HinhThucXuLy.HOAN_TIEN && huongXuLy != HinhThucXuLy.DOI_SAN_PHAM) {
            throw new IllegalArgumentException("Hướng xử lý chỉ nhận Hoàn tiền hoặc Đổi sản phẩm tương đương.");
        }
        if (tinhTrangSP == null) {
            throw new IllegalArgumentException("Tình trạng sản phẩm không được để trống.");
        }
        if (dongs == null || dongs.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 sản phẩm và số lượng > 0.");
        }
    }

    private static void kiemTraChuoi(String giaTri, String tenTruong, int min, int max) {
        int doDai = (giaTri == null) ? 0 : giaTri.trim().length();
        if (doDai < min || doDai > max) {
            throw new IllegalArgumentException(tenTruong + " phải từ " + min + " đến " + max + " ký tự.");
        }
    }
}
