package dao;

import connectDB.ConnectDB;
import entity.ChiTietHoaDon;
import entity.DonHang;
import entity.HoaDon;
import entity.KhachHang;
import entity.KhuyenMai;
import entity.NhanVien;
import entity.SanPham;
import entity.TaiKhoan;
import entity.ThuongHieu;
import enums.DanhMucSP;
import enums.LoaiGiam;
import enums.PhuongThucThanhToan;
import enums.TinhTrangSP;
import enums.VaiTro;
import exception.LoiDuLieu;
import util.SerialUtils;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Lớp truy cập dữ liệu cho nghiệp vụ Bán hàng và Thanh toán tại quầy.
 * Không chứa nghiệp vụ tính giá hay tham chiếu tầng BUS.
 */
public class BanHangDAO {

    /** Tra cứu Serial từ hóa đơn đã lưu, không tính Serial tạm trong giỏ hàng. */
    public Map<String, String> timHoaDonTheoSerialDaBan(Set<String> serialCanTim) {
        if (serialCanTim.isEmpty()) return Map.of();
        try {
            return timHoaDonTheoSerialDaBan(ConnectDB.getInstance().getConnection(), serialCanTim, false);
        } catch (SQLException ex) {
            throw new LoiDuLieu("Không thể kiểm tra lịch sử Serial/IMEI. Vui lòng kiểm tra kết nối CSDL và thử lại.", ex);
        }
    }

    private Map<String, String> timHoaDonTheoSerialDaBan(Connection conn, Set<String> serialCanTim,
                                                         boolean khoaKhiLuu) throws SQLException {
        Map<String, String> ketQua = new HashMap<>();
        if (serialCanTim.isEmpty()) return ketQua;
        // Cột hiện tại chứa danh sách Serial; so khớp từng mã, không dùng LIKE.
        // Khóa bảng trong transaction để tuần tự hóa kiểm tra + INSERT giữa các quầy.
        String sql = "SELECT maHD, serialIMEI FROM dbo.ChiTietHoaDon"
                + (khoaKhiLuu ? " WITH (TABLOCKX, HOLDLOCK)" : "")
                + " WHERE serialIMEI IS NOT NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                for (String serial : SerialUtils.tachDanhSach(rs.getString("serialIMEI"))) {
                    String maChuan = SerialUtils.chuanHoa(serial);
                    if (serialCanTim.contains(maChuan)) {
                        ketQua.putIfAbsent(maChuan, rs.getString("maHD"));
                    }
                }
            }
        }
        return ketQua;
    }

    private void khoaVaKiemTraSerialDaBan(Connection conn, HoaDon hd) throws SQLException {
        Set<String> serialCanTim = new TreeSet<>();
        for (ChiTietHoaDon ct : hd.getDanhSachChiTietHoaDon()) {
            for (String serial : SerialUtils.tachDanhSach(ct.getSerialIMEI())) {
                String maChuan = SerialUtils.chuanHoa(serial);
                if (!serialCanTim.add(maChuan)) {
                    throw new IllegalArgumentException("Serial/IMEI [" + serial
                            + "] bị trùng trong hóa đơn. Vui lòng nhập hoặc quét Serial/IMEI mới.");
                }
            }
        }
        Map<String, String> daBan = timHoaDonTheoSerialDaBan(conn, serialCanTim, true);
        for (String serial : serialCanTim) {
            if (daBan.containsKey(serial)) {
                throw new IllegalArgumentException(SerialUtils.thongBaoSerialDaBan(serial, daBan.get(serial)));
            }
        }
    }

    /** Phát sinh mã tự động theo tiền tố (KH, DH, HD) từ Sequence SQL Server. */
    public String phatSinhMa(String tienTo) {
        try {
            return ConnectDB.getInstance().phatSinhMaSequence(tienTo);
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Lấy toàn bộ sản phẩm kèm khuyến mãi liên kết để hiển thị bán hàng. */
    public List<SanPham> layTatCaSanPham() {
        try {
            return docDanhSachSanPham(ConnectDB.getInstance().getConnection(), null);
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Chỉ tải các sản phẩm có trong giỏ hàng kèm khuyến mãi liên kết để chốt giá/thanh toán. */
    public List<SanPham> laySanPhamTheoDanhSachMa(Set<String> dsMaSP) {
        if (dsMaSP == null || dsMaSP.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return docDanhSachSanPham(ConnectDB.getInstance().getConnection(), new ArrayList<>(dsMaSP));
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Lấy toàn bộ khách hàng phục vụ tìm kiếm nhanh khi bán hàng. */
    public List<KhachHang> layTatCaKhachHang() {
        try {
            return docDanhSachKhachHang(ConnectDB.getInstance().getConnection(), null);
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Tìm khách hàng theo mã. */
    public KhachHang timKhachHangTheoMa(String maKH) {
        try {
            List<KhachHang> ds = docDanhSachKhachHang(ConnectDB.getInstance().getConnection(), maKH);
            return ds.isEmpty() ? null : ds.get(0);
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Tìm nhân viên kèm tài khoản theo mã nhân viên. */
    public NhanVien timNhanVienTheoMa(String maNV) {
        String sql = "SELECT n.maNV, n.hoTen, n.dangLamViec, "
                + "t.maTK, t.tenDangNhap, t.vaiTro, t.dangHoatDong "
                + "FROM dbo.NhanVien n "
                + "JOIN dbo.TaiKhoan t ON t.maNV = n.maNV "
                + "WHERE n.maNV = ?";
        try {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maNV);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    NhanVien nv = new NhanVien();
                    nv.setMaNV(rs.getString("maNV"));
                    nv.setHoTen(rs.getString("hoTen"));
                    nv.setDangLamViec(rs.getBoolean("dangLamViec"));

                    TaiKhoan tk = new TaiKhoan();
                    tk.setMaTK(rs.getString("maTK"));
                    tk.setTenDangNhap(rs.getString("tenDangNhap"));
                    tk.setVaiTro(VaiTro.tuCSDL(rs.getString("vaiTro")));
                    tk.setDangHoatDong(rs.getBoolean("dangHoatDong"));
                    tk.setNhanVien(nv);
                    nv.setTaiKhoan(tk);
                    return nv;
                }
            }
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    /** Tìm hóa đơn đã lưu theo mã để kiểm tra trùng lặp giao dịch. */
    public HoaDon timHoaDonTheoMa(String maHD) {
        String sqlHD = "SELECT h.maHD, h.ngayLap, h.phuongThucThanhToan, h.maKH, h.maNV, "
                + "h.tienKhachDua, h.tienThoi, h.soTienChuyenKhoan, h.diemSuDung, "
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
                        hd.setTienKhachDua(rs.getBigDecimal("tienKhachDua"));
                        hd.setTienThoi(rs.getBigDecimal("tienThoi"));
                        hd.setSoTienChuyenKhoan(rs.getBigDecimal("soTienChuyenKhoan"));
                        hd.setDiemSuDung((Integer) rs.getObject("diemSuDung"));
                    }
                }
            }
            if (hd == null) {
                return null;
            }
            napChiTietHoaDon(conn, hd);
            return hd;
        } catch (SQLException ex) {
            throw new LoiDuLieu(ConnectDB.thongBaoLoiSQL(ex), ex);
        }
    }

    private void napChiTietHoaDon(Connection conn, HoaDon hd) throws SQLException {
        String sqlCT = "SELECT ct.idChiTietHD, ct.maSP, ct.soLuong, ct.donGia, "
                + "ct.serialIMEI, ct.soTienGiam, s.tenSP "
                + "FROM dbo.ChiTietHoaDon ct "
                + "JOIN dbo.SanPham s ON s.maSP = ct.maSP "
                + "WHERE ct.maHD = ? ORDER BY ct.idChiTietHD";
        try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
            ps.setString(1, hd.getMaHD());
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
    }

    /**
     * Lưu DonHang, HoaDon, ChiTiet, trừ tồn kho (chuyển HET_HANG nếu về 0) và cập nhật điểm
     * trong một Transaction SERIALIZABLE có khóa dòng SanPham và KhachHang.
     */
    public void luuGiaoDichThanhToan(HoaDon hd, int diemDung, int diemCong) {
        // Kết nối riêng để thao tác đọc khác không khôi phục autoCommit của transaction.
        try (Connection conn = ConnectDB.getInstance().moKetNoiRieng()) {
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
                String maKH = hd.getKhachHang().getMaKH();
                khoaVaKiemTraSerialDaBan(conn, hd);
                khoaVaKiemTraTrungHoaDon(conn, hd.getMaHD());
                khoaVaKiemTraSanPham(conn, hd);
                damBaoKhachHangTonTai(conn, maKH);
                luuDonHangVaHoaDon(conn, hd, maKH);
                luuChiTietVaTruTonKho(conn, hd);
                capNhatDiemKhachHang(conn, maKH, diemDung, diemCong);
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

    private void khoaVaKiemTraTrungHoaDon(Connection conn, String maHD) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM dbo.HoaDon WITH (UPDLOCK, HOLDLOCK) WHERE maHD = ?")) {
            ps.setString(1, maHD);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalStateException(
                            "Mã " + maHD + " đã thanh toán. Hãy xem Lịch sử bán hàng hoặc tạo Đơn mới.");
                }
            }
        }
    }

    private void khoaVaKiemTraSanPham(Connection conn, HoaDon hd) throws SQLException {
        Set<String> dsMaSP = new TreeSet<>();
        for (ChiTietHoaDon ct : hd.getDanhSachChiTietHoaDon()) {
            dsMaSP.add(ct.getSanPham().getMaSP());
        }
        for (String maSP : dsMaSP) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT 1 FROM dbo.SanPham WITH (UPDLOCK, HOLDLOCK) WHERE maSP = ?")) {
                ps.setString(1, maSP);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Sản phẩm " + maSP + " không tồn tại.");
                    }
                }
            }
        }
    }

    private void damBaoKhachHangTonTai(Connection conn, String maKH) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM dbo.KhachHang WITH (UPDLOCK, HOLDLOCK) WHERE maKH = ?")) {
            ps.setString(1, maKH);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return;
                }
                if (KhachHang.MA_KHACH_VANG_LAI.equals(maKH)) {
                    thucThiCapNhat1Dong(conn,
                            "INSERT INTO dbo.KhachHang (maKH, tenKH, sdtKH, diaChi, diemTichLuy) "
                            + "VALUES (?, N'Khách vãng lai', ?, '', 0)",
                            KhachHang.MA_KHACH_VANG_LAI, KhachHang.SDT_KHACH_VANG_LAI);
                } else {
                    throw new IllegalArgumentException("Khách hàng không còn tồn tại.");
                }
            }
        }
    }

    private void luuDonHangVaHoaDon(Connection conn, HoaDon hd, String maKH) throws SQLException {
        DonHang dh = hd.getDonHang();
        thucThiCapNhat1Dong(conn,
                "INSERT INTO dbo.DonHang (maDH, ngayDat, trangThaiDH, ghiChu, maKH, maNV) "
                + "VALUES (?, ?, ?, ?, ?, ?)",
                dh.getMaDH(), Timestamp.valueOf(dh.getNgayDat()), dh.getTrangThaiDH().name(),
                dh.getGhiChu(), maKH, hd.getNhanVien().getMaNV());

        String sqlThemHD = "INSERT INTO dbo.HoaDon "
                + "(maHD, ngayLap, phuongThucThanhToan, maKH, maNV, maDH, "
                + " tienKhachDua, tienThoi, soTienChuyenKhoan, diemSuDung) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlThemHD)) {
            ps.setString(1, hd.getMaHD());
            ps.setTimestamp(2, Timestamp.valueOf(hd.getNgayLap()));
            ps.setString(3, hd.getPhuongThucThanhToan().name());
            ps.setString(4, maKH);
            ps.setString(5, hd.getNhanVien().getMaNV());
            ps.setString(6, dh.getMaDH());
            ps.setBigDecimal(7, hd.getTienKhachDua());
            ps.setBigDecimal(8, hd.getTienThoi());
            ps.setBigDecimal(9, hd.getSoTienChuyenKhoan());
            ps.setObject(10, hd.getDiemSuDung());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Không lưu được hóa đơn thanh toán.");
            }
        }
    }

    private void luuChiTietVaTruTonKho(Connection conn, HoaDon hd) throws SQLException {
        String maDH = hd.getDonHang().getMaDH();
        for (ChiTietHoaDon ct : hd.getDanhSachChiTietHoaDon()) {
            String maSP = ct.getSanPham().getMaSP();
            String maKM = (ct.getKhuyenMai() == null) ? null : ct.getKhuyenMai().getMaKM();

            thucThiCapNhat1Dong(conn,
                    "INSERT INTO dbo.ChiTietDonHang (maDH, maSP, soLuong, donGia, serialIMEI) "
                    + "VALUES (?, ?, ?, ?, ?)",
                    maDH, maSP, ct.getSoLuong(),
                    BigDecimal.valueOf(ct.getDonGia()), ct.getSerialIMEI());

            thucThiCapNhat1Dong(conn,
                    "INSERT INTO dbo.ChiTietHoaDon "
                    + "(maHD, maSP, maKM, soLuong, donGia, serialIMEI, soTienGiam) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                    hd.getMaHD(), maSP, maKM, ct.getSoLuong(),
                    BigDecimal.valueOf(ct.getDonGia()), ct.getSerialIMEI(),
                    BigDecimal.valueOf(ct.getSoTienGiam()));

            thucThiCapNhat1Dong(conn,
                    "UPDATE dbo.SanPham "
                    + "SET soLuongTon = soLuongTon - ?, "
                    + "    tinhTrang = CASE WHEN (soLuongTon - ? - soLuongLoi) = 0 "
                    + "                     THEN ? ELSE tinhTrang END "
                    + "WHERE maSP = ? AND (soLuongTon - soLuongLoi) >= ? "
                    + "AND tinhTrang = ?",
                    ct.getSoLuong(), ct.getSoLuong(), TinhTrangSP.HetHang.getGiaTriCSDL(),
                    maSP, ct.getSoLuong(), TinhTrangSP.DangBan.getGiaTriCSDL());
        }
    }

    private void capNhatDiemKhachHang(Connection conn, String maKH, int diemDung, int diemCong) throws SQLException {
        if (diemDung > 0 || diemCong > 0) {
            thucThiCapNhat1Dong(conn,
                    "UPDATE dbo.KhachHang SET diemTichLuy = diemTichLuy - ? + ? "
                    + "WHERE maKH = ? AND diemTichLuy >= ?",
                    diemDung, diemCong, maKH, diemDung);
        }
    }

    private List<SanPham> docDanhSachSanPham(Connection conn, List<String> dsMaSP) throws SQLException {
        boolean coLocMa = (dsMaSP != null && !dsMaSP.isEmpty());
        List<SanPham> danhSach = new ArrayList<>();
        Map<String, SanPham> spMap = new HashMap<>();
        docSanPhamCoBan(conn, dsMaSP, coLocMa, danhSach, spMap);
        if (!danhSach.isEmpty()) {
            napKhuyenMaiChoSanPham(conn, dsMaSP, coLocMa, spMap);
        }
        return danhSach;
    }

    private void docSanPhamCoBan(Connection conn, List<String> dsMaSP, boolean coLocMa,
                                 List<SanPham> danhSach, Map<String, SanPham> spMap) throws SQLException {
        String dieuKienSP = coLocMa ? "WHERE s.maSP IN (" + taoChuoiThamSo(dsMaSP.size()) + ") " : "";
        String sql = "SELECT s.*, d.tenDM, t.tenTH FROM dbo.SanPham s "
                + "JOIN dbo.DanhMuc d ON s.maDM = d.maDM "
                + "JOIN dbo.ThuongHieu t ON s.maTH = t.maTH "
                + dieuKienSP
                + "ORDER BY s.tenSP, s.maSP";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (coLocMa) {
                ganThamSoChuoi(ps, dsMaSP);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ThuongHieu th = new ThuongHieu(rs.getString("maTH"), rs.getString("tenTH"));
                    SanPham sp = new SanPham(rs.getString("maSP"), rs.getString("tenSP"),
                            DanhMucSP.tuTen(rs.getString("tenDM")), th, rs.getString("thongSoKyThuat"),
                            rs.getBigDecimal("giaNiemYet").doubleValue(), rs.getString("model"),
                            rs.getString("donViTinh"), rs.getString("moTaSP"),
                            TinhTrangSP.tuCSDL(rs.getString("tinhTrang")), rs.getInt("soLuongTon"),
                            rs.getInt("soLuongLoi"), rs.getInt("soLuongTonToiThieu"));
                    danhSach.add(sp);
                    spMap.put(sp.getMaSP(), sp);
                }
            }
        }
    }

    private void napKhuyenMaiChoSanPham(Connection conn, List<String> dsMaSP,
                                        boolean coLocMa, Map<String, SanPham> spMap) throws SQLException {
        // Đọc khuyến mãi liên kết chỉ với 1 câu SQL (tránh N+1 queries)
        String dieuKienKM = coLocMa ? "WHERE sk.maSP IN (" + taoChuoiThamSo(dsMaSP.size()) + ") " : "";
        String sqlKM = "SELECT sk.maSP, k.maKM, k.tenKM, k.moTaKM, k.loaiGiam, k.phanTramGiam, "
                + "k.soTienGiam, k.ngayBatDau, k.ngayKetThuc, k.canNhapMa, k.maCode, "
                + "k.giaTriDonToiThieu, k.chiKhachThanhVien "
                + "FROM dbo.SanPhamKhuyenMai sk "
                + "JOIN dbo.KhuyenMai k ON k.maKM = sk.maKM "
                + dieuKienKM
                + "ORDER BY sk.maSP, k.maKM";
        try (PreparedStatement ps = conn.prepareStatement(sqlKM)) {
            if (coLocMa) {
                ganThamSoChuoi(ps, dsMaSP);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SanPham sp = spMap.get(rs.getString("maSP"));
                    if (sp == null) {
                        continue;
                    }
                    KhuyenMai km = new KhuyenMai(rs.getString("maKM"), rs.getString("tenKM"),
                            rs.getDouble("phanTramGiam"), rs.getTimestamp("ngayBatDau").toLocalDateTime(),
                            rs.getTimestamp("ngayKetThuc").toLocalDateTime(), rs.getString("moTaKM"),
                            LoaiGiam.tuCSDL(rs.getString("loaiGiam")), rs.getDouble("soTienGiam"));
                    km.setDieuKienApDung(rs.getBoolean("canNhapMa"), rs.getString("maCode"),
                            rs.getDouble("giaTriDonToiThieu"), rs.getBoolean("chiKhachThanhVien"));
                    sp.themKhuyenMai(km);
                }
            }
        }
    }

    private static String taoChuoiThamSo(int soLuong) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < soLuong; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("?");
        }
        return sb.toString();
    }

    private static void ganThamSoChuoi(PreparedStatement ps, List<String> giaTris) throws SQLException {
        for (int i = 0; i < giaTris.size(); i++) {
            ps.setString(i + 1, giaTris.get(i));
        }
    }

    private List<KhachHang> docDanhSachKhachHang(Connection conn, String maKH) throws SQLException {
        String sql = "SELECT maKH, tenKH, sdtKH, diaChi, diemTichLuy FROM dbo.KhachHang "
                + (maKH == null ? "" : "WHERE maKH = ? ")
                + "ORDER BY tenKH, maKH";
        List<KhachHang> danhSach = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (maKH != null) {
                ps.setString(1, maKH);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(new KhachHang(
                            rs.getString("maKH"),
                            rs.getString("tenKH"),
                            rs.getString("sdtKH"),
                            rs.getString("diaChi"),
                            rs.getInt("diemTichLuy")));
                }
            }
        }
        return danhSach;
    }

    private void thucThiCapNhat1Dong(Connection conn, String sql, Object... thamSo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < thamSo.length; i++) {
                ps.setObject(i + 1, thamSo[i]);
            }
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Dữ liệu đã thay đổi ở quầy khác. Giao dịch chưa được lưu đầy đủ.");
            }
        }
    }
}
