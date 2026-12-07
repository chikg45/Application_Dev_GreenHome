package entity;

import enums.HinhThucXuLy;
import enums.TrangThaiDuyet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thực thể Phiếu đổi/trả (Bảng dbo.PhieuDoiTra), quản lý yêu cầu đổi/trả trong hạn 7 ngày.
 */
public class PhieuDoiTra {
    private String maPhieuDoiTra;
    private LocalDateTime ngayLap;
    private TrangThaiDuyet trangThaiDuyet;
    private HoaDon hoaDon;
    private NhanVien nhanVien;
    private final List<ChiTietPhieuDoiTra> danhSachChiTiet = new ArrayList<>();

    /** Khởi tạo phiếu đổi/trả rỗng. */
    public PhieuDoiTra() {
    }

    /** Khởi tạo phiếu đổi/trả đầy đủ thông tin cơ bản. */
    public PhieuDoiTra(String maPhieuDoiTra, LocalDateTime ngayLap,
                       TrangThaiDuyet trangThaiDuyet, HoaDon hoaDon, NhanVien nhanVien) {
        if (hoaDon == null) {
            throw new IllegalArgumentException("Hóa đơn không được null.");
        }
        if (nhanVien == null) {
            throw new IllegalArgumentException("Nhân viên không được null.");
        }
        setMaPhieuDoiTra(maPhieuDoiTra);
        setNgayLap(ngayLap);
        setTrangThaiDuyet(trangThaiDuyet);
        setHoaDon(hoaDon);
        setNhanVien(nhanVien);
    }

    /** Sao chép thông tin cơ bản của phiếu đổi/trả. */
    public PhieuDoiTra(PhieuDoiTra goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Phiếu đổi trả sao chép không được null.");
        }
        this.maPhieuDoiTra = goc.maPhieuDoiTra;
        this.ngayLap = goc.ngayLap;
        this.trangThaiDuyet = goc.trangThaiDuyet;
        this.hoaDon = goc.hoaDon;
        this.nhanVien = goc.nhanVien;
    }

    public String getMaPhieuDoiTra() {
        return maPhieuDoiTra;
    }

    public void setMaPhieuDoiTra(String maPhieuDoiTra) {
        if (maPhieuDoiTra == null || !maPhieuDoiTra.matches("DT[0-9]{8}")) {
            throw new IllegalArgumentException("Mã phiếu đổi trả phải có dạng DT00000001 (DT + 8 chữ số).");
        }
        if (this.maPhieuDoiTra != null && !this.maPhieuDoiTra.equals(maPhieuDoiTra)) {
            throw new IllegalArgumentException("Không được thay đổi mã phiếu đổi trả.");
        }
        this.maPhieuDoiTra = maPhieuDoiTra;
    }

    public LocalDateTime getNgayLap() {
        return ngayLap;
    }

    public void setNgayLap(LocalDateTime ngayLap) {
        if (ngayLap == null || ngayLap.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Ngày lập phiếu không hợp lệ.");
        }
        this.ngayLap = ngayLap;
    }

    public TrangThaiDuyet getTrangThaiDuyet() {
        return trangThaiDuyet;
    }

    public void setTrangThaiDuyet(TrangThaiDuyet trangThaiDuyet) {
        if (trangThaiDuyet == null) {
            throw new IllegalArgumentException("Trạng thái duyệt không được null.");
        }
        this.trangThaiDuyet = trangThaiDuyet;
    }

    public HoaDon getHoaDon() {
        return hoaDon;
    }

    public void setHoaDon(HoaDon hoaDon) {
        if (hoaDon == null) {
            throw new IllegalArgumentException("Hóa đơn không được null.");
        }
        this.hoaDon = hoaDon;
    }

    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(NhanVien nhanVien) {
        if (nhanVien == null) {
            throw new IllegalArgumentException("Nhân viên không được null.");
        }
        this.nhanVien = nhanVien;
    }

    public List<ChiTietPhieuDoiTra> getDanhSachChiTiet() {
        return Collections.unmodifiableList(danhSachChiTiet);
    }

    /** Thêm một dòng chi tiết vào phiếu đổi/trả. */
    public void themChiTiet(ChiTietPhieuDoiTra chiTiet) {
        if (chiTiet == null) {
            throw new IllegalArgumentException("Chi tiết phiếu đổi trả không được null.");
        }
        if (chiTiet.getPhieuDoiTra() != this) {
            throw new IllegalArgumentException("Chi tiết không thuộc phiếu đổi trả này.");
        }
        if (!danhSachChiTiet.contains(chiTiet)) {
            danhSachChiTiet.add(chiTiet);
        }
    }

    /** Xóa một dòng chi tiết khỏi phiếu đổi/trả. */
    public void xoaChiTiet(ChiTietPhieuDoiTra chiTiet) {
        if (chiTiet == null) {
            throw new IllegalArgumentException("Chi tiết phiếu đổi trả không được null.");
        }
        if (danhSachChiTiet.remove(chiTiet)) {
            chiTiet.setPhieuDoiTra(null);
        }
    }

    /** Kiểm tra phiếu đã có ít nhất một chi tiết hay chưa. */
    public boolean coChiTiet() {
        return !danhSachChiTiet.isEmpty();
    }

    /** Kiểm tra phiếu được lập trong hạn 7 ngày tính từ ngày lập hóa đơn gốc. */
    public boolean kiemTraTrongHan7Ngay() {
        if (hoaDon == null || hoaDon.getNgayLap() == null) {
            return false;
        }
        return kiemTraTrongHan7Ngay(hoaDon.getNgayLap());
    }

    /**
     * Kiểm tra ngày lập phiếu có nằm trong hạn 7 ngày kể từ mốc ngayMua hay không (DT-01).
     * Không cho phép lập trước thời điểm mua và tính hạn đến hết ngày thứ 7 sau ngày mua.
     */
    public boolean kiemTraTrongHan7Ngay(LocalDateTime ngayMua) {
        if (ngayLap == null || ngayMua == null || ngayLap.isBefore(ngayMua)) {
            return false;
        }
        return !ngayLap.toLocalDate().isAfter(ngayMua.toLocalDate().plusDays(7));
    }

    /** Tổng số tiền hoàn cho các dòng có hình thức xử lý HOAN_TIEN. */
    public double tinhTongTienHoan() {
        double tong = 0.0;
        for (ChiTietPhieuDoiTra ct : danhSachChiTiet) {
            if (ct.getHinhThucXuLy() == HinhThucXuLy.HOAN_TIEN) {
                tong += ct.getThanhTienHoan();
            }
        }
        return tong;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PhieuDoiTra other)) return false;
        return Objects.equals(maPhieuDoiTra, other.maPhieuDoiTra);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maPhieuDoiTra);
    }

    @Override
    public String toString() {
        return "PhieuDoiTra{maPhieuDoiTra='" + maPhieuDoiTra + "', ngayLap=" + ngayLap
                + ", trangThaiDuyet=" + trangThaiDuyet
                + ", soLuongChiTiet=" + danhSachChiTiet.size() + "}";
    }
}
