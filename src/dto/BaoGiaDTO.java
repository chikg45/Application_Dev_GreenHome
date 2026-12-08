package dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Kết quả báo giá tạm tính đơn hàng bán tại quầy (tổng tiền, khuyến mãi, điểm, tiền cần trả và chi tiết từng dòng).
 */
public class BaoGiaDTO {
    private final String maKH;
    private final int diemHienTai;
    private final String maKM;
    private final boolean dungDiem;
    private final List<DongBaoGia> danhSachDong;
    private final BigDecimal tongTienHang;
    private final BigDecimal tongGiamKhuyenMai;
    private final int diemSuDung;
    private final int diemDuocCong;
    private final BigDecimal tienCanThanhToan;

    public BaoGiaDTO(String maKH, int diemHienTai, String maKM, boolean dungDiem,
                     List<DongBaoGia> danhSachDong, BigDecimal tongTienHang,
                     BigDecimal tongGiamKhuyenMai, int diemSuDung, int diemDuocCong,
                     BigDecimal tienCanThanhToan) {
        this.maKH = maKH;
        this.diemHienTai = diemHienTai;
        this.maKM = maKM;
        this.dungDiem = dungDiem;
        this.danhSachDong = new ArrayList<>(danhSachDong);
        this.tongTienHang = tongTienHang;
        this.tongGiamKhuyenMai = tongGiamKhuyenMai;
        this.diemSuDung = diemSuDung;
        this.diemDuocCong = diemDuocCong;
        this.tienCanThanhToan = tienCanThanhToan;
    }

    public String getMaKH() { return maKH; }
    public int getDiemHienTai() { return diemHienTai; }
    public String getMaKM() { return maKM; }
    public boolean isDungDiem() { return dungDiem; }
    public List<DongBaoGia> getDanhSachDong() { return new ArrayList<>(danhSachDong); }
    public BigDecimal getTongTienHang() { return tongTienHang; }
    public BigDecimal getTongGiamKhuyenMai() { return tongGiamKhuyenMai; }
    public int getDiemSuDung() { return diemSuDung; }
    public int getDiemDuocCong() { return diemDuocCong; }
    public BigDecimal getTienCanThanhToan() { return tienCanThanhToan; }

    /** Danh sách nhãn các khuyến mãi thực tế được áp dụng trong đơn (đã khử trùng, giữ thứ tự). */
    public List<String> layDanhSachNhanKhuyenMai() {
        Set<String> ketQua = new LinkedHashSet<>();
        for (DongBaoGia d : danhSachDong) {
            if (d.coKhuyenMaiApDung()) {
                ketQua.add(d.layNhanKhuyenMai());
            }
        }
        return new ArrayList<>(ketQua);
    }

    /** Chuỗi tóm tắt ngắn gọn các mã khuyến mãi đã áp dụng (tự động và/hoặc nhập mã). */
    public String layTomTatKhuyenMaiApDung() {
        List<String> ds = layDanhSachNhanKhuyenMai();
        return ds.isEmpty() ? "Không áp dụng" : String.join(", ", ds);
    }

    /** Danh sách mô tả chi tiết từng khuyến mãi đang áp dụng kèm tên chương trình (nếu có). */
    public List<String> layChiTietKhuyenMaiApDung() {
        Map<String, String> map = new LinkedHashMap<>();
        for (DongBaoGia d : danhSachDong) {
            if (d.coKhuyenMaiApDung() && !map.containsKey(d.getMaKM())) {
                String nhan = d.layNhanKhuyenMai();
                String ten = (d.getTenKM() == null || d.getTenKM().isBlank()) ? "" : " — " + d.getTenKM();
                map.put(d.getMaKM(), nhan + ten);
            }
        }
        return new ArrayList<>(map.values());
    }

    /** Kiểm tra mã nhập tay (nếu có) có đang trực tiếp được chọn ở ít nhất 1 dòng hay không. */
    public boolean coApDungMaNhapTay() {
        if (maKM == null || maKM.isBlank()) {
            return false;
        }
        for (DongBaoGia d : danhSachDong) {
            if (!d.coKhuyenMaiApDung()) {
                continue;
            }
            if (maKM.equalsIgnoreCase(d.getMaKM())
                    || (d.getMaCode() != null && maKM.equalsIgnoreCase(d.getMaCode()))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BaoGiaDTO other)) return false;
        return diemHienTai == other.diemHienTai
                && dungDiem == other.dungDiem
                && diemSuDung == other.diemSuDung
                && diemDuocCong == other.diemDuocCong
                && Objects.equals(maKH, other.maKH)
                && Objects.equals(maKM, other.maKM)
                && Objects.equals(danhSachDong, other.danhSachDong)
                && Objects.equals(tongTienHang, other.tongTienHang)
                && Objects.equals(tongGiamKhuyenMai, other.tongGiamKhuyenMai)
                && Objects.equals(tienCanThanhToan, other.tienCanThanhToan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maKH, diemHienTai, maKM, dungDiem, danhSachDong,
                tongTienHang, tongGiamKhuyenMai, diemSuDung, diemDuocCong, tienCanThanhToan);
    }

    /** Một dòng sản phẩm trong báo giá tạm tính khi bán hàng tại quầy. */
    public static class DongBaoGia {
        private final String maSP;
        private final String tenSP;
        private final int soLuong;
        private final BigDecimal donGia;
        private final BigDecimal giamKhuyenMai;
        private final BigDecimal giamDiem;
        private final String maKM;
        private final String tenKM;
        private final String maCode;
        private final boolean canNhapMa;

        public DongBaoGia(String maSP, String tenSP, int soLuong, BigDecimal donGia,
                          BigDecimal giamKhuyenMai, BigDecimal giamDiem, String maKM) {
            this(maSP, tenSP, soLuong, donGia, giamKhuyenMai, giamDiem, maKM, null, null, false);
        }

        public DongBaoGia(String maSP, String tenSP, int soLuong, BigDecimal donGia,
                          BigDecimal giamKhuyenMai, BigDecimal giamDiem, String maKM,
                          String tenKM, String maCode, boolean canNhapMa) {
            this.maSP = maSP;
            this.tenSP = tenSP;
            this.soLuong = soLuong;
            this.donGia = donGia;
            this.giamKhuyenMai = giamKhuyenMai;
            this.giamDiem = giamDiem;
            this.maKM = maKM;
            this.tenKM = tenKM;
            this.maCode = maCode;
            this.canNhapMa = canNhapMa;
        }

        public String getMaSP() { return maSP; }
        public String getTenSP() { return tenSP; }
        public int getSoLuong() { return soLuong; }
        public BigDecimal getDonGia() { return donGia; }
        public BigDecimal getGiamKhuyenMai() { return giamKhuyenMai; }
        public BigDecimal getGiamDiem() { return giamDiem; }
        public String getMaKM() { return maKM; }
        public String getTenKM() { return tenKM; }
        public String getMaCode() { return maCode; }
        public boolean isCanNhapMa() { return canNhapMa; }

        /** Có khuyến mãi thực tế được áp dụng trên dòng này hay không. */
        public boolean coKhuyenMaiApDung() {
            return maKM != null && !maKM.isBlank() && giamKhuyenMai != null && giamKhuyenMai.signum() > 0;
        }

        /** Nhãn thể hiện mã khuyến mãi (phân biệt tự động hay nhập mã). */
        public String layNhanKhuyenMai() {
            if (maKM == null || maKM.isBlank()) {
                return "";
            }
            if (canNhapMa && maCode != null && !maCode.isBlank()) {
                return maKM + " [Mã: " + maCode + "]";
            }
            return maKM + " (Tự động)";
        }

        /** Tổng tiền hàng của dòng trước khi trừ giảm giá. */
        public BigDecimal getTongTienHang() {
            return donGia.multiply(BigDecimal.valueOf(soLuong));
        }

        /** Số tiền khách thực trả cho dòng này sau khuyến mãi và điểm. */
        public BigDecimal getTienThucTra() {
            return getTongTienHang().subtract(giamKhuyenMai).subtract(giamDiem);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof DongBaoGia other)) return false;
            return soLuong == other.soLuong
                    && Objects.equals(maSP, other.maSP)
                    && Objects.equals(tenSP, other.tenSP)
                    && Objects.equals(donGia, other.donGia)
                    && Objects.equals(giamKhuyenMai, other.giamKhuyenMai)
                    && Objects.equals(giamDiem, other.giamDiem)
                    && Objects.equals(maKM, other.maKM);
        }

        @Override
        public int hashCode() {
            return Objects.hash(maSP, tenSP, soLuong, donGia, giamKhuyenMai, giamDiem, maKM);
        }
    }
}
