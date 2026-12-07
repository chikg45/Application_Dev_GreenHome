package enums;

/**
 * Trang thai don hang (khop CHECK CONSTRAINT trong dbo.DonHang).
 */
public enum TrangThaiDonHang {
    CHO_XAC_NHAN("Chờ xác nhận"),
    DA_XAC_NHAN("Đã xác nhận"),
    DANG_XU_LY("Đang xử lý"),
    DANG_GIAO("Đang giao"),
    HOAN_THANH("Hoàn thành"),
    DA_HUY("Đã hủy");

    private final String tenHienThi;

    TrangThaiDonHang(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    public static TrangThaiDonHang tuCSDL(String giaTri) {
        if (giaTri != null) {
            for (TrangThaiDonHang tt : values()) {
                if (tt.name().equalsIgnoreCase(giaTri.trim())
                        || tt.tenHienThi.equalsIgnoreCase(giaTri.trim())) {
                    return tt;
                }
            }
        }
        throw new IllegalArgumentException("Trạng thái đơn hàng không hợp lệ: " + giaTri);
    }

    @Override
    public String toString() {
        return tenHienThi;
    }
}
