package bus;

import dao.BanHangDAO;
import dao.KhachHangDAO;
import dto.BaoGiaDTO;
import dto.GioHangDTO;
import entity.ChiTietDonHang;
import entity.ChiTietHoaDon;
import entity.DonHang;
import entity.HoaDon;
import entity.KhachHang;
import entity.KhuyenMai;
import entity.NhanVien;
import entity.SanPham;
import enums.PhuongThucThanhToan;
import enums.TinhTrangSP;
import enums.TrangThaiDonHang;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Lớp nghiệp vụ Bán hàng, Tính khuyến mãi, Tính điểm tích lũy, Tách thuế VAT 10% và Thanh toán (UC001).
 */
public class BanHangBUS {
    public static final String VIETQR_BANK_ID = "963388";
    public static final String VIETQR_TEN_NGAN_HANG = "Timo (BVBank)";
    public static final String VIETQR_SO_TAI_KHOAN = "03032006799244";
    public static final String VIETQR_CHU_TAI_KHOAN = "GREEN HOME";
    public static final String VIETQR_TEMPLATE = "compact2";

    private final BanHangDAO banHangDAO = new BanHangDAO();
    private final KhachHangDAO khachHangDAO = new KhachHangDAO();

    /** Kiểm tra định dạng số điện thoại 10 chữ số bắt đầu bằng 0. */
    public static boolean laSoDienThoaiHopLe(String sdt) {
        return sdt != null && sdt.trim().matches("0[0-9]{9}");
    }

    /** Tìm chính xác 100% khách hàng theo SĐT từ danh sách có sẵn. */
    public static KhachHang timChinhXacTheoSDTTrongDanhSach(List<KhachHang> danhSach, String sdt) {
        if (!laSoDienThoaiHopLe(sdt)) {
            throw new IllegalArgumentException("Số điện thoại phải gồm đúng 10 chữ số bắt đầu bằng 0.");
        }
        if (danhSach == null) {
            return null;
        }
        String sdtChuan = sdt.trim();
        for (KhachHang kh : danhSach) {
            if (sdtChuan.equals(kh.getSdtKH())) {
                return kh;
            }
        }
        return null;
    }

    /** Tìm chính xác hồ sơ khách hàng theo số điện thoại trong SQL Server. */
    public KhachHang timKhachChinhXacTheoSDT(String sdt) {
        if (!laSoDienThoaiHopLe(sdt)) {
            throw new IllegalArgumentException("Số điện thoại phải gồm đúng 10 chữ số bắt đầu bằng 0.");
        }
        return khachHangDAO.timTheoSDT(sdt.trim());
    }

    /** Tạo nội dung chuyển khoản tự động, không dấu, có nghĩa theo mã hóa đơn. */
    public static String taoMoTaChuyenKhoan(String maHD) {
        String ma = (maHD == null || maHD.isBlank()) ? "DONHANG" : maHD.trim();
        return "Thanh toan hoa don " + ma + " Green Home";
    }

    /** Tạo URL ảnh VietQR thật (Timo - compact2) từ img.vietqr.io. */
    public static String taoUrlVietQR(String maHD, BigDecimal soTien) {
        BigDecimal tienChuan = (soTien == null || soTien.signum() < 0)
                ? BigDecimal.ZERO : soTien.setScale(0, RoundingMode.HALF_UP);
        return "https://img.vietqr.io/image/" + VIETQR_BANK_ID + "-" + VIETQR_SO_TAI_KHOAN
                + "-" + VIETQR_TEMPLATE + ".svg?amount=" + tienChuan.toPlainString()
                + "&addInfo=" + maHoaUrl(taoMoTaChuyenKhoan(maHD))
                + "&accountName=" + maHoaUrl(VIETQR_CHU_TAI_KHOAN);
    }

    /** Phát sinh mã hóa đơn mới (HD + 8 chữ số). */
    public String phatSinhMaHoaDon() {
        return banHangDAO.phatSinhMa("HD");
    }

    /** Lấy danh sách toàn bộ sản phẩm phục vụ màn hình bán hàng. */
    public List<SanPham> layDanhSachSanPham() {
        return banHangDAO.layTatCaSanPham();
    }

    /** Lấy danh sách toàn bộ khách hàng phục vụ tìm kiếm khi bán hàng. */
    public List<KhachHang> layDanhSachKhachHang() {
        return banHangDAO.layTatCaKhachHang();
    }

    /** Trả về hồ sơ Khách vãng lai mặc định (VL00000000) trong bộ nhớ, không truy vấn SQL. */
    public KhachHang layKhachVangLai() {
        return KhachHang.taoKhachVangLai();
    }

    /** Thêm nhanh khách hàng mới tại quầy qua KhachHangDAO. */
    public KhachHang themKhach(String ten, String sdt, String diaChi) {
        KhachHangBUS.kiemTra(ten, sdt, diaChi);
        String sdtChuan = sdt.trim();
        KhachHang daTonTai = khachHangDAO.timTheoSDT(sdtChuan);
        if (daTonTai != null) {
            throw new IllegalArgumentException(
                    "Số điện thoại " + sdtChuan + " đã tồn tại ở hồ sơ " + daTonTai.getMaKH() + ".");
        }
        return khachHangDAO.them(ten.trim(), sdtChuan, diaChi == null ? "" : diaChi.trim());
    }

    /** Giá niêm yết đã gồm 10% VAT nên giá chưa thuế = làm tròn(giaNiemYet / 1.1). */
    public static long tinhGiaChuaThueVAT(double giaNiemYet) {
        if (!Double.isFinite(giaNiemYet) || giaNiemYet < 0) {
            throw new IllegalArgumentException("Giá niêm yết không hợp lệ.");
        }
        return Math.round(giaNiemYet / 1.1);
    }

    /** Tiền thuế VAT (10%) = giá niêm yết làm tròn - giá chưa thuế. */
    public static long tinhTienVAT(double giaNiemYet) {
        long giaLamTron = Math.round(giaNiemYet);
        return giaLamTron - tinhGiaChuaThueVAT(giaNiemYet);
    }

    /** Chuẩn hóa giá trị tiền BigDecimal với 2 chữ số thập phân. */
    public static BigDecimal tien(double giaTri) {
        if (!Double.isFinite(giaTri) || giaTri < 0) {
            throw new IllegalArgumentException("Giá trị tiền không hợp lệ.");
        }
        return BigDecimal.valueOf(giaTri).setScale(2, RoundingMode.HALF_UP);
    }

    /** Kết quả xử lý một lượt quét mã sản phẩm hoặc mã Serial/IMEI tại quầy (tầng BUS). */
    public record KetQuaQuet(boolean thanhCong, boolean canChonSanPham, boolean laSerial,
                             String maSP, String thongDiep, String phanHoiGiaoThuc) {
    }

    /**
     * Đối chiếu chuỗi mã quét (từ ô nhập mã hoặc Webcam laptop) với danh sách sản phẩm theo thứ tự:
     * 1) Khớp chính xác mã sản phẩm (maSP)
     * 2) Khớp chính xác mã model sản phẩm (model)
     * 3) Khớp tem nhà sản xuất đã gắn tạm trong phiên bán hàng (banDoTem)
     */
    public static SanPham timSanPhamTheoMaQuet(List<SanPham> danhSach,
                                               String maQuet,
                                               Map<String, String> banDoTem) {
        if (danhSach == null || maQuet == null || maQuet.isBlank()) {
            return null;
        }
        String maChuan = maQuet.trim();
        for (SanPham sp : danhSach) {
            if (sp.getMaSP() != null && sp.getMaSP().equalsIgnoreCase(maChuan)) {
                return sp;
            }
        }
        for (SanPham sp : danhSach) {
            if (sp.getModel() != null && !sp.getModel().isBlank()
                    && sp.getModel().trim().equalsIgnoreCase(maChuan)) {
                return sp;
            }
        }
        if (banDoTem != null) {
            String maSPLienKet = banDoTem.get(maChuan.toUpperCase(Locale.ROOT));
            if (maSPLienKet != null) {
                for (SanPham sp : danhSach) {
                    if (maSPLienKet.equalsIgnoreCase(sp.getMaSP())) {
                        return sp;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Nhận diện chuỗi quét có dạng mã Serial hoặc IMEI thiết bị điện máy:
     * - IMEI đúng 15 chữ số (phân biệt rõ với mã vạch bán lẻ EAN-13 / EAN-8)
     * - Serial có tiền tố SN-, SN:, IMEI-, IMEI:, S/N
     * - Serial hãng chữ + số dài từ 10 ký tự trở lên (VD: C02M3AIR260201) và không phải mã SPxxxx
     */
    public static boolean laChuoiSerialHoacIMEI(String maQuet) {
        if (maQuet == null) {
            return false;
        }
        String s = maQuet.trim();
        if (s.isEmpty() || s.length() > 100 || s.chars().anyMatch(c -> c < 32 || c == 127)) {
            return false;
        }
        if (s.matches("\\d{15}")) {
            return true;
        }
        String upper = s.toUpperCase(Locale.ROOT);
        if (upper.startsWith("SN-") || upper.startsWith("SN:")
                || upper.startsWith("IMEI-") || upper.startsWith("IMEI:")
                || upper.startsWith("S/N")) {
            return upper.length() >= 5;
        }
        return upper.length() >= 10
                && upper.matches("[A-Z0-9\\-/_]+")
                && upper.matches(".*[A-Z].*")
                && upper.matches(".*[0-9].*")
                && !upper.matches("SP\\d+");
    }

    /**
     * Gán mã Serial/IMEI đã quét vào dòng sản phẩm tương ứng trong giỏ hàng.
     * - Chặn ký tự điều khiển, vượt quá 100 ký tự, hoặc quét trùng Serial/IMEI đã có trên đơn.
     * - Nếu sản phẩm có SL == 1: gán/cập nhật trực tiếp.
     * - Nếu sản phẩm có SL > 1: tự động nối thêm (cách nhau dấu phẩy) cho đủ số lượng máy.
     */
    public static String ganSerialVaoGio(GioHangDTO gioHang, SanPham sp, String serial) {
        if (gioHang == null || sp == null || gioHang.laySoLuong(sp.getMaSP()) <= 0) {
            throw new IllegalArgumentException("Chưa có sản phẩm trong giỏ hàng để gán Serial/IMEI.");
        }
        String s = serial == null ? "" : serial.trim();
        if (s.isEmpty()) {
            throw new IllegalArgumentException("Mã Serial/IMEI không được để trống.");
        }
        if (s.length() > 100 || s.chars().anyMatch(c -> c < 32 || c == 127)) {
            throw new IllegalArgumentException("Serial/IMEI không hợp lệ hoặc vượt quá 100 ký tự.");
        }
        for (Map.Entry<String, String> entry : gioHang.getSerialMap().entrySet()) {
            if (chuaSerial(entry.getValue(), s)) {
                throw new IllegalArgumentException(
                        "Serial/IMEI " + s + " đã được ghi nhận cho sản phẩm " + entry.getKey() + ".");
            }
        }

        int soLuong = gioHang.laySoLuong(sp.getMaSP());
        String hienTai = gioHang.laySerial(sp.getMaSP());
        String giaTriMoi;
        if (hienTai.isEmpty() || soLuong <= 1) {
            giaTriMoi = s;
        } else {
            String ghep = hienTai + ", " + s;
            if (ghep.length() > 100) {
                throw new IllegalArgumentException(
                        "Chuỗi Serial/IMEI của " + sp.getMaSP() + " đã đạt giới hạn 100 ký tự.");
            }
            giaTriMoi = ghep;
        }
        gioHang.datSerial(sp.getMaSP(), giaTriMoi);
        return "Serial/IMEI [" + sp.getMaSP() + " · " + sp.getTenSP() + "]: " + giaTriMoi;
    }

    /**
     * Cập nhật thủ công chuỗi Serial/IMEI của một sản phẩm trong giỏ (cho phép để trống để xóa).
     * Kiểm tra giới hạn 100 ký tự, ký tự điều khiển và chống trùng Serial với sản phẩm khác trong giỏ.
     */
    public static void capNhatSerialThuCong(GioHangDTO gioHang, String maSP, String chuoiSerial) {
        if (gioHang == null || maSP == null || gioHang.laySoLuong(maSP) <= 0) {
            throw new IllegalArgumentException("Sản phẩm không có trong giỏ hàng.");
        }
        String sach = chuoiSerial == null ? "" : chuoiSerial.trim();
        if (sach.isEmpty()) {
            gioHang.datSerial(maSP, "");
            return;
        }
        if (sach.length() > 100 || sach.chars().anyMatch(c -> c < 32 || c == 127)) {
            throw new IllegalArgumentException("Serial / IMEI không hợp lệ hoặc vượt quá 100 ký tự.");
        }
        for (String phan : sach.split(",")) {
            String s = phan.trim();
            if (s.isEmpty()) {
                continue;
            }
            for (Map.Entry<String, String> entry : gioHang.getSerialMap().entrySet()) {
                if (!entry.getKey().equalsIgnoreCase(maSP) && chuaSerial(entry.getValue(), s)) {
                    throw new IllegalArgumentException(
                            "Serial/IMEI " + s + " đã được gán cho sản phẩm " + entry.getKey() + ".");
                }
            }
        }
        gioHang.datSerial(maSP, sach);
    }

    /**
     * Xử lý thống nhất 1 lượt quét từ ô nhập mã hoặc Webcam laptop (đúng kiến trúc 3 tầng).
     * Hỗ trợ 4 chế độ: "auto" (tự nhận diện Mã SP + Serial/IMEI), "product" (chỉ Mã SP),
     * "serial" (ép gán Serial/IMEI), và "bind" (gắn tem ngoài vào Mã SP chỉ định).
     */
    public static KetQuaQuet xuLyMaQuet(List<SanPham> dsSanPham,
                                        GioHangDTO gioHang,
                                        Map<String, String> banDoTem,
                                        String maQuet,
                                        String cheDo,
                                        String maSPChiDinh,
                                        String maSPGanNhat) {
        String maChuan = maQuet == null ? "" : maQuet.trim();
        if (maChuan.isEmpty() || maChuan.length() > 128) {
            throw new IllegalArgumentException("Mã quét không hợp lệ.");
        }
        String mode = (cheDo == null || cheDo.isBlank()) ? "auto" : cheDo.trim().toLowerCase(Locale.ROOT);
        String maChiDinh = maSPChiDinh == null ? "" : maSPChiDinh.trim();

        // 1. Chế độ ép gán Serial/IMEI
        if ("serial".equals(mode)) {
            SanPham spMucTieu = timSanPhamDichChoSerial(dsSanPham, gioHang, maChuan, maChiDinh, maSPGanNhat);
            if (spMucTieu == null) {
                throw new IllegalArgumentException(
                        "Giỏ hàng đang trống — hãy quét Mã sản phẩm trước khi quét Serial/IMEI.");
            }
            String tb = ganSerialVaoGio(gioHang, spMucTieu, maChuan);
            return new KetQuaQuet(true, false, true, spMucTieu.getMaSP(), tb, tb);
        }

        // 2. Chế độ gắn tem ngoài vào 1 mã sản phẩm cụ thể (có kiểm tra xung đột tem như v8)
        if ("bind".equals(mode)) {
            if (maChiDinh.isEmpty()) {
                throw new IllegalArgumentException("Chưa chọn sản phẩm để gắn tem.");
            }
            String khoaTem = maChuan.toUpperCase(Locale.ROOT);
            String daGan = banDoTem != null ? banDoTem.get(khoaTem) : null;
            if (daGan != null && !daGan.equalsIgnoreCase(maChiDinh)) {
                throw new IllegalArgumentException("Tem này đã được gắn với sản phẩm " + daGan + ".");
            }
            SanPham spTrungMaNoiBo = timSanPhamTheoMaQuet(dsSanPham, maChuan, null);
            if (spTrungMaNoiBo != null && !spTrungMaNoiBo.getMaSP().equalsIgnoreCase(maChiDinh)) {
                throw new IllegalArgumentException(
                        "Mã quét trùng với sản phẩm " + spTrungMaNoiBo.getMaSP() + " trong danh mục.");
            }
            SanPham spGan = timTheoMaExact(dsSanPham, maChiDinh);
            if (spGan == null) {
                throw new IllegalArgumentException("Không tìm thấy sản phẩm mã " + maChiDinh + ".");
            }
            if (spGan.getTinhTrang() == TinhTrangSP.NgungBan) {
                throw new IllegalArgumentException(spGan.getTenSP() + " đã ngừng bán.");
            }
            int slMoi = gioHang.laySoLuong(spGan.getMaSP()) + 1;
            kiemTraSoLuongNhap(spGan, String.valueOf(slMoi));
            if (banDoTem != null) {
                banDoTem.put(khoaTem, spGan.getMaSP());
            }
            gioHang.datSoLuong(spGan.getMaSP(), slMoi);
            String tb = spGan.getMaSP() + " · " + spGan.getTenSP() + " · SL trong giỏ: " + slMoi;
            return new KetQuaQuet(true, false, false, spGan.getMaSP(), tb, tb);
        }

        // 3. Chế độ "auto" hoặc "product": đối chiếu Mã SP / Model / Tem đã gắn
        SanPham spNoiBo = timSanPhamTheoMaQuet(dsSanPham, maChuan, null);
        String maGanCu = banDoTem != null ? banDoTem.get(maChuan.toUpperCase(Locale.ROOT)) : null;
        if (spNoiBo != null && maGanCu != null && !spNoiBo.getMaSP().equalsIgnoreCase(maGanCu)) {
            throw new IllegalArgumentException("Mã nội bộ trùng tem của sản phẩm khác (" + maGanCu + ").");
        }
        SanPham sp = spNoiBo != null ? spNoiBo : timSanPhamTheoMaQuet(dsSanPham, maChuan, banDoTem);
        if (sp != null) {
            if (sp.getTinhTrang() == TinhTrangSP.NgungBan) {
                throw new IllegalArgumentException(sp.getTenSP() + " đã ngừng bán.");
            }
            int slMoi = gioHang.laySoLuong(sp.getMaSP()) + 1;
            kiemTraSoLuongNhap(sp, String.valueOf(slMoi));
            gioHang.datSoLuong(sp.getMaSP(), slMoi);
            String tb = sp.getMaSP() + " · " + sp.getTenSP() + " · SL trong giỏ: " + slMoi;
            return new KetQuaQuet(true, false, false, sp.getMaSP(), tb, tb);
        }

        // 4. Ở chế độ "auto": nếu mã không khớp SP nhưng đúng dạng Serial/IMEI và giỏ đã có hàng -> gán luôn Serial!
        if ("auto".equals(mode) && !gioHang.isRong() && laChuoiSerialHoacIMEI(maChuan)) {
            SanPham spDich = timSanPhamDichChoSerial(dsSanPham, gioHang, maChuan, maChiDinh, maSPGanNhat);
            if (spDich != null) {
                String tb = ganSerialVaoGio(gioHang, spDich, maChuan);
                return new KetQuaQuet(true, false, true, spDich.getMaSP(), tb, tb);
            }
        }

        // 5. Tem chưa biết: chỉ liệt kê các sản phẩm CÒN ĐỦ TỒN SẴN BÁN (ưu điểm v8) + các SP đang có trong giỏ
        String phanHoiUnknown = taoPhanHoiChuaBiet(dsSanPham, gioHang, maSPGanNhat);
        return new KetQuaQuet(false, true, false, null,
                "Mã \"" + maChuan + "\" chưa khớp sản phẩm.", phanHoiUnknown);
    }

    private static SanPham timSanPhamDichChoSerial(List<SanPham> dsSanPham,
                                                   GioHangDTO gioHang,
                                                   String serial,
                                                   String maSPChiDinh,
                                                   String maSPGanNhat) {
        if (gioHang == null || gioHang.isRong()) {
            return null;
        }
        if (maSPChiDinh != null && !maSPChiDinh.isBlank() && gioHang.laySoLuong(maSPChiDinh) > 0) {
            return timTheoMaExact(dsSanPham, maSPChiDinh);
        }
        // Thử nhận diện sản phẩm trong giỏ theo mã model rút gọn nằm trong Serial (VD: SN-I53520-2601 -> I5-3520)
        String serialGon = serial.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        SanPham khopModel = null;
        int soKhop = 0;
        for (String maTrongGio : gioHang.getSoLuongMap().keySet()) {
            SanPham sp = timTheoMaExact(dsSanPham, maTrongGio);
            if (sp != null && sp.getModel() != null) {
                String modelGon = sp.getModel().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
                if (modelGon.length() >= 4 && serialGon.contains(modelGon)) {
                    khopModel = sp;
                    soKhop++;
                }
            }
        }
        if (soKhop == 1 && khopModel != null) {
            return khopModel;
        }
        if (maSPGanNhat != null && !maSPGanNhat.isBlank() && gioHang.laySoLuong(maSPGanNhat) > 0) {
            return timTheoMaExact(dsSanPham, maSPGanNhat);
        }
        String cuoiCung = null;
        for (String ma : gioHang.getSoLuongMap().keySet()) {
            cuoiCung = ma;
        }
        return cuoiCung == null ? null : timTheoMaExact(dsSanPham, cuoiCung);
    }

    private static String taoPhanHoiChuaBiet(List<SanPham> dsSanPham, GioHangDTO gioHang, String maSPGanNhat) {
        StringBuilder ds = new StringBuilder("UNKNOWN\n");
        if (gioHang != null && !gioHang.isRong()) {
            String maActive = (maSPGanNhat != null && gioHang.laySoLuong(maSPGanNhat) > 0) ? maSPGanNhat : null;
            if (maActive == null) {
                for (String ma : gioHang.getSoLuongMap().keySet()) {
                    maActive = ma;
                }
            }
            for (String ma : gioHang.getSoLuongMap().keySet()) {
                SanPham sp = timTheoMaExact(dsSanPham, ma);
                if (sp != null) {
                    ds.append("CART\t")
                            .append(maHoaUrl(sp.getMaSP())).append('\t')
                            .append(maHoaUrl(sp.getTenSP())).append('\t')
                            .append(sp.getMaSP().equalsIgnoreCase(maActive) ? "1" : "0")
                            .append('\n');
                }
            }
        }
        int soSP = 0;
        if (dsSanPham != null) {
            for (SanPham sp : dsSanPham) {
                int slCan = (gioHang == null ? 0 : gioHang.laySoLuong(sp.getMaSP())) + 1;
                if (sp.kiemTraCoTheBan(slCan)) {
                    ds.append(maHoaUrl(sp.getMaSP())).append('\t')
                            .append(maHoaUrl(sp.getTenSP())).append('\t')
                            .append(maHoaUrl(sp.getModel() == null ? "" : sp.getModel()))
                            .append('\n');
                    soSP++;
                }
            }
        }
        if (soSP == 0 && (gioHang == null || gioHang.isRong())) {
            return "Chưa thêm vào giỏ. Không còn sản phẩm đủ tồn khả dụng.";
        }
        return ds.toString();
    }

    private static SanPham timTheoMaExact(List<SanPham> danhSach, String maSP) {
        if (danhSach == null || maSP == null) {
            return null;
        }
        for (SanPham sp : danhSach) {
            if (maSP.equalsIgnoreCase(sp.getMaSP())) {
                return sp;
            }
        }
        return null;
    }

    private static boolean chuaSerial(String danhSachSerial, String serialCanTim) {
        if (danhSachSerial == null || danhSachSerial.isBlank()) {
            return false;
        }
        for (String phan : danhSachSerial.split(",")) {
            if (phan.trim().equalsIgnoreCase(serialCanTim)) {
                return true;
            }
        }
        return false;
    }

    private static String maHoaUrl(String chuoi) {
        return URLEncoder.encode(chuoi == null ? "" : chuoi, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * Kiểm tra số lượng nhập trực tiếp trên bảng giỏ hàng:
     * phải là số nguyên từ 1 đến số lượng có thể bán của sản phẩm.
     */
    public static int kiemTraSoLuongNhap(SanPham sp, String chuoiSoLuong) {
        if (sp == null) {
            throw new IllegalArgumentException("Không tìm thấy sản phẩm trong danh mục.");
        }
        if (chuoiSoLuong == null || chuoiSoLuong.trim().isEmpty()) {
            throw new IllegalArgumentException("Số lượng không được để trống.");
        }
        int soLuong;
        try {
            soLuong = Integer.parseInt(chuoiSoLuong.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Số lượng phải là số nguyên dương.");
        }
        if (soLuong < 1) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn hoặc bằng 1.");
        }
        if (!sp.kiemTraDuSoLuongBan(soLuong)) {
            throw new IllegalArgumentException(
                    "Số lượng vượt quá tồn sẵn bán (" + sp.getSoLuongCoTheBan() + ").");
        }
        return soLuong;
    }

    /**
     * Kiểm tra số tiền nhập ở màn hình Thanh toán (Tiền mặt >= phải trả; Chuyển khoản == phải trả).
     */
    public static BigDecimal kiemTraTienThanhToan(PhuongThucThanhToan phuongThuc,
                                                  String chuoiTien, BigDecimal tongPhaiTra) {
        if (chuoiTien == null || chuoiTien.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập số tiền thanh toán.");
        }
        BigDecimal soTien;
        try {
            String sach = chuoiTien.trim().replace(",", "").replace(" ", "");
            soTien = new BigDecimal(sach).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Số tiền phải là số hợp lệ.");
        }
        if (soTien.signum() < 0) {
            throw new IllegalArgumentException("Số tiền không được âm.");
        }
        if (phuongThuc == PhuongThucThanhToan.TIEN_MAT && soTien.compareTo(tongPhaiTra) < 0) {
            BigDecimal thieu = tongPhaiTra.subtract(soTien);
            throw new IllegalArgumentException("Khách đưa còn thiếu "
                    + String.format(Locale.forLanguageTag("vi-VN"), "%,.0f đ.", thieu));
        }
        if (phuongThuc == PhuongThucThanhToan.CHUYEN_KHOAN && soTien.compareTo(tongPhaiTra) != 0) {
            throw new IllegalArgumentException(
                    "Số tiền chuyển khoản phải đúng bằng tổng phải trả ("
                    + String.format(Locale.forLanguageTag("vi-VN"), "%,.0f đ", tongPhaiTra) + ").");
        }
        return soTien;
    }

    /** Tính số tiền giảm của 1 khuyến mãi cho 1 đơn vị sản phẩm tại thời điểm bán. */
    public static BigDecimal tinhGiamMotSanPham(KhuyenMai km, BigDecimal giaNiemYet, LocalDateTime thoiDiem) {
        if (km == null || giaNiemYet == null) {
            return tien(0);
        }
        double tienGiam = km.tinhTienGiamTaiThoiDiem(giaNiemYet.doubleValue(), thoiDiem);
        return tien(tienGiam).min(giaNiemYet);
    }

    /**
     * Tính báo giá đơn hàng: mỗi sản phẩm chọn 1 khuyến mãi tốt nhất (KM-05),
     * khách vãng lai không dùng và không tích điểm (TD-01), 1 điểm = 1.000đ,
     * tích 1 điểm cho mỗi 100.000đ thực thanh toán (TD-02..TD-05).
     */
    public static BaoGiaDTO tinhGia(List<SanPham> sanPhams, Map<String, Integer> gioHang,
                                    KhachHang kh, String maKMNhap, boolean dungDiem,
                                    LocalDateTime thoiDiem) {
        if (gioHang == null || gioHang.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng đang trống.");
        }
        String code = (maKMNhap == null) ? "" : maKMNhap.trim().toUpperCase(Locale.ROOT);
        boolean laKhachVangLai = (kh == null) || kh.laKhachVangLai();
        if (dungDiem && laKhachVangLai) {
            throw new IllegalArgumentException("Khách vãng lai không được sử dụng điểm tích lũy.");
        }

        Map<String, SanPham> spMap = lapBanDoSanPham(sanPhams);
        BigDecimal tongTienHangTruocGiam = kiemTraGioHangVaTinhTongGoc(spMap, gioHang);

        TrangThaiMaKM trangThaiMa = new TrangThaiMaKM(code.isEmpty());
        List<BaoGiaDTO.DongBaoGia> danhSachDong = new ArrayList<>();
        BigDecimal tongTienHang = tien(0);
        BigDecimal tongGiamKM = tien(0);

        for (String maSP : new TreeSet<>(gioHang.keySet())) {
            SanPham sp = spMap.get(maSP);
            int soLuong = gioHang.get(maSP);
            BigDecimal gia = tien(sp.getGiaNiemYet());
            KetQuaKM kmTotNhat = timKhuyenMaiTotNhat(sp, gia, code, laKhachVangLai,
                    tongTienHangTruocGiam, thoiDiem, trangThaiMa);

            BigDecimal giamDong = kmTotNhat.giamMoiSP.multiply(BigDecimal.valueOf(soLuong));
            BaoGiaDTO.DongBaoGia dong = new BaoGiaDTO.DongBaoGia(maSP, sp.getTenSP(), soLuong, gia,
                    giamDong, tien(0), kmTotNhat.maKM);
            danhSachDong.add(dong);
            tongTienHang = tongTienHang.add(dong.getTongTienHang());
            tongGiamKM = tongGiamKM.add(giamDong);
        }

        if (!trangThaiMa.hopLe) {
            throw new IllegalArgumentException(trangThaiMa.lyDoTuChoi != null
                    ? trangThaiMa.lyDoTuChoi
                    : "Mã khuyến mãi không tồn tại hoặc không áp dụng cho sản phẩm trong giỏ.");
        }

        BigDecimal tienSauKM = tongTienHang.subtract(tongGiamKM);
        int diemSuDung = dungDiem
                ? Math.min(kh.getDiemTichLuy(), tienSauKM.divideToIntegralValue(BigDecimal.valueOf(1000)).intValue())
                : 0;
        List<BaoGiaDTO.DongBaoGia> danhSachDaPhanBo = phanBoGiamDiemTheoDong(danhSachDong, tienSauKM, diemSuDung);

        BigDecimal tienCanTra = tienSauKM.subtract(BigDecimal.valueOf(diemSuDung).multiply(BigDecimal.valueOf(1000)));
        int diemDuocCong = (kh == null) ? 0 : kh.tinhDiemCongThem(tienCanTra.doubleValue());

        return new BaoGiaDTO(
                kh == null ? "" : kh.getMaKH(),
                laKhachVangLai ? 0 : kh.getDiemTichLuy(),
                code, dungDiem, danhSachDaPhanBo,
                tongTienHang, tongGiamKM, diemSuDung, diemDuocCong, tienCanTra);
    }

    private static Map<String, SanPham> lapBanDoSanPham(List<SanPham> sanPhams) {
        Map<String, SanPham> spMap = new HashMap<>();
        if (sanPhams != null) {
            for (SanPham sp : sanPhams) {
                spMap.put(sp.getMaSP(), sp);
            }
        }
        return spMap;
    }

    private static BigDecimal kiemTraGioHangVaTinhTongGoc(Map<String, SanPham> spMap,
                                                          Map<String, Integer> gioHang) {
        BigDecimal tong = tien(0);
        for (String maSP : new TreeSet<>(gioHang.keySet())) {
            SanPham sp = spMap.get(maSP);
            Integer soLuong = gioHang.get(maSP);
            if (sp == null || soLuong == null || soLuong <= 0) {
                throw new IllegalArgumentException("Sản phẩm hoặc số lượng không hợp lệ.");
            }
            if (!sp.kiemTraDuSoLuongBan(soLuong)) {
                throw new IllegalArgumentException("Sản phẩm " + maSP + " ngừng bán hoặc không đủ tồn kho.");
            }
            tong = tong.add(tien(sp.getGiaNiemYet()).multiply(BigDecimal.valueOf(soLuong)));
        }
        return tong;
    }

    private static KetQuaKM timKhuyenMaiTotNhat(SanPham sp, BigDecimal gia, String code,
                                                boolean laKhachVangLai, BigDecimal tongDonGoc,
                                                LocalDateTime thoiDiem, TrangThaiMaKM trangThaiMa) {
        BigDecimal giamCaoNhat = tien(0);
        String maKMTotNhat = null;
        for (KhuyenMai km : sp.getKhuyenMais()) {
            boolean khopMa = !code.isEmpty() && km.khopMaNhap(code);
            if (km.isCanNhapMa() && !khopMa) {
                continue;
            }
            String lyDo = kiemTraDieuKienKhuyenMai(km, code, laKhachVangLai, tongDonGoc, thoiDiem);
            if (lyDo != null) {
                if (khopMa && trangThaiMa.lyDoTuChoi == null) {
                    trangThaiMa.lyDoTuChoi = lyDo;
                }
                continue;
            }
            if (khopMa) {
                trangThaiMa.hopLe = true;
            }
            BigDecimal giam = tinhGiamMotSanPham(km, gia, thoiDiem);
            if (giam.signum() > 0) {
                int soSanh = giam.compareTo(giamCaoNhat);
                if (soSanh > 0 || (soSanh == 0 && (maKMTotNhat == null || km.getMaKM().compareTo(maKMTotNhat) < 0))) {
                    giamCaoNhat = giam;
                    maKMTotNhat = km.getMaKM();
                }
            }
        }
        return new KetQuaKM(giamCaoNhat, maKMTotNhat);
    }

    private static String kiemTraDieuKienKhuyenMai(KhuyenMai km, String code, boolean laKhachVangLai,
                                                   BigDecimal tongDonGoc, LocalDateTime thoiDiem) {
        if (!km.dieuKienKM(thoiDiem)) {
            return "Mã khuyến mãi " + code + " đã hết hạn hoặc chưa đến thời gian áp dụng.";
        }
        if (km.isChiKhachThanhVien() && laKhachVangLai) {
            return "Mã khuyến mãi " + code
                    + " chỉ áp dụng cho khách hàng thành viên (vui lòng tìm khách bằng SĐT).";
        }
        if (km.getGiaTriDonToiThieu() > 0 && tongDonGoc.doubleValue() < km.getGiaTriDonToiThieu()) {
            return "Mã khuyến mãi " + code + " yêu cầu đơn hàng tối thiểu "
                    + String.format(Locale.forLanguageTag("vi-VN"), "%,.0f đ.", km.getGiaTriDonToiThieu());
        }
        return null;
    }

    private static List<BaoGiaDTO.DongBaoGia> phanBoGiamDiemTheoDong(List<BaoGiaDTO.DongBaoGia> danhSachDong,
                                                              BigDecimal tienSauKM, int diemSuDung) {
        BigDecimal tienGiamConLai = BigDecimal.valueOf(diemSuDung).multiply(BigDecimal.valueOf(1000)).setScale(2);
        BigDecimal tongTrongSoConLai = tienSauKM;
        List<BaoGiaDTO.DongBaoGia> ketQua = new ArrayList<>();
        for (BaoGiaDTO.DongBaoGia d : danhSachDong) {
            BigDecimal trongSo = d.getTienThucTra();
            BigDecimal giamDiemDong = (tongTrongSoConLai.signum() == 0)
                    ? tien(0)
                    : tienGiamConLai.multiply(trongSo).divide(tongTrongSoConLai, 2, RoundingMode.DOWN);
            ketQua.add(new BaoGiaDTO.DongBaoGia(
                    d.getMaSP(), d.getTenSP(), d.getSoLuong(), d.getDonGia(),
                    d.getGiamKhuyenMai(), giamDiemDong, d.getMaKM()));
            tienGiamConLai = tienGiamConLai.subtract(giamDiemDong);
            tongTrongSoConLai = tongTrongSoConLai.subtract(trongSo);
        }
        return ketQua;
    }

    private static final class TrangThaiMaKM {
        boolean hopLe;
        String lyDoTuChoi;

        TrangThaiMaKM(boolean hopLe) {
            this.hopLe = hopLe;
        }
    }

    private record KetQuaKM(BigDecimal giamMoiSP, String maKM) {
    }

    /** Tính báo giá từ dữ liệu mới nhất trong CSDL. */
    public BaoGiaDTO baoGia(Map<String, Integer> gioHang, String maKH, String maKM, boolean dungDiem) {
        if (gioHang == null || gioHang.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng đang trống.");
        }
        KhachHang kh = layKhachDeTinhTien(maKH);
        List<SanPham> dsSP = banHangDAO.laySanPhamTheoDanhSachMa(gioHang.keySet());
        return tinhGia(dsSP, gioHang, kh, maKM, dungDiem, LocalDateTime.now());
    }

    /** Xác nhận thanh toán, kiểm tra đối chiếu báo giá/tiền nhận và lưu giao dịch qua DAO. */
    public String thanhToan(String maHD, String maNV, Map<String, Integer> gioHang,
                            BaoGiaDTO baoGiaXacNhan, PhuongThucThanhToan phuongThuc,
                            BigDecimal tienNhan, boolean daNhanChuyenKhoan,
                            Map<String, String> serials) {
        kiemTraThamSoThanhToan(maHD, maNV, gioHang, baoGiaXacNhan, phuongThuc, tienNhan, daNhanChuyenKhoan);

        NhanVien nv = banHangDAO.timNhanVienTheoMa(maNV);
        if (nv == null || nv.getTaiKhoan() == null || !nv.getTaiKhoan().dangHoatDongHopLe()) {
            throw new IllegalArgumentException("Nhân viên không tồn tại hoặc tài khoản đang bị khóa.");
        }

        HoaDon hoaDonDaLuu = banHangDAO.timHoaDonTheoMa(maHD);
        if (hoaDonDaLuu != null) {
            kiemTraHoaDonTrungLap(hoaDonDaLuu, maNV, baoGiaXacNhan, phuongThuc);
            return maHD;
        }

        KhachHang kh = layKhachDeTinhTien(baoGiaXacNhan.getMaKH());
        List<SanPham> dsSP = banHangDAO.laySanPhamTheoDanhSachMa(gioHang.keySet());
        LocalDateTime thoiDiem = LocalDateTime.now();
        BaoGiaDTO baoGiaThucTe = tinhGia(dsSP, gioHang, kh,
                baoGiaXacNhan.getMaKM(), baoGiaXacNhan.isDungDiem(), thoiDiem);
        if (!baoGiaThucTe.equals(baoGiaXacNhan)) {
            throw new IllegalArgumentException(
                    "Giá, khuyến mãi, điểm hoặc giỏ hàng vừa thay đổi. Hãy mở lại thanh toán để xác nhận giá mới.");
        }

        kiemTraTienNhanKhongLech(phuongThuc, tienNhan, baoGiaThucTe.getTienCanThanhToan());
        Math.addExact(kh.getDiemTichLuy() - baoGiaThucTe.getDiemSuDung(), baoGiaThucTe.getDiemDuocCong());

        HoaDon hd = taoHoaDonDeLuu(maHD, thoiDiem, phuongThuc, kh, nv,
                dsSP, baoGiaThucTe, tienNhan, serials);
        banHangDAO.luuGiaoDichThanhToan(hd, baoGiaThucTe.getDiemSuDung(), baoGiaThucTe.getDiemDuocCong());
        return hd.getMaHD();
    }

    private void kiemTraThamSoThanhToan(String maHD, String maNV, Map<String, Integer> gioHang,
                                        BaoGiaDTO baoGiaXacNhan, PhuongThucThanhToan phuongThuc,
                                        BigDecimal tienNhan, boolean daNhanChuyenKhoan) {
        if (gioHang == null || gioHang.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng đang trống.");
        }
        if (baoGiaXacNhan == null || phuongThuc == null || maNV == null || maNV.isBlank()) {
            throw new IllegalArgumentException("Thiếu phiên đăng nhập hoặc báo giá.");
        }
        if (maHD == null || !maHD.matches("^HD[0-9]{8}$")) {
            throw new IllegalArgumentException("Mã hóa đơn phải có dạng HD00000001.");
        }
        if (phuongThuc == PhuongThucThanhToan.CHUYEN_KHOAN && !daNhanChuyenKhoan) {
            throw new IllegalArgumentException("Chưa xác nhận tiền chuyển khoản đã vào tài khoản cửa hàng.");
        }
        if (tienNhan == null || tienNhan.signum() < 0 || tienNhan.scale() > 2) {
            throw new IllegalArgumentException("Số tiền nhận không hợp lệ.");
        }
    }

    private void kiemTraTienNhanKhongLech(PhuongThucThanhToan phuongThuc, BigDecimal tienNhan,
                                          BigDecimal tongPhaiTra) {
        if (phuongThuc == PhuongThucThanhToan.TIEN_MAT && tienNhan.compareTo(tongPhaiTra) < 0) {
            throw new IllegalArgumentException("Số tiền khách đưa chưa đủ.");
        }
        if (phuongThuc == PhuongThucThanhToan.CHUYEN_KHOAN && tienNhan.compareTo(tongPhaiTra) != 0) {
            throw new IllegalArgumentException(
                    "Số tiền chuyển khoản phải đúng bằng tổng tiền cần thanh toán.");
        }
    }

    private HoaDon taoHoaDonDeLuu(String maHD, LocalDateTime thoiDiem, PhuongThucThanhToan phuongThuc,
                                  KhachHang kh, NhanVien nv, List<SanPham> dsSP,
                                  BaoGiaDTO baoGiaThucTe, BigDecimal tienNhan,
                                  Map<String, String> serials) {
        DonHang dh = new DonHang();
        dh.setMaDH(banHangDAO.phatSinhMa("DH"));
        dh.setNgayDat(thoiDiem);
        dh.setTrangThaiDH(TrangThaiDonHang.HOAN_THANH);
        dh.setKhachHang(kh);
        dh.setNhanVien(nv);
        dh.setGhiChu("Bán tại quầy");

        HoaDon hd = new HoaDon(maHD, thoiDiem, phuongThuc, kh, nv, dh);
        hd.setDiemSuDung(baoGiaThucTe.getDiemSuDung());
        if (phuongThuc == PhuongThucThanhToan.TIEN_MAT) {
            hd.setTienKhachDua(tienNhan);
            hd.setTienThoi(tienNhan.subtract(baoGiaThucTe.getTienCanThanhToan()));
            hd.setSoTienChuyenKhoan(null);
        } else {
            hd.setTienKhachDua(null);
            hd.setTienThoi(null);
            hd.setSoTienChuyenKhoan(tienNhan);
        }

        Map<String, SanPham> spMap = lapBanDoSanPham(dsSP);
        for (BaoGiaDTO.DongBaoGia dong : baoGiaThucTe.getDanhSachDong()) {
            SanPham sp = spMap.get(dong.getMaSP());
            KhuyenMai kmApDung = timKhuyenMaiTrongSanPham(sp, dong.getMaKM());
            String serial = serials == null ? "" : serials.getOrDefault(dong.getMaSP(), "").trim();
            if (serial.length() > 100) {
                throw new IllegalArgumentException("Serial/IMEI tối đa 100 ký tự.");
            }
            new ChiTietDonHang(dong.getSoLuong(), dong.getDonGia().doubleValue(), serial, sp, dh);
            new ChiTietHoaDon(dong.getSoLuong(), dong.getDonGia().doubleValue(), serial,
                    dong.getGiamKhuyenMai().add(dong.getGiamDiem()).doubleValue(), sp, hd, kmApDung);
        }
        return hd;
    }

    private KhachHang layKhachDeTinhTien(String maKH) {
        if (maKH == null || maKH.isBlank() || KhachHang.MA_KHACH_VANG_LAI.equals(maKH.trim())) {
            return KhachHang.taoKhachVangLai();
        }
        KhachHang kh = banHangDAO.timKhachHangTheoMa(maKH.trim());
        if (kh == null) {
            throw new IllegalArgumentException("Cần chọn hoặc thêm hồ sơ khách hàng trước khi thanh toán.");
        }
        return kh;
    }

    private KhuyenMai timKhuyenMaiTrongSanPham(SanPham sp, String maKM) {
        if (sp == null || maKM == null) {
            return null;
        }
        for (KhuyenMai km : sp.getKhuyenMais()) {
            if (km.getMaKM().equals(maKM)) {
                return km;
            }
        }
        return null;
    }

    private void kiemTraHoaDonTrungLap(HoaDon hoaDonDaLuu, String maNV,
                                       BaoGiaDTO baoGia, PhuongThucThanhToan pt) {
        if (!maNV.equals(hoaDonDaLuu.getNhanVien().getMaNV())) {
            throw new IllegalArgumentException("Mã hóa đơn thuộc nhân viên khác.");
        }
        String thongBao = "Mã " + hoaDonDaLuu.getMaHD()
                + " đã thanh toán. Hãy xem Lịch sử bán hàng hoặc tạo Đơn mới.";
        if (!baoGia.getMaKH().equals(hoaDonDaLuu.getKhachHang().getMaKH())
                || pt != hoaDonDaLuu.getPhuongThucThanhToan()) {
            throw new IllegalStateException(thongBao);
        }

        Map<String, BaoGiaDTO.DongBaoGia> mapDong = new HashMap<>();
        for (BaoGiaDTO.DongBaoGia d : baoGia.getDanhSachDong()) {
            mapDong.put(d.getMaSP(), d);
        }

        for (ChiTietHoaDon ct : hoaDonDaLuu.getDanhSachChiTietHoaDon()) {
            BaoGiaDTO.DongBaoGia d = mapDong.remove(ct.getSanPham().getMaSP());
            if (d == null
                    || d.getSoLuong() != ct.getSoLuong()
                    || d.getDonGia().compareTo(BigDecimal.valueOf(ct.getDonGia()).setScale(2, RoundingMode.HALF_UP)) != 0
                    || d.getGiamKhuyenMai().add(d.getGiamDiem())
                            .compareTo(BigDecimal.valueOf(ct.getSoTienGiam()).setScale(2, RoundingMode.HALF_UP)) != 0) {
                throw new IllegalStateException(thongBao);
            }
        }
        if (!mapDong.isEmpty()) {
            throw new IllegalStateException(thongBao);
        }
    }
}
