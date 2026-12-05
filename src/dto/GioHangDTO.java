package dto;

import entity.KhachHang;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Đối tượng truyền trạng thái Giỏ hàng giữa 3 màn hình Bán hàng (Chọn SP → Khách & KM → Thanh toán).
 * Chỉ lưu dữ liệu phiên bán hàng hiện tại, không chứa code Swing hay SQL.
 */
public class GioHangDTO {
    private final Map<String, Integer> soLuongMap = new LinkedHashMap<>();
    private final Map<String, String> serialMap = new LinkedHashMap<>();
    private KhachHang khachHang;
    private String maKhuyenMai = "";
    private boolean dungDiem;

    public Map<String, Integer> getSoLuongMap() {
        return soLuongMap;
    }

    public Map<String, String> getSerialMap() {
        return serialMap;
    }

    public boolean isRong() {
        return soLuongMap.isEmpty();
    }

    public int tongSoLuongSanPham() {
        int tong = 0;
        for (Integer sl : soLuongMap.values()) {
            tong += sl;
        }
        return tong;
    }

    public int laySoLuong(String maSP) {
        return soLuongMap.getOrDefault(maSP, 0);
    }

    public void datSoLuong(String maSP, int soLuong) {
        soLuongMap.put(maSP, soLuong);
    }

    public void xoaMon(String maSP) {
        soLuongMap.remove(maSP);
        serialMap.remove(maSP);
    }

    public String laySerial(String maSP) {
        return serialMap.getOrDefault(maSP, "");
    }

    public void datSerial(String maSP, String serial) {
        if (serial == null || serial.trim().isEmpty()) {
            serialMap.remove(maSP);
        } else {
            serialMap.put(maSP, serial.trim());
        }
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public void setKhachHang(KhachHang khachHang) {
        this.khachHang = khachHang;
        if (khachHang == null || khachHang.laKhachVangLai() || khachHang.getDiemTichLuy() <= 0) {
            this.dungDiem = false;
        }
    }

    public String getMaKhuyenMai() {
        return maKhuyenMai == null ? "" : maKhuyenMai;
    }

    public void setMaKhuyenMai(String maKhuyenMai) {
        this.maKhuyenMai = (maKhuyenMai == null) ? "" : maKhuyenMai.trim();
    }

    public boolean isDungDiem() {
        return dungDiem;
    }

    public void setDungDiem(boolean dungDiem) {
        this.dungDiem = dungDiem;
    }

    /** Xóa sạch giỏ hàng và đưa khách hàng về hồ sơ vãng lai mặc định. */
    public void xoaSach(KhachHang khachVangLai) {
        soLuongMap.clear();
        serialMap.clear();
        maKhuyenMai = "";
        dungDiem = false;
        khachHang = khachVangLai;
    }
}
