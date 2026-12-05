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

    /** Tải ảnh VietQR từ URL và thu nhỏ về chiều rộng mong muốn (pixel). */
    public static ImageIcon taiIcon(String urlStr, int chieuRong) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
        conn.setConnectTimeout(4000);
        conn.setReadTimeout(5000);
        conn.setRequestProperty("User-Agent", "GreenHomePOS/1.0");
        if (conn.getResponseCode() != 200) {
            return null;
        }
        byte[] duLieu;
        try (InputStream in = conn.getInputStream()) {
            duLieu = in.readAllBytes();
        } finally {
            conn.disconnect();
        }
        BufferedImage anhGoc = giaiMaAnhVietQR(duLieu);
        return (anhGoc == null) ? null : thuNhoAnh(anhGoc, chieuRong);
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
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(anhGoc, 0, 0, chieuRong, chieuCao, null);
        g2.dispose();
        return new ImageIcon(anhNho);
    }
}
