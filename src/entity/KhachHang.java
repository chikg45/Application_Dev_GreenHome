package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thực thể Khách hàng (Bảng dbo.KhachHang), quản lý hồ sơ và điểm tích lũy.
 */
public class KhachHang {
    /** Mã cố định duy nhất cho hồ sơ Khách vãng lai trong toàn hệ thống. */
    public static final String MA_KHACH_VANG_LAI = "VL00000000";
    /** SĐT mặc định của hồ sơ Khách vãng lai. */
    public static final String SDT_KHACH_VANG_LAI = "0000000000";
    /** Quy đổi điểm: 1 điểm = 1.000 VNĐ (TD-02). */
    public static final int GIA_TRI_MOT_DIEM = 1000;
    /** Quy tắc tích điểm: mỗi 100.000 VNĐ thực thanh toán tích 1 điểm (TD-05). */
    public static final int MUC_TICH_MOT_DIEM = 100000;

    private String maKH;
    private String tenKH;
    private String sdtKH;
    private String diaChi;
    private int diemTichLuy;
    private final List<HoaDon> danhSachHoaDon = new ArrayList<>();
    private final List<DonHang> danhSachDonHang = new ArrayList<>();

    /** Khởi tạo khách hàng rỗng. */
    public KhachHang() {
    }

    /** Khởi tạo khách hàng đầy đủ thông tin. */
    public KhachHang(String maKH, String tenKH, String sdtKH, String diaChi, int diemTichLuy) {
        setMaKH(maKH);
        setTenKH(tenKH);
        setSdtKH(sdtKH);
        setDiaChi(diaChi);
        setDiemTichLuy(diemTichLuy);
    }

    /** Sao chép thông tin cơ bản của khách hàng. */
    public KhachHang(KhachHang goc) {
        this(Objects.requireNonNull(goc, "Khách hàng sao chép không được null.").maKH,
                goc.tenKH, goc.sdtKH, goc.diaChi, goc.diemTichLuy);
    }

    /** Tạo đối tượng Khách vãng lai mặc định (VL00000000) trong bộ nhớ, không cần truy vấn CSDL. */
    public static KhachHang taoKhachVangLai() {
        return new KhachHang(MA_KHACH_VANG_LAI, "Khách vãng lai", SDT_KHACH_VANG_LAI, "", 0);
    }

    public String getMaKH() {
        return maKH;
    }

    public void setMaKH(String maKH) {
        String maChuan = (maKH == null) ? "" : maKH.trim();
        boolean hopLe = MA_KHACH_VANG_LAI.equals(maChuan) || maChuan.matches("KH[0-9]{8}");
        if (!hopLe) {
            throw new IllegalArgumentException(
                    "Mã khách hàng phải có dạng KH00000001 (KH + 8 chữ số) hoặc " + MA_KHACH_VANG_LAI + ".");
        }
        if (this.maKH != null && !this.maKH.equals(maChuan)) {
            throw new IllegalArgumentException("Không được thay đổi mã khách hàng.");
        }
        this.maKH = maChuan;
    }

    public String getTenKH() {
        return tenKH;
    }

    public void setTenKH(String tenKH) {
        if (tenKH == null || tenKH.trim().length() < 2 || tenKH.trim().length() > 50) {
            throw new IllegalArgumentException("Tên khách hàng phải từ 2 đến 50 ký tự.");
        }
        this.tenKH = tenKH.trim();
    }

    public String getSdtKH() {
        return sdtKH;
    }

    public void setSdtKH(String sdtKH) {
        if (sdtKH == null || !sdtKH.matches("0\\d{9}")) {
            throw new IllegalArgumentException("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0.");
        }
        this.sdtKH = sdtKH;
    }

    public String getDiaChi() {
        return diaChi;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    public int getDiemTichLuy() {
        return diemTichLuy;
    }

    public void setDiemTichLuy(int diemTichLuy) {
        if (diemTichLuy < 0) {
            throw new IllegalArgumentException("Điểm tích lũy không được âm.");
        }
        this.diemTichLuy = diemTichLuy;
    }

    public List<HoaDon> getDanhSachHoaDon() {
        return Collections.unmodifiableList(danhSachHoaDon);
    }

    public List<DonHang> getDanhSachDonHang() {
        return Collections.unmodifiableList(danhSachDonHang);
    }

    public void themHoaDon(HoaDon hoaDon) {
        if (hoaDon == null) {
            throw new IllegalArgumentException("Hóa đơn không được null.");
        }
        if (!danhSachHoaDon.contains(hoaDon)) {
            danhSachHoaDon.add(hoaDon);
        }
    }

    public void xoaHoaDon(HoaDon hoaDon) {
        danhSachHoaDon.remove(hoaDon);
    }

    public void themDonHang(DonHang donHang) {
        if (donHang == null) {
            throw new IllegalArgumentException("Đơn hàng không được null.");
        }
        if (!danhSachDonHang.contains(donHang)) {
            danhSachDonHang.add(donHang);
        }
    }

    public void xoaDonHang(DonHang donHang) {
        danhSachDonHang.remove(donHang);
    }

    /** Kiểm tra khách hàng có phải hồ sơ khách vãng lai (VL00000000) hay không. */
    public boolean laKhachVangLai() {
        return MA_KHACH_VANG_LAI.equals(maKH) || SDT_KHACH_VANG_LAI.equals(sdtKH);
    }

    /** Cộng điểm tích lũy sau khi thanh toán thành công. */
    public void congDiem(int diem) {
        if (diem <= 0) {
            throw new IllegalArgumentException("Điểm cộng phải lớn hơn 0.");
        }
        this.diemTichLuy = Math.addExact(this.diemTichLuy, diem);
    }

    /** Trừ điểm tích lũy khi khách sử dụng điểm thanh toán. */
    public void truDiem(int diem) {
        if (diem <= 0) {
            throw new IllegalArgumentException("Điểm trừ phải lớn hơn 0.");
        }
        if (diem > this.diemTichLuy) {
            throw new IllegalArgumentException("Không đủ điểm tích lũy để trừ.");
        }
        this.diemTichLuy -= diem;
    }

    /** Tính số điểm được cộng thêm theo tổng thực thanh toán (1 điểm / 100.000đ, trừ vãng lai). */
    public int tinhDiemCongThem(double tongThanhToan) {
        if (!Double.isFinite(tongThanhToan)) {
            throw new IllegalArgumentException("Tổng thanh toán không hợp lệ.");
        }
        if (laKhachVangLai() || tongThanhToan <= 0) {
            return 0;
        }
        return (int) (Math.max(0.0, tongThanhToan) / MUC_TICH_MOT_DIEM);
    }

    /** Quy đổi toàn bộ điểm tích lũy hiện có ra số tiền VNĐ (1 điểm = 1.000đ). */
    public double quyDoiDiemRaTien() {
        return laKhachVangLai() ? 0.0 : diemTichLuy * (double) GIA_TRI_MOT_DIEM;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof KhachHang other)) return false;
        return Objects.equals(maKH, other.maKH);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maKH);
    }

    @Override
    public String toString() {
        return "KhachHang{maKH='" + maKH + "', tenKH='" + tenKH
                + "', sdtKH='" + sdtKH + "', diemTichLuy=" + diemTichLuy + "}";
    }
}
