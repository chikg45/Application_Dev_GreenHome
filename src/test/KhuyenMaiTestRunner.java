package test;

import bus.KhuyenMaiBUS;
import entity.KhuyenMai;
import entity.SanPham;
import entity.SanPhamKhuyenMai;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.LoaiGiam;
import enums.TinhTrangSP;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Bộ kiểm thử tự động độc lập cho phân hệ Quản lý Khuyến mãi (UC006).
 * Bao phủ đầy đủ 3 nhóm ca kiểm thử: Normal / Boundary / Abnormal, chạy không cần SQL Server.
 */
public final class KhuyenMaiTestRunner {

    private static int dat = 0;
    private static int thatBai = 0;

    private KhuyenMaiTestRunner() {
    }

    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println("  GREEN HOME - KIEM THU TU DONG PHAN HE KHUYEN MAI (UC006)");
        System.out.println("============================================================");

        LocalDateTime now = LocalDateTime.now();

        kiemTra("T01 Normal - KhuyenMai giảm theo % & số tiền tính tiền giảm chính xác", () -> {
            KhuyenMai kmPT = new KhuyenMai("KM00000001", "Sale hè 10%", 10,
                    now.minusDays(1), now.plusDays(5), "Giảm 10%", LoaiGiam.PHAN_TRAM, 0);
            xacNhanBang(1_500_000.0, kmPT.tinhTienGiamTaiThoiDiem(15_000_000, now), 0.01);

            KhuyenMai kmTien = new KhuyenMai("KM00000002", "Giảm 1 triệu", 0,
                    now.minusDays(1), now.plusDays(5), "Giảm trực tiếp", LoaiGiam.SO_TIEN, 1_000_000);
            xacNhanBang(1_000_000.0, kmTien.tinhTienGiamTaiThoiDiem(15_000_000, now), 0.01);
        });

        kiemTra("T02 Boundary - KM giảm tiền lớn hơn giá sản phẩm không làm giá âm", () -> {
            KhuyenMai km = new KhuyenMai("KM00000003", "Giảm sâu", 0,
                    now.minusDays(1), now.plusDays(2), "", LoaiGiam.SO_TIEN, 2_000_000);
            xacNhanBang(500_000.0, km.tinhTienGiamTaiThoiDiem(500_000, now), 0.01);
        });

        kiemTraNgoaiLe("T03 Abnormal - Chặn thời gian kết thúc trước thời gian bắt đầu",
                IllegalArgumentException.class, () -> {
                    new KhuyenMai("KM00000004", "Sai ngày", 10,
                            now.plusDays(3), now.minusDays(1), "", LoaiGiam.PHAN_TRAM, 0);
                });

        kiemTra("T04 Normal - Khuyến mãi riêng (maCode), điều kiện đơn tối thiểu & chỉ khách thành viên", () -> {
            KhuyenMai km = new KhuyenMai("KM00000005", "VIP 2026", 15,
                    now.minusDays(1), now.plusDays(5), "", LoaiGiam.PHAN_TRAM, 0);
            km.setDieuKienApDung(true, "vip_2026", 10_000_000, true);

            xacNhanDung(km.isCanNhapMa(), "Phải bật canNhapMa");
            xacNhanBang("VIP_2026", km.getMaCode());
            xacNhanDung(km.khopMaNhap("  vip_2026 "), "Khớp mã không phân biệt hoa thường");
            xacNhanDung(!km.duDieuKienDonHang(12_000_000, true), "Khách vãng lai không đủ điều kiện");
            xacNhanDung(!km.duDieuKienDonHang(9_999_999, false), "Đơn < 10tr không đủ điều kiện");
            xacNhanDung(km.duDieuKienDonHang(10_000_000, false), "Thành viên + đơn đúng 10tr -> hợp lệ");
        });

        kiemTraNgoaiLe("T05 Abnormal - Khuyến mãi riêng có maCode rỗng bị từ chối",
                IllegalArgumentException.class, () -> {
                    KhuyenMai km = new KhuyenMai("KM00000006", "Test", 10,
                            now.minusDays(1), now.plusDays(1), "", LoaiGiam.PHAN_TRAM, 0);
                    km.setDieuKienApDung(true, "   ", 0, false);
                });

        kiemTra("T06 Normal - Copy Constructor của KhuyenMai & SanPhamKhuyenMai", () -> {
            KhuyenMai km = new KhuyenMai("KM00000007", "Ưu đãi TV", 12,
                    now.minusDays(1), now.plusDays(4), "Mô tả", LoaiGiam.PHAN_TRAM, 0);
            km.setDieuKienApDung(true, "GREEN2026", 5_000_000, true);
            KhuyenMai banSao = new KhuyenMai(km);
            xacNhanBang(km.getMaKM(), banSao.getMaKM());
            xacNhanBang("GREEN2026", banSao.getMaCode());
            xacNhanDung(banSao.isChiKhachThanhVien(), "Copy giữ nguyên chiKhachThanhVien");

            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp = new SanPham("SP0001", "Smart Tivi 55 inch", DanhMucSP.TIVI, th,
                    "", 15_000_000, "Q60", "Chiếc", "", TinhTrangSP.DangBan, 10, 0, 2, "");
            SanPhamKhuyenMai lk1 = new SanPhamKhuyenMai(sp, km);
            SanPhamKhuyenMai lk2 = new SanPhamKhuyenMai(lk1);
            xacNhanDung(lk1.equals(lk2), "SanPhamKhuyenMai Copy Constructor giữ bằng nhau theo (maSP, maKM)");
        });

        kiemTra("T07 Normal - KhuyenMaiBUS.locTheoTieuChi lọc đúng danh mục, thương hiệu, giá, tồn & bỏ Ngừng bán", () -> {
            ThuongHieu ss = new ThuongHieu("TH001", "Samsung");
            ThuongHieu lg = new ThuongHieu("TH002", "LG");
            List<SanPham> nguon = List.of(
                    new SanPham("SP0001", "Tivi Samsung 55", DanhMucSP.TIVI, ss, "", 14_000_000, "S55", "Cái", "", TinhTrangSP.DangBan, 8, 1, 2, ""),
                    new SanPham("SP0002", "Tivi Samsung Ngừng", DanhMucSP.TIVI, ss, "", 14_000_000, "S50", "Cái", "", TinhTrangSP.NgungBan, 10, 0, 2, ""),
                    new SanPham("SP0003", "Tivi LG 55", DanhMucSP.TIVI, lg, "", 14_000_000, "L55", "Cái", "", TinhTrangSP.DangBan, 5, 0, 2, ""),
                    new SanPham("SP0004", "Máy giặt Samsung", DanhMucSP.MAY_GIAT, ss, "", 12_000_000, "M9", "Cái", "", TinhTrangSP.DangBan, 10, 0, 2, "")
            );
            List<SanPham> kq = KhuyenMaiBUS.locTheoTieuChi(nguon, "tivi", DanhMucSP.TIVI, "TH001", 10_000_000.0, 20_000_000.0, 5);
            xacNhanBang(1, kq.size());
            xacNhanBang("SP0001", kq.get(0).getMaSP());
        });

        kiemTraNgoaiLe("T08 Abnormal - KhuyenMaiBUS.locTheoTieuChi chặn Giá từ > Giá đến",
                IllegalArgumentException.class, () -> {
                    KhuyenMaiBUS.locTheoTieuChi(List.of(), "", null, null, 20_000_000.0, 10_000_000.0, null);
                });

        kiemTra("T09 Normal - KhuyenMaiBUS.layTrangThai xác định đúng 4 trạng thái theo thời gian thực", () -> {
            KhuyenMaiBUS bus = new KhuyenMaiBUS();
            KhuyenMai sap = new KhuyenMai("KM00000010", "Sắp", 5, now.plusDays(2), now.plusDays(10), "", LoaiGiam.PHAN_TRAM, 0);
            KhuyenMai dang = new KhuyenMai("KM00000011", "Đang", 5, now.minusDays(2), now.plusDays(10), "", LoaiGiam.PHAN_TRAM, 0);
            KhuyenMai sapKT = new KhuyenMai("KM00000012", "Sắp KT", 5, now.minusDays(5), now.plusHours(12), "", LoaiGiam.PHAN_TRAM, 0);
            KhuyenMai het = new KhuyenMai("KM00000013", "Hết", 5, now.minusDays(10), now.minusDays(1), "", LoaiGiam.PHAN_TRAM, 0);

            xacNhanBang("Sắp diễn ra", bus.layTrangThai(sap));
            xacNhanBang("Đang diễn ra", bus.layTrangThai(dang));
            xacNhanBang("Sắp kết thúc", bus.layTrangThai(sapKT));
            xacNhanBang("Đã kết thúc", bus.layTrangThai(het));
        });

        kiemTraNgoaiLe("T10 Abnormal - Phân quyền: KhuyenMaiBUS chặn thao tác ghi khi chưa đăng nhập (SecurityException)",
                SecurityException.class, () -> {
                    new KhuyenMaiBUS().xoa("KM00000001");
                });

        System.out.println("------------------------------------------------------------");
        System.out.println("TONG KET: " + dat + "/" + (dat + thatBai) + " PASS | " + thatBai + " FAIL");
        System.out.println("============================================================");
        if (thatBai > 0) {
            System.exit(1);
        }
    }

    private static void kiemTra(String ten, Runnable r) {
        try {
            r.run();
            dat++;
            System.out.println("  [PASS] " + ten);
        } catch (Throwable ex) {
            thatBai++;
            System.out.println("  [FAIL] " + ten + " -> " + ex.getMessage());
        }
    }

    private static void kiemTraNgoaiLe(String ten, Class<? extends Throwable> loai, Runnable r) {
        try {
            r.run();
            thatBai++;
            System.out.println("  [FAIL] " + ten + " -> Không ném " + loai.getSimpleName());
        } catch (Throwable ex) {
            if (loai.isInstance(ex)) {
                dat++;
                System.out.println("  [PASS] " + ten);
            } else {
                thatBai++;
                System.out.println("  [FAIL] " + ten + " -> Sai ngoại lệ: " + ex.getClass().getSimpleName());
            }
        }
    }

    private static void xacNhanDung(boolean dk, String msg) {
        if (!dk) throw new AssertionError(msg);
    }

    private static void xacNhanBang(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("Kỳ vọng [" + expected + "] nhưng nhận [" + actual + "]");
        }
    }

    private static void xacNhanBang(double expected, double actual, double eps) {
        if (Math.abs(expected - actual) > eps) {
            throw new AssertionError("Kỳ vọng [" + expected + "] nhưng nhận [" + actual + "]");
        }
    }
}
