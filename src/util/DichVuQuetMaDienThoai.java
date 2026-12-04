package util;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

/**
 * Dịch vụ HTTP cục bộ trên mạng LAN phục vụ quét mã vạch / mã QR bằng điện thoại cho màn hình Bán hàng.
 * Không phụ thuộc thư viện ngoài và không phụ thuộc trực tiếp vào tầng giao diện Swing.
 *
 * Cơ chế an toàn phiên:
 * - Đường dẫn ngẫu nhiên theo phiên (64-bit SecureRandom) và chỉ ghép nối 1 điện thoại duy nhất.
 * - Kiểm tra tiêu đề Host, Origin, CSP, giới hạn kích thước request 4 KB.
 * - Cơ chế idempotent theo mã lượt quét (id) chống cộng trùng số lượng khi mạng Wi-Fi chập chờn.
 */
public final class DichVuQuetMaDienThoai implements AutoCloseable {

    /** Callback xử lý mã nhận được từ điện thoại (chạy trên luồng do boDieuPhoi chỉ định). */
    @FunctionalInterface
    public interface BoXuLyMaQuet {
        String xuLy(String maQuet, String ganVoiMaSP) throws Exception;
    }

    /** Thông tin một giao diện mạng IPv4 nội bộ để hiển thị cho thu ngân chọn. */
    public record ThongTinMang(String tenCard, Inet4Address diaChiIP) {
        @Override
        public String toString() {
            return tenCard + " · " + diaChiIP.getHostAddress();
        }
    }

    private record BienNhanQuet(String hanhDong, String maQuet, String maSPGan, String ketQua) {
    }

    private static final SecureRandom NGAU_NHIEN = new SecureRandom();
    private static final int GIOI_HAN_PAYLOAD = 4096;
    private static final int GIOI_HAN_LUOT_QUET = 4000;
    private static final int THOI_GIAN_CHO_GIAY = 10;

    private final HttpServer mayChu;
    private final String duongDan;
    private final URI diaChi;
    private final BoXuLyMaQuet boXuLy;
    private final Consumer<String> khiCoTrangThai;
    private final Runnable khiKetThuc;
    private final Executor boDieuPhoi;
    private final Map<String, BienNhanQuet> lichSuBienNhan = new HashMap<>();

    private String maThietBi;
    private String maChoGan;
    private volatile boolean daDong;

    public DichVuQuetMaDienThoai(InetAddress diaChiBind,
                                 BoXuLyMaQuet boXuLy,
                                 Consumer<String> khiCoTrangThai,
                                 Runnable khiKetThuc,
                                 Executor boDieuPhoi) throws IOException {
        this.boXuLy = Objects.requireNonNull(boXuLy, "Bộ xử lý mã quét không được null.");
        this.khiCoTrangThai = khiCoTrangThai != null ? khiCoTrangThai : s -> { };
        this.khiKetThuc = khiKetThuc != null ? khiKetThuc : () -> { };
        this.boDieuPhoi = boDieuPhoi != null ? boDieuPhoi : Runnable::run;
        this.duongDan = "/" + taoMaPhienNgauNhien() + "/";

        this.mayChu = HttpServer.create(new InetSocketAddress(diaChiBind, 0), 8);
        this.diaChi = URI.create("http://" + diaChiBind.getHostAddress() + ":"
                + mayChu.getAddress().getPort() + duongDan);
        // Bộ điều phối đơn luồng mặc định của HttpServer tuần tự hóa mọi yêu cầu ghép nối và quét
        this.mayChu.createContext(duongDan, this::xuLyYeuCau);
        this.mayChu.createContext(duongDan.substring(0, duongDan.length() - 1), this::chuyenHuongDauGachCheo);
        this.mayChu.start();
    }

    /** Trả về URI đầy đủ của phiên quét hiện tại (dùng để vẽ QR hoặc sao chép). */
    public URI getDiaChi() {
        return diaChi;
    }

    /**
     * Liệt kê các card mạng IPv4 đang hoạt động, ưu tiên Wi-Fi thật -> Ethernet thật -> LAN khác,
     * đồng thời đẩy các card mạng ảo (VMware, VirtualBox, WSL, Hyper-V, Docker, VPN...) xuống cuối.
     */
    public static List<ThongTinMang> layDanhSachMangLan() throws SocketException {
        List<ThongTinMang> danhSach = new ArrayList<>();
        for (NetworkInterface card : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!card.isUp() || card.isLoopback()) {
                continue;
            }
            for (InetAddress addr : Collections.list(card.getInetAddresses())) {
                if (addr instanceof Inet4Address ip && !ip.isLinkLocalAddress() && !ip.isLoopbackAddress()) {
                    danhSach.add(new ThongTinMang(card.getDisplayName(), ip));
                }
            }
        }
        danhSach.sort(Comparator.comparingInt(DichVuQuetMaDienThoai::tinhDiemUuTienCard));
        return danhSach;
    }

    private static int tinhDiemUuTienCard(ThongTinMang mang) {
        String ten = mang.tenCard().toLowerCase(Locale.ROOT);
        boolean laCardAo = ten.matches(
                ".*(virtual|vmware|vbox|hyper-v|vethernet|wsl|docker|tap|tun|vpn|hamachi|zerotier|tailscale|radmin|bluetooth|wireguard|nordlynx).*");
        int congAo = laCardAo ? 10 : 0;
        if (ten.matches(".*(wi-fi|wifi|wireless|wlan|802\\.11).*")) {
            return congAo;
        }
        if (ten.matches(".*(ethernet|realtek|intel.*gigabit|lan).*")) {
            return congAo + 1;
        }
        return congAo + (mang.diaChiIP().isSiteLocalAddress() ? 2 : 3);
    }

    private static String taoMaPhienNgauNhien() {
        byte[] bytes = new byte[8];
        NGAU_NHIEN.nextBytes(bytes);
        StringBuilder sb = new StringBuilder(16);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private void chuyenHuongDauGachCheo(HttpExchange ex) throws IOException {
        try (ex) {
            if (daDong || !diaChi.getAuthority().equals(ex.getRequestHeaders().getFirst("Host"))) {
                phanHoi(ex, 403, "Phiên không hợp lệ.");
                return;
            }
            ex.getResponseHeaders().set("Location", duongDan);
            ex.sendResponseHeaders(302, -1);
        }
    }

    private void xuLyYeuCau(HttpExchange ex) throws IOException {
        try (ex) {
            try {
                dinhTuyen(ex);
            } catch (IllegalArgumentException err) {
                phanHoi(ex, 400, "Yêu cầu không hợp lệ.");
            }
        }
    }

    private void dinhTuyen(HttpExchange ex) throws IOException {
        if (daDong || !diaChi.getAuthority().equals(ex.getRequestHeaders().getFirst("Host"))) {
            phanHoi(ex, 403, "Phiên quét không hợp lệ hoặc đã đóng.");
            return;
        }
        String rawPath = ex.getRequestURI().getRawPath();
        if (rawPath == null || !rawPath.startsWith(duongDan)) {
            phanHoi(ex, 404, "");
            return;
        }
        String hanhDong = rawPath.substring(duongDan.length());

        if ("GET".equals(ex.getRequestMethod())) {
            phucVuTapTinWeb(ex, hanhDong);
            return;
        }

        if (!"POST".equals(ex.getRequestMethod())
                || !("http://" + diaChi.getAuthority()).equals(ex.getRequestHeaders().getFirst("Origin"))) {
            phanHoi(ex, 403, "Nguồn yêu cầu không hợp lệ.");
            return;
        }

        byte[] than = ex.getRequestBody().readNBytes(GIOI_HAN_PAYLOAD + 1);
        if (than.length > GIOI_HAN_PAYLOAD) {
            phanHoi(ex, 413, "Dữ liệu gửi lên quá lớn.");
            return;
        }

        Map<String, String> thamSo = tachFormUrlEncoded(new String(than, StandardCharsets.UTF_8));
        String khoaThietBi = thamSo.getOrDefault("device", "");
        if (!khoaThietBi.matches("[a-f0-9]{32}")) {
            phanHoi(ex, 403, "Thiếu mã định danh thiết bị.");
            return;
        }

        if ("pair".equals(hanhDong) && maThietBi == null) {
            maThietBi = khoaThietBi;
            thongBaoQuay("Đã kết nối điện thoại. Sẵn sàng nhận mã quét.");
        }
        if (!khoaThietBi.equals(maThietBi)) {
            phanHoi(ex, 409, "Phiên quét này đã được ghép nối với một điện thoại khác.");
            return;
        }
        if ("pair".equals(hanhDong) || "ping".equals(hanhDong)) {
            phanHoi(ex, 200, "OK");
            return;
        }
        if ("finish".equals(hanhDong)) {
            daDong = true;
            try {
                phanHoi(ex, 200, "OK");
            } finally {
                boDieuPhoi.execute(khiKetThuc);
            }
            return;
        }
        if (!Set.of("scan", "bind").contains(hanhDong)) {
            phanHoi(ex, 404, "");
            return;
        }
        xuLyQuetHoacGan(ex, hanhDong, thamSo);
    }

    private void xuLyQuetHoacGan(HttpExchange ex, String hanhDong, Map<String, String> thamSo) throws IOException {
        String maLuot = thamSo.getOrDefault("id", "");
        String maQuet = thamSo.getOrDefault("code", "").strip();
        String maSPGan = thamSo.getOrDefault("sku", "").strip();
        boolean hopLeThamSo = maLuot.matches("[a-f0-9]{32}")
                && !maQuet.isBlank() && maQuet.length() <= 128
                && maSPGan.length() <= 20
                && ("bind".equals(hanhDong) ? !maSPGan.isBlank() : maSPGan.isEmpty());
        if (!hopLeThamSo) {
            phanHoi(ex, 400, "Dữ liệu mã quét không hợp lệ.");
            return;
        }

        BienNhanQuet truocDo = lichSuBienNhan.get(maLuot);
        if (truocDo != null) {
            if (!truocDo.hanhDong.equals(hanhDong)
                    || !truocDo.maQuet.equals(maQuet)
                    || !truocDo.maSPGan.equals(maSPGan)) {
                phanHoi(ex, 409, "Mã lượt quét đã được sử dụng cho dữ liệu khác.");
                return;
            }
            phanHoi(ex, 200, truocDo.ketQua);
            return;
        }

        if ("bind".equals(hanhDong) && !maQuet.equals(maChoGan)) {
            phanHoi(ex, 409, "Vui lòng quét lại tem cần gắn sản phẩm.");
            return;
        }
        if (lichSuBienNhan.size() >= GIOI_HAN_LUOT_QUET) {
            phanHoi(ex, 409, "Phiên đã đạt giới hạn lượt quét. Đóng phiên và mở lại để tiếp tục.");
            return;
        }

        String ketQua = goiBoXuLyAnToan(maQuet, maSPGan);
        if (ketQua == null) {
            return;
        }
        boolean chuaKhop = ketQua.startsWith("UNKNOWN\n");
        maChoGan = chuaKhop ? maQuet : null;
        lichSuBienNhan.put(maLuot, new BienNhanQuet(hanhDong, maQuet, maSPGan, ketQua));
        thongBaoQuay(chuaKhop
                ? ("Tem " + maQuet + " chưa khớp mã SP/Model — chờ chọn sản phẩm trên điện thoại.")
                : ketQua);
        phanHoi(ex, 200, ketQua);
    }

    private String goiBoXuLyAnToan(String maQuet, String maSPGan) {
        FutureTask<String> tacVu = new FutureTask<>(() -> {
            if (daDong) {
                throw new IllegalStateException("Phiên quét đã đóng.");
            }
            return boXuLy.xuLy(maQuet, maSPGan);
        });
        boDieuPhoi.execute(tacVu);
        try {
            return tacVu.get(THOI_GIAN_CHO_GIAY, TimeUnit.SECONDS);
        } catch (ExecutionException ex) {
            Throwable goc = ex.getCause();
            return "Chưa thêm vào giỏ. " + Objects.toString(goc != null ? goc.getMessage() : null, "Vui lòng kiểm tra tại quầy.");
        } catch (TimeoutException ex) {
            tacVu.cancel(true);
            return "Chưa thêm vào giỏ. Quầy phản hồi quá thời gian chờ.";
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    private void phucVuTapTinWeb(HttpExchange ex, String hanhDong) throws IOException {
        String tenTep = switch (hanhDong) {
            case "" -> "index.html";
            case "scan.js", "decoder.js" -> hanhDong;
            default -> null;
        };
        if (tenTep == null) {
            phanHoi(ex, 404, "");
            return;
        }
        String noiDung = taiTaiNguyenWeb(tenTep);
        if (noiDung == null) {
            phanHoi(ex, 500, "Thiếu tệp giao diện điện thoại (/quetma/" + tenTep + ").");
            return;
        }
        ex.getResponseHeaders().set("Content-Type",
                tenTep.endsWith(".js") ? "text/javascript; charset=utf-8" : "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'self'; img-src 'self' blob: data:; media-src 'self' blob:; style-src 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'");
        phanHoi(ex, 200, noiDung);
    }

    private static String taiTaiNguyenWeb(String tenTep) throws IOException {
        try (InputStream in = DichVuQuetMaDienThoai.class.getResourceAsStream("/quetma/" + tenTep)) {
            if (in != null) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        Path duPhong = Path.of("resources", "quetma", tenTep);
        if (Files.isRegularFile(duPhong)) {
            return Files.readString(duPhong, StandardCharsets.UTF_8);
        }
        return null;
    }

    private static Map<String, String> tachFormUrlEncoded(String duLieu) {
        Map<String, String> ketQua = new HashMap<>();
        if (duLieu == null || duLieu.isEmpty()) {
            return ketQua;
        }
        for (String phan : duLieu.split("&")) {
            String[] cap = phan.split("=", 2);
            if (cap.length == 2) {
                ketQua.put(cap[0], URLDecoder.decode(cap[1], StandardCharsets.UTF_8));
            }
        }
        return ketQua;
    }

    private void thongBaoQuay(String noiDung) {
        boDieuPhoi.execute(() -> {
            if (!daDong) {
                khiCoTrangThai.accept(noiDung);
            }
        });
    }

    private static void phanHoi(HttpExchange ex, int maHttp, String noiDung) throws IOException {
        byte[] bytes = noiDung.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().putIfAbsent("Content-Type", List.of("text/plain; charset=utf-8"));
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.getResponseHeaders().set("Referrer-Policy", "no-referrer");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.sendResponseHeaders(maHttp, bytes.length);
        ex.getResponseBody().write(bytes);
    }

    @Override
    public void close() {
        daDong = true;
        CompletableFuture.runAsync(() -> mayChu.stop(0));
    }
}
