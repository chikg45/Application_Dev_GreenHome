package bus;

import dao.NhanVienDAO;
import dao.SanPhamDAO;
import dao.ThuongHieuDAO;
import entity.SanPham;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.TinhTrangSP;
import java.nio.file.Path;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import util.ExcelXlsx;

/**
 * Lớp xử lý nghiệp vụ quản lý Sản phẩm (UC002, quy tắc SP-01 đến SP-08).
 * <p>
 * Bao gồm kiểm tra phân quyền Quản lý, kiểm tra hợp lệ dữ liệu đầu vào, tự động đồng bộ
 * tình trạng tồn kho ({@code Đang bán} / {@code Hết hàng}), nhập hàng loạt sản phẩm mới
 * từ Excel và cộng tồn kho hàng loạt từ file {@code .xlsx}.
 * </p>
 */
public class SanPhamBUS {
    public static final String[] TUY_CHON_SAP_XEP = {
        "Mặc định (Mã SP)",
        "Tên: A → Z",
        "Tên: Z → A",
        "Giá: Thấp → cao",
        "Giá: Cao → thấp",
        "Tồn kho: Nhiều → ít",
        "Tồn kho: Ít → nhiều"
    };

    private final String maNVDangNhap;
    private final SanPhamDAO sanPhamDAO = new SanPhamDAO();
    private final ThuongHieuDAO thuongHieuDAO = new ThuongHieuDAO();
    private final NhanVienDAO nhanVienDAO = new NhanVienDAO();

    /**
     * Khởi tạo lớp nghiệp vụ Sản phẩm gắn với mã nhân viên đang đăng nhập.
     *
     * @param maNVDangNhap Mã nhân viên thực hiện thao tác (dùng kiểm tra quyền Quản lý)
     */
    public SanPhamBUS(String maNVDangNhap) {
        this.maNVDangNhap = maNVDangNhap;
    }

    /** Sắp xếp danh sách sản phẩm theo tiêu chí cơ bản dùng chung cho Sản phẩm và Bán hàng. */
    public static void sapXepDanhSach(List<SanPham> ds, String kieuSapXep) {
        if (ds == null || ds.size() <= 1 || kieuSapXep == null) {
            return;
        }
        Collator col = Collator.getInstance(Locale.forLanguageTag("vi-VN"));
        col.setStrength(Collator.SECONDARY);
        Comparator<SanPham> cmpMa = Comparator.comparing(
                sp -> sp.getMaSP() == null ? "" : sp.getMaSP(), String.CASE_INSENSITIVE_ORDER);
        Comparator<SanPham> cmp = switch (kieuSapXep) {
            case "Tên: A → Z" -> Comparator.comparing(
                    (SanPham sp) -> sp.getTenSP() == null ? "" : sp.getTenSP().trim(), col).thenComparing(cmpMa);
            case "Tên: Z → A" -> Comparator.comparing(
                    (SanPham sp) -> sp.getTenSP() == null ? "" : sp.getTenSP().trim(), col.reversed()).thenComparing(cmpMa);
            case "Giá: Thấp → cao" -> Comparator.comparingDouble(SanPham::getGiaNiemYet).thenComparing(cmpMa);
            case "Giá: Cao → thấp" -> Comparator.comparingDouble(SanPham::getGiaNiemYet).reversed().thenComparing(cmpMa);
            case "Tồn kho: Nhiều → ít" -> Comparator.comparingInt(SanPham::getSoLuongCoTheBan).reversed().thenComparing(cmpMa);
            case "Tồn kho: Ít → nhiều" -> Comparator.comparingInt(SanPham::getSoLuongCoTheBan).thenComparing(cmpMa);
            default -> cmpMa;
        };
        ds.sort(cmp);
    }

    /**
     * Lấy danh sách toàn bộ sản phẩm hiện có trong cơ sở dữ liệu.
     *
     * @return Danh sách {@link SanPham}
     */
    public List<SanPham> layTatCa() {
        return sanPhamDAO.layTatCa();
    }

    /**
     * Phát sinh mã sản phẩm tiếp theo theo định dạng {@code SP0001} dựa trên mã lớn nhất hiện có.
     *
     * @return Mã sản phẩm gợi ý kế tiếp (VD: {@code SP0060})
     */
    public String phatSinhMaMoi() {
        int max = 0;
        for (SanPham sp : sanPhamDAO.layTatCa()) {
            String ma = (sp.getMaSP() == null) ? "" : sp.getMaSP().trim().toUpperCase(Locale.ROOT);
            if (ma.matches("SP\\d{4}")) {
                int so = Integer.parseInt(ma.substring(2));
                if (so > max) {
                    max = so;
                }
            }
        }
        return String.format(Locale.ROOT, "SP%04d", max + 1);
    }

    /**
     * Thêm mới một sản phẩm vào hệ thống (chỉ Quản lý đang hoạt động).
     *
     * @param sanPham Đối tượng sản phẩm cần thêm
     * @return {@code true} nếu lưu thành công
     * @throws SecurityException        nếu người thao tác không phải Quản lý hoạt động
     * @throws IllegalArgumentException nếu dữ liệu không hợp lệ, trùng mã SP hoặc không tồn tại thương hiệu
     */
    public boolean themSanPham(SanPham sanPham) {
        yeuCauQuanLy();
        kiemTraDuLieu(sanPham);
        if (sanPhamDAO.timTheoMa(sanPham.getMaSP()) != null) {
            throw new IllegalArgumentException("Mã sản phẩm đã tồn tại.");
        }
        kiemTraThuongHieu(sanPham);
        SanPham banLuu = new SanPham(sanPham);
        banLuu.capNhatTinhTrang();
        return sanPhamDAO.them(banLuu);
    }

    /**
     * Cập nhật thông tin sản phẩm hiện có (chỉ Quản lý đang hoạt động).
     *
     * @param sanPham Đối tượng sản phẩm chứa thông tin đã chỉnh sửa
     * @return {@code true} nếu cập nhật thành công
     * @throws SecurityException        nếu người thao tác không phải Quản lý hoạt động
     * @throws IllegalArgumentException nếu dữ liệu không hợp lệ hoặc không tồn tại thương hiệu
     */
    public boolean capNhatSanPham(SanPham sanPham) {
        yeuCauQuanLy();
        kiemTraDuLieu(sanPham);
        kiemTraThuongHieu(sanPham);
        SanPham banLuu = new SanPham(sanPham);
        banLuu.capNhatTinhTrang();
        return sanPhamDAO.capNhat(banLuu);
    }

    /**
     * Chuyển đổi tình trạng kinh doanh của sản phẩm ({@code Đang bán} hoặc {@code Ngừng bán}).
     *
     * @param maSP         Mã sản phẩm cần đổi trạng thái
     * @param tinhTrangMoi Tình trạng kinh doanh mới (không cho phép chọn thủ công {@code HetHang})
     * @return {@code true} nếu cập nhật thành công
     * @throws SecurityException        nếu người thao tác không phải Quản lý hoạt động
     * @throws IllegalArgumentException nếu tham số không hợp lệ hoặc sản phẩm đã hết hàng khả dụng
     */
    public boolean doiTinhTrang(String maSP, TinhTrangSP tinhTrangMoi) {
        yeuCauQuanLy();
        if (tinhTrangMoi == null || tinhTrangMoi == TinhTrangSP.HetHang) {
            throw new IllegalArgumentException("Quản lý chỉ chọn Đang bán hoặc Ngừng bán.");
        }
        SanPham sp = sanPhamDAO.timTheoMa(maSP);
        if (sp == null) {
            throw new IllegalArgumentException("Không tìm thấy sản phẩm.");
        }
        if (tinhTrangMoi == TinhTrangSP.DangBan && sp.getSoLuongCoTheBan() == 0) {
            throw new IllegalArgumentException("Không thể mở bán sản phẩm đã hết hàng.");
        }
        sp.setTinhTrang(tinhTrangMoi);
        return sanPhamDAO.capNhat(sp);
    }

    /**
     * Xóa vĩnh viễn sản phẩm khi chưa phát sinh bất kỳ hóa đơn, đơn hàng hay phiếu đổi trả nào (SP-07).
     *
     * @param maSP Mã sản phẩm cần xóa
     * @return {@code true} nếu xóa thành công, {@code false} nếu không tìm thấy sản phẩm
     * @throws SecurityException        nếu người thao tác không phải Quản lý hoạt động
     * @throws IllegalArgumentException nếu mã sản phẩm trống
     * @throws IllegalStateException    nếu sản phẩm đã phát sinh giao dịch
     */
    public boolean xoaSanPham(String maSP) {
        yeuCauQuanLy();
        if (maSP == null || maSP.isBlank()) {
            throw new IllegalArgumentException("Mã sản phẩm không được trống.");
        }
        if (sanPhamDAO.timTheoMa(maSP) == null) {
            return false;
        }
        if (sanPhamDAO.daPhatSinhGiaoDich(maSP)) {
            throw new IllegalStateException(
                    "Sản phẩm đã phát sinh giao dịch; chỉ được ngừng kinh doanh, không được xóa.");
        }
        return sanPhamDAO.xoa(maSP);
    }

    /**
     * Lấy ngưỡng cảnh báo tồn kho tối thiểu của sản phẩm.
     *
     * @param p Sản phẩm cần kiểm tra
     * @return Ngưỡng số lượng tồn tối thiểu
     */
    public static int nguongCanhBao(SanPham p) {
        return p.layNguongCanhBao();
    }

    /**
     * Kiểm tra sản phẩm có đang ở mức sắp hết hàng hay không.
     *
     * @param p Sản phẩm cần kiểm tra
     * @return {@code true} nếu tồn khả dụng nhỏ hơn hoặc bằng ngưỡng cảnh báo
     */
    public static boolean sapHetHang(SanPham p) {
        return p.dangSapHetHang();
    }

    /**
     * Đọc và kiểm tra hợp lệ toàn bộ dòng dữ liệu từ file Excel nhập sản phẩm mới (chưa ghi CSDL).
     *
     * @param file Đường dẫn tới tệp {@code .xlsx}
     * @return Danh sách {@link SanPham} đã được chuẩn hóa và kiểm tra hợp lệ
     * @throws IllegalArgumentException nếu thiếu cột bắt buộc, trùng mã hoặc sai dữ liệu từng dòng
     */
    public List<SanPham> docExcel(Path file) {
        List<ExcelXlsx.Dong> rows = ExcelXlsx.doc(file,
                "maSP", "tenSP", "danhMuc", "maTH", "giaNiemYet", "soLuongTon");
        Map<String, ThuongHieu> thuongHieu = new HashMap<>();
        for (ThuongHieu th : thuongHieuDAO.layTatCa()) {
            thuongHieu.put(th.getMaThuongHieu().toUpperCase(Locale.ROOT), th);
        }
        Set<String> daCo = new HashSet<>();
        for (SanPham p : sanPhamDAO.layTatCa()) {
            daCo.add(p.getMaSP().toUpperCase(Locale.ROOT));
        }

        List<SanPham> result = new ArrayList<>();
        Set<String> trongFile = new HashSet<>();
        for (ExcelXlsx.Dong row : rows) {
            try {
                String ma = row.batBuoc("maSP").toUpperCase(Locale.ROOT);
                if (daCo.contains(ma)) {
                    throw new IllegalArgumentException("Mã sản phẩm " + ma + " đã có trong SQL Server.");
                }
                if (!trongFile.add(ma)) {
                    throw new IllegalArgumentException("Mã sản phẩm " + ma + " bị lặp trong Excel.");
                }
                DanhMucSP danhMuc = DanhMucSP.tuTen(row.batBuoc("danhMuc"));
                ThuongHieu th = thuongHieu.get(row.batBuoc("maTH").toUpperCase(Locale.ROOT));
                if (th == null) {
                    throw new IllegalArgumentException("Mã thương hiệu không tồn tại: " + row.lay("maTH"));
                }

                SanPham p = new SanPham(ma, row.batBuoc("tenSP"), danhMuc, th,
                        row.lay("thongSoKyThuat"), ExcelXlsx.soThucDuong(row, "giaNiemYet"),
                        row.lay("model"), row.lay("donViTinh").isEmpty() ? "Cái" : row.lay("donViTinh"),
                        row.lay("moTaSP"), TinhTrangSP.DangBan,
                        ExcelXlsx.soNguyen(row, "soLuongTon", 0),
                        ExcelXlsx.soNguyen(row, "soLuongLoi", 0),
                        ExcelXlsx.soNguyen(row, "soLuongTonToiThieu", 5));
                p.capNhatTinhTrang();
                kiemTraDuLieu(p);
                result.add(p);
            } catch (RuntimeException ex) {
                if (ex.getMessage() != null && ex.getMessage().startsWith("Dòng ")) {
                    throw ex;
                }
                throw new IllegalArgumentException("Dòng " + row.soDong() + ": " + ex.getMessage(), ex);
            }
        }
        return result;
    }

    /**
     * Nhập hàng loạt danh sách sản phẩm mới vào SQL Server trong một giao dịch duy nhất.
     *
     * @param danhSach Danh sách sản phẩm đã đọc từ {@link #docExcel(Path)}
     * @return Số lượng sản phẩm đã được thêm thành công
     * @throws SecurityException        nếu người thao tác không phải Quản lý hoạt động
     * @throws IllegalArgumentException nếu danh sách rỗng hoặc chứa mã trùng lặp
     */
    public int nhapExcel(List<SanPham> danhSach) {
        yeuCauQuanLy();
        if (danhSach == null || danhSach.isEmpty()) {
            throw new IllegalArgumentException("Không có sản phẩm để import.");
        }
        Set<String> ma = new HashSet<>();
        for (SanPham p : danhSach) {
            kiemTraDuLieu(p);
            if (!ma.add(p.getMaSP().toUpperCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Trùng mã sản phẩm trong file: " + p.getMaSP());
            }
            p.capNhatTinhTrang();
        }
        return sanPhamDAO.themHangLoat(danhSach);
    }

    /**
     * Đọc file Excel cộng tồn kho và đối chiếu trực tiếp với danh sách sản phẩm hiện có trong CSDL.
     *
     * @param file Đường dẫn tới tệp {@code .xlsx} chứa cột {@code maSP} và {@code soLuongNhap}
     * @return Danh sách bản sao {@link SanPham} đã được cộng tồn và cập nhật tình trạng mới
     * @throws IllegalArgumentException nếu mã sản phẩm chưa có, bị lặp hoặc {@code soLuongNhap <= 0}
     */
    public List<SanPham> docExcelCongTon(Path file) {
        return apDungCongTonExcel(file, sanPhamDAO.layTatCa());
    }

    /**
     * Phân tích file Excel cộng tồn kho dựa trên danh sách sản phẩm gốc truyền vào (không cần CSDL).
     * <p>
     * Mỗi dòng hợp lệ sẽ tạo bản sao của sản phẩm gốc, cộng thêm {@code soLuongNhap} vào tồn kho
     * và tự động cập nhật tình trạng ({@code HetHang -> DangBan} nếu đang hết hàng, giữ nguyên {@code NgungBan}).
     * </p>
     *
     * @param file            Đường dẫn tới tệp {@code .xlsx}
     * @param danhSachHienCo  Danh sách sản phẩm hiện có dùng để đối chiếu mã sản phẩm
     * @return Danh sách {@link SanPham} đã được cập nhật số lượng tồn mới
     * @throws IllegalArgumentException nếu file sai định dạng, thiếu mã SP, trùng mã hoặc số lượng nhập {@code <= 0}
     */
    public static List<SanPham> apDungCongTonExcel(Path file, List<SanPham> danhSachHienCo) {
        List<ExcelXlsx.Dong> rows = ExcelXlsx.doc(file, "maSP", "soLuongNhap");
        Map<String, SanPham> hienCo = new HashMap<>();
        if (danhSachHienCo != null) {
            for (SanPham p : danhSachHienCo) {
                hienCo.put(p.getMaSP().toUpperCase(Locale.ROOT), p);
            }
        }

        List<SanPham> result = new ArrayList<>();
        Set<String> trongFile = new HashSet<>();
        for (ExcelXlsx.Dong row : rows) {
            try {
                String ma = row.batBuoc("maSP").toUpperCase(Locale.ROOT);
                SanPham spGoc = hienCo.get(ma);
                if (spGoc == null) {
                    throw new IllegalArgumentException("Mã sản phẩm " + ma + " chưa tồn tại trong SQL Server.");
                }
                if (!trongFile.add(ma)) {
                    throw new IllegalArgumentException("Mã sản phẩm " + ma + " bị lặp trong Excel.");
                }
                row.batBuoc("soLuongNhap");
                int soLuongNhap = ExcelXlsx.soNguyen(row, "soLuongNhap", 0);
                if (soLuongNhap <= 0) {
                    throw new IllegalArgumentException("'soLuongNhap' phải là số nguyên lớn hơn 0.");
                }

                SanPham banCapNhat = new SanPham(spGoc);
                banCapNhat.capNhatSoLuong(soLuongNhap);
                kiemTraDuLieu(banCapNhat);
                result.add(banCapNhat);
            } catch (RuntimeException ex) {
                if (ex.getMessage() != null && ex.getMessage().startsWith("Dòng ")) {
                    throw ex;
                }
                throw new IllegalArgumentException("Dòng " + row.soDong() + ": " + ex.getMessage(), ex);
            }
        }
        return result;
    }

    /**
     * Lưu cập nhật cộng thêm tồn kho hàng loạt xuống SQL Server trong một giao dịch duy nhất.
     *
     * @param danhSach Danh sách sản phẩm đã tính toán tồn mới từ {@link #docExcelCongTon(Path)}
     * @return Số lượng sản phẩm đã được cộng tồn thành công
     * @throws SecurityException        nếu người thao tác không phải Quản lý hoạt động
     * @throws IllegalArgumentException nếu danh sách rỗng hoặc chứa mã sản phẩm trùng lặp
     */
    public int congTonExcel(List<SanPham> danhSach) {
        yeuCauQuanLy();
        if (danhSach == null || danhSach.isEmpty()) {
            throw new IllegalArgumentException("Không có sản phẩm để cập nhật tồn kho.");
        }
        Set<String> ma = new HashSet<>();
        for (SanPham p : danhSach) {
            kiemTraDuLieu(p);
            if (!ma.add(p.getMaSP().toUpperCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Trùng mã sản phẩm trong file: " + p.getMaSP());
            }
            p.capNhatTinhTrang();
        }
        return sanPhamDAO.congTonHangLoat(danhSach);
    }

    /**
     * Xuất file Excel mẫu ({@code .xlsx}) phục vụ chức năng nhập hàng loạt sản phẩm mới.
     *
     * @param file Đường dẫn đích lưu tệp mẫu
     */
    public void xuatExcelMauNhapMoi(Path file) {
        List<ThuongHieu> dsTH = thuongHieuDAO.layTatCa();
        String maTH1 = !dsTH.isEmpty() ? dsTH.get(0).getMaThuongHieu() : "TH001";
        String maTH2 = dsTH.size() >= 2 ? dsTH.get(1).getMaThuongHieu() : maTH1;

        List<String> cot = List.of(
                "maSP", "tenSP", "danhMuc", "maTH", "giaNiemYet", "soLuongTon",
                "soLuongLoi", "soLuongTonToiThieu", "donViTinh", "model",
                "thongSoKyThuat", "moTaSP");
        List<List<String>> dongMau = List.of(
                List.of("SP9001", "Smart Tivi OLED 55 inch 4K", DanhMucSP.TIVI.getTenHienThi(),
                        maTH1, "21990000", "12", "0", "4", "Chiếc", "OLED55C4",
                        "55 inch, 4K HDR10, 120Hz", "Tivi OLED siêu mỏng tiết kiệm điện"),
                List.of("SP9002", "Tủ lạnh Inverter 380L", DanhMucSP.TU_LANH.getTenHienThi(),
                        maTH2, "12490000", "20", "0", "5", "Cái", "RT38CB",
                        "Dung tích 380L, Digital Inverter", "Tủ lạnh tiết kiệm điện Green Home")
        );
        ExcelXlsx.ghi(file, cot, dongMau);
    }

    /**
     * Xuất file Excel mẫu ({@code .xlsx}) phục vụ chức năng cộng thêm tồn kho hàng loạt.
     *
     * @param file Đường dẫn đích lưu tệp mẫu
     */
    public void xuatExcelMauCongTon(Path file) {
        List<SanPham> dsSP = sanPhamDAO.layTatCa();
        List<String> cot = List.of("maSP", "tenSP", "tonHienTai", "soLuongNhap", "ghiChu");
        List<List<String>> dongMau = new ArrayList<>();
        int gioiHan = Math.min(dsSP.size(), 3);
        for (int i = 0; i < gioiHan; i++) {
            SanPham sp = dsSP.get(i);
            dongMau.add(List.of(
                    sp.getMaSP(),
                    sp.getTenSP(),
                    String.valueOf(sp.getSoLuongTon()),
                    "10",
                    "Nhập bổ sung lô hàng mới"));
        }
        if (dongMau.isEmpty()) {
            dongMau.add(List.of("SP0001", "Sản phẩm mẫu 1", "5", "10", "Nhập bổ sung lô hàng mới"));
            dongMau.add(List.of("SP0002", "Sản phẩm mẫu 2", "0", "15", "Nhập bổ sung lô hàng mới"));
        }
        ExcelXlsx.ghi(file, cot, dongMau);
    }

    private void yeuCauQuanLy() {
        if (maNVDangNhap == null || maNVDangNhap.isBlank()) {
            throw new SecurityException("Chưa đăng nhập.");
        }
        if (!nhanVienDAO.laQuanLyHoatDong(maNVDangNhap)) {
            throw new SecurityException("Chỉ Quản lý đang hoạt động mới được thực hiện thao tác này.");
        }
    }

    private void kiemTraThuongHieu(SanPham sp) {
        if (thuongHieuDAO.timTheoMa(sp.getThuongHieu().getMaThuongHieu()) == null) {
            throw new IllegalArgumentException("Thương hiệu chưa tồn tại trong CSDL.");
        }
    }

    private static void kiemTraDuLieu(SanPham sp) {
        if (sp == null) {
            throw new IllegalArgumentException("Sản phẩm không được null.");
        }
        if (sp.getMaSP() == null || sp.getMaSP().isBlank() || sp.getMaSP().length() > 20) {
            throw new IllegalArgumentException("Mã sản phẩm không hợp lệ.");
        }
        if (sp.getTenSP() == null || sp.getTenSP().trim().length() < 2
                || sp.getTenSP().trim().length() > 100) {
            throw new IllegalArgumentException("Tên sản phẩm phải từ 2 đến 100 ký tự.");
        }
        if (sp.getDanhMuc() == null || sp.getThuongHieu() == null) {
            throw new IllegalArgumentException("Danh mục và thương hiệu là bắt buộc.");
        }
        if (sp.getDonViTinh() == null || sp.getDonViTinh().isBlank()) {
            throw new IllegalArgumentException("Đơn vị tính không được trống.");
        }
        if (!Double.isFinite(sp.getGiaNiemYet()) || sp.getGiaNiemYet() <= 0) {
            throw new IllegalArgumentException("Giá niêm yết phải lớn hơn 0.");
        }
        if (sp.getTinhTrang() == null) {
            throw new IllegalArgumentException("Tình trạng sản phẩm không hợp lệ.");
        }
        if (sp.getSoLuongTon() < 0 || sp.getSoLuongLoi() < 0
                || sp.getSoLuongLoi() > sp.getSoLuongTon()
                || sp.getSoLuongTonToiThieu() < 0) {
            throw new IllegalArgumentException("Số lượng tồn/hàng lỗi không hợp lệ.");
        }
    }
}