package enums;

/**
 * Hinh thuc xu ly doi/tra san pham (khop CHECK trong dbo.ChiTietPhieuDoiTra).
 */
public enum HinhThucXuLy {
    HOAN_TIEN("Trả hàng & hoàn tiền"),
    DOI_SAN_PHAM("Đổi sản phẩm tương đương"),
    BAO_HANH("Bảo hành");

    private final String tenHienThi;

    HinhThucXuLy(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    public static HinhThucXuLy tuCSDL(String giaTri) {
        if (giaTri != null) {
            for (HinhThucXuLy ht : values()) {
                if (ht.name().equalsIgnoreCase(giaTri.trim())
                        || ht.tenHienThi.equalsIgnoreCase(giaTri.trim())) {
                    return ht;
                }
            }
        }
        throw new IllegalArgumentException("Hình thức xử lý không hợp lệ: " + giaTri);
    }

    @Override
    public String toString() {
        return tenHienThi;
    }
}
