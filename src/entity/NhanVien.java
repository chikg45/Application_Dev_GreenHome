package entity;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thực thể Nhân viên (Bảng dbo.NhanVien), quản lý hồ sơ nhân sự, tài khoản và lịch phân công ca.
 */
public class NhanVien {
    private String maNV;
    private String hoTen;
    private String sdtNV;
    private String soCCCD;
    private LocalDate ngaySinh;
    private LocalDate ngayVaoLam;
    private String diaChi;
    private boolean dangLamViec = true;
    private TaiKhoan taiKhoan;
    private final List<PhanCongCa> danhSachPhanCong = new ArrayList<>();

    /** Khởi tạo nhân viên rỗng. */
    public NhanVien() {
    }

    /** Khởi tạo nhân viên đầy đủ thông tin. */
    public NhanVien(String maNV, String hoTen, String sdtNV, String soCCCD,
                    LocalDate ngaySinh, LocalDate ngayVaoLam, String diaChi, TaiKhoan taiKhoan) {
        setMaNV(maNV);
        setHoTen(hoTen);
        setSdtNV(sdtNV);
        setSoCCCD(soCCCD);
        setNgaySinh(ngaySinh);
        setNgayVaoLam(ngayVaoLam);
        setDiaChi(diaChi);
        if (taiKhoan != null) {
            setTaiKhoan(taiKhoan);
        }
    }

    /** Sao chép thông tin cơ bản của nhân viên. */
    public NhanVien(NhanVien goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Nhân viên sao chép không được null.");
        }
        this.maNV = goc.maNV;
        this.hoTen = goc.hoTen;
        this.sdtNV = goc.sdtNV;
        this.soCCCD = goc.soCCCD;
        this.ngaySinh = goc.ngaySinh;
        this.ngayVaoLam = goc.ngayVaoLam;
        this.diaChi = goc.diaChi;
        this.dangLamViec = goc.dangLamViec;
    }

    public String getMaNV() {
        return maNV;
    }

    public void setMaNV(String maNV) {
        if (maNV == null || !maNV.matches("NV[0-9]{4}")) {
            throw new IllegalArgumentException("Mã nhân viên phải có dạng NV0001 (NV + 4 chữ số).");
        }
        if (this.maNV != null && !this.maNV.equals(maNV)) {
            throw new IllegalArgumentException("Mã nhân viên không được thay đổi.");
        }
        this.maNV = maNV;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        if (hoTen == null || hoTen.trim().length() < 2 || hoTen.trim().length() > 50) {
            throw new IllegalArgumentException("Họ tên nhân viên phải từ 2 đến 50 ký tự.");
        }
        this.hoTen = hoTen.trim();
    }

    public String getSdtNV() {
        return sdtNV;
    }

    public void setSdtNV(String sdtNV) {
        if (sdtNV == null || !sdtNV.matches("0\\d{9}")) {
            throw new IllegalArgumentException("Số điện thoại phải có 10 chữ số, bắt đầu bằng 0.");
        }
        this.sdtNV = sdtNV;
    }

    public String getSoCCCD() {
        return soCCCD;
    }

    public void setSoCCCD(String soCCCD) {
        if (soCCCD == null || !soCCCD.matches("\\d{12}")) {
            throw new IllegalArgumentException("Số CCCD phải gồm đúng 12 chữ số.");
        }
        this.soCCCD = soCCCD;
    }

    public LocalDate getNgaySinh() {
        return ngaySinh;
    }

    public void setNgaySinh(LocalDate ngaySinh) {
        if (ngaySinh == null || ngaySinh.isAfter(LocalDate.now().minusYears(18))) {
            throw new IllegalArgumentException("Nhân viên phải từ 18 tuổi trở lên.");
        }
        if (ngayVaoLam != null && ngayVaoLam.isBefore(ngaySinh)) {
            throw new IllegalArgumentException("Ngày sinh không được sau ngày vào làm.");
        }
        this.ngaySinh = ngaySinh;
    }

    public LocalDate getNgayVaoLam() {
        return ngayVaoLam;
    }

    public void setNgayVaoLam(LocalDate ngayVaoLam) {
        if (ngayVaoLam == null || ngayVaoLam.isAfter(LocalDate.now())
                || (ngaySinh != null && ngayVaoLam.isBefore(ngaySinh))) {
            throw new IllegalArgumentException("Ngày vào làm không hợp lệ.");
        }
        this.ngayVaoLam = ngayVaoLam;
    }

    public boolean isDangLamViec() {
        return dangLamViec;
    }

    public void setDangLamViec(boolean dangLamViec) {
        this.dangLamViec = dangLamViec;
    }

    public String getDiaChi() {
        return diaChi;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    public TaiKhoan getTaiKhoan() {
        return taiKhoan;
    }

    public void setTaiKhoan(TaiKhoan taiKhoan) {
        if (this.taiKhoan == taiKhoan) {
            return;
        }
        TaiKhoan cu = this.taiKhoan;
        this.taiKhoan = taiKhoan;
        if (cu != null && cu.getNhanVien() == this) {
            cu.setNhanVien(null);
        }
        if (taiKhoan != null && taiKhoan.getNhanVien() != this) {
            taiKhoan.setNhanVien(this);
        }
    }

    public List<PhanCongCa> getDanhSachPhanCong() {
        return Collections.unmodifiableList(danhSachPhanCong);
    }

    public void themPhanCongCa(PhanCongCa phanCong) {
        if (phanCong == null) {
            throw new IllegalArgumentException("Phân công ca không được null.");
        }
        if (phanCong.getNhanVien() != this) {
            throw new IllegalArgumentException("Phân công ca không thuộc nhân viên này.");
        }
        if (!danhSachPhanCong.contains(phanCong)) {
            danhSachPhanCong.add(phanCong);
        }
    }

    void xoaPhanCongNoiBo(PhanCongCa phanCong) {
        danhSachPhanCong.remove(phanCong);
    }

    /** Tính số tuổi hiện tại của nhân viên theo ngày sinh. */
    public int tinhTuoi() {
        if (ngaySinh == null) {
            return 0;
        }
        return Period.between(ngaySinh, LocalDate.now()).getYears();
    }

    /** Kiểm tra nhân viên đã đủ tuổi lao động (từ 18 tuổi trở lên). */
    public boolean duTuoiLaoDong() {
        return ngaySinh != null && tinhTuoi() >= 18;
    }

    /** Đếm số ca được phân công trong tuần (7 ngày kể từ ngayDauTuan). */
    public int demSoCaTrongTuan(LocalDate ngayDauTuan) {
        if (ngayDauTuan == null) {
            throw new IllegalArgumentException("Ngày đầu tuần không được null.");
        }
        LocalDate ngayCuoiTuan = ngayDauTuan.plusDays(6);
        int soCa = 0;
        for (PhanCongCa pc : danhSachPhanCong) {
            LocalDate ngayLam = pc.getNgayLam();
            if (ngayLam != null && !ngayLam.isBefore(ngayDauTuan) && !ngayLam.isAfter(ngayCuoiTuan)) {
                soCa++;
            }
        }
        return soCa;
    }

    /** Đếm tổng số ca đã phân công cho nhân viên. */
    public int demTongSoCa() {
        return danhSachPhanCong.size();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NhanVien other)) return false;
        return Objects.equals(maNV, other.maNV);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maNV);
    }

    @Override
    public String toString() {
        return "NhanVien{maNV='" + maNV + "', hoTen='" + hoTen
                + "', sdtNV='" + sdtNV + "', ngayVaoLam=" + ngayVaoLam + "}";
    }
}
