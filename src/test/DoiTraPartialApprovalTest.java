package test;

import dao.DoiTraDAO;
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
        var k = DoiTraDAO.phanNhomSerial(goc, Map.of("SN-A", d, "SN-B", t, "SN-C", c), null);
        check(k.size() == 3, "three status groups");
        check(k.get(d).getDanhSachChiTiet().get(0).getSerialIMEI().equals("SN-A"), "only SN-A approved");
        check(k.get(t).getDanhSachChiTiet().get(0).getSerialIMEI().equals("SN-B"), "same SKU rejected serial separated");
        check(k.get(c).getDanhSachChiTiet().get(0).getSerialIMEI().equals("SN-C"), "pending serial retained");
        check(k.get(d).getDanhSachChiTiet().get(0).getSoLuong() == 1 && k.get(t).getDanhSachChiTiet().get(0).getSoLuong() == 1, "split quantities");
        check(k.get(d).getDanhSachChiTiet().get(0).getThanhTienHoan() == 900000, "approved refund only");
        check(k.get(c).getDanhSachChiTiet().get(0).getThanhTienHoan() == 0, "exchange has no refund");
        check(goc.getDanhSachChiTiet().get(0).getSoLuong() == 2, "original data unchanged by grouping");
        var all = DoiTraDAO.phanNhomSerial(goc, Map.of(), d);
        check(all.size() == 1 && all.get(d).getDanhSachChiTiet().size() == 2, "approve all without split");
        var p = DoiTraDAO.phanNhomSerial(goc, Map.of("SN-A", c, "SN-B", c, "SN-C", t), null);
        check(p.size() == 2 && p.get(c).getDanhSachChiTiet().get(0).getSoLuong() == 2, "reject one, keep remaining pending");
        rejects(() -> DoiTraDAO.phanNhomSerial(goc, Map.of("SN-A", c, "SN-B", c, "SN-C", c), null), "no decision blocked");
        rejects(() -> DoiTraDAO.phanNhomSerial(goc, Map.of("SN-A", d, "SN-C", c), null), "missing serial blocked");
        rejects(() -> DoiTraDAO.phanNhomSerial(goc, Map.of("SN-A", d, "SN-B", t, "SN-C", c, "SN-X", d), null), "foreign serial blocked");
        var bad = fixture(); bad.getDanhSachChiTiet().get(0).setSerialIMEI("SN-A, SN-X");
        rejects(() -> DoiTraDAO.phanNhomSerial(bad, Map.of(), d), "serial not in original invoice blocked");
        System.out.println("PASS " + passed + " checks");
    }
}
