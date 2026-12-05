package enums;

/**
 * Trạng thái phân công ca làm việc (khớp CHECK CONSTRAINT CK_PC_TrangThai trong dbo.PhanCongCa).
 */
public enum TrangThaiPhanCong {
    DA_PHAN_CONG("Đã phân công"),
    DA_HUY("Đã hủy");

    private final String tenHienThi;

    TrangThaiPhanCong(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    public static TrangThaiPhanCong tuCSDL(String giaTri) {
        if (giaTri != null) {
            for (TrangThaiPhanCong tt : values()) {
                if (tt.name().equalsIgnoreCase(giaTri.trim())
                        || tt.tenHienThi.equalsIgnoreCase(giaTri.trim())) {
                    return tt;
                }
            }
        }
        throw new IllegalArgumentException("Trạng thái phân công không hợp lệ: " + giaTri);
    }

    @Override
    public String toString() {
        return tenHienThi;
    }
}
