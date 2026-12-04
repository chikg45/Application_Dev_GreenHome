package entity;

import enums.DanhMucSP;
import enums.TinhTrangSP;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Thực thể Sản phẩm (Bảng dbo.SanPham), lưu thông tin và quản lý tồn kho, tình trạng kinh doanh.
 */
public class SanPham {
    private String maSP;
    private String tenSP;
    private DanhMucSP danhMuc;
    private ThuongHieu thuongHieu;
    private String thongSoKyThuat;
    private double giaNiemYet;
    private String model;
    private String donViTinh;
    private String moTaSP;
    private TinhTrangSP tinhTrang;
    private int soLuongTon;
    private int soLuongLoi;
    private int soLuongTonToiThieu;
    private String hinhAnh;
    private final List<KhuyenMai> khuyenMais = new ArrayList<>();

    /** Khởi tạo sản phẩm rỗng. */
    public SanPham() {
    }

    /** Khởi tạo sản phẩm đầy đủ thông tin (mặc định số lượng lỗi = 0). */
    public SanPham(String maSP, String tenSP, DanhMucSP danhMuc,
                   ThuongHieu thuongHieu, String thongSoKyThuat,
                   double giaNiemYet, String model, String donViTinh,
                   String moTaSP, TinhTrangSP tinhTrang, int soLuongTon,
                   int soLuongTonToiThieu, String hinhAnh) {
        setMaSP(maSP);
        setTenSP(tenSP);
        setDanhMuc(danhMuc);
        setThongSoKyThuat(thongSoKyThuat);
        setGiaNiemYet(giaNiemYet);
        setModel(model);
        setDonViTinh(donViTinh);
        setMoTaSP(moTaSP);
        setSoLuongTon(soLuongTon);
        setSoLuongLoi(0);
        setSoLuongTonToiThieu(soLuongTonToiThieu);
        setHinhAnh(hinhAnh);
        setTinhTrang(tinhTrang);
        setThuongHieu(thuongHieu);
    }

    /** Khởi tạo sản phẩm đầy đủ thông tin kèm số lượng lỗi từ CSDL. */
    public SanPham(String maSP, String tenSP, DanhMucSP danhMuc,
                   ThuongHieu thuongHieu, String thongSoKyThuat,
                   double giaNiemYet, String model, String donViTinh,
                   String moTaSP, TinhTrangSP tinhTrang, int soLuongTon,
                   int soLuongLoi, int soLuongTonToiThieu, String hinhAnh) {
        this(maSP, tenSP, danhMuc, thuongHieu, thongSoKyThuat,
                giaNiemYet, model, donViTinh, moTaSP, tinhTrang,
                soLuongTon, soLuongTonToiThieu, hinhAnh);
        setSoLuongLoi(soLuongLoi);
    }

    /** Sao chép thông tin sản phẩm thành bản sao độc lập. */
    public SanPham(SanPham goc) {
        if (goc == null) {
            throw new IllegalArgumentException("Sản phẩm sao chép không được null.");
        }
        this.maSP = goc.maSP;
        this.tenSP = goc.tenSP;
        this.danhMuc = goc.danhMuc;
        this.thuongHieu = goc.thuongHieu;
        this.thongSoKyThuat = goc.thongSoKyThuat;
        this.giaNiemYet = goc.giaNiemYet;
        this.model = goc.model;
        this.donViTinh = goc.donViTinh;
        this.moTaSP = goc.moTaSP;
        this.tinhTrang = goc.tinhTrang;
        this.soLuongTon = goc.soLuongTon;
        this.soLuongLoi = goc.soLuongLoi;
        this.soLuongTonToiThieu = goc.soLuongTonToiThieu;
        this.hinhAnh = goc.hinhAnh;
        this.khuyenMais.addAll(goc.khuyenMais);
    }

    public String getMaSP() {
        return maSP;
    }

    public void setMaSP(String maSP) {
        if (maSP == null || maSP.isBlank() || maSP.length() > 20) {
            throw new IllegalArgumentException("Mã sản phẩm không hợp lệ.");
        }
        if (this.maSP != null && !this.maSP.equals(maSP)) {
            throw new IllegalArgumentException("Mã sản phẩm không được đổi sau khi tạo.");
        }
        this.maSP = maSP;
    }

    public String getTenSP() {
        return tenSP;
    }

    public void setTenSP(String tenSP) {
        if (tenSP == null || tenSP.trim().length() < 2 || tenSP.trim().length() > 100) {
            throw new IllegalArgumentException("Tên sản phẩm phải từ 2 đến 100 ký tự.");
        }
        this.tenSP = tenSP.trim();
    }

    public DanhMucSP getDanhMuc() {
        return danhMuc;
    }

    public void setDanhMuc(DanhMucSP danhMuc) {
        if (danhMuc == null) {
            throw new IllegalArgumentException("Danh mục không hợp lệ.");
        }
        this.danhMuc = danhMuc;
    }

    public ThuongHieu getThuongHieu() {
        return thuongHieu;
    }

    public void setThuongHieu(ThuongHieu thuongHieu) {
        if (thuongHieu == null) {
            throw new IllegalArgumentException("Thương hiệu không được trống.");
        }
        if (this.thuongHieu == thuongHieu) {
            return;
        }
        if (this.thuongHieu != null) {
            this.thuongHieu.xoaKhoiDanhSach(this);
        }
        this.thuongHieu = thuongHieu;
        thuongHieu.themVaoDanhSach(this);
    }

    public String getThongSoKyThuat() {
        return thongSoKyThuat;
    }

    public void setThongSoKyThuat(String thongSoKyThuat) {
        this.thongSoKyThuat = thongSoKyThuat;
    }

    public double getGiaNiemYet() {
        return giaNiemYet;
    }

    public void setGiaNiemYet(double giaNiemYet) {
        if (!Double.isFinite(giaNiemYet) || giaNiemYet <= 0) {
            throw new IllegalArgumentException("Giá niêm yết phải lớn hơn 0.");
        }
        this.giaNiemYet = giaNiemYet;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getDonViTinh() {
        return donViTinh;
    }

    public void setDonViTinh(String donViTinh) {
        if (donViTinh == null || donViTinh.isBlank()) {
            throw new IllegalArgumentException("Đơn vị tính không được trống.");
        }
        this.donViTinh = donViTinh.trim();
    }

    public String getMoTaSP() {
        return moTaSP;
    }

    public void setMoTaSP(String moTaSP) {
        this.moTaSP = moTaSP;
    }

    public TinhTrangSP getTinhTrang() {
        return tinhTrang;
    }

    public void setTinhTrang(TinhTrangSP tinhTrang) {
        if (tinhTrang == null) {
            throw new IllegalArgumentException("Tình trạng không hợp lệ.");
        }
        this.tinhTrang = tinhTrang;
    }

    public int getSoLuongTon() {
        return soLuongTon;
    }

    public void setSoLuongTon(int soLuongTon) {
        if (soLuongTon < 0 || soLuongTon < soLuongLoi) {
            throw new IllegalArgumentException("Số lượng tồn không hợp lệ.");
        }
        this.soLuongTon = soLuongTon;
    }

    public int getSoLuongLoi() {
        return soLuongLoi;
    }

    public void setSoLuongLoi(int soLuongLoi) {
        if (soLuongLoi < 0 || soLuongLoi > soLuongTon) {
            throw new IllegalArgumentException("Số lượng lỗi không hợp lệ.");
        }
        this.soLuongLoi = soLuongLoi;
    }

    public int getSoLuongTonToiThieu() {
        return soLuongTonToiThieu;
    }

    public void setSoLuongTonToiThieu(int soLuongTonToiThieu) {
        if (soLuongTonToiThieu < 0) {
            throw new IllegalArgumentException("Tồn tối thiểu không được âm.");
        }
        this.soLuongTonToiThieu = soLuongTonToiThieu;
    }

    public String getHinhAnh() {
        return hinhAnh;
    }

    public void setHinhAnh(String hinhAnh) {
        this.hinhAnh = hinhAnh;
    }

    /** Tính số lượng sẵn sàng bán (tồn kho trừ hàng lỗi). */
    public int getSoLuongCoTheBan() {
        return soLuongTon - soLuongLoi;
    }

    /** Kiểm tra sản phẩm còn bán được ít nhất 1 đơn vị hay không. */
    public boolean kiemTraCoTheBan() {
        return tinhTrang == TinhTrangSP.DangBan && getSoLuongCoTheBan() > 0;
    }

    /** Kiểm tra sản phẩm đủ số lượng cần bán hay không. */
    public boolean kiemTraDuSoLuongBan(int soLuongCan) {
        return soLuongCan > 0 && tinhTrang == TinhTrangSP.DangBan && getSoLuongCoTheBan() >= soLuongCan;
    }

    /** Kiểm tra tồn kho đủ bán cho số lượng yêu cầu. */
    public boolean kiemTraCoTheBan(int soLuongCan) {
        return kiemTraDuSoLuongBan(soLuongCan);
    }

    /** Tự động cập nhật Đang bán / Hết hàng theo tồn sẵn bán (giữ nguyên nếu Ngừng bán). */
    public void capNhatTinhTrang() {
        if (tinhTrang == TinhTrangSP.NgungBan) {
            return;
        }
        tinhTrang = (getSoLuongCoTheBan() == 0) ? TinhTrangSP.HetHang : TinhTrangSP.DangBan;
    }

    /** Điều chỉnh số lượng tồn kho theo delta và đồng bộ tình trạng. */
    public void capNhatSoLuong(int delta) {
        long slMoi = (long) soLuongTon + delta;
        if (slMoi < 0 || slMoi > Integer.MAX_VALUE || slMoi < soLuongLoi) {
            throw new IllegalArgumentException("Cập nhật số lượng tồn không hợp lệ.");
        }
        setSoLuongTon((int) slMoi);
        capNhatTinhTrang();
    }

    /** Điều chỉnh số lượng hàng lỗi theo delta và đồng bộ tình trạng. */
    public void capNhatSoLuongLoi(int delta) {
        long slMoi = (long) soLuongLoi + delta;
        if (slMoi < 0 || slMoi > soLuongTon) {
            throw new IllegalArgumentException("Cập nhật số lượng lỗi không hợp lệ.");
        }
        setSoLuongLoi((int) slMoi);
        capNhatTinhTrang();
    }

    /** Trả về ngưỡng cảnh báo tồn tối thiểu (mặc định 5 nếu chưa cài đặt). */
    public int layNguongCanhBao() {
        return soLuongTonToiThieu > 0 ? soLuongTonToiThieu : 5;
    }

    /** Kiểm tra sản phẩm đang bán có sắp chạm ngưỡng hết hàng hay không. */
    public boolean dangSapHetHang() {
        return tinhTrang == TinhTrangSP.DangBan
                && getSoLuongCoTheBan() > 0
                && getSoLuongCoTheBan() <= layNguongCanhBao();
    }

    public void themKhuyenMai(KhuyenMai khuyenMai) {
        if (khuyenMai == null) {
            throw new IllegalArgumentException("Khuyến mãi không được null.");
        }
        if (!khuyenMais.contains(khuyenMai)) {
            khuyenMais.add(khuyenMai);
        }
    }

    public void xoaKhuyenMai(KhuyenMai khuyenMai) {
        khuyenMais.remove(khuyenMai);
    }

    public List<KhuyenMai> getKhuyenMais() {
        return new ArrayList<>(khuyenMais);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SanPham other)) return false;
        return Objects.equals(maSP, other.maSP);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maSP);
    }

    @Override
    public String toString() {
        return "SanPham{maSP='" + maSP + "', tenSP='" + tenSP
                + "', giaNiemYet=" + giaNiemYet + ", tinhTrang=" + tinhTrang + "}";
    }
}
