package test;

import bus.DoiTraBUS;
import entity.*;
import enums.*;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

/** Kiểm thử phân nhóm theo Serial, không cần SQL Server. */
public class DoiTraPartialApprovalTest {
    private static int passed;
    private static void check(boolean b, String msg) {
        if (!b) throw new AssertionError(msg);
        System.out.println("PASS " + (++passed) + ": " + msg);
    }
    private static void rejects(Runnable r, String msg) {
        try { r.run(); } catch (IllegalArgumentException e) { check(true, msg); return; }
        throw new AssertionError(msg);
    }
    private static PhieuDoiTra fixture() {
        HoaDon hd = new HoaDon(); hd.setMaHD("HD00000001");
        NhanVien nv = new NhanVien(); nv.setMaNV("NV0001");
        SanPham sp = new SanPham(); sp.setMaSP("SP0001"); sp.setTenSP("Tivi");
        SanPham sp2 = new SanPham(); sp2.setMaSP("SP0002"); sp2.setTenSP("Tu lanh");
        ChiTietHoaDon ct = new ChiTietHoaDon(2, 1000000, "SN-A, SN-B", 200000, sp, hd, null); ct.setIdChiTietHD(1);
        ChiTietHoaDon ct2 = new ChiTietHoaDon(1, 2000000, "SN-C", 0, sp2, hd, null); ct2.setIdChiTietHD(2);
        PhieuDoiTra phieu = new PhieuDoiTra("DT00000001", LocalDateTime.now().minusMinutes(1), TrangThaiDuyet.CHO_DUYET, hd, nv);
        phieu.themChiTiet(new ChiTietPhieuDoiTra(2, 900000, "SN-A, SN-B", "Khach can hoan tien", TinhTrangKhiDoiTra.CON_NGUYEN_VEN, HinhThucXuLy.HOAN_TIEN, sp, phieu, ct));
        phieu.themChiTiet(new ChiTietPhieuDoiTra(1, 2000000, "SN-C", "May loi ky thuat", TinhTrangKhiDoiTra.LOI_KY_THUAT, HinhThucXuLy.DOI_SAN_PHAM, sp2, phieu, ct2));
        return phieu;
    }
    public static void main(String[] args) {
        var goc = fixture(); var d = TrangThaiDuyet.DA_DUYET; var t = TrangThaiDuyet.TU_CHOI; var c = TrangThaiDuyet.CHO_DUYET;
        var k = DoiTraBUS.phanNhomSerial(goc, Map.of("SN-A", d, "SN-B", t, "SN-C", c), null);
        check(k.size() == 3, "three status groups");
        check(k.get(d).getDanhSachChiTiet().get(0).getSerialIMEI().equals("SN-A"), "only SN-A approved");
        check(k.get(t).getDanhSachChiTiet().get(0).getSerialIMEI().equals("SN-B"), "same SKU rejected serial separated");
        check(k.get(c).getDanhSachChiTiet().get(0).getSerialIMEI().equals("SN-C"), "pending serial retained");
        check(k.get(d).getDanhSachChiTiet().get(0).getSoLuong() == 1 && k.get(t).getDanhSachChiTiet().get(0).getSoLuong() == 1, "split quantities");
        check(k.get(d).getDanhSachChiTiet().get(0).getThanhTienHoan() == 900000, "approved refund only");
        check(k.get(c).getDanhSachChiTiet().get(0).getThanhTienHoan() == 0, "exchange has no refund");
        check(goc.getDanhSachChiTiet().get(0).getSoLuong() == 2, "original data unchanged by grouping");
        var all = DoiTraBUS.phanNhomSerial(goc, Map.of(), d);
        check(all.size() == 1 && all.get(d).getDanhSachChiTiet().size() == 2, "approve all without split");
        var p = DoiTraBUS.phanNhomSerial(goc, Map.of("SN-A", c, "SN-B", c, "SN-C", t), null);
        check(p.size() == 2 && p.get(c).getDanhSachChiTiet().get(0).getSoLuong() == 2, "reject one, keep remaining pending");
        rejects(() -> DoiTraBUS.phanNhomSerial(goc, Map.of("SN-A", c, "SN-B", c, "SN-C", c), null), "no decision blocked");
        rejects(() -> DoiTraBUS.phanNhomSerial(goc, Map.of("SN-A", d, "SN-C", c), null), "missing serial blocked");
        rejects(() -> DoiTraBUS.phanNhomSerial(goc, Map.of("SN-A", d, "SN-B", t, "SN-C", c, "SN-X", d), null), "foreign serial blocked");
        var bad = fixture(); bad.getDanhSachChiTiet().get(0).setSerialIMEI("SN-A, SN-X");
        rejects(() -> DoiTraBUS.phanNhomSerial(bad, Map.of(), d), "serial not in original invoice blocked");
        rejects(() -> DoiTraBUS.phanNhomSerial(null, Map.of(), d), "missing ticket blocked");
        rejects(() -> DoiTraBUS.phanNhomSerial(goc, null, null), "missing choices blocked");
        check(DoiTraBUS.phanNhomSerial(bad, Map.of(), t).get(t) == bad, "legacy ticket can be rejected entirely");
        check(DoiTraBUS.tinhDiemHoanConLai(11, 100.0, 100.0, List.of()) == 11, "full refund returns all used points");
        check(DoiTraBUS.tinhDiemHoanConLai(11, 100.000000001, 100.0, List.of()) == 11, "value above total capped at used points");
        check(DoiTraBUS.tinhDiemHoanConLai(11, 50, 100, List.of()) == 6, "half refund rounds half up");
        check(DoiTraBUS.tinhDiemHoanConLai(11, 50, 100, List.of(50.0)) == 5, "split refund capped by remaining points");
        check(DoiTraBUS.tinhDiemHoanConLai(11, 100, 100, List.of(50.0)) == 5, "full ratio still honors previous refunds");
        check(DoiTraBUS.tinhDiemHoanConLai(11, 50, 100, List.of(100.0)) == 0, "no points left");
        check(DoiTraBUS.tinhDiemHoanConLai(0, 50, 100, List.of()) == 0, "no points used");
        check(DoiTraBUS.tinhDiemHoanConLai(11, 0, 100, List.of()) == 0, "no refund value");
        check(DoiTraBUS.tinhDiemHoanConLai(11, 50, 0, List.of()) == 0, "zero invoice total");
        check(DoiTraBUS.tinhDiemHoanConLai(11, Double.NaN, 100, List.of()) == 0, "invalid numeric value");
        check(DoiTraBUS.tinhDiemHoanConLai(goc, List.of()) == 0, "missing customer safe");
        check(DoiTraBUS.tinhDiemHoanConLai((PhieuDoiTra) null, List.of()) == 0, "missing ticket safe");
        check(DoiTraBUS.tinhDiemHoanConLai(new PhieuDoiTra(), List.of()) == 0, "missing invoice safe");
        var member = fixture();
        var hd = member.getHoaDon();
        hd.setKhachHang(new KhachHang("KH00000001", "Khach hang", "0912345678", "", 0));
        hd.setDiemSuDung(11);
        for (var ct : member.getDanhSachChiTiet()) hd.themChiTietHoaDon(ct.getChiTietHoaDon());
        check(DoiTraBUS.tinhDiemHoanConLai(member, List.of()) == 6, "member: exchange excluded from refund points");
        check(DoiTraBUS.tinhDiemHoanConLai(member, List.of(2000000.0)) == 5, "member: previous approved refunds cap remaining points");
        var incomplete = new ChiTietPhieuDoiTra();
        incomplete.setPhieuDoiTra(member);
        member.themChiTiet(incomplete);
        rejects(() -> DoiTraBUS.phanNhomSerial(member, Map.of(), d), "missing original invoice detail blocked");
        rejects(() -> DoiTraBUS.tinhDiemHoanConLai(member, List.of()), "missing original invoice detail cannot calculate points");
        hd.setKhachHang(KhachHang.taoKhachVangLai());
        check(DoiTraBUS.tinhDiemHoanConLai(member, List.of()) == 0, "walk-in customer never receives refund points");
        rejects(() -> new DoiTraBUS().layPhieuXetDuyet("DT123", "NV0001"), "invalid ticket ID blocked before DAO call");
        rejects(() -> new DoiTraBUS().layPhieuXetDuyet(null, "NV0001"), "null ticket ID blocked before DAO call");
        System.out.println("PASS " + passed + " checks");
    }
}
