package dao;

import connectDB.ConnectDB;
import entity.ChiTietHoaDon;
import entity.HoaDon;
import entity.KhachHang;
import entity.KhuyenMai;
import entity.NhanVien;
import entity.SanPham;
import enums.LoaiGiam;
import enums.PhuongThucThanhToan;
import enums.TrangThaiDuyet;
import exception.LoiDuLieu;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lớp truy cập dữ liệu cho bảng dbo.HoaDon và dbo.ChiTietHoaDon.
 */
public class HoaDonDAO {

    /** Lấy danh sách hóa đơn (hoặc 1 hóa đơn theo mã) kèm chi tiết sản phẩm trong 2 câu SQL (không N+1). */
    public List<HoaDon> layDanhSach(String maHD) {
        List<HoaDon> danhSach = new ArrayList<>();
        Map<String, HoaDon> hdMap = new HashMap<>();
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            docThongTinHoaDon(conn, maHD, danhSach, hdMap);
            if (!danhSach.isEmpty()) {
                napChiTietHoaDon(conn, maHD, hdMap);
            }
            return danhSach;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private void docThongTinHoaDon(Connection conn, String maHD,
                                   List<HoaDon> danhSach, Map<String, HoaDon> hdMap) throws SQLException {
        String sqlHD = "SELECT h.maHD, h.ngayLap, h.phuongThucThanhToan, h.maKH, h.maNV, "
                + "h.tienKhachDua, h.tienThoi, h.soTienChuyenKhoan, h.diemSuDung, "
                + "k.tenKH, k.sdtKH, k.diaChi, k.diemTichLuy, n.hoTen "
                + "FROM dbo.HoaDon h "
                + "JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                + "JOIN dbo.NhanVien n ON n.maNV = h.maNV "
                + (maHD == null ? "" : "WHERE h.maHD = ? ")
                + "ORDER BY h.ngayLap DESC, h.maHD";
        try (PreparedStatement ps = conn.prepareStatement(sqlHD)) {
            if (maHD != null) {
                ps.setString(1, maHD);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NhanVien nv = new NhanVien();
                    nv.setMaNV(rs.getString("maNV"));
                    nv.setHoTen(rs.getString("hoTen"));
                    KhachHang kh = new KhachHang(rs.getString("maKH"), rs.getString("tenKH"),
                            rs.getString("sdtKH"), rs.getString("diaChi"), rs.getInt("diemTichLuy"));
                    HoaDon hd = new HoaDon(rs.getString("maHD"), rs.getTimestamp("ngayLap").toLocalDateTime(),
                            PhuongThucThanhToan.tuCSDL(rs.getString("phuongThucThanhToan")), kh, nv, null);
                    hd.setTienKhachDua(rs.getBigDecimal("tienKhachDua"));
                    hd.setTienThoi(rs.getBigDecimal("tienThoi"));
                    hd.setSoTienChuyenKhoan(rs.getBigDecimal("soTienChuyenKhoan"));
                    hd.setDiemSuDung((Integer) rs.getObject("diemSuDung"));
                    danhSach.add(hd);
                    hdMap.put(hd.getMaHD(), hd);
                }
            }
        }
    }

    private void napChiTietHoaDon(Connection conn, String maHD, Map<String, HoaDon> hdMap) throws SQLException {
        String sqlCT = "SELECT ct.maHD, ct.idChiTietHD, ct.maSP, ct.maKM, ct.soLuong, ct.donGia, "
                + "ct.serialIMEI, ct.soTienGiam, s.tenSP, "
                + "k.tenKM, k.moTaKM, k.loaiGiam, k.phanTramGiam, k.soTienGiam AS kmSoTienGiam, "
                + "k.ngayBatDau, k.ngayKetThuc, k.canNhapMa, k.maCode, "
                + "k.giaTriDonToiThieu, k.chiKhachThanhVien "
                + "FROM dbo.ChiTietHoaDon ct "
                + "JOIN dbo.SanPham s ON s.maSP = ct.maSP "
                + "LEFT JOIN dbo.KhuyenMai k ON k.maKM = ct.maKM "
                + (maHD == null ? "" : "WHERE ct.maHD = ? ")
                + "ORDER BY ct.maHD, ct.idChiTietHD";
        try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
            if (maHD != null) {
                ps.setString(1, maHD);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HoaDon hd = hdMap.get(rs.getString("maHD"));
                    if (hd == null) {
                        continue;
                    }
                    SanPham sp = new SanPham();
                    sp.setMaSP(rs.getString("maSP"));
                    sp.setTenSP(rs.getString("tenSP"));
                    KhuyenMai km = docKhuyenMaiDong(rs);
                    ChiTietHoaDon ct = new ChiTietHoaDon(rs.getInt("soLuong"), rs.getDouble("donGia"),
                            rs.getString("serialIMEI"), rs.getDouble("soTienGiam"), sp, hd, km);
                    ct.setIdChiTietHD(rs.getInt("idChiTietHD"));
                }
            }
        }
    }

    private KhuyenMai docKhuyenMaiDong(ResultSet rs) throws SQLException {
        String maKM = rs.getString("maKM");
        if (maKM == null || maKM.isBlank() || rs.getString("tenKM") == null) {
            return null;
        }
        KhuyenMai km = new KhuyenMai(
                maKM,
                rs.getString("tenKM"),
                rs.getDouble("phanTramGiam"),
                rs.getTimestamp("ngayBatDau").toLocalDateTime(),
                rs.getTimestamp("ngayKetThuc").toLocalDateTime(),
                rs.getString("moTaKM"),
                LoaiGiam.tuCSDL(rs.getString("loaiGiam")),
                rs.getDouble("kmSoTienGiam"));
        km.setDieuKienApDung(
                rs.getBoolean("canNhapMa"),
                rs.getString("maCode"),
                rs.getDouble("giaTriDonToiThieu"),
                rs.getBoolean("chiKhachThanhVien"));
        return km;
    }

    /** Lấy danh sách mã phiếu đổi/trả và trạng thái liên quan đến một hóa đơn. */
    public List<String> layPhieuLienQuan(String maHD) {
        List<String> ketQua = new ArrayList<>();
        String sql = "SELECT maPhieuDoiTra, trangThaiDuyet FROM dbo.PhieuDoiTra "
                + "WHERE maHD = ? ORDER BY ngayLap DESC";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maHD);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        TrangThaiDuyet trangThai = TrangThaiDuyet.tuCSDL(rs.getString("trangThaiDuyet"));
                        ketQua.add(rs.getString("maPhieuDoiTra") + " - " + trangThai.getTenHienThi());
                    }
                }
            }
            return ketQua;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }
}
