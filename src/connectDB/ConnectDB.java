package connectDB;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import java.util.Properties;

/**
 * Lop ket noi SQL Server duy nhat cua he thong (ap dung mau Singleton).
 * Doc cau hinh tu file config/db.properties va cung cap ket noi JDBC chuan cho tang DAO.
 */
public class ConnectDB {

    private static final long CHU_KY_KIEM_TRA_MS = 15_000L;
    private static ConnectDB instance;

    private Connection ketNoi;
    private long lanDungCuoiMs;
    private boolean daNapDriver;
    private String url;
    private String user;
    private String password;

    private ConnectDB() {
        taiCauHinh();
    }

    /**
     * Tra ve the hien duy nhat cua ConnectDB (Singleton).
     */
    public static synchronized ConnectDB getInstance() {
        if (instance == null) {
            instance = new ConnectDB();
        }
        return instance;
    }

    /**
     * Doc thong tin ket noi tu file config/db.properties.
     */
    private void taiCauHinh() {
        Properties prop = new Properties();
        prop.setProperty("url",
                "jdbc:sqlserver://127.0.0.1:1433;databaseName=QuanLyBanHang;"
                + "encrypt=false;trustServerCertificate=true;loginTimeout=20;socketTimeout=30000");
        prop.setProperty("user", "sa");
        prop.setProperty("password", "");

        Path duongDan = timFileCauHinh();
        if (duongDan != null) {
            try (Reader reader = Files.newBufferedReader(duongDan, StandardCharsets.UTF_8)) {
                prop.load(reader);
            } catch (IOException ex) {
                throw new IllegalStateException("Không đọc được file cấu hình kết nối: " + duongDan, ex);
            }
        }

        this.url = prop.getProperty("url", "").trim();
        this.user = prop.getProperty("user", "").trim();
        this.password = prop.getProperty("password", "");
    }

    /** Tìm file config/db.properties dù chạy từ thư mục dự án hay từ thư mục cha. */
    private Path timFileCauHinh() {
        String chiDinh = System.getProperty("greenhome.config");
        if (chiDinh != null && !chiDinh.isBlank()) {
            Path p = Path.of(chiDinh);
            if (Files.exists(p)) {
                return p;
            }
        }
        Path[] ungVien = {
            Path.of("config", "db.properties"),
            Path.of("Application_Dev_GreenHome", "config", "db.properties"),
            Path.of("Application_Dev_GreenHome-develop", "config", "db.properties")
        };
        for (Path p : ungVien) {
            if (Files.exists(p)) {
                return p;
            }
        }
        try {
            Path thuMucBin = Path.of(ConnectDB.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path thuMucDuAn = thuMucBin.getParent();
            if (thuMucDuAn != null) {
                Path theoBin = thuMucDuAn.resolve("config").resolve("db.properties");
                if (Files.exists(theoBin)) {
                    return theoBin;
                }
                Path canhJar = thuMucDuAn.resolve("db.properties");
                if (Files.exists(canhJar)) {
                    return canhJar;
                }
            }
        } catch (Exception ignored) {
            // Bỏ qua nếu không xác định được đường dẫn tương đối từ thư mục chạy
        }
        return null;
    }

    /**
     * Trả về kết nối JDBC đang mở tới SQL Server (giữ ấm theo Singleton ConnectDB để tránh mở lại nhiều lần).
     * Các DAO KHÔNG tự đóng kết nối này; chỉ đóng Statement/ResultSet và khôi phục autoCommit = true sau giao dịch.
     */
    public synchronized Connection getConnection() throws SQLException {
        napDriver();
        long hienTai = System.currentTimeMillis();
        boolean canMoMoi = (ketNoi == null || ketNoi.isClosed());
        // Chỉ gọi isValid(1) khi kết nối đã rảnh quá 15 giây để tránh ping thừa ở mọi câu SQL
        if (!canMoMoi && (hienTai - lanDungCuoiMs) > CHU_KY_KIEM_TRA_MS) {
            canMoMoi = !ketNoi.isValid(1);
        }
        if (canMoMoi) {
            ketNoi = DriverManager.getConnection(url, user, password);
            cauHinhLockTimeout(ketNoi);
        }
        khoiPhucMacDinh(ketNoi);
        lanDungCuoiMs = hienTai;
        return ketNoi;
    }

    /** Mở một kết nối độc lập cho luồng nền (ví dụ Tổng quan) để không tranh chấp kết nối với EDT. */
    public Connection moKetNoiRieng() throws SQLException {
        napDriver();
        Connection conn = DriverManager.getConnection(url, user, password);
        cauHinhLockTimeout(conn);
        return conn;
    }

    /** Giới hạn thời gian chờ khóa dòng tối đa 4 giây để tránh đứng hình khi SSMS hoặc quầy khác giữ lock. */
    private static void cauHinhLockTimeout(Connection conn) {
        if (conn == null) {
            return;
        }
        try (Statement st = conn.createStatement()) {
            st.execute("SET LOCK_TIMEOUT 4000");
        } catch (SQLException ignored) {
            // Bỏ qua nếu driver/CSDL không cho phép thiết lập LOCK_TIMEOUT
        }
    }

    /** Khôi phục autoCommit = true và isolation READ_COMMITTED sau khi kết thúc transaction. */
    public static void khoiPhucMacDinh(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            if (!conn.isClosed()) {
                if (!conn.getAutoCommit()) {
                    conn.setAutoCommit(true);
                }
                if (conn.getTransactionIsolation() != Connection.TRANSACTION_READ_COMMITTED) {
                    conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                }
            }
        } catch (SQLException ignored) {
            // Bỏ qua lỗi khi kết nối đã tự đóng trước bước khôi phục
        }
    }

    /** Rollback an toàn khi giao dịch lỗi, tránh che mất ngoại lệ gốc nếu kết nối đã đứt. */
    public static void rollbackAnToan(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            if (!conn.isClosed()) {
                conn.rollback();
            }
        } catch (SQLException ignored) {
            if (instance != null) {
                instance.dongKetNoi();
            }
        }
    }

    /** Đóng kết nối dùng chung (gọi khi đăng xuất hoặc thoát ứng dụng). */
    public synchronized void dongKetNoi() {
        if (ketNoi != null) {
            try {
                if (!ketNoi.isClosed()) {
                    ketNoi.close();
                }
            } catch (SQLException ignored) {
                // Bỏ qua lỗi đóng kết nối cũ
            } finally {
                ketNoi = null;
            }
        }
    }

    /**
     * Mở thử kết nối SQL Server với giới hạn thời gian ngắn (mặc định 3 giây) và giữ ấm kết nối nếu thành công.
     * Giúp màn hình Đăng nhập không bị treo khi SQL Server tắt và vào hệ thống ngay tức thì.
     */
    public synchronized boolean kiemTraKetNoi(int giayTimeout) {
        int giay = Math.max(1, giayTimeout);
        int timeoutCu = DriverManager.getLoginTimeout();
        try {
            napDriver();
            if (ketNoi != null && !ketNoi.isClosed() && ketNoi.isValid(1)) {
                return true;
            }
            DriverManager.setLoginTimeout(giay);
            // Chỉ rút ngắn loginTimeout khi kiểm tra đăng nhập; giữ nguyên socketTimeout của URL chính
            // để tránh các giao dịch thanh toán sau đó bị Read timed out do socketTimeout quá ngắn.
            String urlKiemTra = url.replaceAll("(?i)loginTimeout=\\d+", "loginTimeout=" + giay);
            ketNoi = DriverManager.getConnection(urlKiemTra, user, password);
            cauHinhLockTimeout(ketNoi);
            lanDungCuoiMs = System.currentTimeMillis();
            return ketNoi != null && !ketNoi.isClosed();
        } catch (SQLException ex) {
            ketNoi = null;
            return false;
        } finally {
            DriverManager.setLoginTimeout(timeoutCu);
        }
    }

    private void napDriver() throws SQLException {
        if (daNapDriver) {
            return;
        }
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            daNapDriver = true;
        } catch (ClassNotFoundException ex) {
            throw new SQLException(
                    "Thiếu thư viện Microsoft JDBC Driver (mssql-jdbc-*.jar trong thư mục lib).", ex);
        }
    }

    /**
     * Phat sinh ma tang dan tu SEQUENCE cua SQL Server theo dung database/QuanLyBanHang_GreenHome.sql.
     * Ho tro 3 tien to: KH (Seq_GH_KH), DH (Seq_GH_DH), HD (Seq_GH_HD).
     */
    public String phatSinhMaSequence(Connection conn, String tienTo) throws SQLException {
        String tenSequence;
        if ("KH".equals(tienTo)) {
            tenSequence = "dbo.Seq_GH_KH";
        } else if ("DH".equals(tienTo)) {
            tenSequence = "dbo.Seq_GH_DH";
        } else if ("HD".equals(tienTo)) {
            tenSequence = "dbo.Seq_GH_HD";
        } else {
            throw new IllegalArgumentException("Chỉ hỗ trợ phát sinh mã KH, DH hoặc HD.");
        }

        String sql = "SELECT NEXT VALUE FOR " + tenSequence;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (!rs.next()) {
                throw new SQLException("Không đọc được giá trị từ " + tenSequence);
            }
            long soThuTu = rs.getLong(1);
            if (soThuTu < 1 || soThuTu > 99_999_999L) {
                throw new SQLException("Đã hết khoảng mã " + tienTo + " + 8 chữ số.");
            }
            return tienTo + String.format(Locale.ROOT, "%08d", soThuTu);
        }
    }

    /**
     * Phat sinh ma tang dan tu SEQUENCE bang ket noi dung chung (tien dung khi tao ma hoa don moi).
     */
    public String phatSinhMaSequence(String tienTo) throws SQLException {
        Connection conn = getConnection();
        return phatSinhMaSequence(conn, tienTo);
    }

    /**
     * Chuyen doi ma loi SQL Server pho bien thanh thong bao tieng Viet de hieu.
     */
    public static String thongBaoLoiSQL(SQLException ex) {
        if (ex.getErrorCode() == 2601 || ex.getErrorCode() == 2627) {
            return "Mã, số điện thoại, CCCD hoặc tên đăng nhập đã tồn tại trong hệ thống.";
        }
        if (ex.getErrorCode() == 1205 || ex.getErrorCode() == 1222) {
            return "Dữ liệu đang được quầy khác xử lý. Vui lòng thử lại sau giây lát.";
        }
        String msg = ex.getMessage();
        if (msg != null && (msg.contains("Read timed out") || msg.contains("Connection reset") || msg.contains("closed"))) {
            // Tự hủy kết nối hỏng để thao tác kế tiếp tự mở lại kết nối mới sạch sẽ
            if (instance != null) {
                instance.dongKetNoi();
            }
            return "Kết nối SQL Server tạm thời chậm hoặc bị ngắt. Vui lòng thử lại thao tác vừa rồi.";
        }
        return "Lỗi thao tác SQL Server: " + msg;
    }
}
