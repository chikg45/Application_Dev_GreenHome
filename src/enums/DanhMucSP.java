package enums;

/**
 * Bảy danh mục sản phẩm cố định khớp bảng dbo.DanhMuc (DM001..DM007).
 */
public enum DanhMucSP {
    DIEN_THOAI("DM001", "Điện thoại"),
    LAPTOP("DM002", "Laptop"),
    TIVI("DM003", "Tivi"),
    TU_LANH("DM004", "Tủ lạnh"),
    MAY_GIAT("DM005", "Máy giặt"),
    MAY_LANH("DM006", "Máy lạnh"),
    PHU_KIEN_DIEN_TU("DM007", "Phụ kiện điện tử");

    private final String maDM;
    private final String tenHienThi;

    DanhMucSP(String maDM, String tenHienThi) {
        this.maDM = maDM;
        this.tenHienThi = tenHienThi;
    }

    public String getMaDM() {
        return maDM;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    @Override
    public String toString() {
        return tenHienThi;
    }

    /** Chuyển mã danh mục (DM001..DM007), tên enum hoặc tên tiếng Việt thành DanhMucSP. */
    public static DanhMucSP tuTen(String giaTri) {
        if (giaTri != null) {
            String chuan = giaTri.trim();
            for (DanhMucSP dm : values()) {
                if (dm.maDM.equalsIgnoreCase(chuan)
                        || dm.tenHienThi.equalsIgnoreCase(chuan)
                        || dm.name().equalsIgnoreCase(chuan)) {
                    return dm;
                }
            }
        }
        throw new IllegalArgumentException("Danh mục không thuộc 7 nhóm trong đặc tả: " + giaTri);
    }
}
