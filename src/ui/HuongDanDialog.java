package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import ui.theme.UiTheme;

/**
 * Hop thoai Huong dan su dung theo tung man hinh va Bang phim tat toan he thong (F1 - Studio Light Mode).
 */
public final class HuongDanDialog {

    private HuongDanDialog() {
    }

    /** Tra ve danh sach phim tat he thong (phim, pham vi, mo ta). */
    public static List<String[]> danhSachPhimTat() {
        return List.of(
                new String[]{"F1", "Toàn hệ thống", "Mở hướng dẫn màn hình đang xem & bảng phím tắt"},
                new String[]{"Ctrl + 1 .. Ctrl + 9", "Toàn hệ thống", "Chuyển nhanh sang chức năng thứ 1..9 trên thanh Sidebar"},
                new String[]{"Ctrl + N", "Các màn hình quản lý", "Mở form thêm mới / phân công ca / tiếp nhận đổi trả"},
                new String[]{"Ctrl + F", "Tất cả màn hình danh sách", "Đưa nhanh con trỏ vào ô tìm kiếm hoặc ô quét mã vạch"},
                new String[]{"Enter", "Bán hàng & Khách hàng", "Quét mã SP tự động cộng +1 vào giỏ; Tìm chính xác KH theo SĐT 10 số"},
                new String[]{"F5", "Toàn hệ thống", "Làm mới (tải lại) dữ liệu mới nhất từ SQL Server"},
                new String[]{"Delete", "SP, TH, KM, Giỏ, Lịch", "Xóa dòng đang chọn hoặc hủy ca trực (khi không đặt trong ô nhập chữ)"},
                new String[]{"Ctrl + Z", "Sản phẩm & Lịch làm việc", "Hoàn tác thao tác sửa/xóa/đổi trạng thái SP hoặc hủy ca trực gần nhất (tối đa 20 bước)"},
                new String[]{"Ctrl + S hoặc F9", "Bán hàng", "Chuyển bước hoặc xác nhận thanh toán nhanh tại quầy"},
                new String[]{"Esc", "Hộp thoại hướng dẫn", "Đóng nhanh cửa sổ hướng dẫn"}
        );
    }

    /** Hien thi hop thoai huong dan thao tac va bang tong hop phim tat (F1). */
    public static void hienThi(Component parent, String tab) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(owner, "Hướng dẫn & Phím tắt — " + tab, Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(780, 580);
        dlg.setMinimumSize(new Dimension(640, 480));
        dlg.setLocationRelativeTo(parent);

        JPanel pnlGoc = new JPanel(new BorderLayout(0, 14));
        pnlGoc.setBackground(UiTheme.BG_APP);
        pnlGoc.setBorder(new EmptyBorder(18, 22, 16, 22));

        // Phan 1: Huong dan nghiep vu cua man hinh dang mo
        UiTheme.RoundedPanel pnlHuongDan = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlHuongDan.setLayout(new BorderLayout(0, 8));
        pnlHuongDan.setBorder(new EmptyBorder(14, 16, 14, 16));
        pnlHuongDan.add(UiTheme.taoNhan("1. Hướng dẫn quy trình màn hình: " + tab,
                14, Font.BOLD, UiTheme.BRAND_EMERALD_DARK), BorderLayout.NORTH);

        JTextArea txaHuongDan = new JTextArea(layNoiDung(tab));
        txaHuongDan.setEditable(false);
        txaHuongDan.setLineWrap(true);
        txaHuongDan.setWrapStyleWord(true);
        UiTheme.dinhDangTextArea(txaHuongDan);
        txaHuongDan.setCaretPosition(0);
        JScrollPane scrHD = UiTheme.bocScrollPane(txaHuongDan);
        scrHD.setPreferredSize(new Dimension(0, 150));
        pnlHuongDan.add(scrHD, BorderLayout.CENTER);

        // Phan 2: Bang phim tat he thong
        UiTheme.RoundedPanel pnlPhimTat = new UiTheme.RoundedPanel(UiTheme.BG_SURFACE, UiTheme.BORDER, 12);
        pnlPhimTat.setLayout(new BorderLayout(0, 8));
        pnlPhimTat.setBorder(new EmptyBorder(14, 16, 14, 16));
        pnlPhimTat.add(UiTheme.taoNhan("2. Bảng phím tắt thao tác nhanh toàn hệ thống",
                14, Font.BOLD, UiTheme.ACCENT_BLUE), BorderLayout.NORTH);

        DefaultTableModel mdlPhim = UiTheme.taoModelBang("Phím tắt", "Phạm vi", "Chức năng & Ý nghĩa");
        for (String[] dong : danhSachPhimTat()) {
            mdlPhim.addRow(dong);
        }
        JTable tblPhim = new JTable(mdlPhim);
        UiTheme.dinhDangBang(tblPhim);
        tblPhim.getColumnModel().getColumn(0).setPreferredWidth(145);
        tblPhim.getColumnModel().getColumn(1).setPreferredWidth(175);
        tblPhim.getColumnModel().getColumn(2).setPreferredWidth(400);
        pnlPhimTat.add(UiTheme.bocScrollPane(tblPhim), BorderLayout.CENTER);

        JPanel pnlGiua = new JPanel(new BorderLayout(0, 12));
        pnlGiua.setOpaque(false);
        pnlGiua.add(pnlHuongDan, BorderLayout.NORTH);
        pnlGiua.add(pnlPhimTat, BorderLayout.CENTER);
        pnlGoc.add(pnlGiua, BorderLayout.CENTER);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(UiTheme.taoNhan("Mẹo: Di chuột lên các nút chức năng để xem nhanh phím tắt.",
                12, Font.ITALIC, UiTheme.TEXT_MUTED));
        pnlNut.add(Box.createHorizontalStrut(12));
        JButton btnDong = UiTheme.taoNutChinh("Đóng (Esc)");
        btnDong.addActionListener(e -> dlg.dispose());
        pnlNut.add(btnDong);
        pnlGoc.add(pnlNut, BorderLayout.SOUTH);

        dlg.getRootPane().setDefaultButton(btnDong);
        dlg.getRootPane().registerKeyboardAction(e -> dlg.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dlg.setContentPane(pnlGoc);
        dlg.setVisible(true);
    }

    private static String layNoiDung(String tab) {
        return switch (tab) {
            case "Bán hàng" -> """
                • Bước 1 — Quét Mã sản phẩm & Serial/IMEI (Quy trình quét 2 lần):
                  - Lần 1 (Quét Mã SP, VD: SP0018): Hệ thống tự bật ngay màn hình danh sách sản phẩm và thêm sản phẩm vào danh sách mua.
                  - Lần 2 (Quét tem Serial/IMEI): Nhấn chọn dòng sản phẩm vừa thêm rồi quét tem nội bộ dạng MA_SP|SERIAL (VD: SP0018|SN-A1505VA-2601).
                  - Nếu mã SP trên tem khác mã SP đang chọn, hoặc tem thiếu mã SP, hệ thống từ chối và yêu cầu quét lại. Chỉ phần Serial được gán vào giỏ và lưu hóa đơn.
                  - Tem phải được dán đúng thiết bị; không xác minh được Serial nhà sản xuất nếu không có dữ liệu kho theo từng máy.
                  - Khi mua nhiều hơn 1 sản phẩm cùng loại (SL > 1):
                    + Cách 1 (Dropdown từng sản phẩm): Nhấn vào ký hiệu [+] trên dòng sản phẩm để xổ xuống từng máy (#1, #2, #3...) và nhấn chọn từng máy để quét hoặc xóa riêng Serial của máy đó.
                    + Cách 2 (Quét liên tiếp): Không nhấn dropdown mà chỉ nhấn chọn dòng sản phẩm, sau đó quét Serial liên tiếp nhiều lần cho đến khi đủ số lượng cần quét.
                  - Quét bằng Camera trực tiếp (hỗ trợ cả iOS & Android cắm cáp USB và Webcam laptop): Cắm cáp USB điện thoại (dùng Iriun Webcam / DroidCam / Camo miễn phí) hoặc dùng Webcam laptop, bấm nút [Quét Camera] ngay trên thanh quét. Cửa sổ Camera nổi tự chọn camera điện thoại, giơ mã QR/mã vạch vào khung xanh là tự trả mã lên thanh trên cùng và nhận diện vào danh sách trong 0.1 giây (cũng hỗ trợ máy quét mã vạch USB vật lý).
                • Bước 2 — Khách hàng & Khuyến mãi: Để trống để chọn mặc định Khách vãng lai (VL00000000); nhập SĐT 10 số để tìm khách thành viên, nhập Mã KM riêng (nếu có) và chọn dùng điểm tích lũy.
                • Thanh toán: Chọn Tiền mặt (bấm nhanh các nút mệnh giá +50k, +100k, +200k, +500k... hoặc nhập số tự phân tách hàng nghìn) hoặc Chuyển khoản (xác nhận đã nhận tiền), bấm [Xác nhận thanh toán] để xuất hóa đơn bán hàng (nhiều Serial cùng loại được phân cách bởi dấu phẩy).
                """;
            case "Hóa đơn" -> """
                • Tra cứu hóa đơn: Nhập Mã HĐ, SĐT hoặc tên khách hàng/nhân viên vào ô tìm kiếm (Ctrl + F).
                • Xem & In (JasperReports): Chọn dòng hóa đơn rồi bấm [Xem / In hóa đơn] (hoặc double-click) để mở bản xem trước A4 (tách VAT 10%, Serial/IMEI, thông tin thanh toán) và in trực tiếp.
                """;
            case "Khách hàng" -> """
                • Tra cứu chính xác theo SĐT: Nhập đúng 10 chữ số SĐT (bắt đầu bằng 0) vào ô tìm kiếm (Ctrl + F) hoặc nhập tên/mã KH.
                • Quản lý hồ sơ: Bấm [+ Thêm khách hàng] (Ctrl + N), [Sửa thông tin] hoặc [Xem lịch sử] để xem chi tiết hóa đơn & điểm tích lũy.
                """;
            case "Sản phẩm" -> """
                • Tồn kho trực quan: SP hết hàng hiện chữ đỏ, sắp hết hàng hiện chữ cam. Khi tồn khả dụng về 0 tự chuyển 'Hết hàng'; nhập thêm hàng tự chuyển lại 'Đang bán'.
                • Nhập Excel hàng loạt: Bấm [Nhập Excel] để nhập sản phẩm mới, cộng thêm tồn kho hoặc tải file Excel mẫu (.xlsx).
                • Thao tác nhanh: Ctrl + N (Thêm SP), Delete (Xóa), Ctrl + Z (Hoàn tác sửa/xóa/đổi trạng thái), F5 (Làm mới).
                """;
            case "Thương hiệu" -> """
                • Quản lý riêng danh mục hãng sản xuất: Ctrl + N để thêm mới (mã dạng TH001), chọn dòng để Sửa hoặc Delete để xóa (chỉ xóa khi chưa có sản phẩm tham chiếu).
                """;
            case "Khuyến mãi" -> """
                • Phân loại khuyến mãi (chức năng của Quản lý): Chọn 'Khuyến mãi chung' (tự động áp dụng) hoặc 'Khuyến mãi riêng' (đặt Mã áp dụng riêng như VIP2026 — chỉ khách có mã mới dùng được).
                • Điều kiện áp dụng: Thiết lập Đơn hàng tối thiểu (VNĐ) và tùy chọn 'Chỉ áp dụng cho khách hàng thành viên' (không áp dụng khách vãng lai).
                • Bộ tiêu chí chọn sản phẩm: Lọc nhanh sản phẩm theo Danh mục, Thương hiệu, Khoảng giá hoặc Tồn kho, rồi bấm [Áp dụng tiêu chí (Chọn tất cả khớp)].
                • Trạng thái khuyến mãi tự cập nhật theo thời gian thực; chương trình đã phát sinh hóa đơn không thể xóa.
                """;
            case "Đổi / trả" -> """
                • Bước 1 (NV bán hàng): Bấm [+ Tiếp nhận đổi / trả] (Ctrl + N), tìm hóa đơn gốc còn trong hạn 7 ngày bằng Mã HĐ hoặc SĐT.
                • Bước 2: Kiểm tra Serial/IMEI gốc, số lượng còn được trả, tình trạng hàng, xem trước tiền hoàn (DT-05) & điểm hoàn lại (TD-06 — chỉ hoàn lại điểm đã dùng khi duyệt hoàn tiền) rồi gửi duyệt.
                • Bước 3 (Quản lý): Bấm vào cột [Tình trạng SP] để sắp xếp hoặc lọc theo tình trạng; mở phiếu Chờ duyệt để [Phê duyệt] / [Từ chối] và bấm [In phiếu] để xem trước/in A4 bằng JasperReports.
                """;
            case "Lịch làm việc" -> """
                • Lưới lịch trực quan Thứ 2 → Chủ nhật × 2 ca cố định (Ca sáng 06:00–14:00, Ca tối 14:00–22:00), cột Hôm nay được tô nổi bật.
                • Quản lý bấm [+ Phân ca] ngay trong từng ô ngày/ca (hoặc Ctrl + N), bấm [×] trên thẻ nhân viên để hủy ca (tự chặn trùng ca / nhân viên nghỉ việc) và nhấn Ctrl + Z để hoàn tác ca vừa hủy. Nhân viên chỉ xem lịch cá nhân.
                """;
            case "Thống kê" -> """
                • Chọn khoảng Từ ngày – Đến ngày rồi bấm [Xem thống kê] hoặc [Tháng này]; chuyển qua lại các tab Doanh thu, Sản phẩm, Khách hàng, Đổi/trả để xem KPI, bảng chi tiết và biểu đồ cột trực quan.
                """;
            case "Nhân viên" -> """
                • Bấm [+ Thêm nhân viên] (Ctrl + N) để cấp hồ sơ và tài khoản đăng nhập (mật khẩu mặc định 123456).
                • Dùng [Sửa] hoặc [Khóa / Mở] để cập nhật trạng thái làm việc và quyền đăng nhập.
                """;
            default -> """
                • Tổng quan hiển thị doanh thu 7 ngày, tiền hoàn, doanh thu thuần, giao dịch gần đây, việc cần xử lý (phiếu đổi/trả chờ duyệt & sản phẩm sắp hết hàng) và lịch ca sắp tới.
                • Dùng thanh Sidebar bên trái hoặc phím Ctrl + 1 .. Ctrl + 9 để chuyển nhanh từng màn hình đơn chức năng. Nhấn F5 bất kỳ lúc nào để đồng bộ dữ liệu mới nhất từ SQL Server.
                """;
        };
    }
}
