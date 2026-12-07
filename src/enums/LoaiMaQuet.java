package enums;

/**
 * Loại mã được hệ thống tự động nhận diện sau mỗi lượt quét tại quầy Bán hàng.
 */
public enum LoaiMaQuet {
    MA_SAN_PHAM("Mã sản phẩm"),
    SERIAL_IMEI("Serial / IMEI"),
    KHONG_HOP_LE("Không nhận diện");

    private final String tenHienThi;

    LoaiMaQuet(String tenHienThi) {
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
