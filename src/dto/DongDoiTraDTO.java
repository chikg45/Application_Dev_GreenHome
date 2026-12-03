package dto;

/**
 * Mot dong san pham khach hang yeu cau doi/tra (gan voi idChiTietHD goc).
 */
public class DongDoiTraDTO {
    private int idChiTietHD;
    private int soLuong;

    public DongDoiTraDTO(int idChiTietHD, int soLuong) {
        this.idChiTietHD = idChiTietHD;
        this.soLuong = soLuong;
    }

    public int getIdChiTietHD() {
        return idChiTietHD;
    }

    public int getSoLuong() {
        return soLuong;
    }
}
