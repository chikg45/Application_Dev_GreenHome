package util;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Quản lý ngăn xếp hoàn tác (Undo Stack) toàn cục cho phím tắt {@code Ctrl + Z}.
 * <p>
 * Lưu trữ tối đa {@value #GIOI_HAN_BUOC} thao tác gần nhất theo cơ chế vào sau ra trước (LIFO).
 * Lớp an toàn đa luồng ({@code synchronized}) để dùng chung xuyên suốt phiên làm việc.
 * </p>
 */
public class QuanLyHoanTac {

    /** Số lượng bước hoàn tác tối đa được lưu trong ngăn xếp. */
    public static final int GIOI_HAN_BUOC = 20;

    private static final QuanLyHoanTac INSTANCE = new QuanLyHoanTac();

    /**
     * Đại diện cho một bước thao tác đã thực hiện và có thể hoàn tác.
     */
    public static final class BuocHoanTac {
        private final String moTa;
        private final Runnable hanhDong;

        /**
         * Khởi tạo một bước hoàn tác mới.
         *
         * @param moTa     Mô tả ngắn gọn thao tác để hiển thị thông báo cho người dùng
         * @param hanhDong Đoạn xử lý khôi phục trạng thái dữ liệu và cập nhật lại giao diện
         * @throws NullPointerException nếu {@code moTa} hoặc {@code hanhDong} là {@code null}
         */
        public BuocHoanTac(String moTa, Runnable hanhDong) {
            this.moTa = Objects.requireNonNull(moTa, "Mô tả bước hoàn tác không được null");
            this.hanhDong = Objects.requireNonNull(hanhDong, "Hành động hoàn tác không được null");
        }

        /**
         * Lấy mô tả ngắn gọn của bước hoàn tác.
         *
         * @return Chuỗi mô tả thao tác
         */
        public String getMoTa() {
            return moTa;
        }

        /**
         * Lấy tác vụ khôi phục tương ứng với bước hoàn tác.
         *
         * @return Đối tượng {@link Runnable} thực thi khôi phục
         */
        public Runnable getHanhDong() {
            return hanhDong;
        }
    }

    private final Deque<BuocHoanTac> nganXep = new ArrayDeque<>(GIOI_HAN_BUOC);

    /**
     * Khởi tạo bộ quản lý hoàn tác độc lập (phục vụ kiểm thử đơn vị hoặc phiên cục bộ).
     */
    public QuanLyHoanTac() {
    }

    /**
     * Lấy thực thể dùng chung toàn cục của bộ quản lý hoàn tác.
     *
     * @return Thể hiện {@link QuanLyHoanTac} duy nhất của ứng dụng
     */
    public static QuanLyHoanTac getInstance() {
        return INSTANCE;
    }

    /**
     * Ghi nhận một thao tác mới vào đỉnh ngăn xếp hoàn tác.
     * <p>
     * Nếu số lượng bước hiện tại đã đạt {@value #GIOI_HAN_BUOC}, bước cũ nhất ở đáy ngăn xếp
     * sẽ tự động bị loại bỏ để nhường chỗ cho thao tác mới.
     * </p>
     *
     * @param moTa     Mô tả ngắn gọn thao tác (ví dụ: {@code "Sửa sản phẩm SP0001"})
     * @param hanhDong Logic khôi phục dữ liệu CSDL và làm mới giao diện
     * @throws NullPointerException nếu {@code moTa} hoặc {@code hanhDong} là {@code null}
     */
    public synchronized void ghiNhan(String moTa, Runnable hanhDong) {
        BuocHoanTac buocMoi = new BuocHoanTac(moTa, hanhDong);
        if (nganXep.size() >= GIOI_HAN_BUOC) {
            nganXep.removeLast();
        }
        nganXep.addFirst(buocMoi);
    }

    /**
     * Lấy thao tác gần nhất khỏi đỉnh ngăn xếp và thực thi khôi phục.
     *
     * @return Mô tả của bước vừa hoàn tác, hoặc {@code null} nếu ngăn xếp đang rỗng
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
     *
     * @return {@code true} nếu ngăn xếp có ít nhất 1 bước hoàn tác
     */
    public synchronized boolean coTheHoanTac() {
        return !nganXep.isEmpty();
    }

    /**
     * Xem trước mô tả của thao tác gần nhất mà không lấy ra khỏi ngăn xếp.
     *
     * @return Mô tả bước ở đỉnh ngăn xếp, hoặc {@code null} nếu ngăn xếp rỗng
     */
    public synchronized String xemBuocGanNhat() {
        BuocHoanTac buoc = nganXep.peekFirst();
        return buoc != null ? buoc.getMoTa() : null;
    }

    /**
     * Trả về số lượng bước đang lưu trong ngăn xếp.
     *
     * @return Số bước hoàn tác hiện có (từ {@code 0} đến {@value #GIOI_HAN_BUOC})
     */
    public synchronized int soBuoc() {
        return nganXep.size();
    }

    /**
     * Xóa toàn bộ lịch sử hoàn tác (dùng khi đăng xuất hoặc khởi tạo lại phiên làm việc).
     */
    public synchronized void xoaTatCa() {
        nganXep.clear();
    }
}