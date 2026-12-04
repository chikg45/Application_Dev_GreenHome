package dto;

import entity.KhachHang;

/**
 * Doi tuong truyen du lieu thong ke khach hang giua DAO -> BUS -> UI.
 */
public class KhachHangThongKeDTO {
    private KhachHang khachHang;
    private String ngayMuaGanNhat;
    private int soHoaDon;
    private long tongChiTieu;

    public KhachHangThongKeDTO(KhachHang khachHang, String ngayMuaGanNhat, int soHoaDon, long tongChiTieu) {
        this.khachHang = khachHang;
        this.ngayMuaGanNhat = ngayMuaGanNhat;
        this.soHoaDon = soHoaDon;
        this.tongChiTieu = tongChiTieu;
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public String getNgayMuaGanNhat() {
        return ngayMuaGanNhat;
    }

    public int getSoHoaDon() {
        return soHoaDon;
    }

    public long getTongChiTieu() {
        return tongChiTieu;
    }
}
