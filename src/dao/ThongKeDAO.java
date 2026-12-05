package dao;

import connectDB.ConnectDB;
import dto.ThongKeDTO;
import enums.HinhThucXuLy;
import enums.TinhTrangSP;
import enums.TrangThaiDuyet;
import enums.TrangThaiPhanCong;
import exception.LoiDuLieu;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lớp truy vấn dữ liệu thống kê doanh thu, sản phẩm, khách hàng và màn hình Tổng quan.
 */
public class ThongKeDAO {

    private static final DateTimeFormatter NGAY_NGAN = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_DAY_DU = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Tải dữ liệu bán hàng và đổi/trả trong khoảng [tuNgay, denNgay]. */
    public ThongKeDTO.DuLieu tai(LocalDate tuNgay, LocalDate denNgay) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            List<ThongKeDTO.DongBan> dsBan = new ArrayList<>();
            String sqlBan = "SELECT h.maHD, h.ngayLap, h.maKH, k.tenKH, ct.maSP, s.tenSP, "
                    + "ct.soLuong, (ct.soLuong * ct.donGia - ct.soTienGiam) AS tien "
                    + "FROM dbo.HoaDon h "
                    + "JOIN dbo.ChiTietHoaDon ct ON ct.maHD = h.maHD "
                    + "JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                    + "JOIN dbo.SanPham s ON s.maSP = ct.maSP "
                    + "WHERE h.ngayLap >= ? AND h.ngayLap < ? "
                    + "ORDER BY h.ngayLap, h.maHD, ct.maSP";
            try (PreparedStatement ps = conn.prepareStatement(sqlBan)) {
                ganKhoangNgay(ps, tuNgay, denNgay);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        dsBan.add(new ThongKeDTO.DongBan(
                                rs.getString("maHD"),
                                rs.getTimestamp("ngayLap").toLocalDateTime().toLocalDate(),
                                rs.getString("maKH"),
                                rs.getString("tenKH"),
                                rs.getString("maSP"),
                                rs.getString("tenSP"),
                                rs.getInt("soLuong"),
                                rs.getBigDecimal("tien")));
                    }
                }
            }

            List<ThongKeDTO.PhieuTra> dsTra = new ArrayList<>();
            String sqlTra = "SELECT p.maPhieuDoiTra, p.ngayLap, p.trangThaiDuyet, "
                    + "COALESCE(SUM(CASE WHEN dt.hinhThucXuLy = ? "
                    + "THEN dt.soLuong * dt.donGia ELSE 0 END), 0) AS tienHoan "
                    + "FROM dbo.PhieuDoiTra p "
                    + "LEFT JOIN dbo.ChiTietPhieuDoiTra dt ON dt.maPhieuDoiTra = p.maPhieuDoiTra "
                    + "WHERE p.ngayLap >= ? AND p.ngayLap < ? "
                    + "GROUP BY p.maPhieuDoiTra, p.ngayLap, p.trangThaiDuyet "
                    + "ORDER BY p.ngayLap, p.maPhieuDoiTra";
            try (PreparedStatement ps = conn.prepareStatement(sqlTra)) {
                ps.setString(1, HinhThucXuLy.HOAN_TIEN.name());
                ps.setTimestamp(2, Timestamp.valueOf(tuNgay.atStartOfDay()));
                ps.setTimestamp(3, Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        dsTra.add(new ThongKeDTO.PhieuTra(
                                rs.getString("maPhieuDoiTra"),
                                rs.getTimestamp("ngayLap").toLocalDateTime().toLocalDate(),
                                TrangThaiDuyet.tuCSDL(rs.getString("trangThaiDuyet")),
                                rs.getBigDecimal("tienHoan")));
                    }
                }
            }
            return new ThongKeDTO.DuLieu(dsBan, dsTra);
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Tải dữ liệu thực cho màn hình Tổng quan (Dashboard) trong 7 ngày gần nhất. */
    public ThongKeDTO.TongQuan taiTongQuan(String maNV, boolean laQuanLy) {
        LocalDate homNay = LocalDate.now();
        LocalDate tuNgay = homNay.minusDays(6);
        Map<String, Long> bieuDo = khoiTaoBieuDo7Ngay(tuNgay);

        try (Connection conn = ConnectDB.getInstance().moKetNoiRieng()) {
            KetQuaDoanhThu doanhThu = docDoanhThu7Ngay(conn, tuNgay, homNay, maNV, laQuanLy, bieuDo);
            BigDecimal tienHoan = docTienHoan7Ngay(conn, tuNgay, homNay, maNV, laQuanLy);
            int soPhieuChoDuyet = demPhieuChoDuyet(conn, maNV, laQuanLy);
            int soSapHet = demSanPhamSapHet(conn);
            int soHetHang = demSanPhamHetHang(conn);
            List<String[]> giaoDichGanDay = docGiaoDichGanDay(conn, maNV, laQuanLy);
            List<String[]> lichSapToi = docLichSapToi(conn, homNay, maNV, laQuanLy);

            return new ThongKeDTO.TongQuan(doanhThu.tienBan, tienHoan, doanhThu.soGiaoDich,
                    soPhieuChoDuyet, soSapHet, soHetHang, bieuDo, giaoDichGanDay, lichSapToi);
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private Map<String, Long> khoiTaoBieuDo7Ngay(LocalDate tuNgay) {
        Map<String, Long> bieuDo = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            bieuDo.put(tuNgay.plusDays(i).format(NGAY_NGAN), 0L);
        }
        return bieuDo;
    }

    private KetQuaDoanhThu docDoanhThu7Ngay(Connection conn, LocalDate tuNgay, LocalDate homNay,
                                            String maNV, boolean laQuanLy,
                                            Map<String, Long> bieuDo) throws SQLException {
        String sql = "SELECT CAST(h.ngayLap AS DATE) AS ngay, COUNT(DISTINCT h.maHD) AS soHD, "
                + "COALESCE(SUM(ct.soLuong * ct.donGia - ct.soTienGiam), 0) AS tong "
                + "FROM dbo.HoaDon h "
                + "JOIN dbo.ChiTietHoaDon ct ON ct.maHD = h.maHD "
                + "WHERE h.ngayLap >= ? AND h.ngayLap < ? "
                + (laQuanLy ? "" : "AND h.maNV = ? ")
                + "GROUP BY CAST(h.ngayLap AS DATE) ORDER BY ngay";
        BigDecimal tienBan = BigDecimal.ZERO;
        int soGiaoDich = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ganKhoangNgay(ps, tuNgay, homNay);
            if (!laQuanLy) {
                ps.setString(3, maNV);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate ngay = rs.getDate("ngay").toLocalDate();
                    BigDecimal tong = rs.getBigDecimal("tong");
                    soGiaoDich += rs.getInt("soHD");
                    tienBan = tienBan.add(tong);
                    bieuDo.put(ngay.format(NGAY_NGAN), tong.longValue());
                }
            }
        }
        return new KetQuaDoanhThu(tienBan, soGiaoDich);
    }

    private BigDecimal docTienHoan7Ngay(Connection conn, LocalDate tuNgay, LocalDate homNay,
                                        String maNV, boolean laQuanLy) throws SQLException {
        String sql = "SELECT COALESCE(SUM(dt.soLuong * dt.donGia), 0) AS tongHoan "
                + "FROM dbo.PhieuDoiTra p "
                + "JOIN dbo.ChiTietPhieuDoiTra dt ON dt.maPhieuDoiTra = p.maPhieuDoiTra "
                + "WHERE p.trangThaiDuyet = ? AND dt.hinhThucXuLy = ? "
                + "AND p.ngayLap >= ? AND p.ngayLap < ?"
                + (laQuanLy ? "" : " AND p.maNV = ?");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TrangThaiDuyet.DA_DUYET.name());
            ps.setString(2, HinhThucXuLy.HOAN_TIEN.name());
            ps.setTimestamp(3, Timestamp.valueOf(tuNgay.atStartOfDay()));
            ps.setTimestamp(4, Timestamp.valueOf(homNay.plusDays(1).atStartOfDay()));
            if (!laQuanLy) {
                ps.setString(5, maNV);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("tongHoan") : BigDecimal.ZERO;
            }
        }
    }

    private int demPhieuChoDuyet(Connection conn, String maNV, boolean laQuanLy) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.PhieuDoiTra WHERE trangThaiDuyet = ?"
                + (laQuanLy ? "" : " AND maNV = ?");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TrangThaiDuyet.CHO_DUYET.name());
            if (!laQuanLy) {
                ps.setString(2, maNV);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int demSanPhamSapHet(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.SanPham "
                + "WHERE tinhTrang = ? AND (soLuongTon - soLuongLoi) > 0 "
                + "AND (soLuongTon - soLuongLoi) <= CASE WHEN soLuongTonToiThieu > 0 THEN soLuongTonToiThieu ELSE 5 END";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TinhTrangSP.DangBan.getGiaTriCSDL());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int demSanPhamHetHang(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.SanPham "
                + "WHERE tinhTrang <> ? AND (soLuongTon - soLuongLoi) = 0";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TinhTrangSP.NgungBan.getGiaTriCSDL());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private List<String[]> docGiaoDichGanDay(Connection conn, String maNV, boolean laQuanLy) throws SQLException {
        List<String[]> ketQua = new ArrayList<>();
        String sql = "SELECT TOP 5 h.maHD, k.tenKH, h.ngayLap, "
                + "COALESCE(SUM(ct.soLuong * ct.donGia - ct.soTienGiam), 0) AS tong "
                + "FROM dbo.HoaDon h "
                + "JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                + "JOIN dbo.ChiTietHoaDon ct ON ct.maHD = h.maHD "
                + (laQuanLy ? "" : "WHERE h.maNV = ? ")
                + "GROUP BY h.maHD, k.tenKH, h.ngayLap "
                + "ORDER BY h.ngayLap DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!laQuanLy) {
                ps.setString(1, maNV);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ketQua.add(new String[]{
                        rs.getString("maHD"),
                        rs.getString("tenKH"),
                        rs.getBigDecimal("tong").toPlainString(),
                        rs.getTimestamp("ngayLap").toLocalDateTime().format(NGAY_GIO)
                    });
                }
            }
        }
        return ketQua;
    }

    private List<String[]> docLichSapToi(Connection conn, LocalDate homNay,
                                         String maNV, boolean laQuanLy) throws SQLException {
        List<String[]> ketQua = new ArrayList<>();
        String sql = "SELECT TOP 5 pc.ngayLam, nv.hoTen, ca.tenCa, ca.gioBatDau, ca.gioKetThuc "
                + "FROM dbo.PhanCongCa pc "
                + "JOIN dbo.NhanVien nv ON nv.maNV = pc.maNV "
                + "JOIN dbo.CaLamViec ca ON ca.maCa = pc.maCa "
                + "WHERE pc.trangThai = ? AND pc.ngayLam >= ? "
                + (laQuanLy ? "" : "AND pc.maNV = ? ")
                + "ORDER BY pc.ngayLam ASC, ca.gioBatDau ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TrangThaiPhanCong.DA_PHAN_CONG.name());
            ps.setDate(2, Date.valueOf(homNay));
            if (!laQuanLy) {
                ps.setString(3, maNV);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String gio = rs.getTime("gioBatDau").toLocalTime() + " - "
                            + rs.getTime("gioKetThuc").toLocalTime();
                    ketQua.add(new String[]{
                        rs.getDate("ngayLam").toLocalDate().format(NGAY_DAY_DU),
                        rs.getString("hoTen"),
                        rs.getString("tenCa"),
                        gio
                    });
                }
            }
        }
        return ketQua;
    }

    private static final class KetQuaDoanhThu {
        final BigDecimal tienBan;
        final int soGiaoDich;

        KetQuaDoanhThu(BigDecimal tienBan, int soGiaoDich) {
            this.tienBan = tienBan;
            this.soGiaoDich = soGiaoDich;
        }
    }

    private void ganKhoangNgay(PreparedStatement ps, LocalDate tuNgay, LocalDate denNgay) throws SQLException {
        ps.setTimestamp(1, Timestamp.valueOf(tuNgay.atStartOfDay()));
        ps.setTimestamp(2, Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
    }
}
