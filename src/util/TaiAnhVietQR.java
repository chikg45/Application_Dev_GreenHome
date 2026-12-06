package util;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

/**
 * Tiện ích tải và giải mã ảnh mã VietQR (SVG/PNG) từ img.vietqr.io để hiển thị trên màn hình Thanh toán.
 * Tách riêng khỏi ThanhToanPanel để tầng UI chỉ tập trung bố cục giao diện.
 */
public final class TaiAnhVietQR {

    private TaiAnhVietQR() {
    }

    /** Đọc PNG từ API hiện có, xác minh nội dung thanh toán trước khi hiển thị. */
    public static ImageIcon tuPng(byte[] png, int chieuRong, String bin, String stk,
            BigDecimal soTien, String noiDung) throws Exception {
        BufferedImage anh = ImageIO.read(new ByteArrayInputStream(png));
        return taoIconDaKiemTra(anh, chieuRong, bin, stk, soTien, noiDung);
    }

    /** Dự phòng Quick Link SVG/PNG từ VCL. Không hiển thị ảnh nếu không giải mã đúng. */
    public static ImageIcon taiIcon(String urlStr, int chieuRong, String bin, String stk,
            BigDecimal soTien, String noiDung) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
        conn.setConnectTimeout(4000);
        conn.setReadTimeout(5000);
        conn.setRequestProperty("User-Agent", "GreenHomePOS/1.0");
        try {
            if (conn.getResponseCode() != 200) {
                throw new IllegalStateException("Quick Link VietQR phản hồi HTTP " + conn.getResponseCode());
            }
            try (InputStream in = conn.getInputStream()) {
                byte[] duLieu = in.readNBytes(4 * 1024 * 1024 + 1);
                if (duLieu.length > 4 * 1024 * 1024) {
                    throw new IllegalStateException("Ảnh VietQR quá lớn.");
                }
                return taoIconDaKiemTra(giaiMaAnhVietQR(duLieu), chieuRong, bin, stk, soTien, noiDung);
            }
        } finally {
            conn.disconnect();
        }
    }

    /** Xác minh chính xác trường TLV của VietQR; không chỉ tìm chuỗi con. */
    public static boolean khopNoiDung(String qr, String bin, String stk, BigDecimal soTien, String noiDung) {
        try {
            Map<String, String> goc = docTlv(qr);
            Map<String, String> nguoiNhan = docTlv(goc.get("38"));
            Map<String, String> tk = docTlv(nguoiNhan.get("01"));
            Map<String, String> boSung = docTlv(goc.get("62"));
            BigDecimal tien = soTien == null || soTien.signum() < 0
                    ? BigDecimal.ZERO : soTien.setScale(0, RoundingMode.HALF_UP);
            return "A000000727".equals(nguoiNhan.get("00"))
                    && "QRIBFTTA".equals(nguoiNhan.get("02"))
                    && bin.equals(tk.get("00")) && stk.equals(tk.get("01"))
                    && "704".equals(goc.get("53"))
                    && tien.compareTo(new BigDecimal(goc.get("54"))) == 0
                    && noiDung.equals(boSung.get("08"));
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static Map<String, String> docTlv(String chuoi) {
        Map<String, String> ds = new HashMap<>();
        for (int i = 0; i < chuoi.length();) {
            if (i + 4 > chuoi.length()) throw new IllegalArgumentException("TLV thiếu.");
            String tag = chuoi.substring(i, i + 2);
            int dai = Integer.parseInt(chuoi.substring(i + 2, i + 4));
            i += 4;
            if (dai < 0 || i + dai > chuoi.length() || ds.containsKey(tag))
                throw new IllegalArgumentException("TLV không hợp lệ.");
            ds.put(tag, chuoi.substring(i, i + dai));
            i += dai;
        }
        return ds;
    }

    private static ImageIcon taoIconDaKiemTra(BufferedImage anh, int chieuRong,
            String bin, String stk, BigDecimal soTien, String noiDung) {
        if (anh == null || !khopNoiDung(MayQuetCamera.giaiMaHinhAnh(anh), bin, stk, soTien, noiDung)) {
            throw new IllegalStateException("Ảnh VietQR không khớp tài khoản, số tiền hoặc nội dung.");
        }
        return thuNhoAnh(anh, chieuRong);
    }

    private static BufferedImage giaiMaAnhVietQR(byte[] duLieu) throws Exception {
        if (duLieu == null || duLieu.length == 0) {
            return null;
        }
        String dau = new String(duLieu, 0, Math.min(duLieu.length, 64), StandardCharsets.UTF_8).trim();
        if (!dau.startsWith("<")) {
            return ImageIO.read(new ByteArrayInputStream(duLieu));
        }

        String svg = new String(duLieu, StandardCharsets.UTF_8);
        BufferedImage nen = docAnhBase64TrongSvg(svg, "data:image/png;base64,");
        int rong = (nen != null) ? nen.getWidth() : 540;
        int cao = (nen != null) ? nen.getHeight() : 640;

        BufferedImage ketQua = new BufferedImage(rong, cao, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = ketQua.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, rong, cao);
        if (nen != null) {
            g2.drawImage(nen, 0, 0, null);
        }
        veMaQRTuSvg(g2, svg);
        veChuDuoiQR(g2, svg);
        g2.dispose();
        return ketQua;
    }

    private static BufferedImage docAnhBase64TrongSvg(String svg, String moc) throws Exception {
        int batDau = svg.indexOf(moc);
        if (batDau < 0) {
            return null;
        }
        int viTriBase64 = batDau + moc.length();
        int ketThuc = svg.indexOf('"', viTriBase64);
        if (ketThuc < 0) {
            return null;
        }
        byte[] bytes = Base64.getDecoder().decode(svg.substring(viTriBase64, ketThuc));
        return ImageIO.read(new ByteArrayInputStream(bytes));
    }

    private static void veMaQRTuSvg(Graphics2D g2, String svg) throws Exception {
        Matcher mTransform = Pattern.compile(
                "translate\\(([0-9.]+)[\\s,]+([0-9.]+)\\)\\s*scale\\(([0-9.]+)\\)").matcher(svg);
        Matcher mPath = Pattern.compile("<path[^>]*d=\"([^\"]+)\"").matcher(svg);
        if (!mTransform.find() || !mPath.find()) {
            return;
        }
        double tx = Double.parseDouble(mTransform.group(1));
        double ty = Double.parseDouble(mTransform.group(2));
        double scale = Double.parseDouble(mTransform.group(3));

        AffineTransform goc = g2.getTransform();
        g2.translate(tx, ty);
        g2.scale(scale, scale);

        g2.setColor(Color.BLACK);
        Matcher mO = Pattern.compile("M([0-9.]+)\\s+([0-9.]+)h([0-9.]+)v([0-9.]+)").matcher(mPath.group(1));
        while (mO.find()) {
            double x = Double.parseDouble(mO.group(1));
            double y = Double.parseDouble(mO.group(2));
            double w = Double.parseDouble(mO.group(3));
            double h = Double.parseDouble(mO.group(4));
            g2.fill(new Rectangle2D.Double(x, y, w, h));
        }

        g2.setTransform(goc);
        Matcher mLogo = Pattern.compile(
                "id=\"vietqr-logo\"[^>]*x=\"([0-9.]+)\"[^>]*y=\"([0-9.]+)\"[^>]*width=\"([0-9.]+)\"[^>]*height=\"([0-9.]+)\"")
                .matcher(svg);
        BufferedImage logo = docAnhBase64TrongSvg(svg, "data:image/jpeg;base64,");
        if (mLogo.find() && logo != null) {
            int lx = (int) Math.round(tx + Double.parseDouble(mLogo.group(1)) * scale);
            int ly = (int) Math.round(ty + Double.parseDouble(mLogo.group(2)) * scale);
            int lw = (int) Math.round(Double.parseDouble(mLogo.group(3)) * scale);
            int lh = (int) Math.round(Double.parseDouble(mLogo.group(4)) * scale);
            g2.setColor(Color.WHITE);
            g2.fillRect(lx, ly, lw, lh);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(logo, lx, ly, lw, lh, null);
        }
    }

    private static void veChuDuoiQR(Graphics2D g2, String svg) {
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Matcher mText = Pattern.compile(
                "<text[^>]*x=\"([0-9.]+)\"[^>]*y=\"([0-9.]+)\"[^>]*>([^<]+)</text>").matcher(svg);
        int dong = 0;
        while (mText.find()) {
            int x = (int) Math.round(Double.parseDouble(mText.group(1)));
            int y = (int) Math.round(Double.parseDouble(mText.group(2)));
            String noiDung = mText.group(3).trim();
            g2.setFont(new Font("Segoe UI", dong == 0 ? Font.BOLD : Font.PLAIN, 16));
            g2.setColor(new Color(15, 23, 42));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(noiDung, x - fm.stringWidth(noiDung) / 2, y);
            dong++;
        }
    }

    private static ImageIcon thuNhoAnh(BufferedImage anhGoc, int chieuRong) {
        int chieuCao = (int) Math.round((double) anhGoc.getHeight() * chieuRong / anhGoc.getWidth());
        BufferedImage anhNho = new BufferedImage(chieuRong, chieuCao, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = anhNho.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.drawImage(anhGoc, 0, 0, chieuRong, chieuCao, null);
        g2.dispose();
        return new ImageIcon(anhNho);
    }
}
