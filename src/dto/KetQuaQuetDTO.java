package dto;

import enums.LoaiMaQuet;

/**
 * Kết quả xử lý tự động một lượt quét mã sản phẩm hoặc mã Serial/IMEI tại quầy bán hàng.
 */
public class KetQuaQuetDTO {
    private final boolean thanhCong;
    private final LoaiMaQuet loaiMa;
    private final String maDaQuet;
    private final String maSP;
    private final String thongDiep;

    public KetQuaQuetDTO(boolean thanhCong, LoaiMaQuet loaiMa, String maDaQuet, String maSP, String thongDiep) {
        this.thanhCong = thanhCong;
        this.loaiMa = (loaiMa == null) ? LoaiMaQuet.KHONG_HOP_LE : loaiMa;
        this.maDaQuet = (maDaQuet == null) ? "" : maDaQuet;
        this.maSP = maSP;
        this.thongDiep = (thongDiep == null) ? "" : thongDiep;
    }

    public boolean isThanhCong() {
        return thanhCong;
    }

    public LoaiMaQuet getLoaiMa() {
        return loaiMa;
    }

    public boolean isLaSerial() {
        return loaiMa == LoaiMaQuet.SERIAL_IMEI;
    }

    public String getMaDaQuet() {
        return maDaQuet;
    }

    public String getMaSP() {
        return maSP;
    }

    public String getThongDiep() {
        return thongDiep;
    }
}
