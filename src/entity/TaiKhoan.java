package entity;

import enums.VaiTro;
import java.util.Objects;

/**
 * Thực thể Tài khoản (Bảng dbo.TaiKhoan), lưu thông tin đăng nhập và phân quyền (không lộ mật khẩu trong toString).
 */
public class TaiKhoan {
    private String maTK;
    private String tenDangNhap;
    private String matKhau;
    private VaiTro vaiTro;
    private boolean dangHoatDong = true;
    private NhanVien nhanVien;

    /** Khởi tạo tài khoản rỗng. */
    public TaiKhoan() {
    }

    /** Khởi tạo tài khoản đầy đủ tham số. */
    public TaiKhoan(String maTK, String tenDangNhap, String matKhau, VaiTro vaiTro) {
        setMaTK(maTK);
        setTenDangNhap(tenDangNhap);
        setMatKhau(matKhau);
        setVaiTro(vaiTro);
    }

    /** Sao chép thông tin tài khoản. */
    public TaiKhoan(TaiKhoan goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Tài khoản sao chép không được null.");
        }
        this.maTK = goc.maTK;
        this.tenDangNhap = goc.tenDangNhap;
        this.matKhau = goc.matKhau;
        this.vaiTro = goc.vaiTro;
        this.dangHoatDong = goc.dangHoatDong;
    }

    public boolean isDangHoatDong() {
        return dangHoatDong;
    }

    public void setDangHoatDong(boolean dangHoatDong) {
        this.dangHoatDong = dangHoatDong;
    }

    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(NhanVien nhanVien) {
        if (this.nhanVien == nhanVien) {
            return;
        }
        NhanVien cu = this.nhanVien;
        this.nhanVien = nhanVien;
        if (cu != null && cu.getTaiKhoan() == this) {
            cu.setTaiKhoan(null);
        }
        if (nhanVien != null && nhanVien.getTaiKhoan() != this) {
            nhanVien.setTaiKhoan(this);
        }
    }

    public String getMaTK() {
        return maTK;
    }

    public void setMaTK(String maTK) {
        if (maTK == null || !maTK.matches("TK[0-9]{4}")) {
            throw new IllegalArgumentException("Mã tài khoản phải có dạng TK0001 (TK + 4 chữ số).");
        }
        if (this.maTK != null && !this.maTK.equals(maTK)) {
            throw new IllegalArgumentException("Không được đổi mã tài khoản.");
        }
        this.maTK = maTK;
    }

    public String getTenDangNhap() {
        return tenDangNhap;
    }

    public void setTenDangNhap(String tenDangNhap) {
        if (tenDangNhap == null || !tenDangNhap.matches("[A-Za-z0-9_]{4,30}")) {
            throw new IllegalArgumentException("Tên đăng nhập phải từ 4 đến 30 ký tự (chữ, số, dấu _).");
        }
        this.tenDangNhap = tenDangNhap;
    }

    public String getMatKhau() {
        return matKhau;
    }

    public void setMatKhau(String matKhau) {
        if (matKhau == null || matKhau.isBlank()) {
            throw new IllegalArgumentException("Mật khẩu đã băm không được rỗng.");
        }
        boolean laPBKDF2 = matKhau.matches("PBKDF2\\$[0-9]{5,7}\\$[A-Za-z0-9+/=]+\\$[A-Za-z0-9+/=]+");
        boolean laSHA256 = matKhau.matches("SHA256\\$[A-Fa-f0-9]{64}");
        if (!laPBKDF2 && !laSHA256) {
            throw new IllegalArgumentException("Mật khẩu phải ở dạng đã mã hóa (hash) hợp lệ.");
        }
        this.matKhau = matKhau;
    }

    public VaiTro getVaiTro() {
        return vaiTro;
    }

    public void setVaiTro(VaiTro vaiTro) {
        if (vaiTro == null) {
            throw new IllegalArgumentException("Vai trò không được null.");
        }
        this.vaiTro = vaiTro;
    }

    /** Kiểm tra tài khoản đang mở và nhân viên sở hữu (nếu đã gắn) vẫn đang làm việc. */
    public boolean dangHoatDongHopLe() {
        return dangHoatDong && (nhanVien == null || nhanVien.isDangLamViec());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaiKhoan other)) return false;
        return Objects.equals(maTK, other.maTK);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maTK);
    }

    @Override
    public String toString() {
        return "TaiKhoan{maTK='" + maTK + "', tenDangNhap='" + tenDangNhap
                + "', vaiTro=" + vaiTro + ", dangHoatDong=" + dangHoatDong + "}";
    }
}
