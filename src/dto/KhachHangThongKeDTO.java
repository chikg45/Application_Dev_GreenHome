package dto;

import entity.KhachHang;
import java.time.LocalDateTime;

/**
 * Doi tuong truyen du lieu thong ke khach hang giua DAO -> BUS -> UI.
 */
public class KhachHangThongKeDTO {
    private KhachHang khachHang;
    private String ngayMuaGanNhat;
    private LocalDateTime mocMuaGanNhat;
    private int soHoaDon;
    private long tongChiTieu;

    public KhachHangThongKeDTO(KhachHang khachHang, String ngayMuaGanNhat, int soHoaDon, long tongChiTieu) {
        this(khachHang, ngayMuaGanNhat, null, soHoaDon, tongChiTieu);
    }

    public KhachHangThongKeDTO(KhachHang khachHang, String ngayMuaGanNhat, LocalDateTime mocMuaGanNhat,
                               int soHoaDon, long tongChiTieu) {
        this.khachHang = khachHang;
        this.ngayMuaGanNhat = ngayMuaGanNhat;
        this.mocMuaGanNhat = mocMuaGanNhat;
        this.soHoaDon = soHoaDon;
        this.tongChiTieu = tongChiTieu;
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public String getNgayMuaGanNhat() {
        return ngayMuaGanNhat;
    }

    public LocalDateTime getMocMuaGanNhat() {
        return mocMuaGanNhat;
    }

    public int getSoHoaDon() {
        return soHoaDon;
    }

    public long getTongChiTieu() {
        return tongChiTieu;
    }
}
