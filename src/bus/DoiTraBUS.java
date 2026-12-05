package bus;

import dao.DoiTraDAO;
import dto.DoiTraDTO;
import entity.ChiTietHoaDon;
import entity.ChiTietPhieuDoiTra;
import entity.HoaDon;
import entity.PhieuDoiTra;
import enums.HinhThucXuLy;
import enums.TinhTrangKhiDoiTra;
import enums.TrangThaiDuyet;
import enums.VaiTro;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lớp nghiệp vụ xử lý Đổi/Trả sản phẩm (UC007, UC008, DT-01..DT-07, TD-06).
 */
public class DoiTraBUS {

    private static final Set<String> TINH_TRANG_HOP_LE =
            Set.of("CON_NGUYEN_VEN", "LOI_KY_THUAT", "HU_HONG");
    private static final BigDecimal GIA_TRI_MOT_DIEM = BigDecimal.valueOf(1_000);

    private final DoiTraDAO doiTraDAO = new DoiTraDAO();

    /** Kiểm tra ngày lập phiếu có nằm trong hạn 7 ngày kể từ ngày mua hay không (DT-01). */
    public boolean kiemTraTrongHan7Ngay(PhieuDoiTra phieu, LocalDateTime ngayMua) {
        if (phieu == null || ngayMua == null) {
            return false;
        }
        return phieu.kiemTraTrongHan7Ngay(ngayMua);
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
        BigDecimal tong = BigDecimal.ZERO;
        for (ChiTietPhieuDoiTra ct : phieu.getDanhSachChiTiet()) {
            tong = tong.add(tinhThanhTienHoan(ct));
        }
        return tong.setScale(2, RoundingMode.HALF_UP);
    }

    /** Tính trước số tiền hoàn dự kiến ở Bước 2 dựa trên hình thức xử lý và đơn giá thực trả (DT-05). */
    public static BigDecimal tinhTienHoanDuKien(String huongXuLy, BigDecimal giaThucTra, int soLuong) {
        if (!"HOAN_TIEN".equals(huongXuLy) || giaThucTra == null || soLuong <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return giaThucTra.multiply(BigDecimal.valueOf(soLuong))
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Tính số điểm tích lũy được hoàn trả lại cho khách hàng (TD-06):
     * Chỉ hoàn trả khi phiếu được duyệt HOÀN TIỀN, khách là thành viên và hóa đơn gốc CÓ DÙNG ĐIỂM.
     * Nếu trả một phần hóa đơn sẽ phân bổ tỷ lệ theo giá trị hàng gốc và không vượt quá điểm đã dùng.
     */
    public static int tinhDiemHoanLaiDuKien(String huongXuLy, int diemSuDungHoaDon,
                                            BigDecimal giaTriTraGoc, BigDecimal tongTienHangHoaDon,
                                            boolean laKhachVangLai) {
        if (laKhachVangLai || !"HOAN_TIEN".equals(huongXuLy)
                || diemSuDungHoaDon <= 0
                || giaTriTraGoc == null || tongTienHangHoaDon == null) {
            return 0;
        }
        double tienTra = giaTriTraGoc.doubleValue();
        double tongTienHang = tongTienHangHoaDon.doubleValue();
        if (tienTra <= 0 || tongTienHang <= 0) {
            return 0;
        }
        if (tienTra >= tongTienHang) {
            return diemSuDungHoaDon;
        }
        double tyLeTra = tienTra / tongTienHang;
        int diemHoan = (int) Math.round(diemSuDungHoaDon * tyLeTra);
        return Math.min(diemSuDungHoaDon, diemHoan);
    }

    /** Lấy danh sách hóa đơn gốc phục vụ tra cứu lập phiếu. */
    public List<DoiTraDTO.HoaDonGoc> layDanhSachHoaDon() {
        return doiTraDAO.layDanhSachHoaDon();
    }

    /** Lấy danh sách toàn bộ phiếu đổi/trả. */
    public List<DoiTraDTO.Phieu> layDanhSachPhieu() {
        return doiTraDAO.layDanhSachPhieu();
    }

    /** Kiểm tra vai trò, điều kiện 7 ngày, số lượng còn lại và gửi phiếu lên Quản lý duyệt. */
    public String guiPhieu(String maHD, String maNV,
                           String tenLienHe, String sdt, String lyDo,
                           String hienTrang, String phuKien,
                           String huongXuLy, String tinhTrangSP,
                           List<DoiTraDTO.DongYeuCau> dongs) {
        kiemTraVaiTro(maNV, false);
        kiemTraThongTinPhieu(maHD, tenLienHe, sdt, lyDo, hienTrang, phuKien, huongXuLy, tinhTrangSP, dongs);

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

        HinhThucXuLy hinhThuc = HinhThucXuLy.tuCSDL(huongXuLy);
        TinhTrangKhiDoiTra tinhTrang = TinhTrangKhiDoiTra.tuCSDL(tinhTrangSP);
        List<ChiTietPhieuDoiTra> danhSachChiTiet = new ArrayList<>();
        Set<Integer> daChon = new HashSet<>();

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

            int daYeuCau = doiTraDAO.demSoLuongDaYeuCau(dong.getIdChiTietHD());
            int conLai = ctGoc.getSoLuong() - daYeuCau;
            if (dong.getSoLuong() > conLai) {
                throw new IllegalArgumentException(
                        "Sản phẩm " + ctGoc.getSanPham().getMaSP()
                        + " chỉ còn tối đa " + conLai + " sản phẩm có thể đổi/trả.");
            }

            ChiTietPhieuDoiTra ctPhieu = new ChiTietPhieuDoiTra();
            ctPhieu.setSanPham(ctGoc.getSanPham());
            ctPhieu.setChiTietHoaDon(ctGoc);
            ctPhieu.setSerialIMEI(ctGoc.getSerialIMEI());
            ctPhieu.setSoLuong(dong.getSoLuong());
            ctPhieu.setDonGia(tinhDonGiaThucTra(hdGoc, ctGoc).doubleValue());
            ctPhieu.setLyDo(lyDo.trim());
            ctPhieu.setTinhTrangKhiDoiTra(tinhTrang);
            ctPhieu.setHinhThucXuLy(hinhThuc);
            danhSachChiTiet.add(ctPhieu);
        }

        return doiTraDAO.luuPhieu(maHD, maNV,
                tenLienHe.trim(), sdt.trim(), hienTrang.trim(), phuKien.trim(), danhSachChiTiet);
    }

    /** Quản lý phê duyệt hoặc từ chối phiếu đổi/trả và hoàn lại điểm đã dùng nếu được duyệt hoàn tiền (TD-06). */
    public void xetDuyet(String maPhieu, String maNVQuanLy, boolean duyet) {
        if (maPhieu == null || !maPhieu.matches("DT[0-9]{8}")) {
            throw new IllegalArgumentException("Mã phiếu đổi/trả phải có dạng DT00000001.");
        }
        kiemTraVaiTro(maNVQuanLy, true);

        PhieuDoiTra phieu = doiTraDAO.timThongTinPhieu(maPhieu);
        if (phieu == null) {
            throw new IllegalArgumentException("Không tìm thấy phiếu đổi/trả " + maPhieu + ".");
        }
        if (phieu.getTrangThaiDuyet() != TrangThaiDuyet.CHO_DUYET) {
            throw new IllegalArgumentException("Phiếu " + maPhieu + " không còn ở trạng thái Chờ duyệt.");
        }

        int diemHoanLai = 0;
        HoaDon hdGoc = phieu.getHoaDon();
        if (duyet && hdGoc != null && hdGoc.getKhachHang() != null
                && !hdGoc.getKhachHang().laKhachVangLai()) {
            int diemDaDung = hdGoc.getDiemSuDung() == null ? 0 : hdGoc.getDiemSuDung();
            if (diemDaDung > 0) {
                BigDecimal tongHangHD = BigDecimal.valueOf(hdGoc.tinhTongTienHang());
                BigDecimal giaTriHoanGoc = BigDecimal.ZERO;
                for (ChiTietPhieuDoiTra ct : phieu.getDanhSachChiTiet()) {
                    if (ct.getHinhThucXuLy() == HinhThucXuLy.HOAN_TIEN) {
                        double donGiaGoc = ct.getChiTietHoaDon() != null
                                ? ct.getChiTietHoaDon().getDonGia() : ct.getDonGia();
                        giaTriHoanGoc = giaTriHoanGoc.add(
                                BigDecimal.valueOf(donGiaGoc).multiply(BigDecimal.valueOf(ct.getSoLuong())));
                    }
                }
                if (giaTriHoanGoc.signum() > 0) {
                    diemHoanLai = tinhDiemHoanLaiDuKien("HOAN_TIEN", diemDaDung, giaTriHoanGoc, tongHangHD, false);
                }
            }
        }

        doiTraDAO.capNhatDuyetVaKhoDiem(phieu, maNVQuanLy, duyet, diemHoanLai);
    }

    private void kiemTraVaiTro(String maNV, boolean canQuanLy) {
        VaiTro vaiTro = doiTraDAO.timVaiTroNhanVien(maNV);
        if (vaiTro == null) {
            throw new IllegalArgumentException("Tài khoản hiện tại đã bị khóa/nghỉ việc hoặc không tồn tại.");
        }
        if (canQuanLy && vaiTro != VaiTro.QUAN_LY) {
            throw new IllegalArgumentException("Chỉ Quản lý mới được phê duyệt hoặc từ chối phiếu.");
        }
        if (!canQuanLy && vaiTro != VaiTro.NHAN_VIEN_BAN_HANG) {
            throw new IllegalArgumentException(
                    "Chỉ Nhân viên bán hàng mới được lập phiếu đổi/trả. Quản lý chỉ thực hiện phê duyệt.");
        }
    }

    /** Tính đơn giá thực trả của 1 sản phẩm trên hóa đơn gốc (đã trừ khuyến mãi dòng và phân bổ tiền giảm từ điểm). */
    public static BigDecimal tinhDonGiaThucTra(HoaDon hdGoc, ChiTietHoaDon ctGoc) {
        BigDecimal donGiaSauKM = tinhDonGiaThucTra(ctGoc);
        if (hdGoc == null || hdGoc.getDiemSuDung() == null || hdGoc.getDiemSuDung() <= 0) {
            return donGiaSauKM;
        }
        BigDecimal tongSauKM = BigDecimal.ZERO;
        for (ChiTietHoaDon ct : hdGoc.getDanhSachChiTietHoaDon()) {
            BigDecimal thanhTienDong = BigDecimal.valueOf(ct.getDonGia())
                    .multiply(BigDecimal.valueOf(ct.getSoLuong()))
                    .subtract(BigDecimal.valueOf(ct.getSoTienGiam()))
                    .max(BigDecimal.ZERO);
            tongSauKM = tongSauKM.add(thanhTienDong);
        }
        if (tongSauKM.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal tienGiamDiem = BigDecimal.valueOf(hdGoc.getDiemSuDung()).multiply(GIA_TRI_MOT_DIEM);
        BigDecimal thucThuHoaDon = tongSauKM.subtract(tienGiamDiem).max(BigDecimal.ZERO);
        return donGiaSauKM.multiply(thucThuHoaDon)
                .divide(tongSauKM, 2, RoundingMode.HALF_UP)
                .max(BigDecimal.ZERO);
    }

    /** Tính đơn giá thực trả của 1 sản phẩm trên hóa đơn gốc (đã trừ phần giảm giá chia đều). */
    public static BigDecimal tinhDonGiaThucTra(ChiTietHoaDon ctGoc) {
        BigDecimal donGiaGoc = BigDecimal.valueOf(ctGoc.getDonGia());
        BigDecimal giam = BigDecimal.valueOf(ctGoc.getSoTienGiam());
        BigDecimal giamMoiSP = giam.divide(BigDecimal.valueOf(ctGoc.getSoLuong()), 2, RoundingMode.HALF_UP);
        return donGiaGoc.subtract(giamMoiSP).max(BigDecimal.ZERO);
    }

    private void kiemTraThongTinPhieu(String maHD, String tenLienHe, String sdt, String lyDo,
                                     String hienTrang, String phuKien,
                                     String huongXuLy, String tinhTrangSP,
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
        if (!"HOAN_TIEN".equals(huongXuLy) && !"DOI_SAN_PHAM".equals(huongXuLy)) {
            throw new IllegalArgumentException("Hướng xử lý chỉ nhận Hoàn tiền hoặc Đổi sản phẩm tương đương.");
        }
        if (!TINH_TRANG_HOP_LE.contains(tinhTrangSP)) {
            throw new IllegalArgumentException("Tình trạng sản phẩm không hợp lệ.");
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
