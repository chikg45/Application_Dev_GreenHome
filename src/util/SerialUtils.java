package util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Tiện ích chuẩn hóa và kiểm tra Serial/IMEI theo từng thiết bị trong nghiệp vụ đổi/trả. */
public final class SerialUtils {

    private SerialUtils() {
    }

    /** Tách danh sách Serial được lưu bằng dấu phẩy, chấm phẩy, xuống dòng hoặc dấu |. */
    public static List<String> tachDanhSach(String chuoiSerial) {
        List<String> ketQua = new ArrayList<>();
        if (chuoiSerial == null || chuoiSerial.trim().isEmpty()) {
            return ketQua;
        }
        for (String phan : chuoiSerial.split("[,;|\\r\\n]+")) {
            String serial = phan == null ? "" : phan.trim();
            if (!serial.isEmpty()) {
                ketQua.add(serial);
            }
        }
        return ketQua;
    }

    public static String thongBaoSerialDaBan(String serial, String maHD) {
        return "Serial/IMEI [" + serial + "] đã được bán trong hóa đơn " + maHD
                + ". Không thể bán lại. Vui lòng nhập hoặc quét Serial/IMEI mới.";
    }

    /** Chuẩn hóa để so sánh Serial không phân biệt chữ hoa/chữ thường. */
    public static String chuanHoa(String serial) {
        return serial == null ? "" : serial.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Trả về thông báo lỗi hoặc null nếu danh sách Serial chọn đổi/trả hợp lệ.
     * Lịch sử cũ lưu toàn bộ Serial gốc thay vì Serial thực tế được trả sẽ bị khóa an toàn,
     * vì hệ thống không thể suy đoán thiết bị nào đã được tiếp nhận trước đó.
     */
    public static String loiKiemTraDoiTra(String serialGocRaw, int soLuongGoc,
                                           List<String> serialChon,
                                           List<String> serialDaYeuCau,
                                           boolean lichSuKhongRoRang) {
        if (lichSuKhongRoRang) {
            return "Có phiếu đổi/trả trước đây chưa ghi nhận Serial riêng cho từng thiết bị. "
                    + "Vui lòng đối chiếu phiếu cũ với Quản lý trước khi tiếp tục để tránh đổi/trả trùng.";
        }

        List<String> serialGoc = tachDanhSach(serialGocRaw);
        if (soLuongGoc <= 0 || serialGoc.size() != soLuongGoc) {
            return "Hóa đơn gốc chưa lưu đủ Serial/IMEI riêng cho từng thiết bị; "
                    + "không thể xác định chính xác máy cần đổi/trả.";
        }

        Set<String> tapSerialGoc = new HashSet<>();
        for (String serial : serialGoc) {
            String normalized = chuanHoa(serial);
            if (normalized.isEmpty() || !tapSerialGoc.add(normalized)) {
                return "Danh sách Serial/IMEI trên hóa đơn có dữ liệu trống hoặc trùng lặp. "
                        + "Vui lòng kiểm tra hóa đơn gốc.";
            }
        }

        Set<String> tapSerialDaYeuCau = new HashSet<>();
        if (serialDaYeuCau != null) {
            for (String serial : serialDaYeuCau) {
                String normalized = chuanHoa(serial);
                if (normalized.isEmpty() || !tapSerialGoc.contains(normalized)
                        || !tapSerialDaYeuCau.add(normalized)) {
                    return "Lịch sử đổi/trả có Serial không hợp lệ hoặc bị trùng. "
                            + "Vui lòng nhờ Quản lý kiểm tra trước khi tiếp tục.";
                }
            }
        }

        if (serialChon == null || serialChon.isEmpty()) {
            return "Vui lòng chọn ít nhất một Serial/IMEI cụ thể của thiết bị cần đổi/trả.";
        }
        if (serialChon.size() > soLuongGoc - tapSerialDaYeuCau.size()) {
            return "Số thiết bị chọn đổi/trả vượt số lượng Serial còn được phép.";
        }

        Set<String> tapSerialChon = new HashSet<>();
        for (String serial : serialChon) {
            String normalized = chuanHoa(serial);
            if (normalized.isEmpty()) {
                return "Serial/IMEI được chọn không được để trống.";
            }
            if (!tapSerialGoc.contains(normalized)) {
                return "Serial/IMEI " + serial + " không thuộc dòng sản phẩm trên hóa đơn gốc.";
            }
            if (!tapSerialChon.add(normalized)) {
                return "Serial/IMEI " + serial + " đang được chọn nhiều lần.";
            }
            if (tapSerialDaYeuCau.contains(normalized)) {
                return "Serial/IMEI " + serial + " đã có phiếu đổi/trả Chờ duyệt hoặc Đã duyệt.";
            }
        }

        if (String.join(", ", serialChon).length() > 500) {
            return "Danh sách Serial được chọn vượt giới hạn lưu trữ 500 ký tự của CSDL.";
        }
        return null;
    }
}
