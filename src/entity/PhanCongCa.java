package entity;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Thực thể Phân công ca (Bảng dbo.PhanCongCa), gắn lịch làm việc cho nhân viên theo ngày và ca.
 */
public class PhanCongCa {
    private String maPhanCong;
    private LocalDate ngayLam;
    private NhanVien nhanVien;
    private CaLamViec caLamViec;

    /** Khởi tạo phân công ca rỗng. */
    public PhanCongCa() {
    }

    /** Khởi tạo phân công ca đầy đủ tham số. */
    public PhanCongCa(String maPhanCong, LocalDate ngayLam, NhanVien nhanVien, CaLamViec caLamViec) {
        if (nhanVien == null || caLamViec == null) {
            throw new IllegalArgumentException("Nhân viên và ca làm việc không được null.");
        }
        setMaPhanCong(maPhanCong);
        setNgayLam(ngayLam);
        setCaLamViec(caLamViec);
        setNhanVien(nhanVien);
    }

    /** Sao chép thông tin phân công ca. */
    public PhanCongCa(PhanCongCa goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Phân công ca sao chép không được null.");
        }
        this.maPhanCong = goc.maPhanCong;
        this.ngayLam = goc.ngayLam;
        this.nhanVien = goc.nhanVien;
        this.caLamViec = goc.caLamViec;
    }

    public String getMaPhanCong() {
        return maPhanCong;
    }

    public void setMaPhanCong(String maPhanCong) {
        if (maPhanCong == null || !maPhanCong.matches("PC[0-9]{3,8}")) {
            throw new IllegalArgumentException("Mã phân công phải có dạng PC001.");
        }
        if (this.maPhanCong != null && !this.maPhanCong.equals(maPhanCong)) {
            throw new IllegalArgumentException("Không được đổi mã phân công.");
        }
        this.maPhanCong = maPhanCong;
    }

    public LocalDate getNgayLam() {
        return ngayLam;
    }

    public void setNgayLam(LocalDate ngayLam) {
        if (ngayLam == null) {
            throw new IllegalArgumentException("Ngày làm việc không được null.");
        }
        this.ngayLam = ngayLam;
    }

    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(NhanVien nhanVien) {
        if (nhanVien == null) {
            throw new IllegalArgumentException("Nhân viên không được null.");
        }
        if (this.nhanVien == nhanVien) {
            return;
        }
        if (this.nhanVien != null) {
            this.nhanVien.xoaPhanCongNoiBo(this);
        }
        this.nhanVien = nhanVien;
        nhanVien.themPhanCongCa(this);
    }

    public CaLamViec getCaLamViec() {
        return caLamViec;
    }

    public void setCaLamViec(CaLamViec caLamViec) {
        if (caLamViec == null) {
            throw new IllegalArgumentException("Ca làm việc không được null.");
        }
        this.caLamViec = caLamViec;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PhanCongCa other)) return false;
        return Objects.equals(maPhanCong, other.maPhanCong);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maPhanCong);
    }

    @Override
    public String toString() {
        return "PhanCongCa{maPhanCong='" + maPhanCong + "', ngayLam=" + ngayLam
                + ", maNV=" + (nhanVien != null ? nhanVien.getMaNV() : "null")
                + ", maCa=" + (caLamViec != null ? caLamViec.getMaCa() : "null") + "}";
    }
}
