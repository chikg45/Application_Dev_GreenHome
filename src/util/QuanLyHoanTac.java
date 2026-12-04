package util;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Quản lý ngăn xếp hoàn tác (Undo Stack) toàn cục cho phím tắt Ctrl + Z.
 * Lưu tối đa 20 thao tác gần nhất theo cơ chế LIFO.
 */
public class QuanLyHoanTac {

    public static final int GIOI_HAN_BUOC = 20;

    private static final QuanLyHoanTac INSTANCE = new QuanLyHoanTac();

    /**
     * Đại diện cho một bước thao tác có thể hoàn tác.
     */
    public static final class BuocHoanTac {
        private final String moTa;
        private final Runnable hanhDong;

        public BuocHoanTac(String moTa, Runnable hanhDong) {
            this.moTa = Objects.requireNonNull(moTa, "Mô tả bước hoàn tác không được null");
            this.hanhDong = Objects.requireNonNull(hanhDong, "Hành động hoàn tác không được null");
        }

        public String getMoTa() {
            return moTa;
        }

        public Runnable getHanhDong() {
            return hanhDong;
        }
    }

    private final Deque<BuocHoanTac> nganXep = new ArrayDeque<>(GIOI_HAN_BUOC);

    public QuanLyHoanTac() {
    }

    public static QuanLyHoanTac getInstance() {
        return INSTANCE;
    }

    /**
     * Ghi nhận một thao tác mới vào đỉnh ngăn xếp hoàn tác.
     * Nếu vượt quá 20 bước, bước cũ nhất ở đáy ngăn xếp sẽ tự động bị loại bỏ.
     *
     * @param moTa     Mô tả ngắn gọn thao tác (ví dụ: "Sửa sản phẩm SP001")
     * @param hanhDong Logic khôi phục dữ liệu CSDL và cập nhật lại giao diện
     */
    public synchronized void ghiNhan(String moTa, Runnable hanhDong) {
        if (nganXep.size() >= GIOI_HAN_BUOC) {
            nganXep.removeLast();
        }
        nganXep.addFirst(new BuocHoanTac(moTa, hanhDong));
    }

    /**
     * Thực thi hoàn tác bước gần nhất.
     *
     * @return Mô tả của bước vừa hoàn tác, hoặc {@code null} nếu ngăn xếp rỗng
     */
    public synchronized String hoanTac() {
        if (nganXep.isEmpty()) {
            return null;
        }
        BuocHoanTac buoc = nganXep.removeFirst();
        buoc.getHanhDong().run();
        return buoc.getMoTa();
    }

    /**
     * Kiểm tra còn thao tác nào trong ngăn xếp để hoàn tác hay không.
     */
    public synchronized boolean coTheHoanTac() {
        return !nganXep.isEmpty();
    }

    /**
     * Xem mô tả của thao tác gần nhất mà không lấy ra khỏi ngăn xếp.
     */
    public synchronized String xemBuocGanNhat() {
        BuocHoanTac buoc = nganXep.peekFirst();
        return buoc != null ? buoc.getMoTa() : null;
    }

    /**
     * Trả về số lượng bước đang lưu trong ngăn xếp.
     */
    public synchronized int soBuoc() {
        return nganXep.size();
    }

    /**
     * Xóa toàn bộ lịch sử hoàn tác (dùng khi đăng xuất hoặc làm mới phiên làm việc).
     */
    public synchronized void xoaTatCa() {
        nganXep.clear();
    }
}