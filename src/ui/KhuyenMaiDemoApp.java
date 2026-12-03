package ui;

import entity.NhanVien;
import entity.TaiKhoan;
import enums.VaiTro;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import util.PhienDangNhap;

/**
 * Điểm chạy demo độc lập phân hệ Quản lý Khuyến mãi (UC006).
 * Cho phép chạy thử ngay 2 vai trò Quản lý (full CRUD) và Nhân viên bán hàng (chỉ xem)
 * để các thành viên trong nhóm tham khảo kiến trúc 3 tầng chuẩn UI -> BUS -> DAO.
 */
public final class KhuyenMaiDemoApp {

    private KhuyenMaiDemoApp() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Object[] luaChon = {"Quản lý (NV0001 - Full quyền)", "Nhân viên bán hàng (NV0002 - Chỉ xem)"};
            int chon = JOptionPane.showOptionDialog(
                    null,
                    "Chọn vai trò để chạy demo phân hệ Quản lý Khuyến mãi (UC006):",
                    "Green Home — Demo Khuyến mãi",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    luaChon,
                    luaChon[0]);
            if (chon < 0) {
                return;
            }

            boolean laQuanLy = (chon == 0);
            khoiTaoPhienDemo(laQuanLy);

            JFrame frame = new JFrame("Green Home — Phân hệ Quản lý Khuyến mãi ("
                    + (laQuanLy ? "Quản lý" : "Nhân viên bán hàng") + ")");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1280, 800);
            frame.setMinimumSize(new Dimension(1000, 640));
            frame.setLocationRelativeTo(null);
            frame.setContentPane(new KhuyenMaiPanel(laQuanLy));
            frame.setVisible(true);
        });
    }

    private static void khoiTaoPhienDemo(boolean laQuanLy) {
        NhanVien nv = new NhanVien();
        nv.setMaNV(laQuanLy ? "NV0001" : "NV0002");
        nv.setHoTen(laQuanLy ? "Trần Minh Quân" : "Nguyễn Thành Tài");
        nv.setDangLamViec(true);

        TaiKhoan tk = new TaiKhoan();
        tk.setMaTK(laQuanLy ? "TK0001" : "TK0002");
        tk.setTenDangNhap(laQuanLy ? "quanly" : "banhang");
        tk.setVaiTro(laQuanLy ? VaiTro.QUAN_LY : VaiTro.NHAN_VIEN_BAN_HANG);
        tk.setDangHoatDong(true);
        tk.setNhanVien(nv);
        nv.setTaiKhoan(tk);

        PhienDangNhap.batDau(nv);
    }
}
