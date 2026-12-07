package bus;

import dao.KhuyenMaiDAO;
import dao.NhanVienDAO;
import dao.SanPhamDAO;
import dao.ThuongHieuDAO;
import entity.KhuyenMai;
import entity.SanPham;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.LoaiGiam;
import enums.TinhTrangSP;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/**
 * Lớp nghiệp vụ quản lý chương trình khuyến mãi (UC006).
 */
public class KhuyenMaiBUS {
    private final KhuyenMaiDAO khuyenMaiDAO = new KhuyenMaiDAO();
    private final NhanVienDAO nhanVienDAO = new NhanVienDAO();
    private final SanPhamDAO sanPhamDAO = new SanPhamDAO();
    private final ThuongHieuDAO thuongHieuDAO = new ThuongHieuDAO();
    private final String maNVDangNhap;

    /** Khởi tạo BUS không gắn phiên đăng nhập (dùng cho tra cứu hoặc kiểm thử). */
    public KhuyenMaiBUS() {
        this(null);
    }

    /** Khởi tạo BUS gắn mã nhân viên đang đăng nhập để kiểm tra quyền Quản lý khi ghi dữ liệu. */
    public KhuyenMaiBUS(String maNVDangNhap) {
        this.maNVDangNhap = maNVDangNhap;
    }

    /** Lấy danh sách tất cả chương trình khuyến mãi. */
    public List<KhuyenMai> layTatCa() {
        return khuyenMaiDAO.layTatCa();
    }

    /** Xem trước mã khuyến mãi tiếp theo sẽ được sinh tự động. */
    public String xemTruocMaTiepTheo() {
        return khuyenMaiDAO.xemTruocMaTiepTheo();
    }

    /** Lấy danh sách toàn bộ SanPham để bộ chọn khuyến mãi lọc trực tiếp trong bộ nhớ. */
    public List<SanPham> layDanhSachSanPhamGoc() {
        return sanPhamDAO.layTatCa();
    }

    /** Lấy danh sách 7 danh mục chuẩn (maDM -> tenDM) từ Enum DanhMucSP. */
    public LinkedHashMap<String, String> layDanhMucSanPham() {
        LinkedHashMap<String, String> ketQua = new LinkedHashMap<>();
        for (DanhMucSP dm : DanhMucSP.values()) {
            ketQua.put(dm.getMaDM(), dm.getTenHienThi());
        }
        return ketQua;
    }

    /** Lấy danh sách thương hiệu (maTH -> tenTH) phục vụ lọc tiêu chí khuyến mãi. */
    public LinkedHashMap<String, String> layThuongHieuSanPham() {
        LinkedHashMap<String, String> ketQua = new LinkedHashMap<>();
        for (ThuongHieu th : thuongHieuDAO.layTatCa()) {
            ketQua.put(th.getMaThuongHieu(), th.getTenThuongHieu());
        }
        return ketQua;
    }

    /** Lọc danh sách sản phẩm theo tiêu chí (danh mục, thương hiệu, khoảng giá, tồn khả dụng). */
    public static List<SanPham> locTheoTieuChi(List<SanPham> nguon, String tuKhoa,
                                               DanhMucSP danhMuc, String maTH,
                                               Double giaTu, Double giaDen,
                                               Integer tonKhaDungToiThieu) {
        if (giaTu != null && (!Double.isFinite(giaTu) || giaTu < 0)) {
            throw new IllegalArgumentException("Giá từ phải là số không âm.");
        }
        if (giaDen != null && (!Double.isFinite(giaDen) || giaDen < 0)) {
            throw new IllegalArgumentException("Giá đến phải là số không âm.");
        }
        if (giaTu != null && giaDen != null && giaTu > giaDen) {
            throw new IllegalArgumentException("Khoảng giá không hợp lệ: Giá từ phải nhỏ hơn hoặc bằng Giá đến.");
        }
        if (tonKhaDungToiThieu != null && tonKhaDungToiThieu < 0) {
            throw new IllegalArgumentException("Số lượng tồn tối thiểu không được âm.");
        }

        String key = tuKhoa == null ? "" : tuKhoa.trim().toLowerCase(Locale.ROOT);
        if (key.length() > 100) {
            throw new IllegalArgumentException("Từ khóa tìm kiếm quá dài (tối đa 100 ký tự).");
        }
        String thChuan = (maTH == null || maTH.isBlank()) ? null : maTH.trim().toUpperCase(Locale.ROOT);

        List<SanPham> ketQua = new ArrayList<>();
        if (nguon == null) {
            return ketQua;
        }
        for (SanPham sp : nguon) {
            if (sp.getTinhTrang() == TinhTrangSP.NgungBan) {
                continue;
            }
            if (!key.isEmpty()) {
                String chuoi = (sp.getMaSP() + " " + sp.getTenSP() + " "
                        + (sp.getModel() == null ? "" : sp.getModel())).toLowerCase(Locale.ROOT);
                if (!chuoi.contains(key)) {
                    continue;
                }
            }
            if (danhMuc != null && sp.getDanhMuc() != danhMuc) {
                continue;
            }
            if (thChuan != null && (sp.getThuongHieu() == null
                    || !thChuan.equalsIgnoreCase(sp.getThuongHieu().getMaThuongHieu()))) {
                continue;
            }
            if (giaTu != null && sp.getGiaNiemYet() < giaTu) {
                continue;
            }
            if (giaDen != null && sp.getGiaNiemYet() > giaDen) {
                continue;
            }
            if (tonKhaDungToiThieu != null && sp.getSoLuongCoTheBan() < tonKhaDungToiThieu) {
                continue;
            }
            ketQua.add(sp);
        }
        ketQua.sort(Comparator.comparing(SanPham::getTenSP, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(SanPham::getMaSP));
        return ketQua;
    }

    /** Lọc trên danh sách SanPham đã nạp sẵn theo mã danh mục, thương hiệu, giá và tồn. */
    public List<SanPham> locTrenNguonSanPham(List<SanPham> nguon, String tuKhoa, String maDM, String maTH,
                                            Double giaTu, Double giaDen, Integer tonKhaDungToiThieu) {
        return locTheoTieuChi(nguon, tuKhoa, chuyenMaDanhMuc(maDM), maTH, giaTu, giaDen, tonKhaDungToiThieu);
    }

    /** Lấy danh sách mã sản phẩm đang áp dụng một khuyến mãi. */
    public List<String> layMaSanPhamApDung(String maKM) {
        kiemTraMa(maKM);
        return khuyenMaiDAO.layMaSanPhamApDung(maKM.trim());
    }

    /** Lấy map (maSP -> tenSP) các sản phẩm đang áp dụng một khuyến mãi. */
    public LinkedHashMap<String, String> laySanPhamApDung(String maKM) {
        kiemTraMa(maKM);
        return khuyenMaiDAO.laySanPhamApDung(maKM.trim());
    }

    /** Thêm khuyến mãi mới tự sinh mã và gắn danh sách sản phẩm áp dụng (chỉ Quản lý). */
    public KhuyenMai themTuDong(KhuyenMai draft, List<String> maSPs) {
        kiemTraQuyenQuanLy();
        kiemTraDuLieu(draft);
        kiemTraTrungMaCode(draft, null);
        return khuyenMaiDAO.themTuDong(draft, maSPs);
    }

    /** Cập nhật thông tin khuyến mãi kèm danh sách sản phẩm áp dụng (chỉ Quản lý). */
    public boolean capNhatKemSanPham(KhuyenMai km, List<String> maSPs) {
        kiemTraQuyenQuanLy();
        kiemTraDuLieu(km);
        kiemTraTrungMaCode(km, km.getMaKM());
        return khuyenMaiDAO.capNhatKemSanPham(km, maSPs);
    }

    /** Xóa khuyến mãi (chỉ Quản lý, chặn xóa nếu đã được sử dụng trong hóa đơn). */
    public boolean xoa(String maKM) {
        kiemTraQuyenQuanLy();
        kiemTraMa(maKM);
        if (khuyenMaiDAO.daDuocSuDung(maKM)) {
            throw new IllegalStateException("Không thể xóa khuyến mãi đã được sử dụng trong hóa đơn.");
        }
        return khuyenMaiDAO.xoa(maKM);
    }

    /** Xác định trạng thái hiện tại của chương trình khuyến mãi. */
    public String layTrangThai(KhuyenMai km) {
        return trangThaiTaiThoiDiem(km, LocalDateTime.now());
    }

    /** Kiểm tra hợp lệ tên chương trình khuyến mãi (dùng chung cho UI và BUS). */
    public static String kiemTraTenKhuyenMai(String tenKM) {
        String s = tenKM == null ? "" : tenKM.trim();
        if (s.isEmpty()) {
            return "Bắt buộc nhập tên chương trình";
        }
        if (s.length() < 2 || s.length() > 150) {
            return "Phải từ 2 đến 150 ký tự";
        }
        return null;
    }

    /** Kiểm tra chuỗi giá trị giảm theo loại giảm (% hoặc VNĐ). */
    public static String kiemTraGiaTriGiam(LoaiGiam loaiGiam, String chuoiGiaTri) {
        if (loaiGiam == null) {
            return "Chọn loại giảm hợp lệ";
        }
        String s = chuoiGiaTri == null ? "" : chuoiGiaTri.trim().replace(",", "").replace(" ", "");
        if (s.isEmpty()) {
            return "Bắt buộc nhập giá trị giảm";
        }
        double val;
        try {
            val = Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            return "Phải là số hợp lệ";
        }
        if (!Double.isFinite(val)) {
            return "Phải là số hợp lệ";
        }
        if (loaiGiam == LoaiGiam.PHAN_TRAM) {
            if (val <= 0 || val > 100) {
                return "Nhập số > 0 và <= 100 (%)";
            }
        } else if (val <= 0) {
            return "Số tiền giảm phải > 0 đ";
        }
        return null;
    }

    /** Kiểm tra mã áp dụng riêng khi bật phạm vi Khuyến mãi riêng. */
    public static String kiemTraMaCodeNhap(boolean canNhapMa, String maCode) {
        if (!canNhapMa) {
            return null;
        }
        String s = maCode == null ? "" : maCode.trim().toUpperCase(Locale.ROOT);
        if (s.isEmpty()) {
            return "Bắt buộc nhập mã riêng";
        }
        if (!s.matches("[A-Z0-9_-]{3,30}")) {
            return "3–30 ký tự (chữ không dấu, số, - hoặc _)";
        }
        return null;
    }

    /** Kiểm tra giá trị đơn tối thiểu (để trống = 0, không được âm). */
    public static String kiemTraDonToiThieu(String chuoiDon) {
        String s = chuoiDon == null ? "" : chuoiDon.trim().replace(",", "").replace(" ", "");
        if (s.isEmpty()) {
            return null;
        }
        try {
            double val = Double.parseDouble(s);
            if (!Double.isFinite(val) || val < 0) {
                return "Phải >= 0 đ";
            }
            return null;
        } catch (NumberFormatException ex) {
            return "Phải là số >= 0";
        }
    }

    /** Kiểm tra thời gian kết thúc không được trước thời gian bắt đầu. */
    public static String kiemTraThoiGianApDung(LocalDateTime batDau, LocalDateTime ketThuc) {
        if (batDau == null || ketThuc == null) {
            return "Thiếu thời gian áp dụng";
        }
        if (batDau.isAfter(ketThuc)) {
            return "Ngày giờ kết thúc phải >= ngày giờ bắt đầu";
        }
        return null;
    }

    /** Kiểm tra độ dài mô tả khuyến mãi (tùy chọn, tối đa 500 ký tự). */
    public static String kiemTraMoTa(String moTa) {
        if (moTa != null && moTa.length() > 500) {
            return "Tối đa 500 ký tự (hiện " + moTa.length() + ")";
        }
        return null;
    }

    /** Kiểm tra danh sách sản phẩm áp dụng phải có ít nhất 1 sản phẩm. */
    public static String kiemTraDanhSachSanPhamApDung(List<String> dsMaSP) {
        if (dsMaSP == null || dsMaSP.isEmpty()) {
            return "Chọn ít nhất 1 sản phẩm";
        }
        return null;
    }

    /** Kiểm tra ô giá trong bộ lọc sản phẩm (tùy chọn, nếu nhập phải >= 0). */
    public static String kiemTraGiaLoc(String chuoiGia) {
        String s = chuoiGia == null ? "" : chuoiGia.trim().replace(",", "").replace(".", "");
        if (s.isEmpty()) {
            return null;
        }
        try {
            double val = Double.parseDouble(s);
            if (!Double.isFinite(val) || val < 0) {
                return "Phải >= 0";
            }
            return null;
        } catch (NumberFormatException ex) {
            return "Chỉ nhập số";
        }
    }

    /** Kiểm tra khoảng giá từ <= giá đến trong bộ lọc sản phẩm. */
    public static String kiemTraKhoangGiaLoc(String giaTuStr, String giaDenStr) {
        if (kiemTraGiaLoc(giaTuStr) != null || kiemTraGiaLoc(giaDenStr) != null) {
            return null;
        }
        String sTu = giaTuStr == null ? "" : giaTuStr.trim().replace(",", "").replace(".", "");
        String sDen = giaDenStr == null ? "" : giaDenStr.trim().replace(",", "").replace(".", "");
        if (!sTu.isEmpty() && !sDen.isEmpty() && Double.parseDouble(sTu) > Double.parseDouble(sDen)) {
            return "Phải >= Giá từ";
        }
        return null;
    }

    /** Kiểm tra ô tồn kho tối thiểu trong bộ lọc sản phẩm (tùy chọn, số nguyên >= 0). */
    public static String kiemTraTonLoc(String chuoiTon) {
        String s = chuoiTon == null ? "" : chuoiTon.trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            int val = Integer.parseInt(s);
            return val < 0 ? "Phải >= 0" : null;
        } catch (NumberFormatException ex) {
            return "Số nguyên >= 0";
        }
    }

    private DanhMucSP chuyenMaDanhMuc(String maDM) {
        if (maDM == null || maDM.isBlank()) {
            return null;
        }
        return DanhMucSP.tuTen(maDM);
    }

    private String trangThaiTaiThoiDiem(KhuyenMai km, LocalDateTime thoiDiem) {
        if (thoiDiem.isBefore(km.getNgayBatDau())) {
            return "Sắp diễn ra";
        }
        if (thoiDiem.isAfter(km.getNgayKetThuc())) {
            return "Đã kết thúc";
        }
        if (!thoiDiem.plusDays(3).isBefore(km.getNgayKetThuc())) {
            return "Sắp kết thúc";
        }
        return "Đang diễn ra";
    }

    private void kiemTraMa(String maKM) {
        if (maKM == null || !maKM.trim().matches("KM[0-9]{8}")) {
            throw new IllegalArgumentException("Mã khuyến mãi phải có dạng KM00000001 (KM + 8 chữ số).");
        }
    }

    private void kiemTraDuLieu(KhuyenMai km) {
        if (km == null) {
            throw new IllegalArgumentException("Khuyến mãi không được null.");
        }
        kiemTraMa(km.getMaKM());
        if (km.getTenKM() == null || km.getTenKM().trim().length() < 2
                || km.getTenKM().trim().length() > 150) {
            throw new IllegalArgumentException("Tên khuyến mãi phải từ 2 đến 150 ký tự.");
        }
        if (km.getMoTaKM() != null && km.getMoTaKM().length() > 500) {
            throw new IllegalArgumentException("Mô tả khuyến mãi tối đa 500 ký tự.");
        }
        if (km.getLoaiGiam() == null) {
            throw new IllegalArgumentException("Loại giảm không được null.");
        }
        if (km.getNgayBatDau() == null || km.getNgayKetThuc() == null
                || km.getNgayBatDau().isAfter(km.getNgayKetThuc())) {
            throw new IllegalArgumentException("Thời gian áp dụng không hợp lệ.");
        }
        double pt = km.getPhanTramGiam();
        double st = km.getSoTienGiam();
        if (!Double.isFinite(pt) || !Double.isFinite(st) || pt < 0 || pt > 100 || st < 0) {
            throw new IllegalArgumentException("Mức giảm không hợp lệ.");
        }
        if (km.getLoaiGiam() == LoaiGiam.PHAN_TRAM && (pt <= 0 || st != 0)) {
            throw new IllegalArgumentException("Giảm theo phần trăm: 0 < phần trăm <= 100, tiền giảm = 0.");
        }
        if (km.getLoaiGiam() == LoaiGiam.SO_TIEN && (st <= 0 || pt != 0)) {
            throw new IllegalArgumentException("Giảm theo số tiền: số tiền giảm > 0 và phần trăm giảm = 0.");
        }
        if (!Double.isFinite(km.getGiaTriDonToiThieu()) || km.getGiaTriDonToiThieu() < 0) {
            throw new IllegalArgumentException("Giá trị đơn hàng tối thiểu không được âm.");
        }
        if (km.isCanNhapMa()) {
            String code = km.getMaCode();
            if (code == null || !code.matches("[A-Z0-9_-]{3,30}")) {
                throw new IllegalArgumentException(
                        "Khuyến mãi riêng phải có mã áp dụng từ 3 đến 30 ký tự (chữ in hoa, số, - hoặc _).");
            }
        }
    }

    private void kiemTraTrungMaCode(KhuyenMai km, String maKMBoQua) {
        if (km.isCanNhapMa() && khuyenMaiDAO.tonTaiMaCode(km.getMaCode(), maKMBoQua)) {
            throw new IllegalArgumentException(
                    "Mã áp dụng riêng '" + km.getMaCode() + "' đã được sử dụng ở chương trình khác.");
        }
    }

    private void kiemTraQuyenQuanLy() {
        if (maNVDangNhap == null || maNVDangNhap.isBlank()) {
            throw new SecurityException("Chưa đăng nhập.");
        }
        if (!nhanVienDAO.laQuanLyHoatDong(maNVDangNhap)) {
            throw new SecurityException("Chỉ Quản lý đang hoạt động mới được thêm, sửa hoặc xóa khuyến mãi.");
        }
    }
}
