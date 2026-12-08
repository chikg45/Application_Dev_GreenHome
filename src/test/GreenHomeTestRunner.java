package test;

import bus.BanHangBUS;
import bus.DangNhapBUS;
import bus.DoiTraBUS;
import bus.HoaDonBUS;
import bus.KhachHangBUS;
import bus.KhuyenMaiBUS;
import bus.NhanVienBUS;
import bus.PhanCongCaBUS;
import bus.SanPhamBUS;
import bus.ThongKeBUS;
import dto.ThongKeDTO;
import dto.BaoGiaDTO;
import dto.DoiTraDTO;
import dto.GioHangDTO;
import dto.KetQuaQuetDTO;
import entity.CaLamViec;
import entity.ChiTietDonHang;
import entity.ChiTietHoaDon;
import entity.ChiTietPhieuDoiTra;
import entity.DonHang;
import entity.HoaDon;
import entity.KhachHang;
import entity.KhuyenMai;
import entity.NhanVien;
import entity.PhanCongCa;
import entity.PhieuDoiTra;
import entity.SanPham;
import entity.SanPhamKhuyenMai;
import entity.TaiKhoan;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.HinhThucXuLy;
import enums.LoaiGiam;
import enums.LoaiMaQuet;
import enums.PhuongThucThanhToan;
import enums.TinhTrangKhiDoiTra;
import enums.TinhTrangSP;
import enums.TrangThaiDonHang;
import enums.TrangThaiDuyet;
import enums.VaiTro;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;
import report.InBaoCaoJasper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import java.awt.Image;
import java.awt.image.BufferedImage;
import util.ExcelXlsx;
import util.SerialUtils;
import util.MatKhau;
import util.MayQuetCamera;
import util.QuanLyHoanTac;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bộ kiểm thử tự động (Automated Test Runner) cho dự án Green Home.
 * <p>
 * Kiểm thử thuần túy các quy tắc OOP, 15 Entity, bảo mật {@link MatKhau}, bộ hoàn tác
 * {@link QuanLyHoanTac} và toàn bộ logic nghiệp vụ tầng BUS theo 3 phân vùng
 * Normal (Bình thường), Boundary (Biên), Abnormal (Ngoại lệ) — chạy độc lập không cần CSDL.
 * </p>
 */
public class GreenHomeTestRunner {

    private static int tongSoTest = 0;
    private static int soPass = 0;
    private static int soFail = 0;

    /**
     * Điểm khởi chạy bộ kiểm thử tự động 63 ca kiểm thử.
     *
     * @param args Tham số dòng lệnh (không sử dụng)
     */
    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println("   GREEN HOME - AUTOMATED TEST SUITE (NORMAL/BOUNDARY/ABNORMAL)");
        System.out.println("============================================================");

        chayNhom1EntityVaOOP();
        chayNhom2BaoMatMatKhau();
        chayNhom3NghiepVuBanHang();
        chayNhom4NghiepVuDoiTraVaKhac();
        chayNhom5NghiepVuMoRong();

        kiemTra("CART-01 Normal - Tăng số lượng giữ nguyên Serial; giảm ô trống không mất Serial", () -> {
            GioHangDTO gio = new GioHangDTO();
            gio.datSoLuong("SP0001", 2);
            gio.datSerialTaiViTri("SP0001", 1, "SN-B");
            gio.datSoLuong("SP0001", 3);
            xacNhanBang(List.of("", "SN-B", ""), gio.layDanhSachSerialTungMay("SP0001"), "Tăng thêm ô trống");
            gio.datSoLuong("SP0001", 1);
            xacNhanBang(List.of("SN-B"), gio.layDanhSachSerialTungMay("SP0001"), "Chỉ bỏ ô trống");
        });
        kiemTra("CART-02 Boundary - Giảm 3 máy còn 2, chỉ bỏ đúng máy được chọn", () -> {
            GioHangDTO gio = new GioHangDTO();
            gio.datSoLuong("SP0001", 3);
            gio.datSerial("SP0001", "SN-A, SN-B, SN-C");
            xacNhanDung(gio.canChonMayLoaiBo("SP0001", 2), "Phải chọn thiết bị");
            gio.giamSoLuongTheoMay("SP0001", 2, List.of(1));
            xacNhanBang(2, gio.laySoLuong("SP0001"), "Số lượng còn 2");
            xacNhanBang(List.of("SN-A", "SN-C"), gio.layDanhSachSerialTungMay("SP0001"), "Giữ đúng A và C");
            xacNhanBang("SN-A, SN-C", gio.laySerial("SP0001"), "Chuỗi Serial đồng bộ");
        });
        kiemTra("CART-03 Abnormal - Không tự xóa Serial; lựa chọn sai không đổi giỏ", () -> {
            GioHangDTO gio = new GioHangDTO();
            gio.datSoLuong("SP0001", 3);
            gio.datSerial("SP0001", "SN-A, SN-B, SN-C");
            for (Runnable thaoTac : List.<Runnable>of(
                    () -> gio.datSoLuong("SP0001", 2),
                    () -> gio.giamSoLuongTheoMay("SP0001", 1, List.of(0, 0)),
                    () -> gio.giamSoLuongTheoMay("SP0001", 2, List.of(3)),
                    () -> gio.giamSoLuongTheoMay("SP0001", 2, List.of()))) {
                boolean biChan = false;
                try { thaoTac.run(); } catch (IllegalArgumentException ex) { biChan = true; }
                xacNhanDung(biChan, "Chặn thao tác không hợp lệ");
                xacNhanBang(3, gio.laySoLuong("SP0001"), "Giữ nguyên số lượng");
                xacNhanBang("SN-A, SN-B, SN-C", gio.laySerial("SP0001"), "Giữ nguyên toàn bộ Serial");
            }
        });
        kiemTra("PROMO-DISP-01 Normal - Hiển thị mã khuyến mãi tự động, mã nhập riêng và điểm tích lũy trên báo giá", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp = new SanPham("SP0099", "Tivi Test", DanhMucSP.TIVI, th, "",
                    10_000_000, "TV99", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            KhuyenMai kmTuDong = new KhuyenMai("KM00000001", "Ưu đãi tự động 5%", 5,
                    now.minusDays(1), now.plusDays(5), "", LoaiGiam.PHAN_TRAM, 0);
            KhuyenMai kmRieng = new KhuyenMai("KM00000005", "Mã VIP 15%", 15,
                    now.minusDays(1), now.plusDays(5), "", LoaiGiam.PHAN_TRAM, 0);
            kmRieng.setDieuKienApDung(true, "VIP2026", 0, true);
            sp.themKhuyenMai(kmTuDong);
            sp.themKhuyenMai(kmRieng);

            KhachHang khTV = new KhachHang("KH00000099", "Nguyễn Văn A", "0909123456", "", 50);
            BaoGiaDTO bgAuto = BanHangBUS.tinhGia(List.of(sp), Map.of("SP0099", 1), khTV, "", false, now);
            xacNhanBang("KM00000001 (Tự động)", BanHangBUS.tomTatKhuyenMaiApDung(bgAuto), "Hiển thị mã KM tự động");
            xacNhanDung(BanHangBUS.tomTatDiemTichLuy(bgAuto).contains("+95 điểm"), "Hiển thị điểm cộng (+95 điểm)");

            BaoGiaDTO bgCode = BanHangBUS.tinhGia(List.of(sp), Map.of("SP0099", 1), khTV, "vip2026", true, now);
            xacNhanBang("KM00000005 [Mã: VIP2026]", BanHangBUS.tomTatKhuyenMaiApDung(bgCode), "Hiển thị mã KM nhập tay");
            xacNhanBang(50, bgCode.getDiemSuDung(), "Dùng 50 điểm");
            xacNhanBang(84, bgCode.getDiemDuocCong(), "Tích 84 điểm từ 8.450.000đ");
            xacNhanDung(BanHangBUS.tomTatDiemTichLuy(bgCode).contains("+84 điểm (sau đơn: 84 điểm)"),
                    "Hiển thị điểm cộng và số dư sau đơn");
        });
        kiemTra("PROMO-DISP-02 Normal - Hóa đơn & bản in Jasper thể hiện mã KM tự động/nhập tay và tích điểm", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp1 = new SanPham("SP0091", "Tivi 55", DanhMucSP.TIVI, th, "",
                    10_000_000, "T55", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            SanPham sp2 = new SanPham("SP0092", "Loa Soundbar", DanhMucSP.PHU_KIEN_DIEN_TU, th, "",
                    2_000_000, "SB1", "Bộ", "", TinhTrangSP.DangBan, 5, 0, 1);
            KhuyenMai kmAuto = new KhuyenMai("KM00000001", "KM chung", 10,
                    now.minusDays(1), now.plusDays(5), "", LoaiGiam.PHAN_TRAM, 0);
            KhuyenMai kmCode = new KhuyenMai("KM00000008", "KM VIP", 0,
                    now.minusDays(1), now.plusDays(5), "", LoaiGiam.SO_TIEN, 300_000);
            kmCode.setDieuKienApDung(true, "VIP300", 0, true);

            KhachHang kh = new KhachHang("KH00000091", "Trần Thị B", "0908111222", "", 100);
            NhanVien nv = new NhanVien(); nv.setMaNV("NV0001"); nv.setHoTen("Thu ngân Test");
            HoaDon hd = new HoaDon("HD00000991", now, PhuongThucThanhToan.TIEN_MAT, kh, nv, null);
            hd.setDiemSuDung(50);
            hd.setTienKhachDua(new BigDecimal("11000000"));
            hd.setTienThoi(new BigDecimal("350000"));
            hd.themChiTietHoaDon(new ChiTietHoaDon(1, 10_000_000, "SN-TV-01", 1_050_000, sp1, hd, kmAuto));
            hd.themChiTietHoaDon(new ChiTietHoaDon(1, 2_000_000, "SN-SB-01", 300_000, sp2, hd, kmCode));

            String tomTatKM = HoaDonBUS.tomTatKhuyenMaiHoaDon(hd);
            xacNhanDung(tomTatKM.contains("KM00000001 (Tự động)"), "Hóa đơn thể hiện KM tự động");
            xacNhanDung(tomTatKM.contains("KM00000008 [Mã: VIP300]"), "Hóa đơn thể hiện KM nhập mã");
            xacNhanBang(106, HoaDonBUS.tinhDiemTichLuyHoaDon(hd), "Tính điểm cộng từ 10.650.000đ = 106 điểm");
            xacNhanDung(HoaDonBUS.tomTatTichDiemChoIn(hd).contains("-50 điểm")
                    && HoaDonBUS.tomTatTichDiemChoIn(hd).contains("+106 điểm"), "Chuỗi in thể hiện cả điểm dùng và điểm cộng");
            JasperPrint jp = InBaoCaoJasper.taoBanInHoaDon(hd, List.of());
            xacNhanDung(jp.getPages().size() >= 1, "Bản in hóa đơn có KM + điểm sinh thành công");
        });

        System.out.println("------------------------------------------------------------");
        System.out.printf("TONG KET: %d/%d PASS | %d FAIL%n", soPass, tongSoTest, soFail);
        System.out.println("============================================================");
        if (soFail > 0) {
            System.exit(1);
        }
    }

    /** Nhóm 1: Kiểm thử 15 Entity và phương thức nội tại OOP (16 ca: T01..T16). */
    private static void chayNhom1EntityVaOOP() {
        System.out.println("\n[1] KIEM THU 15 ENTITY & PHUONG THUC NOI TAI OOP");

        kiemTra("T01 Normal - NhanVien hợp lệ đủ 20 tuổi + duTuoiLaoDong() + Copy Constructor", () -> {
            NhanVien nv = new NhanVien("NV0001", "Nguyễn Văn A", "0901234567",
                    "079200001234", LocalDate.now().minusYears(20), LocalDate.now(), "TP.HCM", null);
            xacNhanDung(nv.duTuoiLaoDong(), "Nhân viên 20 tuổi đủ tuổi lao động");
            NhanVien banSao = new NhanVien(nv);
            xacNhanBang(nv, banSao, "equals() theo maNV");
            xacNhanBang(nv.hashCode(), banSao.hashCode(), "hashCode() khớp");
            xacNhanBang("Nguyễn Văn A", banSao.getHoTen(), "Copy Constructor hoTen");
        });

        kiemTra("T02 Boundary - NhanVien vừa tròn đúng 18 tuổi -> HỢP LỆ", () -> {
            NhanVien nv = new NhanVien("NV0002", "Trần Thị B", "0912345678",
                    "079200005678", LocalDate.now().minusYears(18), LocalDate.now(), "TP.HCM", null);
            xacNhanBang("NV0002", nv.getMaNV(), "maNV");
            xacNhanDung(nv.duTuoiLaoDong(), "Đúng 18 tuổi đạt ngưỡng lao động");
        });

        kiemTraNgoaiLe("T03 Abnormal - NhanVien 17 tuổi chưa đủ tuổi lao động -> TỪ CHỐI",
                IllegalArgumentException.class, () -> {
                    new NhanVien("NV0003", "Lê Văn C", "0923456789",
                            "079200009999", LocalDate.now().minusYears(17), LocalDate.now(), "TP.HCM", null);
                });

        kiemTraNgoaiLe("T04 Abnormal - NhanVien sai định dạng SĐT -> TỪ CHỐI",
                IllegalArgumentException.class, () -> {
                    NhanVien nv = new NhanVien();
                    nv.setSdtNV("12345");
                });

        kiemTra("T05 Normal + Security - TaiKhoan lưu hash, toString() không lộ mật khẩu, dangHoatDongHopLe()", () -> {
            String hash = MatKhau.taoHash("Greenhome@123".toCharArray());
            TaiKhoan tk = new TaiKhoan("TK0001", "quanly", hash, VaiTro.QUAN_LY);
            NhanVien nv = new NhanVien("NV0001", "Nguyễn Chí Tài", "0901234567",
                    "079200001234", LocalDate.of(1998, 1, 1), LocalDate.of(2023, 1, 1), "TP.HCM", tk);
            xacNhanDung(tk.dangHoatDongHopLe(), "Tài khoản và nhân viên đều hoạt động");
            nv.setDangLamViec(false);
            xacNhanDung(!tk.dangHoatDongHopLe(), "Nhân viên nghỉ việc thì dangHoatDongHopLe() trả về false");
            TaiKhoan banSao = new TaiKhoan(tk);
            xacNhanBang(tk, banSao, "Copy Constructor TaiKhoan");
            String str = tk.toString();
            xacNhanDung(!str.contains(hash) && !str.contains("Greenhome@123"),
                    "toString() tuyệt đối không lộ hash mật khẩu");
        });

        kiemTraNgoaiLe("T06 Abnormal - TaiKhoan từ chối mật khẩu plain-text chưa băm",
                IllegalArgumentException.class, () -> {
                    new TaiKhoan("TK0002", "nhanvien", "123456", VaiTro.NHAN_VIEN_BAN_HANG);
                });

        kiemTra("T07 Normal + Boundary - SanPham soLuongCoTheBan = tồn - lỗi (biên sắp hết & lỗi == tồn)", () -> {
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp = new SanPham("SP000001", "Smart TV 55 inch", DanhMucSP.TIVI, th,
                    "4K UHD", 12_000_000, "UA55", "Cái", "Mô tả", TinhTrangSP.DangBan, 10, 2, 3);
            xacNhanBang(8, sp.getSoLuongCoTheBan(), "10 - 2 = 8");
            xacNhanDung(!SanPhamBUS.sapHetHang(sp), "8 > 3 chưa sắp hết hàng");
            sp.setSoLuongLoi(7);
            xacNhanDung(SanPhamBUS.sapHetHang(sp), "Còn 3 (== ngưỡng 3) báo sắp hết hàng");
            sp.setSoLuongLoi(10);
            sp.capNhatTinhTrang();
            xacNhanBang(0, sp.getSoLuongCoTheBan(), "10 - 10 = 0");
            xacNhanBang(TinhTrangSP.HetHang, sp.getTinhTrang(), "Tồn khả dụng 0 tự chuyển HetHang");
            SanPham banSao = new SanPham(sp);
            xacNhanBang(sp, banSao, "Copy Constructor SanPham");
        });

        kiemTraNgoaiLe("T08 Abnormal - SanPham soLuongLoi > soLuongTon -> TỪ CHỐI",
                IllegalArgumentException.class, () -> {
                    ThuongHieu th = new ThuongHieu("TH001", "Samsung");
                    new SanPham("SP000002", "TV Lỗi", DanhMucSP.TIVI, th,
                            "", 5_000_000, "M1", "Cái", "", TinhTrangSP.DangBan, 5, 6, 2);
                });

        kiemTraNgoaiLe("T09 Abnormal - SanPham giaNiemYet <= 0 -> TỪ CHỐI",
                IllegalArgumentException.class, () -> {
                    SanPham sp = new SanPham();
                    sp.setGiaNiemYet(0);
                });

        kiemTra("T10 Normal - KhachHang intrinsic: laKhachVangLai, congDiem, truDiem, tinhDiemCongThem", () -> {
            KhachHang vangLai = new KhachHang("KH00000000", "Vãng lai", "0000000000", "", 0);
            xacNhanDung(vangLai.laKhachVangLai(), "SĐT 0000000000 là khách vãng lai");
            xacNhanBang(0, vangLai.tinhDiemCongThem(5_000_000), "Khách vãng lai cộng 0 điểm");

            KhachHang kh = new KhachHang("KH00000001", "Phạm Minh", "0988777666", "Quận 1", 25);
            xacNhanDung(!kh.laKhachVangLai(), "Khách thành viên");
            xacNhanBang(25_000.0, kh.quyDoiDiemRaTien(), 0.01, "25 điểm = 25.000đ");
            kh.congDiem(15);
            xacNhanBang(40, kh.getDiemTichLuy(), "25 + 15 = 40");
            kh.truDiem(10);
            xacNhanBang(30, kh.getDiemTichLuy(), "40 - 10 = 30");
            xacNhanBang(8, kh.tinhDiemCongThem(850_000), "850.000 -> 8 điểm");
            xacNhanBang(kh, new KhachHang(kh), "Copy Constructor KhachHang");
        });

        kiemTraNgoaiLe("T11 Abnormal - KhachHang truDiem vượt số dư hiện có -> TỪ CHỐI",
                IllegalArgumentException.class, () -> {
                    KhachHang kh = new KhachHang("KH00000001", "Phạm Minh", "0988777666", "Quận 1", 10);
                    kh.truDiem(20);
                });

        kiemTra("T12 Normal + Boundary - KhuyenMai intrinsic + SanPhamKhuyenMai Copy Constructor & equals", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp = new SanPham("SP000001", "Smart TV", DanhMucSP.TIVI, th,
                    "", 1_000_000, "M1", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            KhuyenMai km = new KhuyenMai("KM00000001", "Giảm cố định 2tr", 0,
                    now.minusDays(1), now.plusDays(1), "Trợ giá", LoaiGiam.SO_TIEN, 2_000_000);
            xacNhanDung(km.dieuKienKM(now), "Khuyến mãi đang trong hạn");
            xacNhanBang(1_000_000.0, km.tinhTienGiam(1_000_000), 0.01, "Giảm cố định tối đa bằng giá gốc");

            SanPhamKhuyenMai spkm1 = new SanPhamKhuyenMai(sp, km);
            SanPhamKhuyenMai spkm2 = new SanPhamKhuyenMai(spkm1);
            xacNhanBang(spkm1, spkm2, "Copy Constructor và equals SanPhamKhuyenMai");
            xacNhanBang(spkm1.hashCode(), spkm2.hashCode(), "hashCode SanPhamKhuyenMai khớp");
        });

        kiemTraNgoaiLe("T13 Abnormal - KhuyenMai ngayKetThuc < ngayBatDau -> TỪ CHỐI",
                IllegalArgumentException.class, () -> {
                    LocalDateTime now = LocalDateTime.now();
                    new KhuyenMai("KM00000002", "Sai ngày", 10, now.plusDays(2), now, "", LoaiGiam.PHAN_TRAM, 0);
                });

        kiemTra("T14 Normal - DonHang & HoaDon tính tiền hàng, giảm giá, thanh toán bằng phương thức nội tại", () -> {
            ThuongHieu th = new ThuongHieu("TH002", "LG");
            SanPham sp = new SanPham("SP000010", "Máy giặt LG", DanhMucSP.MAY_GIAT, th,
                    "9kg", 8_000_000, "FV1409", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            NhanVien nv = new NhanVien("NV0001", "Nguyễn Văn A", "0901234567",
                    "079200001234", LocalDate.of(1998, 1, 1), LocalDate.of(2024, 1, 1), "HCM", null);
            KhachHang kh = new KhachHang("KH00000001", "Khách A", "0909999888", "HCM", 10);

            DonHang dh = new DonHang("DH00000001", LocalDateTime.now(), TrangThaiDonHang.CHO_XAC_NHAN, "", kh, nv);
            ChiTietDonHang ctdh = new ChiTietDonHang();
            ctdh.setSanPham(sp);
            ctdh.setSoLuong(2);
            ctdh.setDonGia(8_000_000);
            dh.themChiTietDonHang(ctdh);
            xacNhanBang(16_000_000.0, dh.tinhTongTienDonHang(), 0.01, "DonHang.tinhTongTienDonHang()");

            HoaDon hd = new HoaDon("HD00000001", LocalDateTime.now(), PhuongThucThanhToan.TIEN_MAT, kh, nv, dh);
            ChiTietHoaDon cthd = new ChiTietHoaDon();
            cthd.setSanPham(sp);
            cthd.setSoLuong(2);
            cthd.setDonGia(8_000_000);
            cthd.setSoTienGiam(1_000_000);
            hd.themChiTietHoaDon(cthd);
            xacNhanBang(16_000_000.0, cthd.tinhThanhTienGoc(), 0.01, "ChiTietHoaDon.tinhThanhTienGoc()");
            xacNhanBang(15_000_000.0, cthd.tinhThanhTienThucTra(), 0.01, "ChiTietHoaDon.tinhThanhTienThucTra()");
            xacNhanBang(16_000_000.0, hd.tinhTongTienHang(), 0.01, "HoaDon.tinhTongTienHang()");
            xacNhanBang(1_000_000.0, hd.tinhTongTienGiamGia(), 0.01, "HoaDon.tinhTongTienGiamGia()");
            xacNhanBang(15_000_000.0, hd.tinhTongTienThanhToan(), 0.01, "HoaDon.tinhTongTienThanhToan()");
        });

        kiemTra("T15 Normal + Boundary - CaLamViec.kiemTraGiaoNhau() 2 ca cố định (06-14h, 14-22h) vs chồng giờ", () -> {
            CaLamViec sang = new CaLamViec("CA001", "Ca sáng", LocalTime.of(6, 0), LocalTime.of(14, 0));
            CaLamViec toi = new CaLamViec("CA002", "Ca tối", LocalTime.of(14, 0), LocalTime.of(22, 0));
            CaLamViec chong = new CaLamViec("CA099", "Ca lệch", LocalTime.of(12, 0), LocalTime.of(18, 0));
            xacNhanDung(!sang.kiemTraGiaoNhau(toi), "06:00-14:00 và 14:00-22:00 chạm biên KHÔNG giao nhau");
            xacNhanDung(sang.kiemTraGiaoNhau(chong), "06:00-14:00 và 12:00-18:00 có giao nhau");
        });

        kiemTra("T16 Normal - PhanCongCaBUS.demSoCaTrongTuan() và PhanCongCa Copy Constructor", () -> {
            LocalDate dauTuan = LocalDate.of(2026, 11, 30);
            NhanVien nv = new NhanVien("NV0002", "Trần Thị B", "0912345678",
                    "079200005678", LocalDate.of(2000, 1, 1), LocalDate.of(2024, 1, 1), "HCM", null);
            CaLamViec ca1 = new CaLamViec("CA001", "Ca sáng", LocalTime.of(6, 0), LocalTime.of(14, 0));
            CaLamViec ca2 = new CaLamViec("CA002", "Ca tối", LocalTime.of(14, 0), LocalTime.of(22, 0));
            PhanCongCa pc1 = new PhanCongCa("PC001", dauTuan, nv, ca1);
            new PhanCongCa("PC002", dauTuan.plusDays(6), nv, ca2);
            new PhanCongCa("PC003", dauTuan.plusDays(7), nv, ca1);
            xacNhanBang(2, PhanCongCaBUS.demSoCaTrongTuan(nv, dauTuan), "Trong tuần có đúng 2 ca");
            xacNhanBang(3, PhanCongCaBUS.demTongSoCa(nv), "Tổng cộng 3 ca");
            xacNhanBang(pc1, new PhanCongCa(pc1), "Copy Constructor PhanCongCa");
        });
    }

    /** Nhóm 2: Kiểm thử bảo mật băm mật khẩu PBKDF2 và SHA-256 (3 ca: T17..T19). */
    private static void chayNhom2BaoMatMatKhau() {
        System.out.println("\n[2] KIEM THU BAM MAT KHAU (PBKDF2 & SHA-256)");

        kiemTra("T17 Normal - PBKDF2 băm và xác thực mật khẩu đúng/sai", () -> {
            String hash = MatKhau.taoHash("Greenhome@123".toCharArray());
            xacNhanDung(hash.startsWith("PBKDF2$"), "Định dạng PBKDF2$");
            xacNhanDung(MatKhau.khop("Greenhome@123".toCharArray(), hash), "Mật khẩu đúng phải khớp");
            xacNhanDung(!MatKhau.khop("SaiMatKhau".toCharArray(), hash), "Mật khẩu sai phải trả false");
        });

        kiemTra("T18 Normal - SHA-256 xác thực hash chữ thường và chữ HOA (SeedData)", () -> {
            String shaThuong = "SHA256$ffce50346a3fe40fc7c5767f65e0433af387b247ab1971d33fdc91fb9ccf3da2";
            String shaHoa = "SHA256$8D969EEF6ECAD3C29A3A629280E686CF0C3F5D5A86AFF3CA12020C923ADC6C92";
            xacNhanDung(MatKhau.khop("Greenhome@123".toCharArray(), shaThuong), "SeedData Greenhome@123 khớp");
            xacNhanDung(MatKhau.khop("123456".toCharArray(), shaHoa), "SeedData 123456 (hex HOA) khớp");
            xacNhanDung(!MatKhau.khop("123456".toCharArray(), shaThuong), "Không khớp chéo");
        });

        kiemTraNgoaiLe("T19 Abnormal - MatKhau.taoHash() từ chối mảng rỗng",
                IllegalArgumentException.class, () -> MatKhau.taoHash(new char[0]));
    }

    /** Nhóm 3: Kiểm thử nghiệp vụ Bán hàng, VAT 10%, KM-05 và Tích điểm (10 ca: T20..T29). */
    private static void chayNhom3NghiepVuBanHang() {
        System.out.println("\n[3] KIEM THU NGHIEP VU BAN HANG (VAT 10%, KM-05, TICH DIEM)");

        kiemTra("T20 Normal - Tách thuế VAT 10% (110.000 -> 100.000 + 10.000; 5.000.000 -> 4.545.455 + 454.545)", () -> {
            xacNhanBang(100_000L, BanHangBUS.tinhGiaChuaThueVAT(110_000), "110k chưa thuế");
            xacNhanBang(10_000L, BanHangBUS.tinhTienVAT(110_000), "110k VAT");
            xacNhanBang(4_545_455L, BanHangBUS.tinhGiaChuaThueVAT(5_000_000), "5tr chưa thuế");
            xacNhanBang(454_545L, BanHangBUS.tinhTienVAT(5_000_000), "5tr VAT");
        });

        kiemTra("T21 Boundary - Tách thuế VAT 10% tại biên 0 VNĐ", () -> {
            xacNhanBang(0L, BanHangBUS.tinhGiaChuaThueVAT(0), "0 chưa thuế");
            xacNhanBang(0L, BanHangBUS.tinhTienVAT(0), "0 VAT");
        });

        kiemTraNgoaiLe("T22 Abnormal - Tách thuế VAT với đơn giá âm -> TỪ CHỐI",
                IllegalArgumentException.class, () -> BanHangBUS.tinhGiaChuaThueVAT(-1_000));

        kiemTra("T23 Normal - KM-05 chọn 1 khuyến mãi lợi nhất (KHÔNG cộng dồn 10% và 1.500.000đ)", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp = new SanPham("SP000001", "TV 10tr", DanhMucSP.TIVI, th,
                    "", 10_000_000, "M1", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            sp.themKhuyenMai(new KhuyenMai("KM00000001", "Giảm 10%", 10, now.minusDays(1), now.plusDays(1),
                    "", LoaiGiam.PHAN_TRAM, 0));
            sp.themKhuyenMai(new KhuyenMai("KM00000002", "Giảm 1.5tr", 0, now.minusDays(1), now.plusDays(1),
                    "", LoaiGiam.SO_TIEN, 1_500_000));

            KhachHang kh = new KhachHang("KH00000001", "Nguyễn Khách", "0901111222", "HCM", 0);
            BaoGiaDTO bg = BanHangBUS.tinhGia(List.of(sp), Map.of("SP000001", 1), kh, "", false, now);
            xacNhanBang(new BigDecimal("1500000.00"), bg.getTongGiamKhuyenMai(), "Chọn 1.5tr (không cộng dồn)");
            xacNhanBang(new BigDecimal("8500000.00"), bg.getTienCanThanhToan(), "10tr - 1.5tr = 8.5tr");
            xacNhanBang(85, bg.getDiemDuocCong(), "8.500.000 / 100.000 = 85 điểm");
        });

        kiemTra("T24 Boundary - Tích điểm TD-05: 99.999đ -> 0 điểm; 100.000đ -> 1 điểm", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH001", "Anker");
            SanPham sp99 = new SanPham("SP000099", "Cáp sạc", DanhMucSP.PHU_KIEN_DIEN_TU, th,
                    "", 99_999, "C1", "Cái", "", TinhTrangSP.DangBan, 10, 0, 1);
            SanPham sp100 = new SanPham("SP000100", "Củ sạc", DanhMucSP.PHU_KIEN_DIEN_TU, th,
                    "", 100_000, "C2", "Cái", "", TinhTrangSP.DangBan, 10, 0, 1);
            KhachHang kh = new KhachHang("KH00000002", "Khách Thành Viên", "0902222333", "HCM", 0);

            BaoGiaDTO bg99 = BanHangBUS.tinhGia(List.of(sp99), Map.of("SP000099", 1), kh, "", false, now);
            xacNhanBang(0, bg99.getDiemDuocCong(), "99.999đ tích 0 điểm");

            BaoGiaDTO bg100 = BanHangBUS.tinhGia(List.of(sp100), Map.of("SP000100", 1), kh, "", false, now);
            xacNhanBang(1, bg100.getDiemDuocCong(), "100.000đ tích đúng 1 điểm");
        });

        kiemTra("T25 Boundary - Khách vãng lai (0000000000) KHÔNG tích điểm (TD-01)", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH002", "LG");
            SanPham sp = new SanPham("SP000005", "Tủ lạnh", DanhMucSP.TU_LANH, th,
                    "", 2_000_000, "L1", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            KhachHang vangLai = new KhachHang("KH00000000", "Khách vãng lai", "0000000000", "", 0);

            BaoGiaDTO bg = BanHangBUS.tinhGia(List.of(sp), Map.of("SP000005", 1), vangLai, "", false, now);
            xacNhanBang(0, bg.getDiemSuDung(), "Khách vãng lai dùng 0 điểm");
            xacNhanBang(0, bg.getDiemDuocCong(), "Khách vãng lai tích 0 điểm");
            xacNhanBang(new BigDecimal("2000000.00"), bg.getTienCanThanhToan(), "Giữ nguyên 2tr");
        });

        kiemTraNgoaiLe("T26 Abnormal - Khách vãng lai cố tình bật dùng điểm -> TỪ CHỐI (TD-01)",
                IllegalArgumentException.class, () -> {
                    LocalDateTime now = LocalDateTime.now();
                    ThuongHieu th = new ThuongHieu("TH002", "LG");
                    SanPham sp = new SanPham("SP000005", "Tủ lạnh", DanhMucSP.TU_LANH, th,
                            "", 2_000_000, "L1", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
                    KhachHang vangLai = new KhachHang("KH00000000", "Khách vãng lai", "0000000000", "", 50);
                    BanHangBUS.tinhGia(List.of(sp), Map.of("SP000005", 1), vangLai, "", true, now);
                });

        kiemTra("T27 Boundary - Dùng điểm vượt giá trị đơn -> Giới hạn tối đa bằng tổng tiền (không âm)", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH005", "Sony");
            SanPham sp = new SanPham("SP000006", "Tai nghe", DanhMucSP.PHU_KIEN_DIEN_TU, th,
                    "", 500_000, "T1", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            KhachHang khVip = new KhachHang("KH00000003", "Khách VIP", "0903333444", "HCM", 2000);

            BaoGiaDTO bg = BanHangBUS.tinhGia(List.of(sp), Map.of("SP000006", 1), khVip, "", true, now);
            xacNhanBang(500, bg.getDiemSuDung(), "Chỉ trừ tối đa 500 điểm (= 500.000đ)");
            xacNhanBang(new BigDecimal("0.00"), bg.getTienCanThanhToan(), "Thanh toán = 0đ");
            xacNhanBang(0, bg.getDiemDuocCong(), "Thực trả 0đ -> cộng 0 điểm");
        });

        kiemTraNgoaiLe("T28 Abnormal - Giỏ hàng trống -> TỪ CHỐI",
                IllegalArgumentException.class, () -> {
                    BanHangBUS.tinhGia(Collections.emptyList(), Collections.emptyMap(),
                            null, "", false, LocalDateTime.now());
                });

        kiemTraNgoaiLe("T29 Abnormal - Mua vượt soLuongCoTheBan -> TỪ CHỐI",
                IllegalArgumentException.class, () -> {
                    ThuongHieu th = new ThuongHieu("TH002", "LG");
                    SanPham sp = new SanPham("SP000007", "Máy lạnh", DanhMucSP.MAY_LANH, th,
                            "", 9_000_000, "ML1", "Cái", "", TinhTrangSP.DangBan, 3, 1, 1);
                    BanHangBUS.tinhGia(List.of(sp), Map.of("SP000007", 3), null, "", false, LocalDateTime.now());
                });
    }

    /** Nhóm 4: Kiểm thử nghiệp vụ Đổi/trả 7 ngày, Serial từng thiết bị, Khách hàng và Thống kê (13 ca). */
    private static void chayNhom4NghiepVuDoiTraVaKhac() {
        System.out.println("\n[4] KIEM THU DOI TRA 7 NGAY, KHACH HANG & TONG HOP THONG KE");

        kiemTra("T30 Normal + Boundary + Abnormal - Điều kiện thời hạn đổi/trả 7 ngày (DT-01)", () -> {
            DoiTraBUS bus = new DoiTraBUS();
            LocalDateTime ngayMua = LocalDateTime.of(2026, 4, 1, 10, 0);

            PhieuDoiTra pNgay3 = new PhieuDoiTra();
            pNgay3.setNgayLap(ngayMua.plusDays(3));
            xacNhanDung(bus.kiemTraTrongHan7Ngay(pNgay3, ngayMua), "Ngày thứ 3 -> trong hạn");

            PhieuDoiTra pNgay7 = new PhieuDoiTra();
            pNgay7.setNgayLap(ngayMua.plusDays(7).plusHours(8));
            xacNhanDung(bus.kiemTraTrongHan7Ngay(pNgay7, ngayMua), "Cuối ngày thứ 7 (theo ngày lịch) -> vẫn trong hạn");

            PhieuDoiTra pNgay8 = new PhieuDoiTra();
            pNgay8.setNgayLap(ngayMua.plusDays(8));
            xacNhanDung(!bus.kiemTraTrongHan7Ngay(pNgay8, ngayMua), "Ngày thứ 8 -> quá hạn");

            PhieuDoiTra pTruoc = new PhieuDoiTra();
            pTruoc.setNgayLap(ngayMua.minusHours(1));
            xacNhanDung(!bus.kiemTraTrongHan7Ngay(pTruoc, ngayMua), "Trước thời điểm mua -> không hợp lệ");
        });

        kiemTra("T31 Normal - DT-05 hoàn tiền đúng theo đơn giá thực trả đã trừ giảm giá (HOAN_TIEN vs DOI_SAN_PHAM)", () -> {
            DoiTraBUS bus = new DoiTraBUS();
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp1 = new SanPham("SP000001", "Tivi", DanhMucSP.TIVI, th,
                    "", 5_000_000, "M1", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            SanPham sp2 = new SanPham("SP000002", "Loa", DanhMucSP.PHU_KIEN_DIEN_TU, th,
                    "", 1_000_000, "M2", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            NhanVien nv = new NhanVien("NV0002", "Nguyễn Thành Tài", "0901234567",
                    "079200001234", LocalDate.of(2000, 1, 1), LocalDate.of(2024, 1, 1), "HCM", null);
            KhachHang kh = new KhachHang("KH00000001", "Trần Minh Hoàng", "0901111222", "HCM", 50);
            HoaDon hd = new HoaDon("HD00000001", LocalDateTime.now().minusDays(1),
                    PhuongThucThanhToan.TIEN_MAT, kh, nv, null);
            ChiTietHoaDon ctHD1 = new ChiTietHoaDon(2, 5_000_000, "SN1", 1_000_000, sp1, hd, null);
            ChiTietHoaDon ctHD2 = new ChiTietHoaDon(1, 1_000_000, "SN2", 0, sp2, hd, null);

            PhieuDoiTra phieu = new PhieuDoiTra("DT00000001", LocalDateTime.now(),
                    TrangThaiDuyet.CHO_DUYET, hd, nv);
            ChiTietPhieuDoiTra ct1 = new ChiTietPhieuDoiTra(1, 5_000_000, "SN1",
                    "Lỗi màn hình không lên nguồn", TinhTrangKhiDoiTra.LOI_KY_THUAT, HinhThucXuLy.HOAN_TIEN,
                    sp1, phieu, ctHD1);
            ChiTietPhieuDoiTra ct2 = new ChiTietPhieuDoiTra(1, 1_000_000, "SN2",
                    "Đổi mẫu tương đương", TinhTrangKhiDoiTra.CON_NGUYEN_VEN, HinhThucXuLy.DOI_SAN_PHAM,
                    sp2, phieu, ctHD2);
            phieu.themChiTiet(ct1);
            phieu.themChiTiet(ct2);

            xacNhanBang(new BigDecimal("4500000.00"), bus.tinhThanhTienHoan(ct1),
                    "Hoàn theo đơn giá thực trả 4.500.000đ");
            xacNhanBang(new BigDecimal("4500000.00"), bus.tinhTongTienHoan(phieu),
                    "Chỉ cộng tiền cho dòng HOAN_TIEN");
        });

        kiemTraNgoaiLe("T32 Abnormal - KhachHangBUS.kiemTra() chặn SĐT sai định dạng",
                IllegalArgumentException.class, () -> {
                    KhachHangBUS.kiemTra("Nguyễn Văn A", "12345", "TP.HCM");
                });

        kiemTra("T33 Normal - ThongKeBUS.tongHop() tổng hợp doanh thu thuần (Bán hàng - Hoàn tiền)", () -> {
            ThongKeBUS tkBus = new ThongKeBUS();
            LocalDate homNay = LocalDate.now();
            ThongKeDTO.DuLieu duLieu = new ThongKeDTO.DuLieu(
                    List.of(new ThongKeDTO.DongBan("HD00000001", homNay, "KH00000001", "Trần Hoàng",
                            "SP000001", "Smart Tivi", 1, new BigDecimal("10000000"))),
                    List.of(new ThongKeDTO.PhieuTra("DT00000001", homNay, TrangThaiDuyet.DA_DUYET, new BigDecimal("2000000"))));
            ThongKeDTO.BaoCao baoCao = tkBus.tongHop(duLieu, "Doanh thu", "Theo ngày");
            xacNhanBang("Doanh thu bán hàng theo thời gian", baoCao.getTieuDe(), "Tiêu đề báo cáo");
            xacNhanBang("8.000.000 đ", baoCao.getDanhSachKpi().get(2).getGiaTri(), "Doanh thu thuần = 10tr - 2tr");
        });

        kiemTraNgoaiLe("T34 Abnormal - ThongKeBUS.taiDuLieu() chặn khoảng thời gian Từ ngày > Đến ngày",
                IllegalArgumentException.class, () -> {
                    ThongKeBUS tkBus = new ThongKeBUS();
                    tkBus.taiDuLieu("NV0001", LocalDate.now(), LocalDate.now().minusDays(3));
                });
        kiemTra("T44 Normal - Tách danh sách Serial theo dấu phẩy/chấm phẩy/xuống dòng và bỏ khoảng trắng", () -> {
            List<String> serials = SerialUtils.tachDanhSach(" SN-001, SN-002 ;\nSN-003 | SN-004 ");
            xacNhanBang(4, serials.size(), "Tách đủ 4 Serial");
            xacNhanBang("SN-001", serials.get(0), "Trim Serial đầu");
            xacNhanBang("SN-004", serials.get(3), "Tách được dấu |");
        });

        kiemTra("T45 Normal - Khách mua 3 máy, chọn đúng 1 Serial cụ thể để đổi/trả", () -> {
            String loi = SerialUtils.loiKiemTraDoiTra(
                    "SN-001, SN-002, SN-003", 3, List.of("SN-002"), List.of(), false);
            xacNhanBang(null, loi, "Chỉ chọn SN-002 trong 3 máy là hợp lệ");
        });

        kiemTra("T46 Abnormal - Không cho chọn Serial đã có phiếu Chờ duyệt/Đã duyệt", () -> {
            String loi = SerialUtils.loiKiemTraDoiTra(
                    "SN-001, SN-002, SN-003", 3, List.of("SN-002"), List.of("SN-002"), false);
            xacNhanDung(loi != null && loi.contains("đã có phiếu"),
                    "Serial đã được giữ chỗ phải bị chặn");
        });

        kiemTra("T47 Abnormal - Không cho chọn trùng cùng một Serial trong một yêu cầu", () -> {
            String loi = SerialUtils.loiKiemTraDoiTra(
                    "SN-001, SN-002, SN-003", 3, List.of("SN-001", "SN-001"), List.of(), false);
            xacNhanDung(loi != null && loi.contains("nhiều lần"),
                    "Serial được chọn lặp phải bị chặn");
        });

        kiemTra("T48 Abnormal - Khóa an toàn lịch sử phiếu cũ không xác định Serial thiết bị đã nhận", () -> {
            String loi = SerialUtils.loiKiemTraDoiTra(
                    "SN-001, SN-002, SN-003", 3, List.of("SN-003"), List.of(), true);
            xacNhanDung(loi != null && loi.contains("phiếu đổi/trả trước đây"),
                    "Không suy đoán Serial của phiếu cũ");
        });

        kiemTra("T49 Abnormal - Không cho gửi phiếu nếu chưa chọn Serial/IMEI", () -> {
            String loi = SerialUtils.loiKiemTraDoiTra(
                    "SN-001, SN-002, SN-003", 3, List.of(), List.of(), false);
            xacNhanDung(loi != null && loi.contains("chọn ít nhất một"),
                    "Bắt buộc chọn thiết bị cụ thể");
        });

        kiemTra("T50 Abnormal - Không cho đổi/trả khi hóa đơn không lưu đủ Serial theo số lượng", () -> {
            String loi = SerialUtils.loiKiemTraDoiTra(
                    "SN-001, SN-002", 3, List.of("SN-001"), List.of(), false);
            xacNhanDung(loi != null && loi.contains("chưa lưu đủ Serial"),
                    "Thiếu Serial trên hóa đơn phải bị chặn");
        });

        kiemTra("T51 Abnormal - Không cho chọn Serial không thuộc hóa đơn gốc", () -> {
            String loi = SerialUtils.loiKiemTraDoiTra(
                    "SN-001, SN-002, SN-003", 3, List.of("SN-999"), List.of(), false);
            xacNhanDung(loi != null && loi.contains("không thuộc dòng sản phẩm"),
                    "Serial ngoài hóa đơn phải bị chặn");
        });

    }

    /** Nhóm 5: Kiểm thử tính năng nâng cao (Excel .xlsx, QR, SĐT, Tiêu chí KM, Hoàn tác, Nhập tồn Excel: T35..T62). */
    private static void chayNhom5NghiepVuMoRong() {
        System.out.println("\n[5] KIEM THU EXCEL XLSX, QR THANH TOAN, TIM SDT, TIEU CHI KM, HOAN TAC & CONG TON EXCEL");

        kiemTra("T35 Normal - ExcelXlsx ghi và đọc lại file .xlsx giữ nguyên tiếng Việt & ký tự XML", () -> {
            Path temp = null;
            try {
                temp = Files.createTempFile("gh_test_", ".xlsx");
                ExcelXlsx.ghi(temp,
                        List.of("maSP", "tenSP", "giaNiemYet", "soLuongTon"),
                        List.of(
                                List.of("SP9001", "Smart Tivi 55\" & OLED", "21990000", "12"),
                                List.of("SP9002", "Nồi cơm <Cao tần>", "3490000", "20")));
                List<ExcelXlsx.Dong> rows = ExcelXlsx.doc(temp, "maSP", "tenSP", "giaNiemYet", "soLuongTon");
                xacNhanBang(2, rows.size(), "Đọc đúng 2 dòng từ Excel mẫu");
                xacNhanBang("SP9001", rows.get(0).batBuoc("maSP"), "Dòng 1 maSP");
                xacNhanBang("Smart Tivi 55\" & OLED", rows.get(0).batBuoc("tenSP"), "Escape/unescape & và \"");
                xacNhanBang(21_990_000.0, ExcelXlsx.soThucDuong(rows.get(0), "giaNiemYet"), 0.01, "Đọc giá niêm yết");
                xacNhanBang(20, ExcelXlsx.soNguyen(rows.get(1), "soLuongTon", 0), "Đọc tồn kho dòng 2");
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            } finally {
                if (temp != null) {
                    try { Files.deleteIfExists(temp); } catch (Exception ignored) { }
                }
            }
        });

        kiemTra("T36 Normal + Boundary - Tự động chuyển trạng thái SanPham (DangBan <-> HetHang, giữ NgungBan)", () -> {
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp = new SanPham("SP000111", "Tủ lạnh Inverter", DanhMucSP.TU_LANH, th,
                    "", 11_000_000, "RT35", "Cái", "", TinhTrangSP.DangBan, 5, 0, 2);
            sp.capNhatSoLuong(-5);
            xacNhanBang(TinhTrangSP.HetHang, sp.getTinhTrang(), "Bán hết về 0 tự chuyển HetHang");
            sp.capNhatSoLuong(4);
            xacNhanBang(TinhTrangSP.DangBan, sp.getTinhTrang(), "Nhập thêm hàng (>0) tự chuyển lại DangBan");
            sp.setTinhTrang(TinhTrangSP.NgungBan);
            sp.capNhatSoLuong(3);
            xacNhanBang(TinhTrangSP.NgungBan, sp.getTinhTrang(), "Giữ nguyên NgungBan dù nhập thêm tồn");
        });

        kiemTra("T37 Normal - KhuyenMaiBUS.locTheoTieuChi lọc theo danh mục, thương hiệu, giá & tồn (bỏ NgungBan)", () -> {
            ThuongHieu sam = new ThuongHieu("TH001", "Samsung");
            ThuongHieu lg = new ThuongHieu("TH002", "LG");
            SanPham sp1 = new SanPham("SP1", "Tivi QLED 55", DanhMucSP.TIVI, sam, "", 18_000_000, "Q55", "Cái", "", TinhTrangSP.DangBan, 15, 0, 2);
            SanPham sp2 = new SanPham("SP2", "Tivi OLED LG", DanhMucSP.TIVI, lg, "", 25_000_000, "C4", "Cái", "", TinhTrangSP.DangBan, 12, 0, 2);
            SanPham sp3 = new SanPham("SP3", "Tivi Samsung Cũ", DanhMucSP.TIVI, sam, "", 16_000_000, "OLD", "Cái", "", TinhTrangSP.NgungBan, 20, 0, 2);
            SanPham sp4 = new SanPham("SP4", "Tivi Samsung Tồn Ít", DanhMucSP.TIVI, sam, "", 16_000_000, "S1", "Cái", "", TinhTrangSP.DangBan, 3, 0, 2);
            List<SanPham> ketQua = KhuyenMaiBUS.locTheoTieuChi(
                    List.of(sp1, sp2, sp3, sp4), "", DanhMucSP.TIVI, "TH001", 10_000_000.0, 20_000_000.0, 10);
            xacNhanBang(1, ketQua.size(), "Chỉ còn đúng sp1 khớp tất cả tiêu chí");
            xacNhanBang("SP1", ketQua.get(0).getMaSP(), "Đúng mã SP1");
        });

        kiemTraNgoaiLe("T38 Abnormal - KhuyenMaiBUS.locTheoTieuChi chặn Giá từ > Giá đến",
                IllegalArgumentException.class, () -> {
                    KhuyenMaiBUS.locTheoTieuChi(Collections.emptyList(), "", null, null, 15_000_000.0, 5_000_000.0, null);
                });

        kiemTra("T39 Normal - KhuyenMaiBUS.layTrangThai xác định đúng 4 trạng thái theo thời gian thực", () -> {
            KhuyenMaiBUS kmBus = new KhuyenMaiBUS();
            LocalDateTime now = LocalDateTime.now();
            KhuyenMai sapDienRa = new KhuyenMai("KM00000011", "Sắp mở", 10, now.plusDays(2), now.plusDays(10), "", LoaiGiam.PHAN_TRAM, 0);
            KhuyenMai dangDienRa = new KhuyenMai("KM00000012", "Đang chạy", 10, now.minusDays(2), now.plusDays(10), "", LoaiGiam.PHAN_TRAM, 0);
            KhuyenMai sapKetThuc = new KhuyenMai("KM00000013", "Sắp hết", 10, now.minusDays(5), now.plusDays(1), "", LoaiGiam.PHAN_TRAM, 0);
            KhuyenMai daKetThuc = new KhuyenMai("KM00000014", "Đã hết", 10, now.minusDays(10), now.minusDays(1), "", LoaiGiam.PHAN_TRAM, 0);
            xacNhanBang("Sắp diễn ra", kmBus.layTrangThai(sapDienRa), "Trạng thái Sắp diễn ra");
            xacNhanBang("Đang diễn ra", kmBus.layTrangThai(dangDienRa), "Trạng thái Đang diễn ra");
            xacNhanBang("Sắp kết thúc", kmBus.layTrangThai(sapKetThuc), "Trạng thái Sắp kết thúc (<=3 ngày)");
            xacNhanBang("Đã kết thúc", kmBus.layTrangThai(daKetThuc), "Trạng thái Đã kết thúc");
        });

        kiemTra("T40 Normal + Boundary - BanHangBUS tìm chính xác SĐT 10 số, không khớp sai sang khách khác", () -> {
            KhachHang k1 = new KhachHang("KH00000001", "Nguyễn An", "0901234567", "HCM", 10);
            KhachHang k2 = new KhachHang("KH00000002", "Trần Bình", "0901234568", "HCM", 20);
            KhachHang khop = BanHangBUS.timChinhXacTheoSDTTrongDanhSach(List.of(k1, k2), "0901234568");
            xacNhanBang("KH00000002", khop.getMaKH(), "Tìm chính xác KH00000002");
            KhachHang khongCo = BanHangBUS.timChinhXacTheoSDTTrongDanhSach(List.of(k1, k2), "0901234569");
            xacNhanBang(null, khongCo, "Không thấy SĐT thì trả null");
        });

        kiemTraNgoaiLe("T41 Abnormal - BanHangBUS từ chối SĐT chưa đủ 10 số khi tra cứu theo SĐT",
                IllegalArgumentException.class, () -> {
                    BanHangBUS.timChinhXacTheoSDTTrongDanhSach(Collections.emptyList(), "09012");
                });

        kiemTra("T42 Normal - Mặc định Khách vãng lai (VL00000000) trong bộ nhớ không cần truy vấn CSDL", () -> {
            KhachHang macDinh = KhachHang.taoKhachVangLai();
            BanHangBUS bh = new BanHangBUS();
            KhachHang tuBus = bh.layKhachVangLai();
            xacNhanBang(KhachHang.MA_KHACH_VANG_LAI, macDinh.getMaKH(), "Mã mặc định VL00000000");
            xacNhanBang(KhachHang.SDT_KHACH_VANG_LAI, macDinh.getSdtKH(), "SĐT mặc định 0000000000");
            xacNhanBang(0, macDinh.getDiemTichLuy(), "Điểm mặc định bằng 0");
            xacNhanDung(macDinh.laKhachVangLai() && tuBus.laKhachVangLai(), "Nhận diện đúng Khách vãng lai");
            xacNhanBang(macDinh, tuBus, "BanHangBUS.layKhachVangLai() trả về đúng VL00000000");
        });

        kiemTra("T43 Normal - DoiTraBUS dự tính Bước 2 tiền hoàn (DT-05) & điểm hoàn lại (TD-06) + SL còn lại", () -> {
            DoiTraDTO.DongHoaDon dong = new DoiTraDTO.DongHoaDon(1, "SP0001", "Smart TV", 3,
                    new BigDecimal("5000000.00"), new BigDecimal("1500000.00"), new BigDecimal("4500000.00"),
                    "SN-OLED-9988", 1);
            xacNhanBang(2, dong.getSoLuongConLai(), "3 đã mua - 1 đã yêu cầu = 2 còn lại");
            xacNhanBang("SN-OLED-9988", dong.getSerialIMEI(), "Giữ đúng Serial/IMEI gốc");
            BigDecimal hoan = DoiTraBUS.tinhTienHoanDuKien(HinhThucXuLy.HOAN_TIEN, dong.getGiaThucTra(), 2);
            xacNhanBang(new BigDecimal("9000000.00"), hoan, "Hoàn 2 × 4.500.000 = 9.000.000đ");
            double tongHD = 15000000.0;
            double traFull = 15000000.0;
            double traNua = 7500000.0;
            xacNhanBang(100, DoiTraBUS.tinhDiemHoanLaiDuKien(HinhThucXuLy.HOAN_TIEN, 100, traFull, tongHD, false),
                    "Hoàn tiền đủ HĐ có dùng 100 điểm -> hoàn lại đủ 100 điểm");
            xacNhanBang(50, DoiTraBUS.tinhDiemHoanLaiDuKien(HinhThucXuLy.HOAN_TIEN, 100, traNua, tongHD, false),
                    "Hoàn tiền 50% HĐ có dùng 100 điểm -> hoàn lại 50 điểm");
            xacNhanBang(0, DoiTraBUS.tinhDiemHoanLaiDuKien(HinhThucXuLy.HOAN_TIEN, 0, traFull, tongHD, false),
                    "HĐ không dùng điểm -> không hoàn điểm");
            xacNhanBang(0, DoiTraBUS.tinhDiemHoanLaiDuKien(HinhThucXuLy.DOI_SAN_PHAM, 100, traFull, tongHD, false),
                    "Đổi SP tương đương dù HĐ có dùng điểm -> không hoàn điểm");
            xacNhanBang(0, DoiTraBUS.tinhDiemHoanLaiDuKien(HinhThucXuLy.HOAN_TIEN, 100, traFull, tongHD, true),
                    "Khách vãng lai -> không hoàn điểm");
            xacNhanBang(new BigDecimal("0.00"), DoiTraBUS.tinhTienHoanDuKien(HinhThucXuLy.DOI_SAN_PHAM, dong.getGiaThucTra(), 2),
                    "Đổi SP tương đương tiền hoàn = 0đ");
        });

        kiemTraNgoaiLe("T44 Abnormal - BanHangBUS.thanhToan chặn chuyển khoản chưa tích xác nhận TT-03",
                IllegalArgumentException.class, () -> {
                    BanHangBUS bh = new BanHangBUS();
                    ThuongHieu th = new ThuongHieu("TH001", "Samsung");
                    SanPham sp = new SanPham("SP000001", "TV", DanhMucSP.TIVI, th,
                            "", 5_000_000, "M1", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
                    KhachHang kh = new KhachHang("KH00000000", "Vãng lai", "0000000000", "", 0);
                    BaoGiaDTO bg = BanHangBUS.tinhGia(List.of(sp), Map.of("SP000001", 1), kh, "", false, LocalDateTime.now());
                    bh.thanhToan("HD00000001", "NV0001", Map.of("SP000001", 1), bg,
                            PhuongThucThanhToan.CHUYEN_KHOAN, new BigDecimal("5000000.00"), false, Collections.emptyMap());
                });

        kiemTra("T45 Normal - JasperReports 6.x tạo & render Hóa đơn (tiền mặt, chuyển khoản, hóa đơn cũ NULL) và Phiếu đổi/trả", () -> {
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp = new SanPham("SP000001", "Smart TV 55 inch", DanhMucSP.TIVI, th,
                    "", 12_000_000, "UA55", "Cái", "", TinhTrangSP.DangBan, 10, 0, 2);
            NhanVien nv = new NhanVien("NV0001", "Nguyễn Văn A", "0901234567",
                    "079200001234", LocalDate.of(1998, 1, 1), LocalDate.of(2024, 1, 1), "HCM", null);
            KhachHang khVangLai = new KhachHang(KhachHang.MA_KHACH_VANG_LAI, "Khách vãng lai",
                    KhachHang.SDT_KHACH_VANG_LAI, "", 0);

            HoaDon hdTienMat = new HoaDon("HD00000088", LocalDateTime.now(), PhuongThucThanhToan.TIEN_MAT, khVangLai, nv, null);
            hdTienMat.setTienKhachDua(new BigDecimal("12000000.00"));
            hdTienMat.setTienThoi(new BigDecimal("1000000.00"));
            hdTienMat.setDiemSuDung(70);
            new ChiTietHoaDon(1, 12_000_000, "SN-TV55-001", 1_000_000, sp, hdTienMat, null);

            HoaDon hdCu = new HoaDon("HD00000069", LocalDateTime.now(), PhuongThucThanhToan.CHUYEN_KHOAN, khVangLai, nv, null);
            new ChiTietHoaDon(1, 12_000_000, "", 0, sp, hdCu, null);

            DoiTraDTO.Phieu phieuDT = new DoiTraDTO.Phieu(
                    "DT00000009", "HD00000088", "NV0001", "Nguyễn Văn A", "Trần Minh Quân",
                    "Khách vãng lai", KhachHang.SDT_KHACH_VANG_LAI,
                    "Màn hình xuất hiện sọc dọc màu xanh sau 2 ngày sử dụng bình thường tại gia đình, đã kiểm tra nguồn điện ổn định.",
                    "Nguyên vẹn, không trầy xước vỏ ngoài, còn nguyên tem niêm phong của hãng.",
                    "Đầy đủ thùng carton gốc, remote điều khiển, dây nguồn và sách hướng dẫn.",
                    HinhThucXuLy.HOAN_TIEN, TinhTrangKhiDoiTra.LOI_KY_THUAT, TrangThaiDuyet.DA_DUYET, LocalDateTime.now(),
                    Collections.emptyList(), new BigDecimal("11000000.00"), 0,
                    "SP000001 - Smart TV 55 inch × 1 [Serial: SN-TV55-001]");

            try {
                JasperPrint jpHD = InBaoCaoJasper.taoBanInHoaDon(hdTienMat, Collections.emptyList());
                xacNhanDung(jpHD.getPages().size() >= 1, "Bản in Hóa đơn tiền mặt phải có >= 1 trang");
                Image imgHD = JasperPrintManager.printPageToImage(jpHD, 0, 1.0f);
                xacNhanDung(imgHD != null && imgHD.getWidth(null) > 500, "Render trang 0 Hóa đơn thành công");

                JasperPrint jpHDCu = InBaoCaoJasper.taoBanInHoaDon(hdCu, Collections.emptyList());
                xacNhanDung(jpHDCu.getPages().size() >= 1, "Hóa đơn cũ (NULL thanh toán) in không lỗi");

                JasperPrint jpDT = InBaoCaoJasper.taoBanInPhieuDoiTra(phieuDT, "Đã duyệt");
                xacNhanDung(jpDT.getPages().size() >= 1, "Bản in Phiếu đổi/trả phải có >= 1 trang");
                Image imgDT = JasperPrintManager.printPageToImage(jpDT, 0, 1.0f);
                xacNhanDung(imgDT != null && imgDT.getWidth(null) > 500, "Render trang 0 Phiếu đổi/trả thành công");
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });

        kiemTra("T46 Boundary - JasperReports tự động phân trang A4 cho hóa đơn 35 sản phẩm", () -> {
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            NhanVien nv = new NhanVien("NV0001", "Nguyễn Văn A", "0901234567",
                    "079200001234", LocalDate.of(1998, 1, 1), LocalDate.of(2024, 1, 1), "HCM", null);
            KhachHang kh = new KhachHang("KH00000001", "Trần Thị Bình", "0908888777", "HCM", 30);
            HoaDon hd = new HoaDon("HD00000099", LocalDateTime.now(), PhuongThucThanhToan.CHUYEN_KHOAN, kh, nv, null);
            hd.setSoTienChuyenKhoan(new BigDecimal("17500000.00"));
            for (int i = 1; i <= 35; i++) {
                SanPham sp = new SanPham("SP000" + (100 + i), "Phụ kiện điện máy " + i,
                        DanhMucSP.PHU_KIEN_DIEN_TU, th, "", 500_000, "M" + i, "Cái", "",
                        TinhTrangSP.DangBan, 10, 0, 1);
                new ChiTietHoaDon(1, 500_000, "SN-" + i, 0, sp, hd, null);
            }

            try {
                JasperPrint jp = InBaoCaoJasper.taoBanInHoaDon(hd, Collections.emptyList());
                int tongTrang = jp.getPages().size();
                xacNhanDung(tongTrang >= 2, "Hóa đơn 35 dòng phải tự phân >= 2 trang A4 (thực tế: " + tongTrang + ")");
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });

        kiemTra("T47 Normal - Khuyến mãi riêng (cần mã) KHÔNG tự áp dụng; áp dụng khi nhập đúng mã & giữ KM-05", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham sp = new SanPham("SP000001", "Smart TV 55", DanhMucSP.TIVI, th,
                    "", 10_000_000, "UA55", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            KhuyenMai kmChung = new KhuyenMai("KM00000001", "KM chung 5%", 5,
                    now.minusDays(1), now.plusDays(1), "", LoaiGiam.PHAN_TRAM, 0);
            KhuyenMai kmRieng = new KhuyenMai("KM00000002", "KM riêng VIP 15%", 15,
                    now.minusDays(1), now.plusDays(1), "", LoaiGiam.PHAN_TRAM, 0);
            kmRieng.setDieuKienApDung(true, "VIP2026", 0, false);
            sp.themKhuyenMai(kmChung);
            sp.themKhuyenMai(kmRieng);

            KhachHang kh = new KhachHang("KH00000002", "Nguyễn Văn Bình", "0901234567", "HCM", 0);
            BaoGiaDTO khongMa = BanHangBUS.tinhGia(List.of(sp), Map.of("SP000001", 1), kh, "", false, now);
            xacNhanBang(new BigDecimal("500000.00"), khongMa.getTongGiamKhuyenMai(),
                    "Không nhập mã -> chỉ áp dụng KM chung 5% (500.000đ), KHÔNG tự áp KM riêng");

            BaoGiaDTO coMa = BanHangBUS.tinhGia(List.of(sp), Map.of("SP000001", 1), kh, "vip2026", false, now);
            xacNhanBang(new BigDecimal("1500000.00"), coMa.getTongGiamKhuyenMai(),
                    "Nhập đúng mã vip2026 -> chọn KM riêng 15% (1.500.000đ), không cộng dồn 5%");
            xacNhanBang(new BigDecimal("8500000.00"), coMa.getTienCanThanhToan(), "Thực trả 8.500.000đ");
        });

        kiemTra("T48 Boundary + Abnormal - Điều kiện giá trị đơn hàng tối thiểu cho KM chung & KM riêng", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH001", "Apple");
            SanPham sp = new SanPham("SP000002", "Phụ kiện cao cấp", DanhMucSP.PHU_KIEN_DIEN_TU, th,
                    "", 5_000_000, "PK5", "Cái", "", TinhTrangSP.DangBan, 10, 0, 1);
            KhuyenMai kmDieuKien = new KhuyenMai("KM00000003", "Đơn từ 10 triệu giảm 10%", 10,
                    now.minusDays(1), now.plusDays(1), "", LoaiGiam.PHAN_TRAM, 0);
            kmDieuKien.setDieuKienApDung(true, "DON10TR", 10_000_000, false);
            sp.themKhuyenMai(kmDieuKien);

            KhachHang kh = new KhachHang("KH00000002", "Nguyễn Văn Bình", "0901234567", "HCM", 0);
            boolean daChan = false;
            try {
                BanHangBUS.tinhGia(List.of(sp), Map.of("SP000002", 1), kh, "DON10TR", false, now);
            } catch (IllegalArgumentException ex) {
                daChan = ex.getMessage().contains("tối thiểu");
            }
            xacNhanDung(daChan, "Đơn 5tr < 10tr phải từ chối mã DON10TR với thông báo đơn tối thiểu");

            BaoGiaDTO duBien = BanHangBUS.tinhGia(List.of(sp), Map.of("SP000002", 2), kh, "DON10TR", false, now);
            xacNhanBang(new BigDecimal("1000000.00"), duBien.getTongGiamKhuyenMai(),
                    "Đơn đúng biên 10tr (2×5tr) -> áp dụng giảm 10% = 1.000.000đ");
        });

        kiemTra("T49 Normal + Abnormal - Điều kiện chỉ áp dụng cho khách hàng thành viên", () -> {
            LocalDateTime now = LocalDateTime.now();
            ThuongHieu th = new ThuongHieu("TH002", "LG");
            SanPham sp = new SanPham("SP000003", "Máy giặt LG", DanhMucSP.MAY_GIAT, th,
                    "", 8_000_000, "LG9", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            KhuyenMai kmMember = new KhuyenMai("KM00000004", "Ưu đãi thành viên", 0,
                    now.minusDays(1), now.plusDays(1), "", LoaiGiam.SO_TIEN, 800_000);
            kmMember.setDieuKienApDung(true, "MEMBER800", 0, true);
            sp.themKhuyenMai(kmMember);

            KhachHang vangLai = new KhachHang("KH00000001", "Vãng lai", "0000000000", "", 0);
            KhachHang thanhVien = new KhachHang("KH00000002", "Trần Thị Mai", "0932345678", "HCM", 50);

            boolean chanVangLai = false;
            try {
                BanHangBUS.tinhGia(List.of(sp), Map.of("SP000003", 1), vangLai, "MEMBER800", false, now);
            } catch (IllegalArgumentException ex) {
                chanVangLai = ex.getMessage().contains("thành viên");
            }
            xacNhanDung(chanVangLai, "Khách vãng lai (0000000000) không được dùng mã chỉ dành cho thành viên");

            BaoGiaDTO bgTV = BanHangBUS.tinhGia(List.of(sp), Map.of("SP000003", 1), thanhVien, "MEMBER800", false, now);
            xacNhanBang(new BigDecimal("800000.00"), bgTV.getTongGiamKhuyenMai(),
                    "Khách thành viên dùng mã MEMBER800 được giảm 800.000đ");
        });

        kiemTra("T50 Abnormal + Copy - Kiểm tra ràng buộc mã riêng, đơn tối thiểu âm và Copy Constructor KhuyenMai", () -> {
            LocalDateTime now = LocalDateTime.now();
            KhuyenMai km = new KhuyenMai("KM00000005", "Test điều kiện", 10,
                    now.minusDays(1), now.plusDays(1), "", LoaiGiam.PHAN_TRAM, 0);
            boolean loiMaRong = false;
            try {
                km.setDieuKienApDung(true, "  ", 0, false);
            } catch (IllegalArgumentException ex) {
                loiMaRong = true;
            }
            xacNhanDung(loiMaRong, "KM riêng có mã rỗng phải ném IllegalArgumentException");

            boolean loiDonAm = false;
            try {
                km.setDieuKienApDung(false, null, -500_000, false);
            } catch (IllegalArgumentException ex) {
                loiDonAm = true;
            }
            xacNhanDung(loiDonAm, "Giá trị đơn tối thiểu âm phải ném IllegalArgumentException");

            km.setDieuKienApDung(true, "green_2026", 5_000_000, true);
            KhuyenMai banSao = new KhuyenMai(km);
            xacNhanDung(banSao.isCanNhapMa(), "Copy Constructor giữ nguyên canNhapMa");
            xacNhanBang("GREEN_2026", banSao.getMaCode(), "Chuẩn hóa chữ in hoa và giữ nguyên khi sao chép");
            xacNhanBang(5_000_000.0, banSao.getGiaTriDonToiThieu(), 0.01, "Giữ nguyên đơn tối thiểu");
            xacNhanDung(banSao.isChiKhachThanhVien(), "Giữ nguyên chiKhachThanhVien");
        });

        kiemTra("T51 Normal + Abnormal - Khách vãng lai mã cố định VL00000000: không tích điểm, chặn sửa/xóa", () -> {
            KhachHang vl = new KhachHang(KhachHang.MA_KHACH_VANG_LAI, "Khách vãng lai",
                    KhachHang.SDT_KHACH_VANG_LAI, "", 0);
            xacNhanDung(vl.laKhachVangLai(), "VL00000000 được nhận diện là khách vãng lai");
            xacNhanBang(0, vl.tinhDiemCongThem(10_000_000), "VL00000000 không tích điểm");

            KhachHangBUS khBus = new KhachHangBUS();
            boolean daChanSua = false;
            try {
                khBus.capNhat(KhachHang.MA_KHACH_VANG_LAI, "Đổi tên", "0901234567", "HCM");
            } catch (IllegalArgumentException ex) {
                daChanSua = ex.getMessage().contains(KhachHang.MA_KHACH_VANG_LAI);
            }
            xacNhanDung(daChanSua, "KhachHangBUS chặn sửa hồ sơ VL00000000");
        });

        kiemTra("T52 Normal + Boundary - HoaDon lưu thông tin thanh toán thực & số điểm đã trừ (diemSuDung)", () -> {
            NhanVien nv = new NhanVien("NV0001", "Nguyễn Văn A", "0901234567",
                    "079200001234", LocalDate.of(1998, 1, 1), LocalDate.of(2024, 1, 1), "HCM", null);
            KhachHang vl = new KhachHang(KhachHang.MA_KHACH_VANG_LAI, "Khách vãng lai",
                    KhachHang.SDT_KHACH_VANG_LAI, "", 0);
            HoaDon hd = new HoaDon("HD00000100", LocalDateTime.now(), PhuongThucThanhToan.TIEN_MAT, vl, nv, null);
            hd.setTienKhachDua(new BigDecimal("10000000.00"));
            hd.setTienThoi(new BigDecimal("500000.00"));
            hd.setSoTienChuyenKhoan(null);
            hd.setDiemSuDung(45);

            HoaDon banSao = new HoaDon(hd);
            xacNhanBang(new BigDecimal("10000000.00"), banSao.getTienKhachDua(), "Copy Constructor giữ tienKhachDua");
            xacNhanBang(new BigDecimal("500000.00"), banSao.getTienThoi(), "Copy Constructor giữ tienThoi");
            xacNhanBang(null, banSao.getSoTienChuyenKhoan(), "Tiền mặt thì soTienChuyenKhoan = null");
            xacNhanBang(Integer.valueOf(45), banSao.getDiemSuDung(), "Copy Constructor giữ diemSuDung");

            boolean chanDiemAm = false;
            try {
                hd.setDiemSuDung(-5);
            } catch (IllegalArgumentException ex) {
                chanDiemAm = true;
            }
            xacNhanDung(chanDiemAm, "Chặn điểm sử dụng âm trên HoaDon");
        });

        kiemTra("T53 Normal + Abnormal - BanHangBUS.kiemTraSoLuongNhap (gõ SL=50 trực tiếp, chặn chữ & vượt tồn)", () -> {
            ThuongHieu th = new ThuongHieu("TH001", "Sony");
            SanPham sp = new SanPham("SP000050", "Cáp sạc", DanhMucSP.PHU_KIEN_DIEN_TU, th,
                    "", 200_000, "C1", "Cái", "", TinhTrangSP.DangBan, 60, 5, 2);
            xacNhanBang(50, BanHangBUS.kiemTraSoLuongNhap(sp, "50"), "SL=50 hợp lệ khi tồn sẵn bán 55");

            boolean chanChu = false;
            try { BanHangBUS.kiemTraSoLuongNhap(sp, "abc"); } catch (IllegalArgumentException ex) { chanChu = true; }
            xacNhanDung(chanChu, "Chặn nhập chữ vào cột SL");

            boolean chanVuotTon = false;
            try { BanHangBUS.kiemTraSoLuongNhap(sp, "56"); } catch (IllegalArgumentException ex) { chanVuotTon = true; }
            xacNhanDung(chanVuotTon, "Chặn SL=56 vượt tồn sẵn bán 55");
        });

        kiemTra("T54 Normal + Boundary + Abnormal - BanHangBUS.kiemTraTienThanhToan (Tiền mặt & Chuyển khoản)", () -> {
            BigDecimal phaiTra = new BigDecimal("5000000.00");
            xacNhanBang(new BigDecimal("5000000.00"),
                    BanHangBUS.kiemTraTienThanhToan(PhuongThucThanhToan.TIEN_MAT, "5000000", phaiTra),
                    "Tiền mặt đưa đủ -> hợp lệ");
            xacNhanBang(new BigDecimal("5500000.00"),
                    BanHangBUS.kiemTraTienThanhToan(PhuongThucThanhToan.TIEN_MAT, "5500000", phaiTra),
                    "Tiền mặt đưa dư -> hợp lệ");
            boolean chanThieu = false;
            try {
                BanHangBUS.kiemTraTienThanhToan(PhuongThucThanhToan.TIEN_MAT, "4000000", phaiTra);
            } catch (IllegalArgumentException ex) {
                chanThieu = ex.getMessage().contains("thiếu");
            }
            xacNhanDung(chanThieu, "Tiền mặt đưa thiếu bị chặn và báo rõ thiếu bao nhiêu");

            xacNhanBang(new BigDecimal("5000000.00"),
                    BanHangBUS.kiemTraTienThanhToan(PhuongThucThanhToan.CHUYEN_KHOAN, "5000000", phaiTra),
                    "Chuyển khoản đúng bằng phải trả -> hợp lệ");
            boolean chanSaiCK = false;
            try {
                BanHangBUS.kiemTraTienThanhToan(PhuongThucThanhToan.CHUYEN_KHOAN, "5100000", phaiTra);
            } catch (IllegalArgumentException ex) {
                chanSaiCK = ex.getMessage().contains("đúng bằng");
            }
            xacNhanDung(chanSaiCK, "Chuyển khoản lệch số tiền phải trả bị chặn");

            xacNhanDung(BanHangBUS.coTheXacNhanThanhToan(
                    PhuongThucThanhToan.TIEN_MAT, "5000000", phaiTra, false),
                    "Cho phép bật nút khi tiền mặt đã nhập đủ");
            xacNhanDung(!BanHangBUS.coTheXacNhanThanhToan(
                    PhuongThucThanhToan.TIEN_MAT, "", phaiTra, false),
                    "Không bật nút khi ô tiền mặt còn trống");
            xacNhanDung(!BanHangBUS.coTheXacNhanThanhToan(
                    PhuongThucThanhToan.TIEN_MAT, "4000000", phaiTra, false),
                    "Không bật nút khi tiền mặt còn thiếu");
            xacNhanDung(!BanHangBUS.coTheXacNhanThanhToan(
                    PhuongThucThanhToan.CHUYEN_KHOAN, "5000000", phaiTra, false),
                    "Không bật nút chuyển khoản khi chưa xác nhận đã nhận tiền");
            xacNhanDung(BanHangBUS.coTheXacNhanThanhToan(
                    PhuongThucThanhToan.CHUYEN_KHOAN, "5000000", phaiTra, true),
                    "Cho phép bật nút chuyển khoản khi đã xác nhận nhận đủ tiền");
            xacNhanDung(!BanHangBUS.coTheXacNhanThanhToan(
                    PhuongThucThanhToan.CHUYEN_KHOAN, "5100000", phaiTra, true),
                    "Không bật nút khi số tiền chuyển khoản không khớp");
        });

        kiemTra("T55 Normal - BanHangBUS tạo nội dung chuyển khoản & URL VietQR Timo (963388, 9021737673043, compact2, GreenHome)", () -> {
            String moTa = BanHangBUS.taoMoTaChuyenKhoan("HD00000075");
            xacNhanBang("GH TT HD00000075", moTa, "Nội dung chuyển khoản tự động ngắn gọn, có mã hóa đơn");
            String url = BanHangBUS.taoUrlVietQR("HD00000075", new BigDecimal("14321000.00"));
            xacNhanDung(url.startsWith("https://img.vietqr.io/image/963388-9021737673043-compact2.svg?"),
                    "URL đúng ngân hàng Timo (963388), STK 9021737673043, template compact2");
            xacNhanDung(url.contains("amount=14321000"), "URL chứa đúng số tiền 14321000");
            xacNhanDung(url.contains("GH%20TT%20HD00000075"), "URL chứa mã hóa đơn trong addInfo");
            xacNhanBang("GreenHome", BanHangBUS.VIETQR_CHU_TAI_KHOAN, "Tên người nhận là GreenHome");
            xacNhanDung(url.contains("accountName=GreenHome"), "URL chứa đúng accountName=GreenHome");
        });

        kiemTraNgoaiLe("T56 Abnormal - KhuyenMaiBUS chặn thao tác ghi khi chưa đăng nhập (SecurityException)",
                SecurityException.class, () -> {
                    new KhuyenMaiBUS().xoa("KM00000001");
                });

        kiemTra("T57 Normal + Boundary - ThongKeBUS tab Khách hàng tách 2 phân khúc Thành viên & Vãng lai (khớp 100% doanh thu)", () -> {
            ThongKeBUS tkBus = new ThongKeBUS();
            LocalDate homNay = LocalDate.now();
            ThongKeDTO.DuLieu duLieu = new ThongKeDTO.DuLieu(
                    List.of(
                            new ThongKeDTO.DongBan("HD00000001", homNay, KhachHang.MA_KHACH_VANG_LAI, "Khách vãng lai",
                                    "SP000001", "Smart Tivi", 1, new BigDecimal("20000000")),
                            new ThongKeDTO.DongBan("HD00000003", homNay, KhachHang.MA_KHACH_VANG_LAI, "Khách vãng lai",
                                    "SP000002", "Máy lạnh", 1, new BigDecimal("10000000")),
                            new ThongKeDTO.DongBan("HD00000002", homNay, "KH00000001", "Trần Hoàng",
                                    "SP000001", "Smart Tivi", 1, new BigDecimal("10000000"))),
                    Collections.emptyList());

            ThongKeDTO.BaoCao bcDoanhThu = tkBus.tongHop(duLieu, "Doanh thu", "Theo ngày");
            ThongKeDTO.BaoCao baoCao = tkBus.tongHop(duLieu, "Khách hàng", "Theo ngày");

            xacNhanBang(1, baoCao.getDanhSachDong().size(), "Bảng Top KH chỉ giữ 1 khách thành viên (loại VL00000000)");
            xacNhanBang("KH00000001", baoCao.getDanhSachDong().get(0)[0], "Đúng mã khách thành viên");
            xacNhanBang("1", baoCao.getDanhSachKpi().get(0).getGiaTri(), "KPI Khách thành viên = 1");
            xacNhanBang("10.000.000 đ", baoCao.getDanhSachKpi().get(1).getGiaTri(), "Doanh thu thành viên = 10tr");
            xacNhanDung(baoCao.getDanhSachKpi().get(1).getMoTa().contains("25.0%"), "Tỷ trọng thành viên = 25.0%");
            xacNhanBang("2", baoCao.getDanhSachKpi().get(2).getGiaTri(), "Lượt khách vãng lai đếm theo 2 hóa đơn (không gộp thành 1)");
            xacNhanBang("30.000.000 đ", baoCao.getDanhSachKpi().get(3).getGiaTri(), "Doanh thu vãng lai = 30tr");
            xacNhanDung(baoCao.getDanhSachKpi().get(3).getMoTa().contains("75.0%"), "Tỷ trọng vãng lai = 75.0%");
            xacNhanDung(baoCao.getGhiChu().contains(bcDoanhThu.getDanhSachKpi().get(0).getGiaTri()),
                    "Ghi chú đối khớp 100% tổng bán hàng với Tab Doanh thu (40.000.000 đ)");

            ThongKeDTO.DuLieu chiVangLai = new ThongKeDTO.DuLieu(
                    List.of(new ThongKeDTO.DongBan("HD00000009", homNay, KhachHang.MA_KHACH_VANG_LAI, "Khách vãng lai",
                            "SP000001", "Smart Tivi", 1, new BigDecimal("15000000"))),
                    Collections.emptyList());
            ThongKeDTO.BaoCao bcChiVL = tkBus.tongHop(chiVangLai, "Khách hàng", "Theo ngày");
            xacNhanBang(0, bcChiVL.getDanhSachDong().size(), "100% vãng lai -> bảng Top thành viên trống");
            xacNhanBang("15.000.000 đ", bcChiVL.getDanhSachKpi().get(3).getGiaTri(), "Doanh thu vãng lai vẫn hiện đủ 15tr");
            xacNhanDung(bcChiVL.getDanhSachKpi().get(3).getMoTa().contains("100.0%"), "Tỷ trọng vãng lai = 100.0%");

            ThongKeDTO.BaoCao bcRong = tkBus.tongHop(new ThongKeDTO.DuLieu(List.of(), List.of()), "Khách hàng", "Theo ngày");
            xacNhanBang("0 đ", bcRong.getDanhSachKpi().get(1).getGiaTri(), "Kỳ rỗng không lỗi chia 0");
        });

        kiemTra("T58 Abnormal - DangNhapBUS.doiMatKhau kiểm tra đăng nhập, độ dài >= 6, xác nhận & khác MK cũ", () -> {
            DangNhapBUS bus = new DangNhapBUS();
            boolean chanChuaDN = false;
            try {
                bus.doiMatKhau(null, "123456".toCharArray(), "654321".toCharArray(), "654321".toCharArray());
            } catch (SecurityException ex) { chanChuaDN = true; }
            xacNhanDung(chanChuaDN, "Chặn đổi MK khi chưa đăng nhập");

            boolean chanNgan = false;
            try {
                bus.doiMatKhau("NV0001", "123456".toCharArray(), "12345".toCharArray(), "12345".toCharArray());
            } catch (IllegalArgumentException ex) { chanNgan = ex.getMessage().contains("6"); }
            xacNhanDung(chanNgan, "Chặn MK mới < 6 ký tự");

            boolean chanLech = false;
            try {
                bus.doiMatKhau("NV0001", "123456".toCharArray(), "abcdef".toCharArray(), "abcdeg".toCharArray());
            } catch (IllegalArgumentException ex) { chanLech = ex.getMessage().contains("không khớp"); }
            xacNhanDung(chanLech, "Chặn xác nhận MK không khớp");

            boolean chanTrungCu = false;
            try {
                bus.doiMatKhau("NV0001", "123456".toCharArray(), "123456".toCharArray(), "123456".toCharArray());
            } catch (IllegalArgumentException ex) { chanTrungCu = ex.getMessage().contains("khác"); }
            xacNhanDung(chanTrungCu, "Chặn MK mới trùng MK cũ");
        });

        kiemTraNgoaiLe("T59 Abnormal - NhanVienBUS.datLaiMatKhau chặn khi chưa đăng nhập (SecurityException)",
                SecurityException.class, () -> {
                    new NhanVienBUS(null).datLaiMatKhau("NV0002");
                });

        kiemTra("T60 Normal + Boundary - Quét mã SP/Model + MatKhau (<6 ký tự SHA256) + Tìm HĐ theo Serial & VAT HoaDon", () -> {
            ThuongHieu th = new ThuongHieu("TH001", "Apple");
            SanPham sp1 = new SanPham("SP0001", "iPhone 15 128GB", DanhMucSP.DIEN_THOAI, th,
                    "", 18990000, "A3090", "Cái", "", TinhTrangSP.DangBan, 10, 0, 2);

            xacNhanBang(sp1, BanHangBUS.timSanPhamTheoMaQuet(List.of(sp1), "sp0001"), "Khớp theo maSP không phân biệt hoa thường");
            xacNhanBang(sp1, BanHangBUS.timSanPhamTheoMaQuet(List.of(sp1), "A3090"), "Khớp theo model sản phẩm");
            xacNhanBang(null, BanHangBUS.timSanPhamTheoMaQuet(List.of(sp1), "KHONG_TON_TAI"), "Mã lạ trả null");

            // MatKhau.khop không ném lỗi khi người dùng gõ < 6 ký tự trên tài khoản SHA256$
            String sha = MatKhau.taoHashSha256("Greenhome@123");
            xacNhanDung(!MatKhau.khop("123".toCharArray(), sha), "Mật khẩu < 6 ký tự phải trả về false an toàn");
            xacNhanDung(MatKhau.khop("Greenhome@123".toCharArray(), sha), "Mật khẩu đúng khớp SHA256$");

            // Tìm kiếm hóa đơn theo Serial/IMEI và VAT nội tại của entity.HoaDon
            KhachHang kh = KhachHang.taoKhachVangLai();
            NhanVien nv = new NhanVien("NV0001", "Nguyễn Văn A", "0901234567",
                    "079200001234", LocalDate.of(1998, 1, 1), LocalDate.of(2024, 1, 1), "HCM", null);
            HoaDon hd = new HoaDon("HD00000077", LocalDateTime.now(), PhuongThucThanhToan.TIEN_MAT, kh, nv, null);
            ChiTietHoaDon ct = new ChiTietHoaDon(1, 11000000, "352981110126013", 0, sp1, hd, null);
            hd.themChiTietHoaDon(ct);
            xacNhanBang(10000000L, hd.tinhGiaChuaThueVAT(), "HoaDon.tinhGiaChuaThueVAT() = 10.000.000đ");
            xacNhanBang(1000000L, hd.tinhTienVAT(), "HoaDon.tinhTienVAT() = 1.000.000đ");

            HoaDonBUS hdBus = new HoaDonBUS();
            xacNhanBang(1, hdBus.locDanhSach(List.of(hd), "352981110126013").size(), "Tìm hóa đơn theo Serial/IMEI khớp đúng");
            xacNhanBang(0, hdBus.locDanhSach(List.of(hd), "KHONG_KHOP").size(), "Từ khóa không khớp trả rỗng");
        });

        kiemTra("T61 Normal + Boundary + Abnormal - QuanLyHoanTac (LIFO, giới hạn 20 bước, xoaTatCa & chặn null)", () -> {
            QuanLyHoanTac ql = new QuanLyHoanTac();
            xacNhanDung(!ql.coTheHoanTac(), "Mới khởi tạo phải chưa có bước hoàn tác");
            xacNhanBang(0, ql.soBuoc(), "Số bước ban đầu = 0");
            xacNhanBang(null, ql.xemBuocGanNhat(), "xemBuocGanNhat() khi rỗng trả null");
            xacNhanBang(null, ql.hoanTac(), "hoanTac() khi rỗng trả null");

            List<String> lichSuThucThi = new ArrayList<>();
            ql.ghiNhan("Bước 1", () -> lichSuThucThi.add("UNDO_1"));
            ql.ghiNhan("Bước 2", () -> lichSuThucThi.add("UNDO_2"));
            xacNhanDung(ql.coTheHoanTac(), "Có 2 bước hoàn tác");
            xacNhanBang(2, ql.soBuoc(), "soBuoc() == 2");
            xacNhanBang("Bước 2", ql.xemBuocGanNhat(), "Đỉnh ngăn xếp là Bước 2 (LIFO)");

            xacNhanBang("Bước 2", ql.hoanTac(), "Hoàn tác lần 1 lấy Bước 2");
            xacNhanBang("Bước 1", ql.hoanTac(), "Hoàn tác lần 2 lấy Bước 1");
            xacNhanBang(List.of("UNDO_2", "UNDO_1"), lichSuThucThi, "Thực thi đúng thứ tự LIFO");
            xacNhanDung(!ql.coTheHoanTac(), "Sau khi hoàn tác hết phải rỗng");

            // Biên giới hạn 20 bước: ghi 25 bước -> chỉ giữ 20 bước gần nhất (Bước 6 .. Bước 25)
            for (int i = 1; i <= 25; i++) {
                final int buoc = i;
                ql.ghiNhan("Thao tác #" + buoc, () -> { });
            }
            xacNhanBang(QuanLyHoanTac.GIOI_HAN_BUOC, ql.soBuoc(), "Tối đa giữ 20 bước");
            xacNhanBang("Thao tác #25", ql.xemBuocGanNhat(), "Bước mới nhất là #25");
            for (int i = 25; i >= 6; i--) {
                xacNhanBang("Thao tác #" + i, ql.hoanTac(), "Hoàn tác ngược từ #25 về #6");
            }
            xacNhanBang(null, ql.hoanTac(), "5 bước cũ nhất (#1..#5) đã bị đẩy ra khỏi ngăn xếp");

            ql.ghiNhan("Tạm", () -> { });
            ql.xoaTatCa();
            xacNhanBang(0, ql.soBuoc(), "xoaTatCa() làm sạch ngăn xếp");

            boolean chanNull = false;
            try {
                ql.ghiNhan(null, () -> { });
            } catch (NullPointerException ex) {
                chanNull = true;
            }
            xacNhanDung(chanNull, "Chặn mô tả null trong QuanLyHoanTac.ghiNhan()");
        });

        kiemTra("T62 Normal + Boundary + Abnormal - Cộng tồn kho Excel hàng loạt (SanPhamBUS.apDungCongTonExcel & congTonExcel)", () -> {
            ThuongHieu th = new ThuongHieu("TH001", "Samsung");
            SanPham spHet = new SanPham("SP0001", "Smart TV 55", DanhMucSP.TIVI, th,
                    "", 12_000_000, "UA55", "Cái", "", TinhTrangSP.HetHang, 0, 0, 2);
            SanPham spDangBan = new SanPham("SP0002", "Tủ lạnh 350L", DanhMucSP.TU_LANH, th,
                    "", 9_500_000, "RT35", "Cái", "", TinhTrangSP.DangBan, 5, 1, 2);
            SanPham spNgungBan = new SanPham("SP0003", "Loa đời cũ", DanhMucSP.PHU_KIEN_DIEN_TU, th,
                    "", 1_500_000, "OLD", "Cái", "", TinhTrangSP.NgungBan, 2, 0, 1);
            List<SanPham> khoGoc = List.of(spHet, spDangBan, spNgungBan);

            Path tempHopLe = null;
            Path tempLoiMa = null;
            Path tempTrungMa = null;
            Path tempSoAm = null;
            try {
                // 1. Normal + Boundary: cộng tồn từ 0 -> 10 (HetHang -> DangBan), giữ nguyên NgungBan
                tempHopLe = Files.createTempFile("gh_congton_ok_", ".xlsx");
                ExcelXlsx.ghi(tempHopLe,
                        List.of("maSP", "soLuongNhap"),
                        List.of(
                                List.of("SP0001", "10"),
                                List.of("sp0002", "7"),
                                List.of("SP0003", "4")));
                List<SanPham> ketQua = SanPhamBUS.apDungCongTonExcel(tempHopLe, khoGoc);
                xacNhanBang(3, ketQua.size(), "Cập nhật đủ 3 sản phẩm");
                xacNhanBang(10, ketQua.get(0).getSoLuongTon(), "SP0001: 0 + 10 = 10");
                xacNhanBang(TinhTrangSP.DangBan, ketQua.get(0).getTinhTrang(), "SP0001 tự chuyển HetHang -> DangBan");
                xacNhanBang(12, ketQua.get(1).getSoLuongTon(), "SP0002: 5 + 7 = 12");
                xacNhanBang(11, ketQua.get(1).getSoLuongCoTheBan(), "SP0002 sẵn bán: 12 - 1 lỗi = 11");
                xacNhanBang(6, ketQua.get(2).getSoLuongTon(), "SP0003: 2 + 4 = 6");
                xacNhanBang(TinhTrangSP.NgungBan, ketQua.get(2).getTinhTrang(), "SP0003 giữ nguyên NgungBan");

                // 2. Abnormal: mã SP chưa tồn tại trong CSDL
                tempLoiMa = Files.createTempFile("gh_congton_missing_", ".xlsx");
                ExcelXlsx.ghi(tempLoiMa, List.of("maSP", "soLuongNhap"), List.of(List.of("SP9999", "5")));
                boolean chanMaLa = false;
                try {
                    SanPhamBUS.apDungCongTonExcel(tempLoiMa, khoGoc);
                } catch (IllegalArgumentException ex) {
                    chanMaLa = ex.getMessage().contains("SP9999");
                }
                xacNhanDung(chanMaLa, "Chặn mã sản phẩm chưa có trong SQL Server");

                // 3. Abnormal: trùng mã SP trong cùng file Excel
                tempTrungMa = Files.createTempFile("gh_congton_dup_", ".xlsx");
                ExcelXlsx.ghi(tempTrungMa, List.of("maSP", "soLuongNhap"),
                        List.of(List.of("SP0001", "3"), List.of("SP0001", "5")));
                boolean chanTrung = false;
                try {
                    SanPhamBUS.apDungCongTonExcel(tempTrungMa, khoGoc);
                } catch (IllegalArgumentException ex) {
                    chanTrung = ex.getMessage().contains("lặp");
                }
                xacNhanDung(chanTrung, "Chặn mã sản phẩm lặp trong cùng file Excel");

                // 4. Abnormal: soLuongNhap <= 0
                tempSoAm = Files.createTempFile("gh_congton_zero_", ".xlsx");
                ExcelXlsx.ghi(tempSoAm, List.of("maSP", "soLuongNhap"), List.of(List.of("SP0001", "0")));
                boolean chanSoKhong = false;
                try {
                    SanPhamBUS.apDungCongTonExcel(tempSoAm, khoGoc);
                } catch (IllegalArgumentException ex) {
                    chanSoKhong = ex.getMessage().contains("soLuongNhap");
                }
                xacNhanDung(chanSoKhong, "Chặn số lượng nhập <= 0");

                // 5. Abnormal: congTonExcel chặn khi chưa đăng nhập
                boolean chanChuaDN = false;
                try {
                    new SanPhamBUS(null).congTonExcel(ketQua);
                } catch (SecurityException ex) {
                    chanChuaDN = true;
                }
                xacNhanDung(chanChuaDN, "congTonExcel() chặn khi chưa đăng nhập");
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            } finally {
                for (Path p : new Path[]{tempHopLe, tempLoiMa, tempTrungMa, tempSoAm}) {
                    if (p != null) {
                        try { Files.deleteIfExists(p); } catch (Exception ignored) { }
                    }
                }
            }
        });

        kiemTra("T63 Normal + Boundary + Abnormal - Quét tự động nhận diện (LoaiMaQuet) & 2 máy cùng loại khác Serial + Đơn giá thực trả", () -> {
            // 1. Nhận diện chuỗi Serial/IMEI vs mã bán lẻ EAN-13 / EAN-8 / mã nội bộ SP
            xacNhanDung(BanHangBUS.laChuoiSerialHoacIMEI("352981110126013"), "IMEI 15 chữ số là Serial/IMEI");
            xacNhanDung(BanHangBUS.laChuoiSerialHoacIMEI("SN-I53520-2601"), "Serial tiền tố SN- là Serial/IMEI");
            xacNhanDung(BanHangBUS.laChuoiSerialHoacIMEI("C02M3AIR260201"), "Serial Apple 14 ký tự chữ+số là Serial/IMEI");
            xacNhanDung(BanHangBUS.laChuoiSerialHoacIMEI("CUSTOM99"), "Serial 8 ký tự chữ+số là Serial/IMEI");
            xacNhanDung(!BanHangBUS.laChuoiSerialHoacIMEI("8934588012228"), "EAN-13 bán lẻ không phải Serial/IMEI");
            xacNhanDung(!BanHangBUS.laChuoiSerialHoacIMEI("89345880"), "EAN-8 bán lẻ không phải Serial/IMEI");
            xacNhanDung(!BanHangBUS.laChuoiSerialHoacIMEI("SP0001"), "Mã nội bộ SP0001 không phải Serial/IMEI");

            ThuongHieu th = new ThuongHieu("TH001", "Dell");
            SanPham spPhone = new SanPham("SP0001", "iPhone 15 Pro", DanhMucSP.DIEN_THOAI, th,
                    "", 28000000, "IP15P", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            SanPham spLaptop = new SanPham("SP0002", "Dell Inspiron 15", DanhMucSP.LAPTOP, th,
                    "", 18000000, "I5-3520", "Cái", "", TinhTrangSP.DangBan, 2, 0, 1);
            List<SanPham> dsSP = List.of(spPhone, spLaptop);
            GioHangDTO gio = new GioHangDTO();

            // 2. Tự động phân loại mã quét (LoaiMaQuet)
            xacNhanBang(LoaiMaQuet.MA_SAN_PHAM, BanHangBUS.phanLoaiMaQuet(dsSP, "SP0001"), "Nhận diện SP0001 là MA_SAN_PHAM");
            xacNhanBang(LoaiMaQuet.MA_SAN_PHAM, BanHangBUS.phanLoaiMaQuet(dsSP, "IP15P"), "Nhận diện Model IP15P là MA_SAN_PHAM");
            xacNhanBang(LoaiMaQuet.SERIAL_IMEI, BanHangBUS.phanLoaiMaQuet(dsSP, "352981110126013"), "Nhận diện IMEI là SERIAL_IMEI");
            xacNhanBang(LoaiMaQuet.KHONG_HOP_LE, BanHangBUS.phanLoaiMaQuet(dsSP, "ABC"), "Chuỗi quá ngắn là KHONG_HOP_LE");

            // 3. Kịch bản mua 2 máy cùng loại khác Serial: quét SP0001 -> IMEI 1 -> quét Model (SL=2) -> IMEI 2
            KetQuaQuetDTO kq1 = BanHangBUS.xuLyMaQuetTuDong(dsSP, gio, "SP0001", null, null);
            xacNhanDung(kq1.isThanhCong() && kq1.getLoaiMa() == LoaiMaQuet.MA_SAN_PHAM, "Quét SP0001 thêm sản phẩm vào giỏ");
            xacNhanBang(1, gio.laySoLuong("SP0001"), "SL SP0001 = 1");

            KetQuaQuetDTO kqImei1 = BanHangBUS.xuLyMaQuetTuDong(dsSP, gio, "352981110126013", null, "SP0001");
            xacNhanDung(kqImei1.isThanhCong() && kqImei1.getLoaiMa() == LoaiMaQuet.SERIAL_IMEI, "Quét IMEI tự động gắn Serial");
            xacNhanBang("352981110126013", gio.laySerial("SP0001"), "IMEI đầu tiên của SP0001");

            // Không ghi đè Serial cũ khi SL=1 đã đủ 1/1
            KetQuaQuetDTO kqDu1 = BanHangBUS.xuLyMaQuetTuDong(dsSP, gio, "352981110126021", "SP0001", "SP0001");
            xacNhanDung(!kqDu1.isThanhCong() && kqDu1.getLoaiMa() == LoaiMaQuet.SERIAL_IMEI,
                    "Không âm thầm ghi đè Serial máy 1 khi SL=1 đã đủ");
            xacNhanBang("352981110126013", gio.laySerial("SP0001"), "Serial máy 1 được giữ nguyên");

            BanHangBUS.xuLyMaQuetTuDong(dsSP, gio, "IP15P", null, "SP0001");
            xacNhanBang(2, gio.laySoLuong("SP0001"), "Quét Model IP15P tăng SL SP0001 lên 2");
            KetQuaQuetDTO kqImei2 = BanHangBUS.xuLyMaQuetTuDong(dsSP, gio, "352981110126021", null, "SP0001");
            xacNhanDung(kqImei2.isThanhCong(), "Gắn thành công Serial máy thứ 2");
            xacNhanBang("352981110126013, 352981110126021", gio.laySerial("SP0001"), "SL=2 tự nối IMEI thứ 2");

            // 4. Tự chuyển sang sản phẩm khác đang thiếu Serial khi SP đang chọn đã đủ Serial
            BanHangBUS.xuLyMaQuetTuDong(dsSP, gio, "SP0002", "SP0001", "SP0001");
            KetQuaQuetDTO kqAutoChuyen = BanHangBUS.xuLyMaQuetTuDong(dsSP, gio, "SN-I53520-2601", "SP0001", "SP0001");
            xacNhanDung(kqAutoChuyen.isThanhCong() && "SP0002".equals(kqAutoChuyen.getMaSP()),
                    "SP0001 đã đủ 2/2 nên Serial mới tự động gắn vào SP0002 đang thiếu");

            // 5. Xóa riêng 1 Serial và đồng bộ khi giảm SL
            BanHangBUS.xoaMotSerial(gio, "SP0001", "352981110126013");
            xacNhanBang("352981110126021", gio.laySerial("SP0001"), "xoaMotSerial chỉ xóa đúng 1 Serial được chọn");
            gio.datSoLuong("SP0001", 1);
            BanHangBUS.dongBoSerialTheoSoLuong(gio, "SP0001", 1);
            xacNhanBang("352981110126021", gio.laySerial("SP0001"), "Giảm SL về 1 giữ nguyên Serial còn lại");

            // 6. Abnormal: chặn quét trùng Serial/IMEI đã có trên đơn
            BanHangBUS.xuLyMaQuetTuDong(dsSP, gio, "SP0002", null, "SP0002"); // SL SP0002 = 2 (đang có 1 Serial)
            boolean chanTrungSerial = false;
            try {
                BanHangBUS.xuLyMaQuetTuDong(dsSP, gio, "352981110126021", "SP0002", "SP0002");
            } catch (IllegalArgumentException ex) {
                chanTrungSerial = ex.getMessage().contains("352981110126021");
            }
            xacNhanDung(chanTrungSerial, "Chặn quét trùng Serial/IMEI đã ghi nhận cho SP khác");

            // 6b. Quy trình quét 2 bước (xuLyMaQuetHaiBuoc): dropdown từng máy vs quét liên tiếp 3 máy cùng loại + in Hóa đơn phân cách dấu phẩy
            GioHangDTO gio2Buoc = new GioHangDTO();
            SanPham spAsus = new SanPham("SP0018", "Asus Vivobook 15 OLED", DanhMucSP.LAPTOP, th,
                    "", 17490000, "A1505VA", "Cái", "", TinhTrangSP.DangBan, 10, 0, 2);
            List<SanPham> dsAsus = List.of(spAsus);

            // Quét Mã SP 3 lần -> SL = 3
            BanHangBUS.xuLyMaQuetHaiBuoc(dsAsus, gio2Buoc, "SP0018", null, null);
            BanHangBUS.xuLyMaQuetHaiBuoc(dsAsus, gio2Buoc, "SP0018", null, null);
            BanHangBUS.xuLyMaQuetHaiBuoc(dsAsus, gio2Buoc, "SP0018", null, null);
            xacNhanBang(3, gio2Buoc.laySoLuong("SP0018"), "Quét SP0018 3 lần -> SL = 3");

            // Bắt buộc đủ Serial cho từng máy trước khi được chuyển sang bước khách hàng.
            GioHangDTO gioKiemTraSerial = new GioHangDTO();
            gioKiemTraSerial.datSoLuong("SP0018", 2);
            String canhBao0 = BanHangBUS.taoThongBaoSerialConThieu(
                    gioKiemTraSerial.getSoLuongMap(), gioKiemTraSerial.getSerialMap());
            xacNhanDung(canhBao0 != null && canhBao0.contains("SP0018") && canhBao0.contains("0/2"),
                    "Chặn chuyển bước khi chưa quét Serial nào");
            boolean chanChuyenBuoc = false;
            try {
                BanHangBUS.kiemTraDuSerial(gioKiemTraSerial.getSoLuongMap(), gioKiemTraSerial.getSerialMap());
            } catch (IllegalArgumentException ex) {
                chanChuyenBuoc = ex.getMessage().contains("Vui lòng kiểm tra và quét đủ Serial/IMEI");
            }
            xacNhanDung(chanChuyenBuoc, "Thông báo yêu cầu quét Serial khi còn thiếu");
            xacNhanDung(canhBao0.contains("\n") && !canhBao0.contains("\\n"),
                    "Thông báo thiếu Serial hiển thị xuống dòng đúng định dạng");

            gioKiemTraSerial.datSerialTaiViTri("SP0018", 0, "SN-CHECK-0001");
            String canhBao1 = BanHangBUS.taoThongBaoSerialConThieu(
                    gioKiemTraSerial.getSoLuongMap(), gioKiemTraSerial.getSerialMap());
            xacNhanDung(canhBao1 != null && canhBao1.contains("1/2"),
                    "Chặn chuyển bước khi mới quét 1/2 Serial");
            gioKiemTraSerial.datSerialTaiViTri("SP0018", 1, "SN-CHECK-0002");
            xacNhanDung(BanHangBUS.taoThongBaoSerialConThieu(
                    gioKiemTraSerial.getSoLuongMap(), gioKiemTraSerial.getSerialMap()) == null,
                    "Cho phép chuyển bước khi đã đủ 2/2 Serial");

            // Kiểm tra lại dữ liệu Serial ở tầng BUS, kể cả khi bỏ qua giao diện.
            String loiTrungCungSP = BanHangBUS.taoThongBaoSerialConThieu(
                    Map.of("SP0018", 2),
                    Map.of("SP0018", "SN-CHECK-0001, sn-check-0001"));
            xacNhanDung(loiTrungCungSP != null && loiTrungCungSP.contains("bị trùng"),
                    "Chặn Serial trùng trong cùng một sản phẩm, không phân biệt hoa thường");

            String loiTrungKhacSP = BanHangBUS.taoThongBaoSerialConThieu(
                    Map.of("SP0018", 1, "SP0019", 1),
                    Map.of("SP0018", "SN-CHECK-DUP-01", "SP0019", "sn-check-dup-01"));
            xacNhanDung(loiTrungKhacSP != null && loiTrungKhacSP.contains("bị trùng"),
                    "Chặn Serial trùng giữa hai sản phẩm khác nhau");

            String loiSerialRong = BanHangBUS.taoThongBaoSerialConThieu(
                    Map.of("SP0018", 2),
                    Map.of("SP0018", "SN-CHECK-0001, "));
            xacNhanDung(loiSerialRong != null && loiSerialRong.contains("Serial/IMEI trống"),
                    "Chặn token Serial rỗng trong danh sách quét");

            String loiSerialQuaDai = BanHangBUS.taoThongBaoSerialConThieu(
                    Map.of("SP0018", 1),
                    Map.of("SP0018", "S".repeat(101)));
            xacNhanDung(loiSerialQuaDai != null && loiSerialQuaDai.contains("không hợp lệ"),
                    "Chặn Serial vượt quá 100 ký tự");

            String loiKyTuPhanCach = BanHangBUS.taoThongBaoSerialConThieu(
                    Map.of("SP0018", 1),
                    Map.of("SP0018", "SN-CHECK-01;SN-CHECK-02"));
            xacNhanDung(loiKyTuPhanCach != null && loiKyTuPhanCach.contains("không hợp lệ"),
                    "Chặn ký tự phân cách gây sai lệch khi đọc Serial đổi trả");

            String loiThuaSerial = BanHangBUS.taoThongBaoSerialConThieu(
                    Map.of("SP0018", 1),
                    Map.of("SP0018", "SN-CHECK-0001, SN-CHECK-0002"));
            xacNhanDung(loiThuaSerial != null && loiThuaSerial.contains("số lượng mua chỉ là 1"),
                    "Chặn số Serial nhiều hơn số lượng sản phẩm");

            xacNhanDung(BanHangBUS.taoThongBaoSerialConThieu(
                    Map.of("SP0018", 1, "SP0019", 1),
                    Map.of("SP0018", "SN-CHECK-VALID-01", "SP0019", "SN-CHECK-VALID-02")) == null,
                    "Chấp nhận Serial riêng biệt, hợp lệ cho nhiều sản phẩm");

            // Chưa chọn dòng SP mà quét Serial -> nhắc chọn dòng
            KetQuaQuetDTO kqChuaChon = BanHangBUS.xuLyMaQuetHaiBuoc(dsAsus, gio2Buoc, "SP0018|SN-A1505VA-2601", null, null);
            xacNhanDung(!kqChuaChon.isThanhCong(), "Chưa nhấn chọn dòng SP thì không tự gắn nhầm Serial");

            // Mở dropdown nhấn chọn riêng Máy #2 (index 1) trước -> gắn đúng vị trí #2
            BanHangBUS.xuLyMaQuetHaiBuoc(dsAsus, gio2Buoc, "SP0018|SN-A1505VA-2602", "SP0018", 1);
            xacNhanBang("SN-A1505VA-2602", gio2Buoc.laySerialTaiViTri("SP0018", 1), "Gắn đúng Serial cho Máy #2 trong dropdown");
            xacNhanBang("", gio2Buoc.laySerialTaiViTri("SP0018", 0), "Máy #1 vẫn đang trống");

            // Không nhấn dropdown, chỉ nhấn chọn dòng cha (viTri = null) -> quét liên tiếp lấp đầy Máy #1 rồi Máy #3
            BanHangBUS.xuLyMaQuetHaiBuoc(dsAsus, gio2Buoc, "SP0018|SN-A1505VA-2601", "SP0018", null);
            BanHangBUS.xuLyMaQuetHaiBuoc(dsAsus, gio2Buoc, "SP0018|SN-A1505VA-2603", "SP0018", null);
            xacNhanBang("SN-A1505VA-2601, SN-A1505VA-2602, SN-A1505VA-2603", gio2Buoc.laySerial("SP0018"),
                    "3 Serial cùng loại được phân cách chuẩn bởi dấu phẩy");
            xacNhanBang("SN-A1505VA-2601, SN-A1505VA-2602, SN-A1505VA-2603",
                    InBaoCaoJasper.dinhDangSerialPhanCachPhay("SN-A1505VA-2601 ; SN-A1505VA-2602,SN-A1505VA-2603"),
                    "Hóa đơn Jasper chuẩn hóa nhiều Serial phân cách bởi dấu phẩy");
            xacNhanBang(new BigDecimal("32500000.00"),
                    BanHangBUS.kiemTraTienThanhToan(PhuongThucThanhToan.TIEN_MAT, "32.500.000", new BigDecimal("32428100.00")),
                    "Hỗ trợ tiền khách đưa phân tách hàng nghìn bằng dấu chấm (32.500.000)");

            // 7. capNhatSerialThuCong chặn trùng Serial khác SP và cho phép xóa trắng
            boolean chanTrungThuCong = false;
            try {
                BanHangBUS.capNhatSerialThuCong(gio, "SP0002", "352981110126021");
            } catch (IllegalArgumentException ex) {
                chanTrungThuCong = ex.getMessage().contains("SP0001");
            }
            xacNhanDung(chanTrungThuCong, "capNhatSerialThuCong chặn trùng Serial với SP khác");
            BanHangBUS.capNhatSerialThuCong(gio, "SP0002", "");
            xacNhanBang("", gio.laySerial("SP0002"), "Cho phép xóa trắng Serial/IMEI");

            // 8. Kiểm tra đơn giá thực trả không trừ điểm 2 lần (soTienGiam trên ChiTietHoaDon đã gồm KM + điểm)
            KhachHang kh = new KhachHang("KH00000001", "Trần Bình", "0909123456", "TP.HCM", 500);
            NhanVien nv = new NhanVien("NV0001", "Nguyễn An", "0901234567",
                    "079200001234", LocalDate.of(1998, 1, 1), LocalDate.of(2023, 1, 1), "TP.HCM", null);
            HoaDon hdDiem = new HoaDon("HD00000099", LocalDateTime.now(), PhuongThucThanhToan.TIEN_MAT, kh, nv, null);
            hdDiem.setDiemSuDung(500); // 500 điểm = 500.000đ đã ghi vào soTienGiam của ChiTietHoaDon
            SanPham sp10tr = new SanPham("SP0099", "TV 10tr", DanhMucSP.TIVI, th,
                    "", 10000000, "TV10", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1);
            ChiTietHoaDon ct10tr = new ChiTietHoaDon(1, 10000000, "SN-TV10-01", 500000, sp10tr, hdDiem, null);
            xacNhanBang(new BigDecimal("9500000.00"), DoiTraBUS.tinhDonGiaThucTra(hdDiem, ct10tr),
                    "Đơn giá thực trả = 10.000.000 - 500.000 = 9.500.000đ (không trừ điểm 2 lần)");
        });

        kiemTra("T64 Normal + Boundary - MayQuetCamera (ZXing) giải mã QR Code, Code 128 và xử lý ảnh trống/null", () -> {
            try {
                MultiFormatWriter writer = new MultiFormatWriter();
                BitMatrix qrSp = writer.encode("SP0018", BarcodeFormat.QR_CODE, 240, 240);
                BufferedImage imgSp = MatrixToImageWriter.toBufferedImage(qrSp);
                xacNhanBang("SP0018", MayQuetCamera.giaiMaHinhAnh(imgSp), "Giải mã chuẩn QR Mã SP");

                BitMatrix qrSn = writer.encode("SN-A1505VA-2601", BarcodeFormat.QR_CODE, 260, 260);
                BufferedImage imgSn = MatrixToImageWriter.toBufferedImage(qrSn);
                xacNhanBang("SN-A1505VA-2601", MayQuetCamera.giaiMaHinhAnh(imgSn), "Giải mã chuẩn QR Serial/IMEI");

                BitMatrix bar128 = writer.encode("SP0001", BarcodeFormat.CODE_128, 320, 100);
                BufferedImage imgBar = MatrixToImageWriter.toBufferedImage(bar128);
                xacNhanBang("SP0001", MayQuetCamera.giaiMaHinhAnh(imgBar), "Giải mã chuẩn mã vạch 1D Code 128");

                BufferedImage anhTrang = new BufferedImage(120, 120, BufferedImage.TYPE_INT_RGB);
                xacNhanBang(null, MayQuetCamera.giaiMaHinhAnh(anhTrang), "Ảnh trống không có mã trả null an toàn");
                xacNhanBang(null, MayQuetCamera.giaiMaHinhAnh(null), "Ảnh null trả null an toàn");
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });

        kiemTra("T65 Normal - API api.vietqr.io/v2/generate trả PNG Timo (9021737673043) quét chuẩn + Sắp xếp SP", () -> {
            try {
                byte[] png = BanHangBUS.taiAnhPngVietQR("HD00000088", new BigDecimal("2550000"));
                BufferedImage anhQR = ImageIO.read(new ByteArrayInputStream(png));
                xacNhanDung(anhQR != null && anhQR.getWidth() >= 400, "API VietQR trả ảnh PNG hợp lệ");
                String giaiMa = MayQuetCamera.giaiMaHinhAnh(anhQR);
                xacNhanDung(giaiMa != null && giaiMa.contains("0006963388"), "Mã QR chứa BIN Timo 963388");
                xacNhanDung(giaiMa.contains("9021737673043"), "Mã QR chứa đúng STK 9021737673043");
                xacNhanDung(giaiMa.contains("54072550000"), "Mã QR chứa đúng số tiền 2550000");
                xacNhanDung(giaiMa.contains("GH TT HD00000088"), "Mã QR chứa đúng nội dung chuyển khoản");

                ThuongHieu th = new ThuongHieu("TH001", "Samsung");
                List<SanPham> ds = new ArrayList<>(List.of(
                        new SanPham("SP0002", "Máy lạnh Inverter", DanhMucSP.MAY_LANH, th, "", 12000000, "", "Cái", "", TinhTrangSP.DangBan, 5, 0, 1),
                        new SanPham("SP0001", "Tủ lạnh 400L", DanhMucSP.TU_LANH, th, "", 8500000, "", "Cái", "", TinhTrangSP.DangBan, 20, 0, 2),
                        new SanPham("SP0003", "Bếp từ đôi", DanhMucSP.PHU_KIEN_DIEN_TU, th, "", 15900000, "", "Cái", "", TinhTrangSP.DangBan, 2, 0, 1)
                ));
                SanPhamBUS.sapXepDanhSach(ds, "Tên: A → Z");
                xacNhanBang("SP0003", ds.get(0).getMaSP(), "Tên A→Z đặt Bếp từ đôi lên đầu");
                SanPhamBUS.sapXepDanhSach(ds, "Giá: Thấp → cao");
                xacNhanBang("SP0001", ds.get(0).getMaSP(), "Giá thấp→cao đặt 8.5tr lên đầu");
                SanPhamBUS.sapXepDanhSach(ds, "Giá: Cao → thấp");
                xacNhanBang("SP0003", ds.get(0).getMaSP(), "Giá cao→thấp đặt 15.9tr lên đầu");
                SanPhamBUS.sapXepDanhSach(ds, "Tồn kho: Nhiều → ít");
                xacNhanBang("SP0001", ds.get(0).getMaSP(), "Tồn nhiều→ít đặt 20 lên đầu");
                SanPhamBUS.sapXepDanhSach(ds, "Tồn kho: Ít → nhiều");
                xacNhanBang("SP0003", ds.get(0).getMaSP(), "Tồn ít→nhiều đặt 2 lên đầu");
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
    }

    /**
     * Thực thi một ca kiểm thử thông thường hoặc biên và ghi nhận kết quả PASS/FAIL.
     *
     * @param tenTest Tên mô tả ca kiểm thử
     * @param noiDung Khối lệnh kiểm thử
     */
    private static void kiemTra(String tenTest, Runnable noiDung) {
        tongSoTest++;
        try {
            noiDung.run();
            soPass++;
            System.out.println("  [PASS] " + tenTest);
        } catch (Throwable ex) {
            soFail++;
            System.out.println("  [FAIL] " + tenTest + " -> " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    /**
     * Thực thi một ca kiểm thử ngoại lệ và xác nhận đúng lớp ngoại lệ kỳ vọng được ném ra.
     *
     * @param tenTest    Tên mô tả ca kiểm thử
     * @param loaiKyVong Lớp ngoại lệ kỳ vọng
     * @param noiDung    Khối lệnh gây ra ngoại lệ
     */
    private static void kiemTraNgoaiLe(String tenTest, Class<? extends Throwable> loaiKyVong, Runnable noiDung) {
        tongSoTest++;
        try {
            noiDung.run();
            soFail++;
            System.out.println("  [FAIL] " + tenTest + " -> Không ném ngoại lệ " + loaiKyVong.getSimpleName());
        } catch (Throwable ex) {
            if (loaiKyVong.isInstance(ex)) {
                soPass++;
                System.out.println("  [PASS] " + tenTest);
            } else {
                soFail++;
                System.out.println("  [FAIL] " + tenTest + " -> Ném sai ngoại lệ: " + ex.getClass().getSimpleName());
            }
        }
    }

    /**
     * Khẳng định hai đối tượng bằng nhau theo {@code equals()}.
     *
     * @param kyVong Giá trị kỳ vọng
     * @param thucTe Giá trị thực tế
     * @param moTa   Thông báo mô tả khi sai lệch
     */
    private static void xacNhanBang(Object kyVong, Object thucTe, String moTa) {
        if (kyVong == null ? thucTe != null : !kyVong.equals(thucTe)) {
            throw new AssertionError(moTa + " | Kỳ vọng: " + kyVong + ", Thực tế: " + thucTe);
        }
    }

    /**
     * Khẳng định hai số thực bằng nhau trong ngưỡng sai số cho phép.
     *
     * @param kyVong Giá trị kỳ vọng
     * @param thucTe Giá trị thực tế
     * @param saiSo  Sai số tuyệt đối tối đa cho phép
     * @param moTa   Thông báo mô tả khi sai lệch
     */
    private static void xacNhanBang(double kyVong, double thucTe, double saiSo, String moTa) {
        if (Math.abs(kyVong - thucTe) > saiSo) {
            throw new AssertionError(moTa + " | Kỳ vọng: " + kyVong + ", Thực tế: " + thucTe);
        }
    }

    /**
     * Khẳng định điều kiện logic là {@code true}.
     *
     * @param dieuKien Biểu thức điều kiện cần kiểm tra
     * @param moTa     Thông báo mô tả khi điều kiện sai
     */
    private static void xacNhanDung(boolean dieuKien, String moTa) {
        if (!dieuKien) {
            throw new AssertionError(moTa);
        }
    }
}
