package test;

import bus.BanHangBUS;
import dto.GioHangDTO;
import entity.SanPham;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.LoaiMaQuet;
import enums.TinhTrangSP;
import java.util.List;

/** Kiểm thử nghiệp vụ quét một lần, không cần SQL Server. */
public class QuetMotLanTest {
    private static int n;
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        System.out.println("PASS " + (++n) + ": " + msg);
    }
    private static boolean reject(Runnable r) {
        try { r.run(); return false; } catch (IllegalArgumentException e) { return true; }
    }
    private static SanPham sp(String code, String model, int stock) {
        return new SanPham(code, "Test " + code, DanhMucSP.LAPTOP,
                new ThuongHieu("TH001", "ASUS"), "", 15000000, model,
                "Cái", "", TinhTrangSP.DangBan, stock, 0, 1);
    }
    public static void main(String[] args) {
        SanPham a = sp("SP0018", "A1505VA", 25), b = sp("SP0019", "B1505VA", 1);
        List<SanPham> ds = List.of(a,b);
        GioHangDTO g = new GioHangDTO();
        check(BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0018352981110126013",null,null).isThanhCong(), "Quét tem nối liền thành công");
        check(g.laySoLuong("SP0018")==1 && "352981110126013".equals(g.laySerial("SP0018")), "Giữ nguyên IMEI thật trên tem");
        BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0018SN-TEST-002",null,null);
        check(g.laySoLuong("SP0018")==2 && "SN-TEST-002".equals(g.laySerialTaiViTri("SP0018",1)), "Quét thêm máy cùng loại với Serial chữ số");
        BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0018|SN-TEST-003",null,null);
        check(g.laySoLuong("SP0018")==3 && "SN-TEST-003".equals(g.laySerialTaiViTri("SP0018",2)), "Tem có dấu phân cách giữ nguyên Serial");
        String old=g.laySerial("SP0018");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0018SN-test-002",null,null)) && g.laySoLuong("SP0018")==3 && old.equals(g.laySerial("SP0018")), "Chặn quét trùng trong giỏ");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0019|SN-TEST-002",null,null)) && g.laySoLuong("SP0019")==0, "Chặn Serial trùng khác SP");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0018",null,null)) && old.equals(g.laySerial("SP0018")), "Không tự sinh Serial nếu chỉ có mã SP");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0018|",null,null)), "Chặn tem thiếu Serial");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP9999SN-1",null,null)), "Chặn mã SP không tồn tại");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0018|SN;ABC",null,null)) && old.equals(g.laySerial("SP0018")), "Chặn ký tự phân cách Serial sai");
        BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0019|SN-TEST-004",null,null);
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0019|SN-TEST-005",null,null)) && g.laySoLuong("SP0019")==1, "Chặn vượt tồn kho");
        check(BanHangBUS.taoThongBaoSerialConThieu(g.getSoLuongMap(),g.getSerialMap())==null, "Đủ Serial để chuyển bước thanh toán cũ");
        GioHangDTO large = new GioHangDTO();
        for(int i=0;i<4;i++) BanHangBUS.xuLyMaQuetMotLan(ds,large,"SP0018|"+i+"A".repeat(99),null,null);
        String before=large.laySerial("SP0018");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,large,"SP0018|4"+"A".repeat(99),null,null)) && large.laySoLuong("SP0018")==4 && before.equals(large.laySerial("SP0018")), "Chặn quá 500 ký tự trước khi cập nhật giỏ");
        check(BanHangBUS.phanLoaiMaQuetMotLan(ds,"SP0018SN-TEST-2")==LoaiMaQuet.MA_SAN_PHAM, "Nhận diện tem nối liền khi quét tự động");
        GioHangDTO manual=new GioHangDTO();
        BanHangBUS.xuLyMaQuetHaiBuoc(ds,manual,"SP0018",null,null);
        check(BanHangBUS.xuLyMaQuetMotLan(ds,manual,"SN-TEST-006","SP0018",0).isThanhCong() && "SN-TEST-006".equals(manual.laySerial("SP0018")), "Giữ sửa Serial thủ công cho dòng đã chọn");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"???",null,null)), "Từ chối mã không hợp lệ");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"A1505VA",null,null)), "Không tạo Serial cho mã Model đơn lẻ");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0018|A|B",null,null)), "Từ chối tem nhiều dấu phân cách");
        check(reject(()->BanHangBUS.xuLyMaQuetMotLan(ds,g,"SP0018|"+"B".repeat(101),null,null)), "Chặn Serial dài hơn 100 ký tự");
        System.out.println("PASS " + n + " checks");
    }
}
