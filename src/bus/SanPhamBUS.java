package bus;

import dao.NhanVienDAO;
import dao.SanPhamDAO;
import dao.ThuongHieuDAO;
import entity.SanPham;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.TinhTrangSP;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import util.ExcelXlsx;

/**
 * Lớp nghiệp vụ quản lý Sản phẩm (UC002, SP-01..SP-08).
 */
public class SanPhamBUS {
    private final String maNVDangNhap;
    private final SanPhamDAO sanPhamDAO = new SanPhamDAO();
    private final ThuongHieuDAO thuongHieuDAO = new ThuongHieuDAO();
    private final NhanVienDAO nhanVienDAO = new NhanVienDAO();

    /** Khởi tạo với mã nhân viên đăng nhập. */
    public SanPhamBUS(String maNVDangNhap) {
        this.maNVDangNhap = maNVDangNhap;
    }

    /** Lấy danh sách toàn bộ sản phẩm. */
    public List<SanPham> layTatCa() {
        return sanPhamDAO.layTatCa();
    }

    /** Thêm mới sản phẩm (chỉ Quản lý). */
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

    /** Cập nhật thông tin sản phẩm (chỉ Quản lý). */
    public boolean capNhatSanPham(SanPham sanPham) {
        yeuCauQuanLy();
        kiemTraDuLieu(sanPham);
        kiemTraThuongHieu(sanPham);
        SanPham banLuu = new SanPham(sanPham);
        banLuu.capNhatTinhTrang();
        return sanPhamDAO.capNhat(banLuu);
    }

    /** Đổi tình trạng kinh doanh (chỉ Quản lý chọn Đang bán hoặc Ngừng bán). */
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

    /** Xóa sản phẩm nếu chưa phát sinh giao dịch (SP-07). */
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

    /** Lấy ngưỡng cảnh báo tồn kho tối thiểu của sản phẩm. */
    public static int nguongCanhBao(SanPham p) {
        return p.layNguongCanhBao();
    }

    /** Kiểm tra sản phẩm có đang sắp hết hàng hay không. */
    public static boolean sapHetHang(SanPham p) {
        return p.dangSapHetHang();
    }

    /** Đọc và kiểm tra trước file Excel sản phẩm (chưa ghi CSDL). */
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
                String tenDM = row.batBuoc("danhMuc");
                DanhMucSP danhMuc = tenDM.matches("(?i)DM00[1-7]")
                        ? DanhMucSP.values()[Integer.parseInt(tenDM.substring(2)) - 1]
                        : DanhMucSP.tuTen(tenDM);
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
                        ExcelXlsx.soNguyen(row, "soLuongTonToiThieu", 5), row.lay("hinhAnh"));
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

    /** Nhập hàng loạt sản phẩm mới từ danh sách đã đọc (1 transaction). */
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

    /** Đọc và kiểm tra trước file Excel cộng thêm tồn kho (chưa ghi CSDL). */
    public List<SanPham> docExcelCongTon(Path file) {
        List<ExcelXlsx.Dong> rows = ExcelXlsx.doc(file, "maSP", "soLuongNhap");
        Map<String, SanPham> hienCo = new HashMap<>();
        for (SanPham p : sanPhamDAO.layTatCa()) {
            hienCo.put(p.getMaSP().toUpperCase(Locale.ROOT), p);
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

    /** Cộng thêm tồn kho hàng loạt từ danh sách đã đọc (1 transaction). */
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

    /** Xuất file Excel mẫu để nhập hàng loạt sản phẩm mới (.xlsx). */
    public void xuatExcelMauNhapMoi(Path file) {
        List<ThuongHieu> dsTH = thuongHieuDAO.layTatCa();
        String maTH1 = dsTH.size() >= 1 ? dsTH.get(0).getMaThuongHieu() : "TH001";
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

    /** Xuất file Excel mẫu để cộng thêm tồn kho hàng loạt (.xlsx). */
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

    private void kiemTraDuLieu(SanPham sp) {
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