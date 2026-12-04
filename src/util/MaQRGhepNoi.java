package util;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;

/**
 * Tiện ích sinh ảnh mã QR chuẩn ISO/IEC 18004 (Model 2, Version 4-L, 33x33 module) thuần Java,
 * không phụ thuộc thư viện ngoài. Dùng để tạo mã QR ghép nối điện thoại qua mạng Wi-Fi / LAN.
 */
public final class MaQRGhepNoi {

    private static final int KICH_THUOC = 33;
    private static final int SO_BYTE_DU_LIEU = 80;
    private static final int SO_BYTE_SUA_LOI = 20;
    private static final int DO_DAI_TOI_DA = 78;
    private static final int MA_DINH_DANG_L_MASK0 = 0x77C4;

    private final boolean[][] oDen = new boolean[KICH_THUOC][KICH_THUOC];
    private final boolean[][] oCoDinh = new boolean[KICH_THUOC][KICH_THUOC];

    private MaQRGhepNoi() {
    }

    /**
     * Vẽ ảnh mã QR kích thước sắc nét cho chuỗi URI ASCII (tối đa 78 byte).
     */
    public static BufferedImage ve(String uri) {
        return ve(uri, 6);
    }

    /**
     * Vẽ ảnh mã QR với tỷ lệ phóng tùy chỉnh (số pixel mỗi ô vuông).
     */
    public static BufferedImage ve(String uri, int tyLe) {
        if (uri == null || uri.isBlank()) {
            throw new IllegalArgumentException("Địa chỉ ghép nối không được trống.");
        }
        int scale = Math.max(2, tyLe);
        MaQRGhepNoi qr = new MaQRGhepNoi();
        qr.veMauCoDinh();
        qr.dienDuLieu(taoTuMa(uri));

        int le = 4;
        int chieuRong = (KICH_THUOC + 2 * le) * scale;
        BufferedImage anh = new BufferedImage(chieuRong, chieuRong, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = anh.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, chieuRong, chieuRong);
            g.setColor(Color.BLACK);
            for (int y = 0; y < KICH_THUOC; y++) {
                for (int x = 0; x < KICH_THUOC; x++) {
                    if (qr.oDen[y][x]) {
                        g.fillRect((x + le) * scale, (y + le) * scale, scale, scale);
                    }
                }
            }
        } finally {
            g.dispose();
        }
        return anh;
    }

    private void danhDau(int x, int y, boolean laDen) {
        if (x >= 0 && y >= 0 && x < KICH_THUOC && y < KICH_THUOC) {
            oCoDinh[y][x] = true;
            oDen[y][x] = laDen;
        }
    }

    private void veGocDinhVi(int tamX, int tamY) {
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                int banKinh = Math.max(Math.abs(dx), Math.abs(dy));
                danhDau(tamX + dx, tamY + dy, banKinh != 2 && banKinh != 4);
            }
        }
    }

    private void veMauCoDinh() {
        for (int i = 0; i < KICH_THUOC; i++) {
            danhDau(6, i, i % 2 == 0);
            danhDau(i, 6, i % 2 == 0);
        }
        veGocDinhVi(3, 3);
        veGocDinhVi(KICH_THUOC - 4, 3);
        veGocDinhVi(3, KICH_THUOC - 4);

        // Mẫu căn chỉnh (Alignment Pattern) của Version 4 tại (26, 26)
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                danhDau(26 + dx, 26 + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
            }
        }

        // Bit thông tin định dạng (ECC mức L + Mask 0, đã tính BCH và XOR)
        for (int i = 0; i < 15; i++) {
            boolean bit = ((MA_DINH_DANG_L_MASK0 >>> i) & 1) != 0;
            if (i < 8) {
                danhDau(8, i < 6 ? i : i + 1, bit);
                danhDau(KICH_THUOC - 1 - i, 8, bit);
            } else {
                danhDau(i == 8 ? 7 : 14 - i, 8, bit);
                danhDau(8, KICH_THUOC - 15 + i, bit);
            }
        }
        danhDau(8, KICH_THUOC - 8, true);
    }

    private void dienDuLieu(int[] tuMa) {
        int viTriBit = 0;
        boolean diLen = true;
        for (int cotPhai = KICH_THUOC - 1; cotPhai > 0; cotPhai -= 2) {
            if (cotPhai == 6) {
                cotPhai--;
            }
            for (int hang = 0; hang < KICH_THUOC; hang++) {
                for (int dx = 0; dx < 2; dx++) {
                    int y = diLen ? (KICH_THUOC - 1 - hang) : hang;
                    int x = cotPhai - dx;
                    if (oCoDinh[y][x]) {
                        continue;
                    }
                    boolean bit = viTriBit < tuMa.length * 8
                            && ((tuMa[viTriBit / 8] >>> (7 - (viTriBit % 8))) & 1) != 0;
                    oDen[y][x] = bit ^ ((x + y) % 2 == 0);
                    viTriBit++;
                }
            }
            diLen = !diLen;
        }
    }

    private static int nhanGalois(int a, int b) {
        int ketQua = 0;
        while (b != 0) {
            if ((b & 1) != 0) {
                ketQua ^= a;
            }
            b >>>= 1;
            a <<= 1;
            if (a >= 256) {
                a ^= 0x11D;
            }
        }
        return ketQua;
    }

    private static int[] taoTuMa(String vanBan) {
        byte[] duLieu = vanBan.getBytes(StandardCharsets.US_ASCII);
        if (duLieu.length > DO_DAI_TOI_DA) {
            throw new IllegalArgumentException("Địa chỉ ghép nối quá dài (tối đa 78 ký tự).");
        }
        int[] tuMa = new int[SO_BYTE_DU_LIEU + SO_BYTE_SUA_LOI];
        // Chế độ Byte (0100) + độ dài 8 bit
        tuMa[0] = 0x40 | (duLieu.length >>> 4);
        tuMa[1] = (duLieu.length & 0x0F) << 4;
        for (int i = 0; i < duLieu.length; i++) {
            int b = duLieu[i] & 0xFF;
            tuMa[i + 1] |= b >>> 4;
            tuMa[i + 2] = (b & 0x0F) << 4;
        }
        for (int i = duLieu.length + 2; i < SO_BYTE_DU_LIEU; i++) {
            tuMa[i] = ((i - duLieu.length) % 2 == 0) ? 0xEC : 0x11;
        }

        // Tính đa thức sinh Reed-Solomon bậc 20
        int[] daThucSinh = {1};
        int nghiem = 1;
        for (int i = 0; i < SO_BYTE_SUA_LOI; i++) {
            int[] tiepTheo = new int[daThucSinh.length + 1];
            for (int j = 0; j < daThucSinh.length; j++) {
                tiepTheo[j] ^= daThucSinh[j];
                tiepTheo[j + 1] ^= nhanGalois(daThucSinh[j], nghiem);
            }
            daThucSinh = tiepTheo;
            nghiem = nhanGalois(nghiem, 2);
        }

        int[] tam = tuMa.clone();
        for (int i = 0; i < SO_BYTE_DU_LIEU; i++) {
            int heSoDau = tam[i];
            for (int j = 0; j < daThucSinh.length; j++) {
                tam[i + j] ^= nhanGalois(heSoDau, daThucSinh[j]);
            }
        }
        System.arraycopy(tam, SO_BYTE_DU_LIEU, tuMa, SO_BYTE_DU_LIEU, SO_BYTE_SUA_LOI);
        return tuMa;
    }
}
