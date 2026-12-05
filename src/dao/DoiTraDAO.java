package dao;

import connectDB.ConnectDB;
import dto.DoiTraDTO;
import entity.ChiTietHoaDon;
import entity.ChiTietPhieuDoiTra;
import entity.HoaDon;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuDoiTra;
import entity.SanPham;
import enums.HinhThucXuLy;
import enums.PhuongThucThanhToan;
import enums.TinhTrangKhiDoiTra;
import enums.TrangThaiDuyet;
import enums.VaiTro;
import exception.LoiDuLieu;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Lớp truy cập dữ liệu cho quy trình Đổi/Trả sản phẩm (chỉ đọc/ghi SQL và thực thi Transaction).
 */
public class DoiTraDAO {

    /** Lấy danh sách hóa đơn gốc phục vụ tra cứu khi tiếp nhận đổi/trả. */
    public List<DoiTraDTO.HoaDonGoc> layDanhSachHoaDon() {
        Map<String, DoiTraDTO.HoaDonGoc> mapHD = new LinkedHashMap<>();
        String sql = "SELECT h.maHD, h.ngayLap, COALESCE(h.diemSuDung, 0) AS diemSuDung, k.tenKH, k.sdtKH, "
                + "ct.idChiTietHD, ct.maSP, s.tenSP, ct.soLuong, ct.donGia, ct.soTienGiam, ct.serialIMEI, "
                + "SUM((ct.soLuong * ct.donGia) - ct.soTienGiam) OVER (PARTITION BY h.maHD) AS tongSauKM, "
                + "COALESCE((SELECT SUM(dt.soLuong) FROM dbo.ChiTietPhieuDoiTra dt "
                + "          JOIN dbo.PhieuDoiTra ph ON ph.maPhieuDoiTra = dt.maPhieuDoiTra "
                + "          WHERE dt.idChiTietHD = ct.idChiTietHD "
                + "          AND ph.trangThaiDuyet IN ('CHO_DUYET', 'DA_DUYET')), 0) AS daYeuCau "
                + "FROM dbo.HoaDon h "
                + "JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                + "JOIN dbo.ChiTietHoaDon ct ON ct.maHD = h.maHD "
                + "JOIN dbo.SanPham s ON s.maSP = ct.maSP "
                + "ORDER BY h.ngayLap DESC, h.maHD, ct.idChiTietHD";

        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maHD = rs.getString("maHD");
                    DoiTraDTO.HoaDonGoc hd = mapHD.get(maHD);
                    if (hd == null) {
                        hd = new DoiTraDTO.HoaDonGoc(
                                maHD,
                                rs.getString("tenKH"),
                                rs.getString("sdtKH"),
                                rs.getTimestamp("ngayLap").toLocalDateTime().toLocalDate(),
                                rs.getInt("diemSuDung"),
                                new ArrayList<>());
                        mapHD.put(maHD, hd);
                    }

                    BigDecimal donGiaGoc = rs.getBigDecimal("donGia");
                    BigDecimal giam = rs.getBigDecimal("soTienGiam");
                    int soLuong = rs.getInt("soLuong");
                    BigDecimal giaSauKM = donGiaGoc.subtract(
                            giam.divide(BigDecimal.valueOf(soLuong), 2, RoundingMode.HALF_UP));
                    int diemSuDung = rs.getInt("diemSuDung");
                    BigDecimal tongSauKM = rs.getBigDecimal("tongSauKM");
                    BigDecimal giaThucTra = giaSauKM;
                    if (diemSuDung > 0 && tongSauKM != null && tongSauKM.signum() > 0) {
                        BigDecimal thucThuHD = tongSauKM.subtract(
                                BigDecimal.valueOf(diemSuDung).multiply(BigDecimal.valueOf(1_000))).max(BigDecimal.ZERO);
                        giaThucTra = giaSauKM.multiply(thucThuHD)
                                .divide(tongSauKM, 2, RoundingMode.HALF_UP).max(BigDecimal.ZERO);
                    }

                    hd.getDanhSachDong().add(new DoiTraDTO.DongHoaDon(
                            rs.getInt("idChiTietHD"),
                            rs.getString("maSP"),
                            rs.getString("tenSP"),
                            soLuong,
                            donGiaGoc,
                            giaThucTra,
                            rs.getString("serialIMEI"),
                            rs.getInt("daYeuCau")));
                }
            }
            return new ArrayList<>(mapHD.values());
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Lấy danh sách toàn bộ phiếu đổi/trả. */
    public List<DoiTraDTO.Phieu> layDanhSachPhieu() {
        Map<String, PhieuTam> mapPhieu = new LinkedHashMap<>();
        String sql = "SELECT p.maPhieuDoiTra, p.maHD, p.maNV, p.ngayLap, p.trangThaiDuyet, "
                + "p.tenLienHe, p.sdtLienHe, p.hienTrang, p.phuKien, p.maNVDuyet, "
                + "COALESCE(h.diemSuDung, 0) AS diemSuDungHD, "
                + "(SELECT COALESCE(SUM(c2.soLuong * c2.donGia), 0) FROM dbo.ChiTietHoaDon c2 WHERE c2.maHD = h.maHD) AS tongHangHD, "
                + "n.hoTen AS tenNguoiLap, duyet.hoTen AS tenNguoiDuyet, "
                + "ct.idChiTietHD, ct.maSP, s.tenSP, ct.soLuong, ct.donGia, cthd.donGia AS donGiaGoc, ct.serialIMEI, "
                + "ct.lyDo, ct.hinhThucXuLy, ct.tinhTrangKhiDoiTra, "
                + "k.tenKH AS tenKhachHang, k.sdtKH AS sdtKhachHang "
                + "FROM dbo.PhieuDoiTra p "
                + "JOIN dbo.HoaDon h ON h.maHD = p.maHD "
                + "JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                + "JOIN dbo.NhanVien n ON n.maNV = p.maNV "
                + "LEFT JOIN dbo.NhanVien duyet ON duyet.maNV = p.maNVDuyet "
                + "LEFT JOIN dbo.ChiTietPhieuDoiTra ct ON ct.maPhieuDoiTra = p.maPhieuDoiTra "
                + "LEFT JOIN dbo.ChiTietHoaDon cthd ON cthd.idChiTietHD = ct.idChiTietHD "
                + "LEFT JOIN dbo.SanPham s ON s.maSP = ct.maSP "
                + "ORDER BY p.ngayLap DESC, p.maPhieuDoiTra, ct.idChiTietDoiTra";

        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ma = rs.getString("maPhieuDoiTra");
                    PhieuTam tam = mapPhieu.get(ma);
                    if (tam == null) {
                        tam = docThongTinPhieuTam(rs, ma);
                        mapPhieu.put(ma, tam);
                    }
                    themChiTietVaoPhieuTam(rs, tam);
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
        return chuyenSangDanhSachDTO(mapPhieu);
    }

    private PhieuTam docThongTinPhieuTam(ResultSet rs, String maPhieu) throws SQLException {
        PhieuTam tam = new PhieuTam();
        tam.maPhieu = maPhieu;
        tam.maHD = rs.getString("maHD");
        tam.maNV = rs.getString("maNV");
        tam.tenNguoiLap = rs.getString("tenNguoiLap");
        tam.tenNguoiDuyet = Objects.toString(rs.getString("tenNguoiDuyet"), "");
        tam.tenLienHe = Objects.toString(rs.getString("tenLienHe"), rs.getString("tenKhachHang"));
        tam.sdtLienHe = Objects.toString(rs.getString("sdtLienHe"), rs.getString("sdtKhachHang"));
        tam.laVangLai = KhachHang.SDT_KHACH_VANG_LAI.equals(rs.getString("sdtKhachHang"));
        tam.diemSuDungHD = rs.getInt("diemSuDungHD");
        BigDecimal tongHang = rs.getBigDecimal("tongHangHD");
        tam.tongHangHD = tongHang == null ? BigDecimal.ZERO : tongHang;
        tam.hienTrang = Objects.toString(rs.getString("hienTrang"), "");
        tam.phuKien = Objects.toString(rs.getString("phuKien"), "");
        tam.trangThai = rs.getString("trangThaiDuyet");
        tam.ngayLap = rs.getTimestamp("ngayLap").toLocalDateTime();
        return tam;
    }

    private void themChiTietVaoPhieuTam(ResultSet rs, PhieuTam tam) throws SQLException {
        int idChiTiet = rs.getInt("idChiTietHD");
        if (rs.wasNull()) {
            return;
        }
        int sl = rs.getInt("soLuong");
        tam.chiTiet.add(new DoiTraDTO.DongYeuCau(idChiTiet, sl));
        if (tam.lyDo == null) {
            tam.lyDo = Objects.toString(rs.getString("lyDo"), "");
        }
        if (tam.huongXuLy == null) {
            tam.huongXuLy = rs.getString("hinhThucXuLy");
        }
        if (tam.tinhTrangSP == null) {
            tam.tinhTrangSP = rs.getString("tinhTrangKhiDoiTra");
        }
        BigDecimal donGiaCT = rs.getBigDecimal("donGia");
        BigDecimal donGiaGoc = rs.getBigDecimal("donGiaGoc");
        if ("HOAN_TIEN".equals(rs.getString("hinhThucXuLy")) && donGiaCT != null) {
            tam.tongTienHoan = tam.tongTienHoan.add(donGiaCT.multiply(BigDecimal.valueOf(sl)));
            BigDecimal giaGocTinh = donGiaGoc != null ? donGiaGoc : donGiaCT;
            tam.giaTriHoanGoc = tam.giaTriHoanGoc.add(giaGocTinh.multiply(BigDecimal.valueOf(sl)));
        }
        String maSP = Objects.toString(rs.getString("maSP"), "");
        String tenSP = Objects.toString(rs.getString("tenSP"), "");
        String serial = Objects.toString(rs.getString("serialIMEI"), "").trim();
        if (!tam.tomTatSanPham.isEmpty()) {
            tam.tomTatSanPham.append("; ");
        }
        tam.tomTatSanPham.append(maSP).append(" - ").append(tenSP).append(" × ").append(sl);
        if (!serial.isEmpty()) {
            tam.tomTatSanPham.append(" [Serial: ").append(serial).append("]");
        }
    }

    private List<DoiTraDTO.Phieu> chuyenSangDanhSachDTO(Map<String, PhieuTam> mapPhieu) {
        List<DoiTraDTO.Phieu> ketQua = new ArrayList<>();
        for (PhieuTam t : mapPhieu.values()) {
            BigDecimal tongHoan = t.tongTienHoan.setScale(2, RoundingMode.HALF_UP);
            int diemHoanLai = 0;
            if (!"TU_CHOI".equals(t.trangThai) && !t.laVangLai && t.diemSuDungHD > 0) {
                double tienTra = t.giaTriHoanGoc.doubleValue();
                double tongTienHang = t.tongHangHD.doubleValue();
                if (tienTra > 0 && tongTienHang > 0) {
                    if (tienTra >= tongTienHang) {
                        diemHoanLai = t.diemSuDungHD;
                    } else {
                        double tyLeTra = tienTra / tongTienHang;
                        diemHoanLai = Math.min(t.diemSuDungHD, (int) Math.round(t.diemSuDungHD * tyLeTra));
                    }
                }
            }
            ketQua.add(new DoiTraDTO.Phieu(
                    t.maPhieu, t.maHD, t.maNV, t.tenNguoiLap, t.tenNguoiDuyet,
                    t.tenLienHe, t.sdtLienHe, Objects.toString(t.lyDo, ""),
                    t.hienTrang, t.phuKien,
                    Objects.toString(t.huongXuLy, "HOAN_TIEN"),
                    Objects.toString(t.tinhTrangSP, "CON_NGUYEN_VEN"),
                    t.trangThai, t.ngayLap, t.chiTiet, tongHoan, diemHoanLai,
                    t.tomTatSanPham.toString()));
        }
        return ketQua;
    }

    /** Tìm vai trò hiện tại của nhân viên đang làm việc và tài khoản đang mở. */
    public VaiTro timVaiTroNhanVien(String maNV) {
        if (maNV == null || maNV.isBlank()) {
            return null;
        }
        String sql = "SELECT t.vaiTro FROM dbo.TaiKhoan t "
                + "JOIN dbo.NhanVien n ON n.maNV = t.maNV "
                + "WHERE t.maNV = ? AND t.dangHoatDong = 1 AND n.dangLamViec = 1";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maNV);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return VaiTro.tuCSDL(rs.getString("vaiTro"));
                    }
                    return null;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Đọc thông tin hóa đơn gốc kèm danh sách chi tiết hóa đơn. */
    public HoaDon timHoaDonGoc(String maHD) {
        String sqlHD = "SELECT h.maHD, h.ngayLap, h.phuongThucThanhToan, h.maKH, h.maNV, "
                + "COALESCE(h.diemSuDung, 0) AS diemSuDung, "
                + "k.tenKH, k.sdtKH, k.diaChi, k.diemTichLuy, n.hoTen "
                + "FROM dbo.HoaDon h "
                + "JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                + "JOIN dbo.NhanVien n ON n.maNV = h.maNV "
                + "WHERE h.maHD = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            HoaDon hd = null;
            try (PreparedStatement ps = conn.prepareStatement(sqlHD)) {
                ps.setString(1, maHD);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        NhanVien nv = new NhanVien();
                        nv.setMaNV(rs.getString("maNV"));
                        nv.setHoTen(rs.getString("hoTen"));

                        KhachHang kh = new KhachHang(
                                rs.getString("maKH"),
                                rs.getString("tenKH"),
                                rs.getString("sdtKH"),
                                rs.getString("diaChi"),
                                rs.getInt("diemTichLuy"));

                        hd = new HoaDon(
                                rs.getString("maHD"),
                                rs.getTimestamp("ngayLap").toLocalDateTime(),
                                PhuongThucThanhToan.tuCSDL(rs.getString("phuongThucThanhToan")),
                                kh, nv, null);
                        hd.setDiemSuDung(rs.getInt("diemSuDung"));
                    }
                }
            }
            if (hd == null) {
                return null;
            }

            String sqlCT = "SELECT ct.idChiTietHD, ct.maSP, ct.soLuong, ct.donGia, "
                    + "ct.serialIMEI, ct.soTienGiam, s.tenSP "
                    + "FROM dbo.ChiTietHoaDon ct "
                    + "JOIN dbo.SanPham s ON s.maSP = ct.maSP "
                    + "WHERE ct.maHD = ? ORDER BY ct.idChiTietHD";
            try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
                ps.setString(1, maHD);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        SanPham sp = new SanPham();
                        sp.setMaSP(rs.getString("maSP"));
                        sp.setTenSP(rs.getString("tenSP"));
                        ChiTietHoaDon ct = new ChiTietHoaDon(
                                rs.getInt("soLuong"),
                                rs.getDouble("donGia"),
                                rs.getString("serialIMEI"),
                                rs.getDouble("soTienGiam"),
                                sp, hd, null);
                        ct.setIdChiTietHD(rs.getInt("idChiTietHD"));
                    }
                }
            }
            return hd;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Đếm tổng số lượng đã yêu cầu đổi/trả (CHO_DUYET hoặc DA_DUYET) của 1 dòng hóa đơn. */
    public int demSoLuongDaYeuCau(int idChiTietHD) {
        String sql = "SELECT COALESCE(SUM(dt.soLuong), 0) "
                + "FROM dbo.ChiTietPhieuDoiTra dt "
                + "JOIN dbo.PhieuDoiTra ph ON ph.maPhieuDoiTra = dt.maPhieuDoiTra "
                + "WHERE dt.idChiTietHD = ? AND ph.trangThaiDuyet IN ('CHO_DUYET', 'DA_DUYET')";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idChiTietHD);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                    return 0;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Đọc thông tin phiếu đổi/trả đầy đủ kèm hóa đơn gốc và các chi tiết. */
    public PhieuDoiTra timThongTinPhieu(String maPhieu) {
        String sqlPhieu = "SELECT p.maPhieuDoiTra, p.ngayLap, p.trangThaiDuyet, p.maHD, p.maNV, n.hoTen "
                + "FROM dbo.PhieuDoiTra p "
                + "JOIN dbo.NhanVien n ON n.maNV = p.maNV "
                + "WHERE p.maPhieuDoiTra = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            String maHD = null;
            String maNVLap = null;
            String tenNVLap = null;
            LocalDateTime ngayLap = null;
            TrangThaiDuyet trangThai = null;

            try (PreparedStatement ps = conn.prepareStatement(sqlPhieu)) {
                ps.setString(1, maPhieu);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    maHD = rs.getString("maHD");
                    maNVLap = rs.getString("maNV");
                    tenNVLap = rs.getString("hoTen");
                    ngayLap = rs.getTimestamp("ngayLap").toLocalDateTime();
                    trangThai = TrangThaiDuyet.tuCSDL(rs.getString("trangThaiDuyet"));
                }
            }

            HoaDon hd = timHoaDonGoc(maHD);
            NhanVien nvLap = new NhanVien();
            nvLap.setMaNV(maNVLap);
            nvLap.setHoTen(tenNVLap);

            PhieuDoiTra phieu = new PhieuDoiTra(maPhieu, ngayLap, trangThai, hd, nvLap);
            napChiTietPhieuDoiTra(conn, phieu, hd);
            return phieu;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private void napChiTietPhieuDoiTra(Connection conn, PhieuDoiTra phieu, HoaDon hd) throws SQLException {
        Map<Integer, ChiTietHoaDon> mapCTHD = new LinkedHashMap<>();
        for (ChiTietHoaDon cthd : hd.getDanhSachChiTietHoaDon()) {
            mapCTHD.put(cthd.getIdChiTietHD(), cthd);
        }

        String sqlCT = "SELECT idChiTietHD, maSP, soLuong, donGia, serialIMEI, lyDo, "
                + "tinhTrangKhiDoiTra, hinhThucXuLy "
                + "FROM dbo.ChiTietPhieuDoiTra WHERE maPhieuDoiTra = ? ORDER BY idChiTietDoiTra";
        try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
            ps.setString(1, phieu.getMaPhieuDoiTra());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idCTHD = rs.getInt("idChiTietHD");
                    ChiTietHoaDon cthd = mapCTHD.get(idCTHD);
                    SanPham sp = (cthd != null) ? cthd.getSanPham() : new SanPham();
                    if (sp.getMaSP() == null) {
                        sp.setMaSP(rs.getString("maSP"));
                    }
                    ChiTietPhieuDoiTra ct = new ChiTietPhieuDoiTra(
                            rs.getInt("soLuong"),
                            rs.getBigDecimal("donGia").doubleValue(),
                            rs.getString("serialIMEI"),
                            rs.getString("lyDo"),
                            TinhTrangKhiDoiTra.tuCSDL(rs.getString("tinhTrangKhiDoiTra")),
                            HinhThucXuLy.tuCSDL(rs.getString("hinhThucXuLy")),
                            sp, phieu, cthd);
                    phieu.themChiTiet(ct);
                }
            }
        }
    }

    /** Lưu phiếu đổi/trả mới kèm chi tiết trong 1 transaction SERIALIZABLE. */
    public String luuPhieu(String maHD, String maNV, String tenLienHe,
                           String sdtLienHe, String hienTrang, String phuKien,
                           List<ChiTietPhieuDoiTra> danhSachChiTiet) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                String maPhieu = phatSinhMaPhieuMoi(conn);
                String sqlInsert = "INSERT INTO dbo.PhieuDoiTra "
                        + "(maPhieuDoiTra, ngayLap, trangThaiDuyet, maHD, maNV, tenLienHe, sdtLienHe, hienTrang, phuKien) "
                        + "VALUES (?, SYSDATETIME(), 'CHO_DUYET', ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                    ps.setString(1, maPhieu);
                    ps.setString(2, maHD);
                    ps.setString(3, maNV);
                    ps.setNString(4, tenLienHe);
                    ps.setString(5, sdtLienHe);
                    ps.setNString(6, hienTrang);
                    ps.setNString(7, phuKien);
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Không tạo được phiếu đổi/trả.");
                    }
                }

                String sqlCT = "INSERT INTO dbo.ChiTietPhieuDoiTra "
                        + "(maPhieuDoiTra, maHD, idChiTietHD, maSP, soLuong, donGia, serialIMEI, lyDo, tinhTrangKhiDoiTra, hinhThucXuLy) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                for (ChiTietPhieuDoiTra ct : danhSachChiTiet) {
                    try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
                        ps.setString(1, maPhieu);
                        ps.setString(2, maHD);
                        ps.setInt(3, ct.getChiTietHoaDon().getIdChiTietHD());
                        ps.setString(4, ct.getSanPham().getMaSP());
                        ps.setInt(5, ct.getSoLuong());
                        ps.setBigDecimal(6, BigDecimal.valueOf(ct.getDonGia()).setScale(2, RoundingMode.HALF_UP));
                        ps.setNString(7, ct.getSerialIMEI());
                        ps.setNString(8, ct.getLyDo());
                        ps.setString(9, ct.getTinhTrangKhiDoiTra().name());
                        ps.setString(10, ct.getHinhThucXuLy().name());
                        if (ps.executeUpdate() != 1) {
                            throw new SQLException("Không lưu được chi tiết phiếu đổi/trả.");
                        }
                    }
                }

                conn.commit();
                return maPhieu;
            } catch (SQLException | RuntimeException ex) {
                ConnectDB.rollbackAnToan(conn);
                if (ex instanceof SQLException sqlEx) {
                    throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(sqlEx), sqlEx);
                }
                throw (RuntimeException) ex;
            } finally {
                ConnectDB.khoiPhucMacDinh(conn);
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Cập nhật trạng thái duyệt phiếu, tồn kho/hàng lỗi và hoàn lại điểm đã dùng trong 1 transaction SERIALIZABLE. */
    public void capNhatDuyetVaKhoDiem(PhieuDoiTra phieu, String maNVQuanLy, boolean dongY, int diemHoanLai) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                String trangThaiMoi = dongY ? "DA_DUYET" : "TU_CHOI";
                String sqlDuyet = "UPDATE dbo.PhieuDoiTra SET trangThaiDuyet = ?, maNVDuyet = ? "
                        + "WHERE maPhieuDoiTra = ? AND trangThaiDuyet = 'CHO_DUYET'";
                try (PreparedStatement ps = conn.prepareStatement(sqlDuyet)) {
                    ps.setString(1, trangThaiMoi);
                    ps.setString(2, maNVQuanLy);
                    ps.setString(3, phieu.getMaPhieuDoiTra());
                    if (ps.executeUpdate() != 1) {
                        throw new IllegalArgumentException(
                                "Phiếu " + phieu.getMaPhieuDoiTra() + " không còn ở trạng thái Chờ duyệt.");
                    }
                }

                if (dongY) {
                    xuLyTonKhoVaDiemKhiDuyet(conn, phieu, diemHoanLai);
                }

                conn.commit();
            } catch (SQLException | RuntimeException ex) {
                ConnectDB.rollbackAnToan(conn);
                if (ex instanceof SQLException sqlEx) {
                    throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(sqlEx), sqlEx);
                }
                throw (RuntimeException) ex;
            } finally {
                ConnectDB.khoiPhucMacDinh(conn);
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private void xuLyTonKhoVaDiemKhiDuyet(Connection conn, PhieuDoiTra phieu, int diemHoanLai) throws SQLException {
        for (ChiTietPhieuDoiTra ct : phieu.getDanhSachChiTiet()) {
            String maSP = ct.getSanPham().getMaSP();
            int soLuong = ct.getSoLuong();
            boolean hangConTot = (ct.getTinhTrangKhiDoiTra() == TinhTrangKhiDoiTra.CON_NGUYEN_VEN);

            if (ct.getHinhThucXuLy() == HinhThucXuLy.HOAN_TIEN) {
                if (hangConTot) {
                    capNhatTonHoanTienHangTot(conn, maSP, soLuong);
                } else {
                    capNhatTonHoanTienHangLoi(conn, maSP, soLuong);
                }
            } else if (ct.getHinhThucXuLy() == HinhThucXuLy.DOI_SAN_PHAM) {
                if (hangConTot) {
                    kiemTraTonDoiSanPhamTot(conn, maSP, soLuong);
                } else {
                    capNhatTonDoiSanPhamLoi(conn, maSP, soLuong);
                }
            }
        }

        if (diemHoanLai > 0 && phieu.getHoaDon() != null && phieu.getHoaDon().getKhachHang() != null) {
            String sqlDiem = "UPDATE dbo.KhachHang "
                    + "SET diemTichLuy = diemTichLuy + ? "
                    + "WHERE maKH = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlDiem)) {
                ps.setInt(1, diemHoanLai);
                ps.setString(2, phieu.getHoaDon().getKhachHang().getMaKH());
                ps.executeUpdate();
            }
        }
    }

    private void capNhatTonHoanTienHangTot(Connection conn, String maSP, int soLuong) throws SQLException {
        String sql = "UPDATE dbo.SanPham "
                + "SET soLuongTon = soLuongTon + ?, "
                + "    tinhTrang = CASE WHEN tinhTrang = 'HET_HANG' AND (soLuongTon + ? - soLuongLoi) > 0 "
                + "                     THEN 'DANG_KINH_DOANH' ELSE tinhTrang END "
                + "WHERE maSP = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, soLuong);
            ps.setInt(2, soLuong);
            ps.setString(3, maSP);
            ps.executeUpdate();
        }
    }

    private void capNhatTonHoanTienHangLoi(Connection conn, String maSP, int soLuong) throws SQLException {
        String sql = "UPDATE dbo.SanPham "
                + "SET soLuongTon = soLuongTon + ?, soLuongLoi = soLuongLoi + ? "
                + "WHERE maSP = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, soLuong);
            ps.setInt(2, soLuong);
            ps.setString(3, maSP);
            ps.executeUpdate();
        }
    }

    private void kiemTraTonDoiSanPhamTot(Connection conn, String maSP, int soLuong) throws SQLException {
        String sql = "SELECT 1 FROM dbo.SanPham WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE maSP = ? AND tinhTrang = 'DANG_KINH_DOANH' AND (soLuongTon - soLuongLoi) >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maSP);
            ps.setInt(2, soLuong);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException(
                            "Sản phẩm " + maSP + " đã ngừng kinh doanh hoặc không đủ số lượng sẵn bán để đổi sản phẩm tương đương.");
                }
            }
        }
    }

    private void capNhatTonDoiSanPhamLoi(Connection conn, String maSP, int soLuong) throws SQLException {
        String sql = "UPDATE dbo.SanPham "
                + "SET soLuongLoi = soLuongLoi + ?, "
                + "    tinhTrang = CASE WHEN (soLuongTon - (soLuongLoi + ?)) = 0 AND tinhTrang = 'DANG_KINH_DOANH' "
                + "                     THEN 'HET_HANG' ELSE tinhTrang END "
                + "WHERE maSP = ? AND tinhTrang = 'DANG_KINH_DOANH' AND (soLuongTon - soLuongLoi) >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, soLuong);
            ps.setInt(2, soLuong);
            ps.setString(3, maSP);
            ps.setInt(4, soLuong);
            if (ps.executeUpdate() != 1) {
                throw new IllegalStateException(
                        "Sản phẩm " + maSP + " đã ngừng kinh doanh hoặc không đủ số lượng sẵn bán để đổi sản phẩm tương đương.");
            }
        }
    }

    private String phatSinhMaPhieuMoi(Connection conn) throws SQLException {
        long lonNhat = 0;
        String sql = "SELECT maPhieuDoiTra FROM dbo.PhieuDoiTra WITH (TABLOCKX, HOLDLOCK)";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String ma = rs.getString(1);
                if (ma != null && ma.matches("DT[0-9]{8}")) {
                    lonNhat = Math.max(lonNhat, Long.parseLong(ma.substring(2)));
                }
            }
        }
        if (lonNhat >= 99999999L) {
            throw new SQLException("Đã hết dải mã phiếu DT + 8 chữ số.");
        }
        return "DT" + String.format(Locale.ROOT, "%08d", lonNhat + 1);
    }

    private static class PhieuTam {
        String maPhieu, maHD, maNV, tenNguoiLap, tenNguoiDuyet, tenLienHe, sdtLienHe;
        String lyDo, hienTrang, phuKien, huongXuLy, tinhTrangSP, trangThai;
        boolean laVangLai;
        int diemSuDungHD;
        LocalDateTime ngayLap;
        BigDecimal tongHangHD = BigDecimal.ZERO;
        BigDecimal giaTriHoanGoc = BigDecimal.ZERO;
        BigDecimal tongTienHoan = BigDecimal.ZERO;
        StringBuilder tomTatSanPham = new StringBuilder();
        List<DoiTraDTO.DongYeuCau> chiTiet = new ArrayList<>();
    }
}
