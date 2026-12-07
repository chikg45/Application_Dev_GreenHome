package enums;

/**
 * Hinh thuc giam gia cua chuong trinh khuyen mai (khop CHECK trong dbo.KhuyenMai).
 */
public enum LoaiGiam {
    PHAN_TRAM("Phần trăm (%)"),
    SO_TIEN("Số tiền (VNĐ)");

    private final String tenHienThi;

    LoaiGiam(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    public static LoaiGiam tuCSDL(String giaTri) {
        if (giaTri != null) {
            for (LoaiGiam lg : values()) {
                if (lg.name().equalsIgnoreCase(giaTri.trim())
                        || lg.tenHienThi.equalsIgnoreCase(giaTri.trim())) {
                    return lg;
                }
            }
        }
        throw new IllegalArgumentException("Loại giảm giá không hợp lệ: " + giaTri);
    }

    @Override
    public String toString() {
        return tenHienThi;
    }
}
