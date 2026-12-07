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
import enums.TinhTrangSP;
import enums.TrangThaiDuyet;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import util.SerialUtils;

/**
 * Lớp truy cập dữ liệu cho quy trình Đổi/Trả sản phẩm (chỉ đọc/ghi SQL và thực thi Transaction).
 * Toàn bộ phép tính đơn giá thực trả, tiền hoàn và điểm hoàn lại được xử lý ở tầng DoiTraBUS.
 */
public class DoiTraDAO {

    /** Đọc danh sách hóa đơn gốc thô từ SQL để DoiTraBUS tính đơn giá thực trả. */
    public List<DoiTraDTO.HoaDonGoc> layDanhSachHoaDonTho() {
        Map<String, DoiTraDTO.HoaDonGoc> mapHD = new LinkedHashMap<>();
        String sql = "SELECT h.maHD, h.ngayLap, COALESCE(h.diemSuDung, 0) AS diemSuDung, k.tenKH, k.sdtKH, "
                + "ct.idChiTietHD, ct.maSP, s.tenSP, ct.soLuong, ct.donGia, ct.soTienGiam, ct.serialIMEI, "
                + "COALESCE((SELECT SUM(dt.soLuong) FROM dbo.ChiTietPhieuDoiTra dt "
                + "          JOIN dbo.PhieuDoiTra ph ON ph.maPhieuDoiTra = dt.maPhieuDoiTra "
                + "          WHERE dt.idChiTietHD = ct.idChiTietHD "
                + "          AND ph.trangThaiDuyet IN (?, ?)), 0) AS daYeuCau "
                + "FROM dbo.HoaDon h "
                + "JOIN dbo.KhachHang k ON k.maKH = h.maKH "
                + "JOIN dbo.ChiTietHoaDon ct ON ct.maHD = h.maHD "
                + "JOIN dbo.SanPham s ON s.maSP = ct.maSP "
                + "ORDER BY h.ngayLap DESC, h.maHD, ct.idChiTietHD";

        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            Map<Integer, DoiTraDTO.LichSuSerial> mapLichSu = layBanDoLichSuSerial(conn, null, false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, TrangThaiDuyet.CHO_DUYET.name());
                ps.setString(2, TrangThaiDuyet.DA_DUYET.name());
                try (ResultSet rs = ps.executeQuery()) {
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
                        int idChiTietHD = rs.getInt("idChiTietHD");
                        DoiTraDTO.LichSuSerial lichSu = mapLichSu.get(idChiTietHD);
                        if (lichSu == null) {
                            lichSu = new DoiTraDTO.LichSuSerial(0, new ArrayList<>(), false);
                        }
                        BigDecimal donGiaGoc = rs.getBigDecimal("donGia");
                        BigDecimal soTienGiam = rs.getBigDecimal("soTienGiam");
                        hd.getDanhSachDong().add(new DoiTraDTO.DongHoaDon(
                                idChiTietHD,
                                rs.getString("maSP"),
                                rs.getString("tenSP"),
                                rs.getInt("soLuong"),
                                donGiaGoc,
                                soTienGiam,
                                donGiaGoc,
                                rs.getString("serialIMEI"),
                                rs.getInt("daYeuCau"),
                                lichSu.getDanhSachSerialDaYeuCau(),
                                lichSu.isKhongRoRang()));
                    }
                }
            }
            return new ArrayList<>(mapHD.values());
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Đọc toàn bộ phiếu đổi/trả dạng dữ liệu thô từ SQL để DoiTraBUS tổng hợp tiền hoàn và điểm. */
    public List<DoiTraDTO.PhieuTho> layDanhSachPhieuTho() {
        Map<String, DoiTraDTO.PhieuTho> mapPhieu = new LinkedHashMap<>();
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
                    DoiTraDTO.PhieuTho phieu = mapPhieu.get(ma);
                    if (phieu == null) {
                        BigDecimal tongHang = rs.getBigDecimal("tongHangHD");
                        phieu = new DoiTraDTO.PhieuTho(
                                ma,
                                rs.getString("maHD"),
                                rs.getString("maNV"),
                                rs.getString("tenNguoiLap"),
                                Objects.toString(rs.getString("tenNguoiDuyet"), ""),
                                Objects.toString(rs.getString("tenLienHe"), rs.getString("tenKhachHang")),
                                Objects.toString(rs.getString("sdtLienHe"), rs.getString("sdtKhachHang")),
                                KhachHang.SDT_KHACH_VANG_LAI.equals(rs.getString("sdtKhachHang")),
                                rs.getInt("diemSuDungHD"),
                                tongHang == null ? 0.0 : tongHang.doubleValue(),
                                Objects.toString(rs.getString("hienTrang"), ""),
                                Objects.toString(rs.getString("phuKien"), ""),
                                TrangThaiDuyet.tuCSDL(rs.getString("trangThaiDuyet")),
                                rs.getTimestamp("ngayLap").toLocalDateTime());
                        mapPhieu.put(ma, phieu);
                    }
                    int idChiTiet = rs.getInt("idChiTietHD");
                    if (!rs.wasNull()) {
                        BigDecimal donGiaCT = rs.getBigDecimal("donGia");
                        BigDecimal donGiaGoc = rs.getBigDecimal("donGiaGoc");
                        double giaCT = donGiaCT == null ? 0.0 : donGiaCT.doubleValue();
                        double giaGoc = donGiaGoc == null ? giaCT : donGiaGoc.doubleValue();
                        phieu.getDanhSachDong().add(new DoiTraDTO.DongPhieuTho(
                                idChiTiet,
                                rs.getString("maSP"),
                                rs.getString("tenSP"),
                                rs.getInt("soLuong"),
                                giaCT,
                                giaGoc,
                                rs.getString("serialIMEI"),
                                rs.getString("lyDo"),
                                HinhThucXuLy.tuCSDL(rs.getString("hinhThucXuLy")),
                                TinhTrangKhiDoiTra.tuCSDL(rs.getString("tinhTrangKhiDoiTra"))));
                    }
                }
            }
            return new ArrayList<>(mapPhieu.values());
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /**
     * Đọc lịch sử Serial của các phiếu Chờ duyệt/Đã duyệt.
     * Nếu phiếu cũ chỉ lưu toàn bộ Serial gốc thay vì Serial thực tế được tiếp nhận,
     * đánh dấu không rõ ràng để không cho chọn nhầm thiết bị đã đổi/trả.
     */
    private Map<Integer, DoiTraDTO.LichSuSerial> layBanDoLichSuSerial(
            Connection conn, Integer idChiTietHD, boolean khoaBanGhi) throws SQLException {
        Map<Integer, Integer> mapSoLuong = new LinkedHashMap<>();
        Map<Integer, List<String>> mapSerial = new LinkedHashMap<>();
        Map<Integer, Set<String>> mapSerialChuanHoa = new LinkedHashMap<>();
        Set<Integer> dsKhongRoRang = new HashSet<>();

        String hintCT = khoaBanGhi ? " WITH (UPDLOCK, HOLDLOCK)" : "";
        String hintPhieu = khoaBanGhi ? " WITH (UPDLOCK, HOLDLOCK)" : "";
        String sql = "SELECT dt.idChiTietHD, dt.soLuong, dt.serialIMEI "
                + "FROM dbo.ChiTietPhieuDoiTra dt" + hintCT + " "
                + "JOIN dbo.PhieuDoiTra ph" + hintPhieu + " ON ph.maPhieuDoiTra = dt.maPhieuDoiTra "
                + "WHERE ph.trangThaiDuyet IN (?, ?) "
                + (idChiTietHD == null ? "" : "AND dt.idChiTietHD = ? ")
                + "ORDER BY dt.idChiTietHD, dt.idChiTietDoiTra";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TrangThaiDuyet.CHO_DUYET.name());
            ps.setString(2, TrangThaiDuyet.DA_DUYET.name());
            if (idChiTietHD != null) {
                ps.setInt(3, idChiTietHD);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("idChiTietHD");
                    int soLuong = rs.getInt("soLuong");
                    List<String> serials = SerialUtils.tachDanhSach(rs.getString("serialIMEI"));
                    mapSoLuong.merge(id, soLuong, Integer::sum);
                    List<String> dsSerial = mapSerial.computeIfAbsent(id, k -> new ArrayList<>());
                    Set<String> tapSerial = mapSerialChuanHoa.computeIfAbsent(id, k -> new HashSet<>());

                    if (serials.size() != soLuong) {
                        dsKhongRoRang.add(id);
                    }
                    for (String serial : serials) {
                        String normalized = SerialUtils.chuanHoa(serial);
                        if (normalized.isEmpty() || !tapSerial.add(normalized)) {
                            dsKhongRoRang.add(id);
                        } else {
                            dsSerial.add(serial);
                        }
                    }
                }
            }
        }

        Map<Integer, DoiTraDTO.LichSuSerial> ketQua = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> entry : mapSoLuong.entrySet()) {
            int id = entry.getKey();
            ketQua.put(id, new DoiTraDTO.LichSuSerial(
                    entry.getValue(),
                    mapSerial.getOrDefault(id, new ArrayList<>()),
                    dsKhongRoRang.contains(id)));
        }
        return ketQua;
    }

    /** Lấy lịch sử Serial đang được giữ chỗ bởi phiếu Chờ duyệt/Đã duyệt của một dòng hóa đơn. */
    public DoiTraDTO.LichSuSerial layLichSuSerialDaYeuCau(int idChiTietHD) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            DoiTraDTO.LichSuSerial lichSu = layBanDoLichSuSerial(conn, idChiTietHD, false).get(idChiTietHD);
            return lichSu == null
                    ? new DoiTraDTO.LichSuSerial(0, new ArrayList<>(), false) : lichSu;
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
                + "WHERE dt.idChiTietHD = ? AND ph.trangThaiDuyet IN (?, ?)";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idChiTietHD);
                ps.setString(2, TrangThaiDuyet.CHO_DUYET.name());
                ps.setString(3, TrangThaiDuyet.DA_DUYET.name());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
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
                Set<String> serialChonTrongPhieu = new HashSet<>();
                for (ChiTietPhieuDoiTra ct : danhSachChiTiet) {
                    kiemTraSerialDoiTraTrongTransaction(conn, ct);
                    for (String serial : SerialUtils.tachDanhSach(ct.getSerialIMEI())) {
                        if (!serialChonTrongPhieu.add(SerialUtils.chuanHoa(serial))) {
                            throw new IllegalArgumentException("Một Serial/IMEI không được chọn nhiều lần trong cùng phiếu.");
                        }
                    }
                }
                String sqlInsert = "INSERT INTO dbo.PhieuDoiTra "
                        + "(maPhieuDoiTra, ngayLap, trangThaiDuyet, maHD, maNV, tenLienHe, sdtLienHe, hienTrang, phuKien) "
                        + "VALUES (?, SYSDATETIME(), ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                    ps.setString(1, maPhieu);
                    ps.setString(2, TrangThaiDuyet.CHO_DUYET.name());
                    ps.setString(3, maHD);
                    ps.setString(4, maNV);
                    ps.setNString(5, tenLienHe);
                    ps.setString(6, sdtLienHe);
                    ps.setNString(7, hienTrang);
                    ps.setNString(8, phuKien);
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

    /** Kiểm tra lại Serial trong transaction để chặn hai yêu cầu đồng thời chọn cùng một thiết bị. */
    private void kiemTraSerialDoiTraTrongTransaction(Connection conn, ChiTietPhieuDoiTra ct) throws SQLException {
        if (ct == null || ct.getChiTietHoaDon() == null) {
            throw new IllegalArgumentException("Thiếu dòng hóa đơn gốc khi lưu Serial đổi/trả.");
        }
        int idChiTietHD = ct.getChiTietHoaDon().getIdChiTietHD();
        int soLuongGoc = ct.getChiTietHoaDon().getSoLuong();
        DoiTraDTO.LichSuSerial lichSu = layBanDoLichSuSerial(conn, idChiTietHD, true).get(idChiTietHD);
        if (lichSu == null) {
            lichSu = new DoiTraDTO.LichSuSerial(0, new ArrayList<>(), false);
        }

        List<String> serialChon = SerialUtils.tachDanhSach(ct.getSerialIMEI());
        String loi = SerialUtils.loiKiemTraDoiTra(
                ct.getChiTietHoaDon().getSerialIMEI(), soLuongGoc, serialChon,
                lichSu.getDanhSachSerialDaYeuCau(), lichSu.isKhongRoRang());
        if (loi != null) {
            throw new IllegalArgumentException(loi);
        }
        if (ct.getSoLuong() != serialChon.size()) {
            throw new IllegalArgumentException("Số lượng đổi/trả phải bằng số Serial/IMEI được chọn.");
        }
        if (lichSu.getSoLuongDaYeuCau() + ct.getSoLuong() > soLuongGoc) {
            throw new IllegalArgumentException("Số lượng đổi/trả vượt số thiết bị còn lại trên hóa đơn gốc.");
        }
    }

    /** Cập nhật trạng thái duyệt phiếu, tồn kho/hàng lỗi và hoàn lại điểm đã dùng trong 1 transaction SERIALIZABLE. */
    public void capNhatDuyetVaKhoDiem(PhieuDoiTra phieu, String maNVQuanLy, boolean dongY, int diemHoanLai) {
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                TrangThaiDuyet trangThaiMoi = dongY ? TrangThaiDuyet.DA_DUYET : TrangThaiDuyet.TU_CHOI;
                String sqlDuyet = "UPDATE dbo.PhieuDoiTra SET trangThaiDuyet = ?, maNVDuyet = ? "
                        + "WHERE maPhieuDoiTra = ? AND trangThaiDuyet = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlDuyet)) {
                    ps.setString(1, trangThaiMoi.name());
                    ps.setString(2, maNVQuanLy);
                    ps.setString(3, phieu.getMaPhieuDoiTra());
                    ps.setString(4, TrangThaiDuyet.CHO_DUYET.name());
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
            String sqlDiem = "UPDATE dbo.KhachHang SET diemTichLuy = diemTichLuy + ? WHERE maKH = ?";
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
                + "    tinhTrang = CASE WHEN tinhTrang = ? AND (soLuongTon + ? - soLuongLoi) > 0 "
                + "                     THEN ? ELSE tinhTrang END "
                + "WHERE maSP = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, soLuong);
            ps.setString(2, TinhTrangSP.HetHang.getGiaTriCSDL());
            ps.setInt(3, soLuong);
            ps.setString(4, TinhTrangSP.DangBan.getGiaTriCSDL());
            ps.setString(5, maSP);
            ps.executeUpdate();
        }
    }

    private void capNhatTonHoanTienHangLoi(Connection conn, String maSP, int soLuong) throws SQLException {
        String sql = "UPDATE dbo.SanPham SET soLuongTon = soLuongTon + ?, soLuongLoi = soLuongLoi + ? WHERE maSP = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, soLuong);
            ps.setInt(2, soLuong);
            ps.setString(3, maSP);
            ps.executeUpdate();
        }
    }

    private void kiemTraTonDoiSanPhamTot(Connection conn, String maSP, int soLuong) throws SQLException {
        String sql = "SELECT 1 FROM dbo.SanPham WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE maSP = ? AND tinhTrang = ? AND (soLuongTon - soLuongLoi) >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maSP);
            ps.setString(2, TinhTrangSP.DangBan.getGiaTriCSDL());
            ps.setInt(3, soLuong);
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
                + "    tinhTrang = CASE WHEN (soLuongTon - (soLuongLoi + ?)) = 0 AND tinhTrang = ? "
                + "                     THEN ? ELSE tinhTrang END "
                + "WHERE maSP = ? AND tinhTrang = ? AND (soLuongTon - soLuongLoi) >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, soLuong);
            ps.setInt(2, soLuong);
            ps.setString(3, TinhTrangSP.DangBan.getGiaTriCSDL());
            ps.setString(4, TinhTrangSP.HetHang.getGiaTriCSDL());
            ps.setString(5, maSP);
            ps.setString(6, TinhTrangSP.DangBan.getGiaTriCSDL());
            ps.setInt(7, soLuong);
            if (ps.executeUpdate() != 1) {
                throw new IllegalStateException(
                        "Sản phẩm " + maSP + " đã ngừng kinh doanh hoặc không đủ số lượng sẵn bán để đổi sản phẩm tương đương.");
            }
        }
    }

    private String phatSinhMaPhieuMoi(Connection conn) throws SQLException {
        String sql = "SELECT COALESCE(MAX(TRY_CAST(SUBSTRING(maPhieuDoiTra, 3, 8) AS BIGINT)), 0) "
                + "FROM dbo.PhieuDoiTra WITH (TABLOCKX, HOLDLOCK) "
                + "WHERE maPhieuDoiTra LIKE 'DT[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]'";
        long lonNhat = 0;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                lonNhat = rs.getLong(1);
            }
        }
        if (lonNhat >= 99999999L) {
            throw new SQLException("Đã hết dải mã phiếu DT + 8 chữ số.");
        }
        return "DT" + String.format(Locale.ROOT, "%08d", lonNhat + 1);
    }
}
