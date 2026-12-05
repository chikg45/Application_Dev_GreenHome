package enums;

/**
 * Chế độ xử lý khi quét mã vạch tại quầy Bán hàng (hỗ trợ cả Mã sản phẩm & Serial/IMEI).
 */
public enum CheDoQuet {
    TU_DONG("Tự động (Mã SP + Serial)"),
    CHI_MA_SP("Chỉ quét Mã SP"),
    CHI_SERIAL("Chỉ quét Serial / IMEI");

    private final String tenHienThi;

    CheDoQuet(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getTenHienThi() {
        return tenHienThi;
    }

    @Override
    public String toString() {
        return tenHienThi;
    }
}
