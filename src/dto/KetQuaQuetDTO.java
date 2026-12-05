package dto;

/**
 * Kết quả xử lý một lượt quét mã sản phẩm hoặc mã Serial/IMEI tại quầy bán hàng.
 */
public class KetQuaQuetDTO {
    private final boolean thanhCong;
    private final boolean laSerial;
    private final String maSP;
    private final String thongDiep;

    public KetQuaQuetDTO(boolean thanhCong, boolean laSerial, String maSP, String thongDiep) {
        this.thanhCong = thanhCong;
        this.laSerial = laSerial;
        this.maSP = maSP;
        this.thongDiep = thongDiep == null ? "" : thongDiep;
    }

    public boolean isThanhCong() {
        return thanhCong;
    }

    public boolean isLaSerial() {
        return laSerial;
    }

    public String getMaSP() {
        return maSP;
    }

    public String getThongDiep() {
        return thongDiep;
    }
}
