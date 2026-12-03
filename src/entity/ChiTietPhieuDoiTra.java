package entity;

import enums.HinhThucXuLy;
import enums.TinhTrangKhiDoiTra;

/**
 * Thực thể Chi tiết phiếu đổi/trả (Bảng dbo.ChiTietPhieuDoiTra).
 */
public class ChiTietPhieuDoiTra {
    private int soLuong;
    private double donGia;
    private String serialIMEI;
    private String lyDo;
    private TinhTrangKhiDoiTra tinhTrangKhiDoiTra;
    private HinhThucXuLy hinhThucXuLy;
    private SanPham sanPham;
    private PhieuDoiTra phieuDoiTra;
    private ChiTietHoaDon chiTietHoaDon;

    /** Khởi tạo chi tiết phiếu đổi/trả rỗng. */
    public ChiTietPhieuDoiTra() {
    }

    /** Khởi tạo chi tiết phiếu đổi/trả đầy đủ thông tin. */
    public ChiTietPhieuDoiTra(int soLuong, double donGia, String serialIMEI, String lyDo,
                              TinhTrangKhiDoiTra tinhTrangKhiDoiTra, HinhThucXuLy hinhThucXuLy,
                              SanPham sanPham, PhieuDoiTra phieuDoiTra, ChiTietHoaDon chiTietHoaDon) {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        }
        if (!Double.isFinite(donGia) || donGia < 0) {
            throw new IllegalArgumentException("Đơn giá không hợp lệ.");
        }
        if (sanPham == null || phieuDoiTra == null || chiTietHoaDon == null) {
            throw new IllegalArgumentException("Thông tin quan hệ không được null.");
        }
        if (chiTietHoaDon.getSanPham() != sanPham) {
            throw new IllegalArgumentException("Sản phẩm không khớp với chi tiết hóa đơn.");
        }
        if (chiTietHoaDon.getHoaDon() != null && phieuDoiTra.getHoaDon() != null
                && chiTietHoaDon.getHoaDon() != phieuDoiTra.getHoaDon()) {
            throw new IllegalArgumentException("Phiếu trả và dòng gốc không cùng hóa đơn.");
        }
        if (soLuong > chiTietHoaDon.getSoLuong()) {
            throw new IllegalArgumentException("Số lượng trả vượt số lượng mua của dòng gốc.");
        }
        this.soLuong = soLuong;
        this.donGia = donGia;
        this.serialIMEI = serialIMEI;
        this.lyDo = lyDo;
        this.tinhTrangKhiDoiTra = tinhTrangKhiDoiTra;
        this.hinhThucXuLy = hinhThucXuLy;
        this.sanPham = sanPham;
        this.phieuDoiTra = phieuDoiTra;
        this.chiTietHoaDon = chiTietHoaDon;
    }

    /** Sao chép thông tin chi tiết phiếu đổi/trả. */
    public ChiTietPhieuDoiTra(ChiTietPhieuDoiTra goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Chi tiết đổi trả sao chép không được null.");
        }
        this.soLuong = goc.soLuong;
        this.donGia = goc.donGia;
        this.serialIMEI = goc.serialIMEI;
        this.lyDo = goc.lyDo;
        this.tinhTrangKhiDoiTra = goc.tinhTrangKhiDoiTra;
        this.hinhThucXuLy = goc.hinhThucXuLy;
        this.sanPham = goc.sanPham;
        this.phieuDoiTra = goc.phieuDoiTra;
        this.chiTietHoaDon = goc.chiTietHoaDon;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        }
        if (chiTietHoaDon != null && soLuong > chiTietHoaDon.getSoLuong()) {
            throw new IllegalArgumentException("Số lượng trả vượt số lượng dòng gốc.");
        }
        this.soLuong = soLuong;
    }

    public double getDonGia() {
        return donGia;
    }

    public void setDonGia(double donGia) {
        if (!Double.isFinite(donGia) || donGia < 0) {
            throw new IllegalArgumentException("Đơn giá không hợp lệ.");
        }
        this.donGia = donGia;
    }

    public String getSerialIMEI() {
        return serialIMEI;
    }

    public void setSerialIMEI(String serialIMEI) {
        this.serialIMEI = serialIMEI;
    }

    public String getLyDo() {
        return lyDo;
    }

    public void setLyDo(String lyDo) {
        this.lyDo = lyDo;
    }

    public TinhTrangKhiDoiTra getTinhTrangKhiDoiTra() {
        return tinhTrangKhiDoiTra;
    }

    public void setTinhTrangKhiDoiTra(TinhTrangKhiDoiTra tinhTrangKhiDoiTra) {
        this.tinhTrangKhiDoiTra = tinhTrangKhiDoiTra;
    }

    public HinhThucXuLy getHinhThucXuLy() {
        return hinhThucXuLy;
    }

    public void setHinhThucXuLy(HinhThucXuLy hinhThucXuLy) {
        this.hinhThucXuLy = hinhThucXuLy;
    }

    public SanPham getSanPham() {
        return sanPham;
    }

    public void setSanPham(SanPham sanPham) {
        if (sanPham == null) {
            throw new IllegalArgumentException("Sản phẩm không được null.");
        }
        if (chiTietHoaDon != null && chiTietHoaDon.getSanPham() != sanPham) {
            throw new IllegalArgumentException("Sản phẩm không khớp với chi tiết hóa đơn.");
        }
        this.sanPham = sanPham;
    }

    public PhieuDoiTra getPhieuDoiTra() {
        return phieuDoiTra;
    }

    public void setPhieuDoiTra(PhieuDoiTra phieuDoiTra) {
        if (phieuDoiTra != null && chiTietHoaDon != null
                && phieuDoiTra.getHoaDon() != null && chiTietHoaDon.getHoaDon() != null
                && phieuDoiTra.getHoaDon() != chiTietHoaDon.getHoaDon()) {
            throw new IllegalArgumentException("Phiếu trả và dòng gốc không cùng hóa đơn.");
        }
        this.phieuDoiTra = phieuDoiTra;
    }

    public ChiTietHoaDon getChiTietHoaDon() {
        return chiTietHoaDon;
    }

    public void setChiTietHoaDon(ChiTietHoaDon chiTietHoaDon) {
        if (chiTietHoaDon == null) {
            throw new IllegalArgumentException("Chi tiết hóa đơn không được null.");
        }
        if (sanPham != null && chiTietHoaDon.getSanPham() != sanPham) {
            throw new IllegalArgumentException("Chi tiết hóa đơn không khớp với sản phẩm.");
        }
        if (phieuDoiTra != null && phieuDoiTra.getHoaDon() != null
                && chiTietHoaDon.getHoaDon() != null
                && phieuDoiTra.getHoaDon() != chiTietHoaDon.getHoaDon()) {
            throw new IllegalArgumentException("Phiếu trả và dòng gốc không cùng hóa đơn.");
        }
        if (soLuong > 0 && chiTietHoaDon.getSoLuong() > 0 && soLuong > chiTietHoaDon.getSoLuong()) {
            throw new IllegalArgumentException("Số lượng trả vượt số lượng mua.");
        }
        this.chiTietHoaDon = chiTietHoaDon;
    }

    /**
     * Tính tiền hoàn của dòng đổi/trả: trả về 0 nếu không phải hình thức HOAN_TIEN;
     * nếu có chi tiết hóa đơn gốc thì tính theo đơn giá thực trả đã trừ giảm giá.
     */
    public double getThanhTienHoan() {
        if (hinhThucXuLy != HinhThucXuLy.HOAN_TIEN) {
            return 0.0;
        }
        if (chiTietHoaDon != null && chiTietHoaDon.getSoLuong() > 0) {
            double donGiaThucTra = chiTietHoaDon.getDonGia()
                    - chiTietHoaDon.getSoTienGiam() / chiTietHoaDon.getSoLuong();
            return Math.max(0.0, soLuong * donGiaThucTra);
        }
        return Math.max(0.0, soLuong * donGia);
    }

    @Override
    public String toString() {
        return "ChiTietPhieuDoiTra{soLuong=" + soLuong + ", donGia=" + donGia
                + ", hinhThucXuLy=" + hinhThucXuLy
                + ", sanPham=" + (sanPham != null ? sanPham.getMaSP() : "null")
                + ", phieuDoiTra=" + (phieuDoiTra != null ? phieuDoiTra.getMaPhieuDoiTra() : "null") + "}";
    }
}
