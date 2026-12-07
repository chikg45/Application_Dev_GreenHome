package test;

import bus.BanHangBUS;
import dto.GioHangDTO;
import dto.KetQuaQuetDTO;
import entity.SanPham;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.LoaiMaQuet;
import enums.TinhTrangSP;
import java.util.List;

/** Kiểm thử tem Serial có mã SP ở lượt quét thứ hai, không cần SQL Server. */
public class QuetTemSerialTest {
    private static int n;
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        System.out.println("PASS " + (++n) + ": " + msg);
    }
    private static SanPham sp(String code, String model) {
        return new SanPham(code, "Test " + code, DanhMucSP.LAPTOP,
                new ThuongHieu("TH001", "ASUS"), "", 15000000, model,
                "Cái", "", TinhTrangSP.DangBan, 10, 0, 1);
    }
    private static boolean biTuChoi(List<SanPham> ds, GioHangDTO gio, String ma,
                                    String chon, Integer viTri) {
        var sl = new java.util.LinkedHashMap<>(gio.getSoLuongMap());
        var serial = new java.util.LinkedHashMap<>(gio.getSerialMap());
        boolean loi;
        try {
            loi = !BanHangBUS.xuLyMaQuetHaiBuoc(ds, gio, ma, chon, viTri).isThanhCong();
        } catch (IllegalArgumentException ex) {
            loi = true;
        }
        return loi && sl.equals(gio.getSoLuongMap()) && serial.equals(gio.getSerialMap());
    }
    public static void main(String[] args) {
        List<SanPham> ds = List.of(sp("SP0018", "A1505VA"), sp("SP0019", "B1505VA"));
        GioHangDTO gio = new GioHangDTO();
        check(BanHangBUS.phanLoaiMaQuet(ds, "SP0018|SN-TEST-001") == LoaiMaQuet.SERIAL_IMEI,
                "Tem gop la Serial, khong phai ma them SP");
        check(biTuChoi(ds, gio, "SP0018|SN-TEST-001", null, null), "Tem khong tu them SP vao gio trong");
        KetQuaQuetDTO kq = BanHangBUS.xuLyMaQuetHaiBuoc(ds, gio, "SP0018", null, null);
        check(kq.isThanhCong() && gio.laySoLuong("SP0018") == 1 && gio.laySerial("SP0018").isEmpty(),
                "Luot 1 chi them SP, chua gan Serial");
        check(biTuChoi(ds, gio, "SP0018|SN-TEST-001", null, null), "Bat buoc chon dong");
        BanHangBUS.xuLyMaQuetHaiBuoc(ds, gio, "A1505VA", null, null);
        check(gio.laySoLuong("SP0018") == 2, "Giu quet Model cu");
        BanHangBUS.xuLyMaQuetHaiBuoc(ds, gio, "SP0019", null, null);
        check(biTuChoi(ds, gio, "SP0019|SN-TEST-003", "SP0018", 0), "Chan nham ma SP du ca hai co trong gio");
        check(biTuChoi(ds, gio, "SN-TEST-001", "SP0018", 0), "Chan Serial thieu ma SP");
        check(biTuChoi(ds, gio, "SP0018|", "SP0018", 0), "Chan tem thieu Serial");
        check(biTuChoi(ds, gio, "|SN-TEST-001", "SP0018", 0), "Chan tem thieu ma SP");
        check(biTuChoi(ds, gio, "SP0018|SN-TEST-001|X", "SP0018", 0), "Chan tem thua dau phan cach");
        check(biTuChoi(ds, gio, "SP0018|SN-TEST-001;SN-TEST-002", "SP0018", 0), "Chan Serial co dau phan cach sai");
        check(biTuChoi(ds, gio, "SP0018|SN-" + "A".repeat(98), "SP0018", 0), "Chan Serial qua 100 ky tu");
        kq = BanHangBUS.xuLyMaQuetHaiBuoc(ds, gio, "sp0018|SN-TEST-001", "SP0018", 1);
        check(kq.isThanhCong() && kq.getLoaiMa() == LoaiMaQuet.SERIAL_IMEI
                && gio.laySoLuong("SP0018") == 2 && gio.laySerialTaiViTri("SP0018", 1).equals("SN-TEST-001"),
                "Tem dung chi gan Serial goc vao dung vi tri");
        check(biTuChoi(ds, gio, "SP0018|sn-test-001", "SP0018", 0), "Chan Serial trung cung SP");
        check(biTuChoi(ds, gio, "SP0019|SN-TEST-001", "SP0019", 0), "Chan Serial trung khac SP");
        check(biTuChoi(ds, gio, "SP0019|SN-TEST-003", "SP0018", 1), "Tem sai khong ghi de Serial da co");
        BanHangBUS.xuLyMaQuetHaiBuoc(ds, gio, "SP0018|352981110126013", "SP0018", null);
        check(gio.laySerial("SP0018").equals("352981110126013, SN-TEST-001"), "Lap day vi tri trong, giu dinh dang cu");
        check(biTuChoi(ds, gio, "SP0018|SN-TEST-004", "SP0018", null), "Chan khi da du Serial");
        BanHangBUS.xuLyMaQuetHaiBuoc(ds, gio, "SP0019|SN-TEST-003", "SP0019", null);
        check(BanHangBUS.taoThongBaoSerialConThieu(gio.getSoLuongMap(), gio.getSerialMap()) == null,
                "Du Serial de chuyen buoc thanh toan nhu cu");
        System.out.println("PASS " + n + " checks");
    }
}
