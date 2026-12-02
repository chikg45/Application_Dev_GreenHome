package entity;

import enums.LoaiGiam;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Thực thể Khuyến mãi (Bảng dbo.KhuyenMai), quản lý mức giảm giá và thời hạn áp dụng.
 */
public class KhuyenMai {
    private String maKM;
    private String tenKM;
    private LoaiGiam loaiGiam;
    private double phanTramGiam;
    private double soTienGiam;
    private LocalDateTime ngayBatDau;
    private LocalDateTime ngayKetThuc;
    private String moTaKM;

    /** Khởi tạo khuyến mãi rỗng. */
    public KhuyenMai() {
    }

    /** Khởi tạo khuyến mãi đầy đủ tham số với Enum LoaiGiam. */
    public KhuyenMai(String maKM, String tenKM, double phanTramGiam,
                     LocalDateTime ngayBatDau, LocalDateTime ngayKetThuc,
                     String moTaKM, LoaiGiam loaiGiam, double soTienGiam) {
        setMaKM(maKM);
        setTenKM(tenKM);
        setMoTaKM(moTaKM);
        setThoiGianApDung(ngayBatDau, ngayKetThuc);
        setMucGiam(loaiGiam, phanTramGiam, soTienGiam);
    }

    /** Khởi tạo khuyến mãi tương thích khi truyền chuỗi loại giảm từ CSDL. */
    public KhuyenMai(String maKM, String tenKM, double phanTramGiam,
                     LocalDateTime ngayBatDau, LocalDateTime ngayKetThuc,
                     String moTaKM, String loaiGiam, double soTienGiam) {
        this(maKM, tenKM, phanTramGiam, ngayBatDau, ngayKetThuc,
                moTaKM, LoaiGiam.tuCSDL(loaiGiam), soTienGiam);
    }

    /** Sao chép thông tin khuyến mãi thành bản sao độc lập. */
    public KhuyenMai(KhuyenMai goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Khuyến mãi sao chép không được null.");
        }
        this.maKM = goc.maKM;
        this.tenKM = goc.tenKM;
        this.loaiGiam = goc.loaiGiam;
        this.phanTramGiam = goc.phanTramGiam;
        this.soTienGiam = goc.soTienGiam;
        this.ngayBatDau = goc.ngayBatDau;
        this.ngayKetThuc = goc.ngayKetThuc;
        this.moTaKM = goc.moTaKM;
    }

    public String getMaKM() {
        return maKM;
    }

    public void setMaKM(String maKM) {
        if (maKM == null || !maKM.trim().matches("KM[0-9]{8}")) {
            throw new IllegalArgumentException("Mã khuyến mãi phải có dạng KM00000001 (KM + 8 chữ số).");
        }
        if (this.maKM != null && !this.maKM.equals(maKM.trim())) {
            throw new IllegalArgumentException("Không được thay đổi mã khuyến mãi.");
        }
        this.maKM = maKM.trim();
    }

    public String getTenKM() {
        return tenKM;
    }

    public void setTenKM(String tenKM) {
        if (tenKM == null || tenKM.trim().length() < 2 || tenKM.trim().length() > 150) {
            throw new IllegalArgumentException("Tên khuyến mãi phải từ 2 đến 150 ký tự.");
        }
        this.tenKM = tenKM.trim();
    }

    public LoaiGiam getLoaiGiam() {
        return loaiGiam;
    }

    public void setLoaiGiam(LoaiGiam loaiGiam) {
        if (loaiGiam == null) {
            throw new IllegalArgumentException("Loại giảm giá không được null.");
        }
        this.loaiGiam = loaiGiam;
    }

    public double getPhanTramGiam() {
        return phanTramGiam;
    }

    public void setPhanTramGiam(double phanTramGiam) {
        if (!Double.isFinite(phanTramGiam) || phanTramGiam < 0 || phanTramGiam > 100) {
            throw new IllegalArgumentException("Phần trăm giảm phải từ 0 đến 100.");
        }
        this.phanTramGiam = phanTramGiam;
    }

    public double getSoTienGiam() {
        return soTienGiam;
    }

    public void setSoTienGiam(double soTienGiam) {
        if (!Double.isFinite(soTienGiam) || soTienGiam < 0) {
            throw new IllegalArgumentException("Số tiền giảm không được âm.");
        }
        this.soTienGiam = soTienGiam;
    }

    /** Thiết lập đồng bộ loại giảm và mức giảm theo quy tắc KM-03. */
    public void setMucGiam(LoaiGiam loaiGiam, double phanTramGiam, double soTienGiam) {
        setLoaiGiam(loaiGiam);
        setPhanTramGiam(phanTramGiam);
        setSoTienGiam(soTienGiam);
        if (loaiGiam == LoaiGiam.PHAN_TRAM && (phanTramGiam <= 0 || soTienGiam != 0)) {
            throw new IllegalArgumentException("Giảm theo phần trăm: 0 < phần trăm <= 100 và số tiền giảm = 0.");
        }
        if (loaiGiam == LoaiGiam.SO_TIEN && (soTienGiam <= 0 || phanTramGiam != 0)) {
            throw new IllegalArgumentException("Giảm theo số tiền: số tiền giảm > 0 và phần trăm giảm = 0.");
        }
    }

    public LocalDateTime getNgayBatDau() {
        return ngayBatDau;
    }

    public void setNgayBatDau(LocalDateTime ngayBatDau) {
        if (ngayBatDau == null) {
            throw new IllegalArgumentException("Ngày bắt đầu không được null.");
        }
        if (this.ngayKetThuc != null && this.ngayKetThuc.isBefore(ngayBatDau)) {
            throw new IllegalArgumentException("Ngày bắt đầu không được sau ngày kết thúc.");
        }
        this.ngayBatDau = ngayBatDau;
    }

    public LocalDateTime getNgayKetThuc() {
        return ngayKetThuc;
    }

    public void setNgayKetThuc(LocalDateTime ngayKetThuc) {
        if (ngayKetThuc == null) {
            throw new IllegalArgumentException("Ngày kết thúc không được null.");
        }
        if (this.ngayBatDau != null && ngayKetThuc.isBefore(this.ngayBatDau)) {
            throw new IllegalArgumentException("Ngày kết thúc không được trước ngày bắt đầu.");
        }
        this.ngayKetThuc = ngayKetThuc;
    }

    public void setThoiGianApDung(LocalDateTime batDau, LocalDateTime ketThuc) {
        if (batDau == null || ketThuc == null || ketThuc.isBefore(batDau)) {
            throw new IllegalArgumentException("Khoảng thời gian khuyến mãi không hợp lệ.");
        }
        this.ngayBatDau = batDau;
        this.ngayKetThuc = ketThuc;
    }

    public String getMoTaKM() {
        return moTaKM;
    }

    public void setMoTaKM(String moTaKM) {
        if (moTaKM != null && moTaKM.length() > 500) {
            throw new IllegalArgumentException("Mô tả khuyến mãi tối đa 500 ký tự.");
        }
        this.moTaKM = moTaKM;
    }

    /** Kiểm tra khuyến mãi còn hiệu lực tại thời điểm hiện tại. */
    public boolean dieuKienKM() {
        return dieuKienKM(LocalDateTime.now());
    }

    /** Kiểm tra khuyến mãi còn hiệu lực tại một thời điểm xác định. */
    public boolean dieuKienKM(LocalDateTime thoiDiem) {
        if (thoiDiem == null || ngayBatDau == null || ngayKetThuc == null) {
            return false;
        }
        return !thoiDiem.isBefore(ngayBatDau) && !thoiDiem.isAfter(ngayKetThuc);
    }

    /** Tính số tiền giảm thực tế theo giá gốc (không vượt quá giá gốc). */
    public double tinhTienGiam(double giaGoc) {
        if (!Double.isFinite(giaGoc) || giaGoc < 0) {
            throw new IllegalArgumentException("Giá gốc phải là số không âm.");
        }
        if (loaiGiam == null) {
            throw new IllegalStateException("Chưa thiết lập loại giảm giá.");
        }
        double mucGiam = (loaiGiam == LoaiGiam.PHAN_TRAM)
                ? (giaGoc * phanTramGiam / 100.0)
                : soTienGiam;
        return Math.min(giaGoc, mucGiam);
    }

    /** Tính số tiền giảm tại thời điểm cụ thể (trả về 0 nếu ngoài thời hạn áp dụng). */
    public double tinhTienGiamTaiThoiDiem(double giaGoc, LocalDateTime thoiDiem) {
        if (!Double.isFinite(giaGoc) || giaGoc < 0) {
            throw new IllegalArgumentException("Giá gốc phải là số không âm.");
        }
        if (!dieuKienKM(thoiDiem)) {
            return 0.0;
        }
        return tinhTienGiam(giaGoc);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof KhuyenMai other)) return false;
        return Objects.equals(maKM, other.maKM);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maKM);
    }

    @Override
    public String toString() {
        return "KhuyenMai{maKM='" + maKM + "', tenKM='" + tenKM + "', loaiGiam=" + loaiGiam + "}";
    }
}
