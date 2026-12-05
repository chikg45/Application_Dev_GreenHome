package util;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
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
 * Máy chủ HTTP cục bộ (chỉ lắng nghe 127.0.0.1) phục vụ quét Mã sản phẩm & Serial/IMEI bằng Webcam laptop.
 * Không phụ thuộc thư viện ngoài và tách biệt hoàn toàn khỏi tầng giao diện Swing.
 */
public final class DichVuQuetWebcam implements AutoCloseable {

    /** Callback xử lý mã quét kèm chế độ ("auto", "product", "serial", "bind"). */
    @FunctionalInterface
    public interface BoXuLyMaQuet {
        String xuLy(String maQuet, String ganVoiMaSP, String cheDo) throws Exception;
    }

    private record BienNhanQuet(String hanhDong, String maQuet, String maSPGan, String cheDo, String ketQua) {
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

    private String maPhienTrinhDuyet;
    private String maChoGan;
    private volatile boolean daDong;

    public DichVuQuetWebcam(BoXuLyMaQuet boXuLy,
                            Consumer<String> khiCoTrangThai,
                            Runnable khiKetThuc,
                            Executor boDieuPhoi) throws IOException {
        this.boXuLy = Objects.requireNonNull(boXuLy, "Bộ xử lý mã quét không được null.");
        this.khiCoTrangThai = khiCoTrangThai != null ? khiCoTrangThai : s -> { };
        this.khiKetThuc = khiKetThuc != null ? khiKetThuc : () -> { };
        this.boDieuPhoi = boDieuPhoi != null ? boDieuPhoi : Runnable::run;
        this.duongDan = "/" + taoMaPhienNgauNhien() + "/";

        InetAddress loopback = InetAddress.getLoopbackAddress();
        this.mayChu = HttpServer.create(new InetSocketAddress(loopback, 0), 8);
        this.diaChi = URI.create("http://" + loopback.getHostAddress() + ":"
                + mayChu.getAddress().getPort() + duongDan);
        this.mayChu.createContext(duongDan, this::xuLyYeuCau);
        this.mayChu.start();
    }

    /** Trả về địa chỉ 127.0.0.1 của phiên quét Webcam hiện tại. */
    public URI getDiaChi() {
        return diaChi;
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
            phanHoi(ex, 403, "Phiên quét Webcam không hợp lệ hoặc đã đóng.");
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
        String khoaPhien = thamSo.getOrDefault("device", "");
        if (!khoaPhien.matches("[a-f0-9]{32}")) {
            phanHoi(ex, 403, "Thiếu mã định danh phiên trình duyệt.");
            return;
        }

        if ("pair".equals(hanhDong) && maPhienTrinhDuyet == null) {
            maPhienTrinhDuyet = khoaPhien;
            thongBaoQuay("Webcam laptop đã sẵn sàng nhận Mã SP & Serial/IMEI.");
        }
        if (!khoaPhien.equals(maPhienTrinhDuyet)) {
            phanHoi(ex, 409, "Phiên quét đang được mở ở một tab trình duyệt khác.");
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
        if (!Set.of("scan", "bind", "serial").contains(hanhDong)) {
            phanHoi(ex, 404, "");
            return;
        }
        xuLyQuetHoacGan(ex, hanhDong, thamSo);
    }

    private void xuLyQuetHoacGan(HttpExchange ex, String hanhDong, Map<String, String> thamSo) throws IOException {
        String maLuot = thamSo.getOrDefault("id", "");
        String maQuet = thamSo.getOrDefault("code", "").strip();
        String maSPGan = thamSo.getOrDefault("sku", "").strip();
        String cheDo = switch (hanhDong) {
            case "bind" -> "bind";
            case "serial" -> "serial";
            default -> {
                String m = thamSo.getOrDefault("mode", "auto").strip().toLowerCase(Locale.ROOT);
                yield Set.of("auto", "product", "serial").contains(m) ? m : "";
            }
        };

        boolean hopLe = maLuot.matches("[a-f0-9]{32}")
                && !maQuet.isBlank() && maQuet.length() <= 128
                && maSPGan.length() <= 20
                && !cheDo.isEmpty()
                && ("bind".equals(hanhDong) ? !maSPGan.isBlank()
                        : ("serial".equals(hanhDong) || maSPGan.isEmpty()));
        if (!hopLe) {
            phanHoi(ex, 400, "Dữ liệu mã quét không hợp lệ.");
            return;
        }

        BienNhanQuet truocDo = lichSuBienNhan.get(maLuot);
        if (truocDo != null) {
            if (!truocDo.hanhDong.equals(hanhDong) || !truocDo.maQuet.equals(maQuet)
                    || !truocDo.maSPGan.equals(maSPGan) || !truocDo.cheDo.equals(cheDo)) {
                phanHoi(ex, 409, "Mã lượt quét đã dùng cho dữ liệu khác.");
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
            phanHoi(ex, 409, "Phiên đã đạt giới hạn lượt quét. Đóng và mở lại Webcam để tiếp tục.");
            return;
        }

        String ketQua = goiBoXuLyAnToan(maQuet, maSPGan, cheDo);
        if (ketQua == null) {
            return;
        }
        boolean chuaKhop = ketQua.startsWith("UNKNOWN\n");
        maChoGan = chuaKhop ? maQuet : null;
        lichSuBienNhan.put(maLuot, new BienNhanQuet(hanhDong, maQuet, maSPGan, cheDo, ketQua));
        thongBaoQuay(chuaKhop
                ? ("Tem " + maQuet + " chưa khớp mã SP/Model — chờ chọn sản phẩm hoặc gán Serial trên trình duyệt.")
                : ketQua);
        phanHoi(ex, 200, ketQua);
    }

    private String goiBoXuLyAnToan(String maQuet, String maSPGan, String cheDo) {
        FutureTask<String> tacVu = new FutureTask<>(() -> {
            if (daDong) {
                throw new IllegalStateException("Phiên quét đã đóng.");
            }
            return boXuLy.xuLy(maQuet, maSPGan, cheDo);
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
            phanHoi(ex, 500, "Thiếu tệp giao diện Webcam (/quetma/" + tenTep + ").");
            return;
        }
        ex.getResponseHeaders().set("Content-Type",
                tenTep.endsWith(".js") ? "text/javascript; charset=utf-8" : "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'self'; media-src 'self' blob:; style-src 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'");
        phanHoi(ex, 200, noiDung);
    }

    private static String taiTaiNguyenWeb(String tenTep) throws IOException {
        try (InputStream in = DichVuQuetWebcam.class.getResourceAsStream("/quetma/" + tenTep)) {
            if (in != null) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        Path duPhong = Path.of("resources", "quetma", tenTep);
        return Files.isRegularFile(duPhong) ? Files.readString(duPhong, StandardCharsets.UTF_8) : null;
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
