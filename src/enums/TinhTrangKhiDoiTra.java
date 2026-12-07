package enums;

/**
 * Tinh trang san pham khi tiep nhan doi/tra (khop CHECK trong dbo.ChiTietPhieuDoiTra).
 */
public enum TinhTrangKhiDoiTra {
    CON_NGUYEN_VEN("Còn nguyên vẹn"),
    LOI_KY_THUAT("Lỗi kỹ thuật"),
    HU_HONG("Hư hỏng");

    private final String tenHienThi;

    TinhTrangKhiDoiTra(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    public static TinhTrangKhiDoiTra tuCSDL(String giaTri) {
        if (giaTri != null) {
            for (TinhTrangKhiDoiTra tt : values()) {
                if (tt.name().equalsIgnoreCase(giaTri.trim())
                        || tt.tenHienThi.equalsIgnoreCase(giaTri.trim())) {
                    return tt;
                }
            }
        }
        throw new IllegalArgumentException("Tình trạng khi đổi/trả không hợp lệ: " + giaTri);
    }

    @Override
    public String toString() {
        return tenHienThi;
    }
}
