package enums;

/**
 * Trang thai phe duyet phieu doi/tra (khop CHECK CONSTRAINT trong dbo.PhieuDoiTra).
 */
public enum TrangThaiDuyet {
    CHO_DUYET("Chờ duyệt"),
    DA_DUYET("Đã duyệt"),
    TU_CHOI("Từ chối");

    private final String tenHienThi;

    TrangThaiDuyet(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    public static TrangThaiDuyet tuCSDL(String giaTri) {
        if (giaTri != null) {
            for (TrangThaiDuyet tt : values()) {
                if (tt.name().equalsIgnoreCase(giaTri.trim())
                        || tt.tenHienThi.equalsIgnoreCase(giaTri.trim())) {
                    return tt;
                }
            }
        }
        throw new IllegalArgumentException("Trạng thái duyệt không hợp lệ: " + giaTri);
    }

    @Override
    public String toString() {
        return tenHienThi;
    }
}
