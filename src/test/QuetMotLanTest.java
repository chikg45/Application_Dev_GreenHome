package test;

import bus.BanHangBUS;
import dto.GioHangDTO;
import entity.SanPham;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.TinhTrangSP;
import java.util.List;
import java.util.LinkedHashMap;
import java.nio.file.Path;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.HybridBinarizer;

/** Kiểm thử luồng quét một lần, không cần SQL Server. */
public class QuetMotLanTest {
    private static int n;
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        System.out.println("PASS " + (++n) + ": " + msg);
    }
    private static SanPham sp(String code, int stock, TinhTrangSP status) {
        return new SanPham(code, code, DanhMucSP.LAPTOP, new ThuongHieu("TH001", "ASUS"),
                "", 15000000, "MODEL-" + code, "Cái", "", status, stock, 0, 1);
    }
    private static boolean reject(List<SanPham> ds, GioHangDTO g, String code) {
        var sl = new LinkedHashMap<>(g.getSoLuongMap());
        var sn = new LinkedHashMap<>(g.getSerialMap());
        try { BanHangBUS.xuLyMaQuetMotLan(ds, g, code); return false; }
        catch (IllegalArgumentException ex) { return sl.equals(g.getSoLuongMap()) && sn.equals(g.getSerialMap()); }
    }
    public static void main(String[] args) throws Exception {
        if (args.length == 3 && "--tem".equals(args[0])) {
            String code = args[1] + "|" + args[2];
            MatrixToImageWriter.writeToPath(new MultiFormatWriter().encode(code, BarcodeFormat.QR_CODE, 400, 400),
                    "PNG", Path.of("tem-ghep.png"));
            return;
        }
        var ds = List.of(sp("SP0018", 2, TinhTrangSP.DangBan), sp("SP0019", 10, TinhTrangSP.DangBan),
                sp("SP0020", 2, TinhTrangSP.NgungBan), sp("SP0021", 0, TinhTrangSP.HetHang));
        var g = new GioHangDTO();
        String code = "SP0018|SN-TEST-001";
        var img = MatrixToImageWriter.toBufferedImage(new MultiFormatWriter().encode(code, BarcodeFormat.QR_CODE, 300, 300));
        String decoded = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(img)))).getText();
        check(code.equals(decoded), "QR encode/decode tem ghep");
        check(BanHangBUS.xuLyMaQuetMotLan(ds, g, decoded).isThanhCong() && g.laySoLuong("SP0018") == 1
                && g.laySerial("SP0018").equals("SN-TEST-001"), "Mot lan quet them SP va Serial goc");
        check(reject(ds, g, "sp0018|sn-test-001"), "Trung Serial cung SP");
        check(reject(ds, g, "SP0019|SN-TEST-001"), "Trung Serial khac SP");
        BanHangBUS.xuLyMaQuetMotLan(ds, g, "sp0018|352981110126013");
        check(g.laySoLuong("SP0018") == 2 && g.laySerial("SP0018").equals("SN-TEST-001, 352981110126013"), "Quet may thu hai tang SL");
        check(reject(ds, g, "SP0018|SN-TEST-003"), "Vuot ton khong doi gio");
        check(reject(ds, g, "SP0020|SN-TEST-003"), "Ngung ban");
        check(reject(ds, g, "SP0021|SN-TEST-003"), "Het hang");
        for (String bad : List.of("SP0019", "SN-TEST-003", "SP0019|", "|SN-TEST-003", "SP9999|SN-TEST-003",
                "SP0019|SN-TEST-003|X", "SP0019|SN-TEST-003;X", "SP0019|abc", "SP0019|SN-" + "A".repeat(98))) {
            check(reject(ds, g, bad), "Tem sai: " + bad);
        }
        g.datSoLuong("SP0019", 1);
        BanHangBUS.xuLyMaQuetMotLan(ds, g, "SP0019|SN-TEST-004");
        check(g.laySoLuong("SP0019") == 1 && g.laySerial("SP0019").equals("SN-TEST-004"), "Dien o trong them thu cong");
        BanHangBUS.xoaSerialTaiViTri(g, "SP0019", 0);
        BanHangBUS.xuLyMaQuetMotLan(ds, g, "SP0019|SN-TEST-005");
        check(g.laySoLuong("SP0019") == 1 && g.laySerial("SP0019").equals("SN-TEST-005"), "Bo sung Serial da xoa");
        check(BanHangBUS.taoThongBaoSerialConThieu(g.getSoLuongMap(), g.getSerialMap()) == null, "Du Serial de thanh toan");
        g.xoaMon("SP0019");
        check(g.laySoLuong("SP0019") == 0 && g.laySerial("SP0019").isEmpty(), "Xoa mon giai phong Serial tam");
        for (int i = 0; i < 4; i++) BanHangBUS.xuLyMaQuetMotLan(ds, g, "SP0019|SN-" + "A".repeat(96) + i);
        check(reject(ds, g, "SP0019|SN-" + "A".repeat(96) + 4), "Gioi han 500 ky tu CSDL");
        var lichSu = java.util.Map.of("SN-OLD-001", "HD00000001", "SN-OLD-002", "HD00000002");
        java.util.function.Consumer<String> kiemTraLichSu = serial -> {
            String maHD = lichSu.get(util.SerialUtils.chuanHoa(serial));
            if (maHD != null) throw new IllegalArgumentException(util.SerialUtils.thongBaoSerialDaBan(serial, maHD));
        };
        var gioMoi = new GioHangDTO();
        for (String tem : List.of("SP0018|sn-old-001", "SP0019|SN-OLD-002")) {
            try {
                BanHangBUS.xuLyMaQuetMotLan(ds, gioMoi, tem, kiemTraLichSu);
                throw new AssertionError("Phai chan Serial da ban: " + tem);
            } catch (IllegalArgumentException ex) {
                check(ex.getMessage().contains("đã được bán") && ex.getMessage().contains("HD000000")
                        && gioMoi.isRong(), "Chan Serial da ban va giu nguyen gio: " + tem);
            }
        }
        check(BanHangBUS.xuLyMaQuetMotLan(ds, gioMoi, "SP0018|SN-OLD-0010", kiemTraLichSu).isThanhCong(),
                "Serial moi co tien to giong Serial cu van hop le");
        gioMoi.datSoLuong("SP0019", 1);
        var slTruoc = new LinkedHashMap<>(gioMoi.getSoLuongMap());
        var snTruoc = new LinkedHashMap<>(gioMoi.getSerialMap());
        try {
            BanHangBUS.xuLyMaQuetMotLan(ds, gioMoi, "SP0019|SN-OLD-002", kiemTraLichSu);
            throw new AssertionError("Phai chan Serial da ban o vi tri trong");
        } catch (IllegalArgumentException ex) {
            check(slTruoc.equals(gioMoi.getSoLuongMap()) && snTruoc.equals(gioMoi.getSerialMap()),
                    "Serial da ban khong lam thay doi o trong hay so luong");
        }
        check(BanHangBUS.xuLyMaQuetMotLan(ds, gioMoi, "SP0019|SN-NEW-001", kiemTraLichSu).isThanhCong()
                && gioMoi.laySoLuong("SP0019") == 1, "Serial moi dien vao o trong");
        check(util.SerialUtils.tachDanhSach("SN-OLD-001, sn-old-002").stream()
                .map(util.SerialUtils::chuanHoa).toList().equals(List.of("SN-OLD-001", "SN-OLD-002")),
                "Tach va chuan hoa tung Serial trong CTHD");
        System.out.println("PASS " + n + " checks");
    }
}
