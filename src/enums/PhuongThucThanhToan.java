package enums;

/**
 * Phuong thuc thanh toan hoa don tai quay (khop CHECK trong dbo.HoaDon).
 */
public enum PhuongThucThanhToan {
    TIEN_MAT("Tiền mặt"),
    CHUYEN_KHOAN("Chuyển khoản");

    private final String tenHienThi;

    PhuongThucThanhToan(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    public static PhuongThucThanhToan tuCSDL(String giaTri) {
        if (giaTri != null) {
            for (PhuongThucThanhToan pt : values()) {
                if (pt.name().equalsIgnoreCase(giaTri.trim())
                        || pt.tenHienThi.equalsIgnoreCase(giaTri.trim())) {
                    return pt;
                }
            }
        }
        throw new IllegalArgumentException("Phương thức thanh toán không hợp lệ: " + giaTri);
    }

    @Override
    public String toString() {
        return tenHienThi;
    }
}
