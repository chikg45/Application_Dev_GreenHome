package bus;

import dao.BanHangDAO;
import dao.KhachHangDAO;
import util.SerialUtils;
import java.util.function.Consumer;
import dto.BaoGiaDTO;
import dto.GioHangDTO;
import dto.KetQuaQuetDTO;
import entity.ChiTietDonHang;
import entity.ChiTietHoaDon;
import entity.DonHang;
import entity.HoaDon;
import entity.KhachHang;
import entity.KhuyenMai;
import entity.NhanVien;
import entity.SanPham;
import enums.LoaiMaQuet;
import enums.PhuongThucThanhToan;
import enums.TinhTrangSP;
import enums.TrangThaiDonHang;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Lớp nghiệp vụ Bán hàng, Quét mã SP & Serial/IMEI, Tính khuyến mãi (KM-05),
 * Tính điểm tích lũy (TD-01..TD-05), Tách thuế VAT 10% và Thanh toán (UC001).
 */
public class BanHangBUS {
    public static final String VIETQR_BANK_ID = "963388";
    public static final String VIETQR_TEN_NGAN_HANG = "Timo (BVBank)";
    public static final String VIETQR_SO_TAI_KHOAN = "9021737673043";
    public static final String VIETQR_CHU_TAI_KHOAN = "GreenHome";
    public static final String VIETQR_TEMPLATE = "compact2";
    public static final String VIETQR_API_GENERATE = "https://api.vietqr.io/v2/generate";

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

    /** Tạo nội dung chuyển khoản tự động, không dấu, ngắn gọn, có nghĩa theo mã hóa đơn. */
    public static String taoMoTaChuyenKhoan(String maHD) {
        String ma = (maHD == null || maHD.isBlank()) ? "DONHANG" : maHD.trim().toUpperCase(Locale.ROOT);
        return "GH TT " + ma;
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

    /**
     * Gọi thẳng API chính thức api.vietqr.io/v2/generate để lấy ảnh PNG thật (compact2) —
     * không cần tự vẽ SVG, đảm bảo mọi app ngân hàng quét chính xác 100%.
     */
    public static byte[] taiAnhPngVietQR(String maHD, BigDecimal soTien) throws Exception {
        long tienVnd = (soTien == null || soTien.signum() < 0)
                ? 0L : soTien.setScale(0, RoundingMode.HALF_UP).longValue();
        String addInfo = taoMoTaChuyenKhoan(maHD).replace("\\", "\\\\").replace("\"", "\\\"");
        String json = "{\"accountNo\":\"" + VIETQR_SO_TAI_KHOAN + "\","
                + "\"accountName\":\"" + VIETQR_CHU_TAI_KHOAN + "\","
                + "\"acqId\":" + VIETQR_BANK_ID + ","
                + "\"amount\":" + tienVnd + ","
                + "\"addInfo\":\"" + addInfo + "\","
                + "\"format\":\"text\","
                + "\"template\":\"" + VIETQR_TEMPLATE + "\"}";

        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest req = HttpRequest.newBuilder(URI.create(VIETQR_API_GENERATE))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (res.statusCode() != 200) {
            throw new IllegalStateException("API VietQR phản hồi mã HTTP " + res.statusCode());
        }
        String body = res.body();
        String moc = "data:image/png;base64,";
        int batDau = body.indexOf(moc);
        if (batDau < 0) {
            throw new IllegalStateException("API VietQR không trả về ảnh PNG hợp lệ.");
        }
        int viTriBase64 = batDau + moc.length();
        int ketThuc = body.indexOf('"', viTriBase64);
        if (ketThuc < 0) {
            throw new IllegalStateException("Dữ liệu ảnh VietQR bị thiếu.");
        }
        return Base64.getDecoder().decode(body.substring(viTriBase64, ketThuc));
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

    /** Tính tiền thối khi thanh toán tiền mặt (dương = thối lại, âm = còn thiếu). */
    public static BigDecimal tinhTienThoi(BigDecimal tienKhachDua, BigDecimal tongPhaiTra) {
        if (tienKhachDua == null || tongPhaiTra == null) {
            return BigDecimal.ZERO;
        }
        return tienKhachDua.subtract(tongPhaiTra);
    }

    /** Chuẩn hóa giá trị tiền BigDecimal với 2 chữ số thập phân. */
    public static BigDecimal tien(double giaTri) {
        if (!Double.isFinite(giaTri) || giaTri < 0) {
            throw new IllegalArgumentException("Giá trị tiền không hợp lệ.");
        }
        return BigDecimal.valueOf(giaTri).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Đối chiếu chuỗi mã quét (từ Camera trực tiếp hoặc máy quét mã vạch USB)
     * với danh sách sản phẩm theo thứ tự: khớp chính xác Mã SP -> khớp chính xác Model.
     */
    public static SanPham timSanPhamTheoMaQuet(List<SanPham> danhSach, String maQuet) {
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
        return null;
    }

    /**
     * Tự động nhận diện loại mã vừa quét:
     * 1. Khớp Mã SP hoặc Model trong danh mục -> MA_SAN_PHAM
     * 2. Đúng định dạng IMEI/Serial thiết bị điện máy -> SERIAL_IMEI
     * 3. Còn lại -> KHONG_HOP_LE
     */
    public static LoaiMaQuet phanLoaiMaQuet(List<SanPham> dsSanPham, String maQuet) {
        if (maQuet == null || maQuet.isBlank()) {
            return LoaiMaQuet.KHONG_HOP_LE;
        }
        String maChuan = maQuet.trim();
        // Tem định danh (kể cả tem sai định dạng) phải đi vào nhánh Serial, không thêm SP.
        if (maChuan.contains("|")) {
            return LoaiMaQuet.SERIAL_IMEI;
        }
        if (timSanPhamTheoMaQuet(dsSanPham, maChuan) != null) {
            return LoaiMaQuet.MA_SAN_PHAM;
        }
        if (laChuoiSerialHoacIMEI(maChuan)) {
            return LoaiMaQuet.SERIAL_IMEI;
        }
        return LoaiMaQuet.KHONG_HOP_LE;
    }

    /**
     * Nhận diện chuỗi quét có dạng mã Serial hoặc IMEI thiết bị điện máy:
     * - IMEI đúng 15 chữ số
     * - Serial có tiền tố SN-, SN:, IMEI-, IMEI:, S/N
     * - Serial hãng gồm chữ + số dài từ 8 ký tự trở lên (VD: C02M3AIR260201) và không phải mã SPxxxx
     */
    public static boolean laChuoiSerialHoacIMEI(String maQuet) {
        if (maQuet == null) {
            return false;
        }
        String s = maQuet.trim();
        if (s.isEmpty() || s.length() > 100 || chuaKyTuDieuKhien(s)) {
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
        return upper.length() >= 8
                && upper.matches("[A-Z0-9\\-/_]+")
                && upper.matches(".*[A-Z].*")
                && upper.matches(".*[0-9].*")
                && !upper.matches("SP\\d+");
    }

    /** Tách chuỗi Serial/IMEI (ngăn cách bằng dấu phẩy) thành danh sách từng mã sạch. */
    public static List<String> tachDanhSachSerial(String chuoiSerial) {
        List<String> ds = new ArrayList<>();
        if (chuoiSerial == null || chuoiSerial.isBlank()) {
            return ds;
        }
        for (String phan : chuoiSerial.split(",")) {
            String s = phan.trim();
            if (!s.isEmpty()) {
                ds.add(s);
            }
        }
        return ds;
    }

    /** Đếm số mã Serial/IMEI hiện có trong chuỗi ngăn cách bằng dấu phẩy. */
    public static int demSoSerial(String chuoiSerial) {
        return tachDanhSachSerial(chuoiSerial).size();
    }

    /**
     * Kiểm tra đủ Serial/IMEI cho từng máy trước khi chuyển bước hoặc thanh toán.
     * Ngoài số lượng, kiểm tra luôn Serial rỗng, sai định dạng, quá dài và trùng
     * trên toàn bộ giỏ hàng để không thể bỏ qua quy tắc bằng cách gọi trực tiếp BUS.
     * Trả về null khi dữ liệu Serial hợp lệ hoàn toàn.
     */
    public static String taoThongBaoSerialConThieu(Map<String, Integer> gioHang,
                                                   Map<String, String> serials) {
        if (gioHang == null || gioHang.isEmpty()) {
            return "Giỏ hàng đang trống.";
        }

        List<String> dsCanQuet = new ArrayList<>();
        Set<String> serialDaGap = new HashSet<>();

        for (Map.Entry<String, Integer> dong : gioHang.entrySet()) {
            String maSP = dong.getKey();
            int soLuong = dong.getValue() == null ? 0 : dong.getValue();
            if (maSP == null || maSP.isBlank()) {
                dsCanQuet.add("• Có dòng sản phẩm không có mã hợp lệ.");
                continue;
            }
            if (soLuong <= 0) {
                dsCanQuet.add("• " + maSP + ": số lượng trong giỏ hàng không hợp lệ.");
                continue;
            }

            List<String> loiDong = new ArrayList<>();
            List<String> dsSerial = new ArrayList<>();
            String chuoiSerial = serials == null ? null : serials.get(maSP);
            if (chuoiSerial != null && !chuoiSerial.isBlank()) {
                for (String phan : chuoiSerial.split(",", -1)) {
                    String serial = phan == null ? "" : phan.trim();
                    if (serial.isEmpty()) {
                        loiDong.add("có Serial/IMEI trống");
                    } else {
                        dsSerial.add(serial);
                    }
                }
            }

            if (dsSerial.size() < soLuong) {
                loiDong.add("đã quét " + dsSerial.size() + "/" + soLuong
                        + " Serial/IMEI, còn thiếu " + (soLuong - dsSerial.size()));
            } else if (dsSerial.size() > soLuong) {
                loiDong.add("có " + dsSerial.size()
                        + " Serial/IMEI nhưng số lượng mua chỉ là " + soLuong);
            }

            for (String serial : dsSerial) {
                if (serial.length() > 100 || serial.contains(";") || serial.contains("|")
                        || chuaKyTuDieuKhien(serial)) {
                    loiDong.add("Serial/IMEI [" + serial + "] không hợp lệ (tối đa 100 ký tự)");
                    continue;
                }

                String serialChuanHoa = serial.toUpperCase(Locale.ROOT);
                if (!serialDaGap.add(serialChuanHoa)) {
                    loiDong.add("Serial/IMEI [" + serial + "] bị trùng trong giỏ hàng");
                }
            }

            if (!loiDong.isEmpty()) {
                dsCanQuet.add("• " + maSP + ": " + String.join("; ", loiDong) + ".");
            }
        }

        if (dsCanQuet.isEmpty()) {
            return null;
        }
        return "Kiểm tra Serial/IMEI:\n" + String.join("\n", dsCanQuet);
    }

    /** Chặn chuyển bước hoặc thanh toán nếu Serial thiếu, sai định dạng hoặc bị trùng. */
    public static void kiemTraDuSerial(Map<String, Integer> gioHang, Map<String, String> serials) {
        String thongBao = taoThongBaoSerialConThieu(gioHang, serials);
        if (thongBao != null) {
            throw new IllegalArgumentException(thongBao);
        }
    }

    /** Xóa một mã Serial/IMEI cụ thể khỏi danh sách Serial của một sản phẩm trong giỏ. */
    public static void xoaMotSerial(GioHangDTO gioHang, String maSP, String serialCanXoa) {
        if (gioHang == null || maSP == null || serialCanXoa == null) {
            return;
        }
        List<String> slots = gioHang.layDanhSachSerialTungMay(maSP);
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).equalsIgnoreCase(serialCanXoa.trim())) {
                gioHang.datSerialTaiViTri(maSP, i, "");
                return;
            }
        }
    }

    /** Xóa Serial tại đúng vị trí máy thứ (viTriMay + 1) của sản phẩm trong giỏ. */
    public static void xoaSerialTaiViTri(GioHangDTO gioHang, String maSP, int viTriMay) {
        if (gioHang == null || maSP == null) {
            return;
        }
        gioHang.datSerialTaiViTri(maSP, viTriMay, "");
    }

    /**
     * Gán mã Serial/IMEI vào đúng vị trí máy cụ thể (viTriMay: 0..SL-1) khi mở dropdown từng sản phẩm.
     * Chặn trùng lặp Serial trên toàn giỏ hàng và giới hạn tối đa 500 ký tự của CSDL.
     */
    public static String ganSerialTheoViTri(GioHangDTO gioHang, SanPham sp, int viTriMay, String serial) {
        if (gioHang == null || sp == null || gioHang.laySoLuong(sp.getMaSP()) <= 0) {
            throw new IllegalArgumentException("Chưa có sản phẩm trong giỏ hàng để gán Serial/IMEI.");
        }
        int soLuong = gioHang.laySoLuong(sp.getMaSP());
        if (viTriMay < 0 || viTriMay >= soLuong) {
            throw new IllegalArgumentException("Vị trí sản phẩm cần gán Serial không hợp lệ.");
        }
        String s = serial == null ? "" : serial.trim();
        if (s.isEmpty()) {
            throw new IllegalArgumentException("Mã Serial/IMEI không được để trống.");
        }
        if (s.length() > 100 || s.contains(",") || s.contains(";") || s.contains("|") || chuaKyTuDieuKhien(s)) {
            throw new IllegalArgumentException("Serial/IMEI không hợp lệ.");
        }
        kiemTraKhongTrungSerialKhacViTri(gioHang, sp.getMaSP(), viTriMay, s);

        String cu = gioHang.laySerialTaiViTri(sp.getMaSP(), viTriMay);
        gioHang.datSerialTaiViTri(sp.getMaSP(), viTriMay, s);
        if (gioHang.laySerial(sp.getMaSP()).length() > 500) {
            gioHang.datSerialTaiViTri(sp.getMaSP(), viTriMay, cu);
            throw new IllegalArgumentException("Serial/IMEI vượt 500 ký tự/dòng.");
        }
        int daCo = demSoSerial(gioHang.laySerial(sp.getMaSP()));
        if (soLuong > 1) {
            return "Đã gắn Serial [" + s + "] cho " + sp.getTenSP() + " — Máy #" + (viTriMay + 1) + " (" + daCo + "/" + soLuong + ")";
        }
        return "Đã gắn Serial [" + s + "] cho " + sp.getTenSP();
    }

    /**
     * Gán mã Serial/IMEI liên tiếp vào ô máy trống tiếp theo của sản phẩm đang chọn
     * (dùng khi nhân viên nhấn vào dòng sản phẩm mà không mở dropdown từng máy).
     */
    public static String ganSerialVaoGio(GioHangDTO gioHang, SanPham sp, String serial) {
        if (gioHang == null || sp == null || gioHang.laySoLuong(sp.getMaSP()) <= 0) {
            throw new IllegalArgumentException("Chưa có sản phẩm trong giỏ hàng để gán Serial/IMEI.");
        }
        int soLuong = gioHang.laySoLuong(sp.getMaSP());
        List<String> slots = gioHang.layDanhSachSerialTungMay(sp.getMaSP());
        int viTriTrong = -1;
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).isBlank()) {
                viTriTrong = i;
                break;
            }
        }
        if (viTriTrong < 0) {
            throw new IllegalArgumentException(
                    sp.getTenSP() + " đã đủ " + soLuong + "/" + soLuong + " Serial/IMEI.");
        }
        return ganSerialTheoViTri(gioHang, sp, viTriTrong, serial);
    }

    private static void kiemTraKhongTrungSerialKhacViTri(GioHangDTO gioHang, String maSP, int viTriDangGan, String serial) {
        for (String maKhac : gioHang.getSoLuongMap().keySet()) {
            List<String> dsMay = gioHang.layDanhSachSerialTungMay(maKhac);
            for (int i = 0; i < dsMay.size(); i++) {
                if (maKhac.equalsIgnoreCase(maSP) && i == viTriDangGan) {
                    continue;
                }
                if (dsMay.get(i).equalsIgnoreCase(serial)) {
                    throw new IllegalArgumentException(
                            "Serial/IMEI " + serial + " trùng trong giỏ (" + maKhac + ").");
                }
            }
        }
    }

    /**
     * Cập nhật thủ công chuỗi Serial/IMEI của một sản phẩm trong giỏ (cho phép để trống để xóa).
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
        if (sach.length() > 500 || chuaKyTuDieuKhien(sach)) {
            throw new IllegalArgumentException("Serial / IMEI không hợp lệ hoặc vượt quá 500 ký tự.");
        }
        List<String> dsSerial = tachDanhSachSerial(sach);
        int soLuong = gioHang.laySoLuong(maSP);
        if (dsSerial.size() > soLuong) {
            throw new IllegalArgumentException(
                    "Số lượng mã Serial/IMEI (" + dsSerial.size()
                    + ") không được vượt quá số lượng mua (" + soLuong + ").");
        }
        List<String> daKiemTra = new ArrayList<>();
        for (String s : dsSerial) {
            for (String cu : daKiemTra) {
                if (cu.equalsIgnoreCase(s)) {
                    throw new IllegalArgumentException("Serial/IMEI [" + s + "] bị trùng lặp trong cùng sản phẩm.");
                }
            }
            daKiemTra.add(s);
            for (Map.Entry<String, String> entry : gioHang.getSerialMap().entrySet()) {
                if (!entry.getKey().equalsIgnoreCase(maSP) && chuaSerial(entry.getValue(), s)) {
                    throw new IllegalArgumentException(
                            "Serial/IMEI [" + s + "] đã được gán cho sản phẩm " + entry.getKey() + ".");
                }
            }
        }
        gioHang.datSerial(maSP, String.join(", ", dsSerial));
    }

    /** Đồng bộ cắt bớt danh sách Serial nếu nhân viên giảm số lượng mua trên giỏ hàng. */
    public static void dongBoSerialTheoSoLuong(GioHangDTO gioHang, String maSP, int soLuongMoi) {
        if (gioHang == null || maSP == null || soLuongMoi <= 0) {
            return;
        }
        gioHang.datSoLuong(maSP, soLuongMoi);
    }

    /**
     * Tem nội bộ có dạng MA_SP|SERIAL, chỉ dùng tại lượt quét thứ hai.
     * Kiểm tra mã SP trước khi thay đổi bất kỳ ô Serial nào trong giỏ.
     * Trả về Serial gốc (không lưu phần mã SP vào hóa đơn).
     */
    private static String tachSerialTemDungSanPham(String tem, String maSPDangChon) {
        if (!tem.contains("|")) {
            throw new IllegalArgumentException(
                    "Tem Serial thiếu mã SP. Hãy quét tem dạng " + maSPDangChon + "|SERIAL.");
        }
        String[] phan = tem.split("\\|", -1);
        if (phan.length != 2 || phan[0].isBlank() || phan[1].isBlank()
                || chuaKyTuDieuKhien(tem)) {
            throw new IllegalArgumentException("Tem sai định dạng MA_SP|SERIAL.");
        }
        String maSPTrenTem = phan[0].trim();
        String serial = phan[1].trim();
        if (!maSPTrenTem.equalsIgnoreCase(maSPDangChon)) {
            throw new IllegalArgumentException("Quét nhầm thiết bị: đang chọn "
                    + maSPDangChon + " nhưng tem thuộc " + maSPTrenTem + ". Vui lòng quét lại.");
        }
        if (!laChuoiSerialHoacIMEI(serial) || serial.contains(",") || serial.contains(";")
                || serial.contains("|")) {
            throw new IllegalArgumentException("Serial/IMEI không hợp lệ.");
        }
        return serial;
    }

    public void kiemTraSerialChuaBan(String serial) {
        String maChuan = SerialUtils.chuanHoa(serial);
        String maHD = banHangDAO.timHoaDonTheoSerialDaBan(Set.of(maChuan)).get(maChuan);
        if (maHD != null) {
            throw new IllegalArgumentException(SerialUtils.thongBaoSerialDaBan(serial, maHD));
        }
    }

    /** Kiểm tra toàn giỏ trước mỗi bước; giữ kiểm tra số lượng, định dạng và trùng giỏ. */
    public void kiemTraSerialTruocThanhToan(Map<String, Integer> gioHang, Map<String, String> serials) {
        kiemTraDuSerial(gioHang, serials);
        Map<String, String> serialGoc = new HashMap<>();
        for (String maSP : gioHang.keySet()) {
            for (String serial : tachDanhSachSerial(serials.get(maSP))) {
                serialGoc.put(SerialUtils.chuanHoa(serial), serial);
            }
        }
        Map<String, String> daBan = banHangDAO.timHoaDonTheoSerialDaBan(serialGoc.keySet());
        for (Map.Entry<String, String> entry : daBan.entrySet()) {
            throw new IllegalArgumentException(SerialUtils.thongBaoSerialDaBan(
                    serialGoc.get(entry.getKey()), entry.getValue()));
        }
    }

    /** Điểm vào thực tế cho cả nhập tay và máy quét/camera. */
    public KetQuaQuetDTO quetMotLanKiemTraLichSu(List<SanPham> dsSanPham, GioHangDTO gioHang, String maQuet) {
        return xuLyMaQuetMotLan(dsSanPham, gioHang, maQuet, this::kiemTraSerialChuaBan);
    }

    /** Hàm giỏ hàng thuần túy dùng cho kiểm thử; ứng dụng dùng quetMotLanKiemTraLichSu. */
    public static KetQuaQuetDTO xuLyMaQuetMotLan(List<SanPham> dsSanPham, GioHangDTO gioHang, String maQuet) {
        return xuLyMaQuetMotLan(dsSanPham, gioHang, maQuet, serial -> {});
    }

    /** Kiểm thử lịch sử giả lập mà không phụ thuộc SQL Server. */
    public static KetQuaQuetDTO xuLyMaQuetMotLan(List<SanPham> dsSanPham, GioHangDTO gioHang,
                                               String maQuet, Consumer<String> kiemTraLichSu) {
        String tem = maQuet == null ? "" : maQuet.trim();
        if (gioHang == null || tem.isEmpty() || tem.length() > 128 || chuaKyTuDieuKhien(tem)
                || !tem.contains("|")) {
            throw new IllegalArgumentException("Nhập tem dạng MA_SP|SERIAL.");
        }
        SanPham sp = timTheoMaExact(dsSanPham, tem.substring(0, tem.indexOf('|')).trim());
        if (sp == null) {
            throw new IllegalArgumentException("Mã sản phẩm không tồn tại.");
        }
        String maSP = sp.getMaSP();
        String serial = tachSerialTemDungSanPham(tem, maSP);
        if (sp.getTinhTrang() == TinhTrangSP.NgungBan) {
            throw new IllegalArgumentException(sp.getTenSP() + " đã ngừng bán.");
        }
        int slCu = gioHang.laySoLuong(maSP);
        // Nếu đã thêm thủ công hoặc xóa Serial, điền ô trống trước để không tăng SL ngoài ý muốn.
        int viTri = gioHang.layDanhSachSerialTungMay(maSP).indexOf("");
        boolean themMoi = viTri < 0;
        int slMoi = themMoi ? slCu + 1 : slCu;
        kiemTraSoLuongHopLe(sp, slMoi);
        kiemTraKhongTrungSerialKhacViTri(gioHang, maSP, -1, serial);
        String serialCu = gioHang.laySerial(maSP);
        if (serialCu.length() + (serialCu.isEmpty() ? 0 : 2) + serial.length() > 500) {
            throw new IllegalArgumentException("Serial/IMEI vượt 500 ký tự/dòng.");
        }
        kiemTraLichSu.accept(serial);
        // Mọi kiểm tra đã hoàn tất; không ghi SQL, chỉ cập nhật số lượng và Serial gốc.
        if (themMoi) {
            gioHang.datSoLuong(maSP, slMoi);
            viTri = slCu;
        }
        gioHang.datSerialTaiViTri(maSP, viTri, serial);
        return new KetQuaQuetDTO(true, LoaiMaQuet.MA_SAN_PHAM, tem, maSP,
                "Đã ghi nhận: " + sp.getTenSP() + " — " + serial + " (SL: " + slMoi + ")");
    }

    /**
     * Quy trình quét 2 bước rõ ràng cho màn hình Bán hàng:
     * - Bước 1 (Quét Mã SP / Model): Thêm +1 sản phẩm vào danh sách giỏ hàng.
     * - Bước 2 (Nhấn chọn dòng sản phẩm rồi quét tem MA_SP|SERIAL để đối chiếu mã SP):
     *   + Nếu đang chọn 1 dòng con cụ thể trong dropdown (viTriMayDangChon != null) -> gắn Serial vào đúng máy đó.
     *   + Nếu chỉ nhấn vào dòng sản phẩm cha (không mở dropdown) -> quét liên tiếp nhiều lần lấp đầy từng máy đến khi đủ SL.
     */
    public static KetQuaQuetDTO xuLyMaQuetHaiBuoc(List<SanPham> dsSanPham,
                                                  GioHangDTO gioHang,
                                                  String maQuet,
                                                  String maSPDangChon,
                                                  Integer viTriMayDangChon) {
        String maChuan = maQuet == null ? "" : maQuet.trim();
        if (maChuan.isEmpty() || maChuan.length() > 128) {
            throw new IllegalArgumentException("Mã quét không hợp lệ.");
        }

        LoaiMaQuet loai = phanLoaiMaQuet(dsSanPham, maChuan);

        if (loai == LoaiMaQuet.MA_SAN_PHAM) {
            SanPham sp = timSanPhamTheoMaQuet(dsSanPham, maChuan);
            if (sp.getTinhTrang() == TinhTrangSP.NgungBan) {
                throw new IllegalArgumentException(sp.getTenSP() + " đã ngừng bán.");
            }
            int slMoi = gioHang.laySoLuong(sp.getMaSP()) + 1;
            kiemTraSoLuongHopLe(sp, slMoi);
            gioHang.datSoLuong(sp.getMaSP(), slMoi);
            String tb = "Đã thêm: " + sp.getTenSP() + " (SL: " + slMoi + ")";
            return new KetQuaQuetDTO(true, LoaiMaQuet.MA_SAN_PHAM, maChuan, sp.getMaSP(), tb);
        }

        if (loai == LoaiMaQuet.SERIAL_IMEI) {
            if (gioHang == null || gioHang.isRong()) {
                return new KetQuaQuetDTO(false, LoaiMaQuet.SERIAL_IMEI, maChuan, null,
                        "Giỏ hàng đang trống — hãy quét Mã sản phẩm trước.");
            }
            if (maSPDangChon == null || gioHang.laySoLuong(maSPDangChon) <= 0) {
                return new KetQuaQuetDTO(false, LoaiMaQuet.SERIAL_IMEI, maChuan, null,
                        "Hãy nhấp chọn dòng sản phẩm trong danh sách trước khi quét Serial/IMEI.");
            }
            SanPham spDich = timTheoMaExact(dsSanPham, maSPDangChon);
            if (spDich == null) {
                return new KetQuaQuetDTO(false, LoaiMaQuet.SERIAL_IMEI, maChuan, null,
                        "Không tìm thấy sản phẩm đang chọn.");
            }
            String serial = tachSerialTemDungSanPham(maChuan, spDich.getMaSP());
            String tb = (viTriMayDangChon != null && viTriMayDangChon >= 0)
                    ? ganSerialTheoViTri(gioHang, spDich, viTriMayDangChon, serial)
                    : ganSerialVaoGio(gioHang, spDich, serial);
            return new KetQuaQuetDTO(true, LoaiMaQuet.SERIAL_IMEI, maChuan, spDich.getMaSP(), tb);
        }

        return new KetQuaQuetDTO(false, LoaiMaQuet.KHONG_HOP_LE, maChuan, null,
                "Không nhận diện được mã: " + maChuan);
    }

    /** Hỗ trợ xử lý quét tự động tương thích cho kiểm thử đơn vị tầng BUS. */
    public static KetQuaQuetDTO xuLyMaQuetTuDong(List<SanPham> dsSanPham,
                                                 GioHangDTO gioHang,
                                                 String maQuet,
                                                 String maSPDangChon,
                                                 String maSPGanNhat) {
        String maChuan = maQuet == null ? "" : maQuet.trim();
        if (maChuan.isEmpty() || maChuan.length() > 128) {
            throw new IllegalArgumentException("Mã quét không hợp lệ.");
        }
        LoaiMaQuet loai = phanLoaiMaQuet(dsSanPham, maChuan);
        if (loai == LoaiMaQuet.MA_SAN_PHAM || maChuan.contains("|")) {
            return xuLyMaQuetHaiBuoc(dsSanPham, gioHang, maChuan, maSPDangChon, null);
        }
        if (loai == LoaiMaQuet.SERIAL_IMEI) {
            if (gioHang == null || gioHang.isRong()) {
                return new KetQuaQuetDTO(false, LoaiMaQuet.SERIAL_IMEI, maChuan, null,
                        "Giỏ hàng đang trống — hãy quét Mã sản phẩm trước.");
            }
            SanPham spDich = timSanPhamCanSerial(dsSanPham, gioHang, maSPDangChon, maSPGanNhat);
            if (spDich == null) {
                SanPham spUuTien = timSanPhamUuTienTrongGio(dsSanPham, gioHang, maSPDangChon, maSPGanNhat);
                return new KetQuaQuetDTO(false, LoaiMaQuet.SERIAL_IMEI, maChuan,
                        spUuTien == null ? null : spUuTien.getMaSP(),
                        "Các sản phẩm trong giỏ đã đủ Serial/IMEI.");
            }
            String tb = ganSerialVaoGio(gioHang, spDich, maChuan);
            return new KetQuaQuetDTO(true, LoaiMaQuet.SERIAL_IMEI, maChuan, spDich.getMaSP(), tb);
        }
        return new KetQuaQuetDTO(false, LoaiMaQuet.KHONG_HOP_LE, maChuan, null,
                "Không nhận diện được mã: " + maChuan);
    }

    /** Tìm sản phẩm đang còn thiếu Serial/IMEI trong giỏ (ưu tiên dòng đang chọn -> vừa quét -> dòng mới nhất thiếu Serial). */
    private static SanPham timSanPhamCanSerial(List<SanPham> dsSanPham,
                                               GioHangDTO gioHang,
                                               String maSPDangChon,
                                               String maSPGanNhat) {
        if (conThieuSerial(gioHang, maSPDangChon)) {
            return timTheoMaExact(dsSanPham, maSPDangChon);
        }
        if (conThieuSerial(gioHang, maSPGanNhat)) {
            return timTheoMaExact(dsSanPham, maSPGanNhat);
        }
        String maCuoiThieu = null;
        for (String ma : gioHang.getSoLuongMap().keySet()) {
            if (conThieuSerial(gioHang, ma)) {
                maCuoiThieu = ma;
            }
        }
        return maCuoiThieu == null ? null : timTheoMaExact(dsSanPham, maCuoiThieu);
    }

    private static boolean conThieuSerial(GioHangDTO gioHang, String maSP) {
        if (gioHang == null || maSP == null || maSP.isBlank()) {
            return false;
        }
        int sl = gioHang.laySoLuong(maSP);
        return sl > 0 && demSoSerial(gioHang.laySerial(maSP)) < sl;
    }

    private static SanPham timSanPhamUuTienTrongGio(List<SanPham> dsSanPham,
                                                    GioHangDTO gioHang,
                                                    String maSPDangChon,
                                                    String maSPGanNhat) {
        if (maSPDangChon != null && gioHang.laySoLuong(maSPDangChon) > 0) {
            return timTheoMaExact(dsSanPham, maSPDangChon);
        }
        if (maSPGanNhat != null && gioHang.laySoLuong(maSPGanNhat) > 0) {
            return timTheoMaExact(dsSanPham, maSPGanNhat);
        }
        String cuoi = null;
        for (String ma : gioHang.getSoLuongMap().keySet()) {
            cuoi = ma;
        }
        return cuoi == null ? null : timTheoMaExact(dsSanPham, cuoi);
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

    private static boolean chuaKyTuDieuKhien(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 32 || c == 127) {
                return true;
            }
        }
        return false;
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

    /** Kiểm tra số lượng nguyên hợp lệ và đủ tồn kho bán. */
    public static void kiemTraSoLuongHopLe(SanPham sp, int soLuong) {
        if (sp == null) {
            throw new IllegalArgumentException("Không tìm thấy sản phẩm trong danh mục.");
        }
        if (soLuong < 1) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn hoặc bằng 1.");
        }
        if (!sp.kiemTraDuSoLuongBan(soLuong)) {
            throw new IllegalArgumentException(
                    "Số lượng vượt quá tồn sẵn bán (" + sp.getSoLuongCoTheBan() + ").");
        }
    }

    /** Kiểm tra số lượng nhập từ chuỗi trên bảng giỏ hàng. */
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
        kiemTraSoLuongHopLe(sp, soLuong);
        return soLuong;
    }

    /** Chuẩn hóa chuỗi tiền nhập từ ô văn bản (hỗ trợ cả phân tách hàng nghìn bằng dấu chấm, dấu phẩy hoặc khoảng trắng). */
    public static String lamSachChuoiTien(String chuoiTien) {
        if (chuoiTien == null) {
            return "";
        }
        String s = chuoiTien.trim().replace(" ", "").replace("đ", "").replace("Đ", "").trim();
        // Nếu dạng phân tách hàng nghìn kiểu Việt Nam (VD: 32.428.100 hoặc 500.000) thì bỏ dấu chấm hàng nghìn
        if (s.matches("-?\\d{1,3}(\\.\\d{3})+")) {
            s = s.replace(".", "");
        } else if (s.matches("-?\\d{1,3}(,\\d{3})+")) {
            s = s.replace(",", "");
        } else {
            s = s.replace(",", "");
        }
        return s;
    }

    /** Kiểm tra số tiền nhập ở màn hình Thanh toán (Tiền mặt >= phải trả; Chuyển khoản == phải trả). */
    public static BigDecimal kiemTraTienThanhToan(PhuongThucThanhToan phuongThuc,
                                                  String chuoiTien, BigDecimal tongPhaiTra) {
        if (chuoiTien == null || chuoiTien.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập số tiền thanh toán.");
        }
        BigDecimal soTien;
        try {
            String sach = lamSachChuoiTien(chuoiTien);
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

    /**
     * Xác định nút xác nhận thanh toán có được phép bật hay không.
     * Chuyển khoản chỉ hợp lệ khi nhân viên đã xác nhận tiền thực tế vào tài khoản cửa hàng.
     * Phương thức này chỉ dùng để điều khiển giao diện; tầng thanh toán vẫn kiểm tra lại độc lập.
     */
    public static boolean coTheXacNhanThanhToan(PhuongThucThanhToan phuongThuc,
                                                 String chuoiTien,
                                                 BigDecimal tongPhaiTra,
                                                 boolean daXacNhanNhanChuyenKhoan) {
        if (phuongThuc == null || tongPhaiTra == null) {
            return false;
        }
        if (phuongThuc == PhuongThucThanhToan.CHUYEN_KHOAN && !daXacNhanNhanChuyenKhoan) {
            return false;
        }
        try {
            kiemTraTienThanhToan(phuongThuc, chuoiTien, tongPhaiTra);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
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
            KhuyenMai kmChon = kmTotNhat.km;
            BaoGiaDTO.DongBaoGia dong = new BaoGiaDTO.DongBaoGia(maSP, sp.getTenSP(), soLuong, gia,
                    giamDong, tien(0),
                    kmChon == null ? null : kmChon.getMaKM(),
                    kmChon == null ? null : kmChon.getTenKM(),
                    kmChon == null ? null : kmChon.getMaCode(),
                    kmChon != null && kmChon.isCanNhapMa());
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
        int diemToiDaChoDon = (int) (tienSauKM.longValue() / KhachHang.GIA_TRI_MOT_DIEM);
        int diemSuDung = dungDiem ? Math.min(kh.getDiemTichLuy(), diemToiDaChoDon) : 0;

        List<BaoGiaDTO.DongBaoGia> danhSachDaPhanBo = phanBoGiamDiemTheoDong(danhSachDong, tienSauKM, diemSuDung);
        long tienGiamDiem = (long) diemSuDung * KhachHang.GIA_TRI_MOT_DIEM;
        BigDecimal tienCanTra = tienSauKM.subtract(BigDecimal.valueOf(tienGiamDiem));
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
        KhuyenMai kmTotNhat = null;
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
                if (soSanh > 0 || (soSanh == 0 && (kmTotNhat == null || km.getMaKM().compareTo(kmTotNhat.getMaKM()) < 0))) {
                    giamCaoNhat = giam;
                    kmTotNhat = km;
                }
            }
        }
        return new KetQuaKM(giamCaoNhat, kmTotNhat);
    }

    private static String kiemTraDieuKienKhuyenMai(KhuyenMai km, String code, boolean laKhachVangLai,
                                                   BigDecimal tongDonGoc, LocalDateTime thoiDiem) {
        if (!km.dieuKienKM(thoiDiem)) {
            return "Mã khuyến mãi " + code + " đã hết hạn hoặc chưa đến thời gian áp dụng.";
        }
        if (!km.duDieuKienDonHang(tongDonGoc.doubleValue(), laKhachVangLai)) {
            if (km.isChiKhachThanhVien() && laKhachVangLai) {
                return "Mã khuyến mãi " + code
                        + " chỉ áp dụng cho khách hàng thành viên (vui lòng tìm khách bằng SĐT).";
            }
            return "Mã khuyến mãi " + code + " yêu cầu đơn hàng tối thiểu "
                    + String.format(Locale.forLanguageTag("vi-VN"), "%,.0f đ.", km.getGiaTriDonToiThieu());
        }
        return null;
    }

    /** Phân bổ tiền giảm từ điểm theo tỷ lệ từng dòng bằng phép chia làm tròn VNĐ đơn giản. */
    private static List<BaoGiaDTO.DongBaoGia> phanBoGiamDiemTheoDong(List<BaoGiaDTO.DongBaoGia> danhSachDong,
                                                                      BigDecimal tienSauKM, int diemSuDung) {
        long tongGiamDiem = (long) diemSuDung * KhachHang.GIA_TRI_MOT_DIEM;
        long conLai = tongGiamDiem;
        double tongGiaTri = tienSauKM.doubleValue();

        List<BaoGiaDTO.DongBaoGia> ketQua = new ArrayList<>();
        for (int i = 0; i < danhSachDong.size(); i++) {
            BaoGiaDTO.DongBaoGia d = danhSachDong.get(i);
            long giamDong = 0;
            if (conLai > 0 && tongGiaTri > 0) {
                if (i == danhSachDong.size() - 1) {
                    giamDong = conLai;
                } else {
                    double tyLe = d.getTienThucTra().doubleValue() / tongGiaTri;
                    giamDong = Math.min(conLai, Math.round(tongGiamDiem * tyLe));
                }
                giamDong = Math.min(giamDong, d.getTienThucTra().longValue());
                conLai -= giamDong;
            }
            ketQua.add(new BaoGiaDTO.DongBaoGia(
                    d.getMaSP(), d.getTenSP(), d.getSoLuong(), d.getDonGia(),
                    d.getGiamKhuyenMai(), tien(giamDong), d.getMaKM(),
                    d.getTenKM(), d.getMaCode(), d.isCanNhapMa()));
        }
        return ketQua;
    }

    /** Chuỗi hiển thị ngắn gọn mã khuyến mãi áp dụng trên báo giá (phân biệt tự động / nhập mã). */
    public static String tomTatKhuyenMaiApDung(BaoGiaDTO bg) {
        if (bg == null) {
            return "Không áp dụng";
        }
        return bg.layTomTatKhuyenMaiApDung();
    }

    /** Thông điệp mô tả trạng thái khuyến mãi áp dụng cho màn hình bán hàng. */
    public static String moTaTrangThaiKhuyenMai(BaoGiaDTO bg) {
        if (bg == null) {
            return "Chưa có khuyến mãi áp dụng.";
        }
        List<String> chiTiet = bg.layChiTietKhuyenMaiApDung();
        if (chiTiet.isEmpty()) {
            return "Chưa có chương trình khuyến mãi nào áp dụng cho giỏ hàng hiện tại.";
        }
        String noiDung = "Đang áp dụng: " + String.join(" | ", chiTiet);
        if (bg.getMaKM() != null && !bg.getMaKM().isBlank() && !bg.coApDungMaNhapTay()) {
            noiDung += " (Mã " + bg.getMaKM() + " hợp lệ nhưng hệ thống chọn KM giảm cao hơn theo KM-05)";
        }
        return noiDung;
    }

    /** Chuỗi hiển thị điểm tích lũy nhận thêm và số dư sau giao dịch (TD-01..TD-05). */
    public static String tomTatDiemTichLuy(BaoGiaDTO bg) {
        if (bg == null || bg.getMaKH() == null || bg.getMaKH().isBlank()
                || KhachHang.MA_KHACH_VANG_LAI.equals(bg.getMaKH())) {
            return "0 điểm (Khách vãng lai)";
        }
        int soDuSau = bg.getDiemHienTai() - bg.getDiemSuDung() + bg.getDiemDuocCong();
        return "+" + bg.getDiemDuocCong() + " điểm (sau đơn: " + soDuSau + " điểm)";
    }

    private static final class TrangThaiMaKM {
        boolean hopLe;
        String lyDoTuChoi;

        TrangThaiMaKM(boolean hopLe) {
            this.hopLe = hopLe;
        }
    }

    private static final class KetQuaKM {
        final BigDecimal giamMoiSP;
        final KhuyenMai km;

        KetQuaKM(BigDecimal giamMoiSP, KhuyenMai km) {
            this.giamMoiSP = giamMoiSP;
            this.km = km;
        }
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
            throw new SecurityException("Nhân viên không tồn tại hoặc tài khoản đang bị khóa.");
        }

        HoaDon hoaDonDaLuu = banHangDAO.timHoaDonTheoMa(maHD);
        if (hoaDonDaLuu != null) {
            kiemTraHoaDonTrungLap(hoaDonDaLuu, maNV, baoGiaXacNhan, phuongThuc);
            return maHD;
        }

        // Kiểm tra cả khi bỏ qua giao diện; DAO kiểm tra lại trong transaction.
        kiemTraSerialTruocThanhToan(gioHang, serials);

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
            String serialTho = serials == null ? "" : serials.getOrDefault(dong.getMaSP(), "").trim();
            String serial = String.join(", ", tachDanhSachSerial(serialTho));
            if (serial.length() > 500) {
                throw new IllegalArgumentException("Danh sách Serial/IMEI vượt giới hạn 500 ký tự.");
            }
            ChiTietDonHang ctDH = new ChiTietDonHang(
                    dong.getSoLuong(), dong.getDonGia().doubleValue(), serial, sp, dh);
            dh.themChiTietDonHang(ctDH);

            ChiTietHoaDon ctHD = new ChiTietHoaDon(
                    dong.getSoLuong(), dong.getDonGia().doubleValue(), serial,
                    dong.getGiamKhuyenMai().add(dong.getGiamDiem()).doubleValue(), sp, hd, kmApDung);
            hd.themChiTietHoaDon(ctHD);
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
