package enums;

/**
 * Hai vai tro su dung he thong theo bao cao Green Home va bang dbo.TaiKhoan.
 */
public enum VaiTro {
    QUAN_LY("Quản lý"),
    NHAN_VIEN_BAN_HANG("Nhân viên bán hàng");

    private final String tenHienThi;

    VaiTro(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    public static VaiTro tuCSDL(String giaTri) {
        if (giaTri != null) {
            for (VaiTro vt : values()) {
                if (vt.name().equalsIgnoreCase(giaTri.trim())
                        || vt.tenHienThi.equalsIgnoreCase(giaTri.trim())) {
                    return vt;
                }
            }
        }
        throw new IllegalArgumentException("Vai trò không hợp lệ: " + giaTri);
    }

    @Override
    public String toString() {
        return tenHienThi;
    }
}
