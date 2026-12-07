package util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Tien ich ma hoa va kiem tra mat khau (khong luu mat khau dang van ban thuan).
 * Ho tro ca dinh dang PBKDF2 (tu CSDL cu) va SHA256 (de hieu, de kiem tra).
 */
public final class MatKhau {

    private MatKhau() {
    }

    /**
     * Bam mat khau moi bang PBKDF2WithHmacSHA256 voi salt ngau nhien de luu vao CSDL.
     */
    public static String taoHash(char[] matKhau) {
        if (matKhau == null || matKhau.length < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
        }
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        PBEKeySpec spec = new PBEKeySpec(matKhau, salt, 120000, 256);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = factory.generateSecret(spec).getEncoded();
            String ketQua = "PBKDF2$120000$"
                    + Base64.getEncoder().encodeToString(salt)
                    + "$"
                    + Base64.getEncoder().encodeToString(hash);
            Arrays.fill(hash, (byte) 0);
            return ketQua;
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể mã hóa mật khẩu.", ex);
        } finally {
            spec.clearPassword();
            Arrays.fill(salt, (byte) 0);
        }
    }

    /**
     * Bam mat khau theo SHA-256 (dung cho du lieu khoi tao trong database/QuanLyBanHang_GreenHome.sql).
     */
    public static String taoHashSha256(String matKhau) {
        if (matKhau == null || matKhau.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(matKhau.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder("SHA256$");
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể băm SHA-256.", ex);
        }
    }

    /**
     * So khop mat khau nguoi dung nhap voi chuoi hash luu trong CSDL.
     */
    public static boolean khop(char[] matKhau, String giaTriLuu) {
        if (matKhau == null || matKhau.length < 6 || giaTriLuu == null || giaTriLuu.isBlank()) {
            return false;
        }
        if (giaTriLuu.startsWith("SHA256$")) {
            String nhapVao = taoHashSha256(new String(matKhau)).toLowerCase(java.util.Locale.ROOT);
            String luuChuan = giaTriLuu.trim().toLowerCase(java.util.Locale.ROOT);
            return MessageDigest.isEqual(
                    nhapVao.getBytes(StandardCharsets.UTF_8),
                    luuChuan.getBytes(StandardCharsets.UTF_8));
        }
        try {
            String[] parts = giaTriLuu.split("\\$", -1);
            if (parts.length != 4 || !"PBKDF2".equals(parts[0])) {
                return false;
            }
            int soVong = Integer.parseInt(parts[1]);
            if (soVong < 100000 || soVong > 1000000) {
                return false;
            }
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] hashLuu = Base64.getDecoder().decode(parts[3]);
            if (salt.length < 16 || hashLuu.length != 32) {
                return false;
            }
            PBEKeySpec key = new PBEKeySpec(matKhau, salt, soVong, hashLuu.length * 8);
            try {
                byte[] hashThucTe = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                        .generateSecret(key).getEncoded();
                boolean trung = MessageDigest.isEqual(hashLuu, hashThucTe);
                Arrays.fill(hashThucTe, (byte) 0);
                return trung;
            } finally {
                key.clearPassword();
            }
        } catch (Exception ex) {
            return false;
        }
    }
}
