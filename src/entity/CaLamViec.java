package entity;

import java.time.LocalTime;
import java.util.Objects;

/**
 * Thực thể Ca làm việc (Bảng dbo.CaLamViec): 2 ca cố định (Ca sáng 06:00–14:00, Ca tối 14:00–22:00).
 */
public class CaLamViec {
    private String maCa;
    private String tenCa;
    private LocalTime gioBatDau;
    private LocalTime gioKetThuc;

    /** Khởi tạo ca làm việc rỗng. */
    public CaLamViec() {
    }

    /** Khởi tạo ca làm việc đầy đủ tham số. */
    public CaLamViec(String maCa, String tenCa, LocalTime gioBatDau, LocalTime gioKetThuc) {
        setMaCa(maCa);
        setTenCa(tenCa);
        setGioBatDau(gioBatDau);
        setGioKetThuc(gioKetThuc);
    }

    /** Sao chép thông tin ca làm việc. */
    public CaLamViec(CaLamViec goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Ca làm việc sao chép không được null.");
        }
        this.maCa = goc.maCa;
        this.tenCa = goc.tenCa;
        this.gioBatDau = goc.gioBatDau;
        this.gioKetThuc = goc.gioKetThuc;
    }

    public String getMaCa() {
        return maCa;
    }

    public void setMaCa(String maCa) {
        if (maCa == null || !maCa.matches("CA[0-9]{3,8}")) {
            throw new IllegalArgumentException("Mã ca phải có dạng CA001.");
        }
        if (this.maCa != null && !this.maCa.equals(maCa)) {
            throw new IllegalArgumentException("Không được đổi mã ca.");
        }
        this.maCa = maCa;
    }

    public String getTenCa() {
        return tenCa;
    }

    public void setTenCa(String tenCa) {
        if (tenCa == null || tenCa.trim().length() < 2 || tenCa.trim().length() > 50) {
            throw new IllegalArgumentException("Tên ca phải từ 2 đến 50 ký tự.");
        }
        this.tenCa = tenCa.trim();
    }

    public LocalTime getGioBatDau() {
        return gioBatDau;
    }

    public void setGioBatDau(LocalTime gioBatDau) {
        if (gioBatDau == null || (gioKetThuc != null && !gioBatDau.isBefore(gioKetThuc))) {
            throw new IllegalArgumentException("Giờ bắt đầu phải trước giờ kết thúc.");
        }
        this.gioBatDau = gioBatDau;
    }

    public LocalTime getGioKetThuc() {
        return gioKetThuc;
    }

    public void setGioKetThuc(LocalTime gioKetThuc) {
        if (gioKetThuc == null || (gioBatDau != null && !gioKetThuc.isAfter(gioBatDau))) {
            throw new IllegalArgumentException("Giờ kết thúc phải sau giờ bắt đầu.");
        }
        this.gioKetThuc = gioKetThuc;
    }

    /** Kiểm tra hai ca làm việc có giao nhau về khung giờ hay không. */
    public boolean kiemTraGiaoNhau(CaLamViec caKhac) {
        if (caKhac == null || gioBatDau == null || gioKetThuc == null
                || caKhac.gioBatDau == null || caKhac.gioKetThuc == null) {
            return false;
        }
        return gioBatDau.isBefore(caKhac.gioKetThuc)
                && caKhac.gioBatDau.isBefore(gioKetThuc);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CaLamViec other)) return false;
        return Objects.equals(maCa, other.maCa);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maCa);
    }

    @Override
    public String toString() {
        return tenCa + " (" + gioBatDau + " - " + gioKetThuc + ")";
    }
}
