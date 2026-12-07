package util;

import com.github.eduramiba.webcamcapture.drivers.NativeDriver;
import com.github.sarxos.webcam.Webcam;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tiện ích quản lý Camera (Webcam laptop hoặc điện thoại iOS/Android cắm cáp USB
 * qua Iriun Webcam / DroidCam / Camo) và giải mã QR/Barcode bằng ZXing.
 * Lớp tiện ích độc lập, không phụ thuộc UI hay CSDL.
 */
public final class MayQuetCamera {

    private static final List<String> TU_KHOA_CAMERA_DIEN_THOAI = List.of(
            "iriun", "droidcam", "camo", "epoccam", "ivcam", "usb video");

    private static final Map<DecodeHintType, Object> CAU_HINH_GIAI_MA = taoCauHinhGiaiMa();

    private static final ThreadLocal<MultiFormatReader> BO_DOC_THEO_LUONG = ThreadLocal.withInitial(() -> {
        MultiFormatReader reader = new MultiFormatReader();
        reader.setHints(CAU_HINH_GIAI_MA);
        return reader;
    });

    private static volatile boolean daKhoiTaoDriver = false;

    private MayQuetCamera() {
    }

    private static Map<DecodeHintType, Object> taoCauHinhGiaiMa() {
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(
                BarcodeFormat.QR_CODE,
                BarcodeFormat.CODE_128,
                BarcodeFormat.CODE_39,
                BarcodeFormat.EAN_13,
                BarcodeFormat.EAN_8,
                BarcodeFormat.UPC_A,
                BarcodeFormat.DATA_MATRIX,
                BarcodeFormat.ITF));
        return Collections.unmodifiableMap(hints);
    }

    /** Khởi tạo Native DirectShow driver 1 lần (tương thích Java 17 và camera ảo Iriun/DroidCam/Camo). */
    public static synchronized void khoiTaoDriver() {
        if (!daKhoiTaoDriver) {
            Webcam.setDriver(new NativeDriver(false, NativeDriver.WindowsBackend.DIRECTSHOW));
            daKhoiTaoDriver = true;
        }
    }

    /** Quét lại danh sách thiết bị Camera (hữu ích khi vừa cắm cáp USB điện thoại sau khi mở ứng dụng). */
    public static synchronized List<Webcam> lamMoiDanhSachCamera() {
        try {
            Webcam.setDriver(new NativeDriver(false, NativeDriver.WindowsBackend.DIRECTSHOW));
            daKhoiTaoDriver = true;
            return Webcam.getWebcams();
        } catch (Throwable ex) {
            return List.of();
        }
    }

    /** Lấy danh sách Camera đang sẵn sàng trên máy tính. */
    public static synchronized List<Webcam> layDanhSachCamera() {
        try {
            khoiTaoDriver();
            return Webcam.getWebcams();
        } catch (Throwable ex) {
            return List.of();
        }
    }

    /** Ưu tiên chọn camera điện thoại cắm dây (Iriun/DroidCam/Camo) nếu có; ngược lại chọn camera đầu tiên. */
    public static int timViTriCameraUuTien(List<Webcam> danhSach) {
        if (danhSach == null || danhSach.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < danhSach.size(); i++) {
            String ten = danhSach.get(i).getName().toLowerCase(Locale.ROOT);
            for (String tk : TU_KHOA_CAMERA_DIEN_THOAI) {
                if (ten.contains(tk)) {
                    return i;
                }
            }
        }
        return 0;
    }

    /** Chọn độ phân giải sắc nét và mượt nhất (ưu tiên 640x480..1280x720) mà thiết bị hỗ trợ. */
    public static Dimension chonDoPhanGiaiToiUu(Webcam webcam) {
        Dimension[] ds = webcam == null ? null : webcam.getViewSizes();
        if (ds == null || ds.length == 0) {
            return new Dimension(640, 480);
        }
        Dimension totNhat = null;
        for (Dimension d : ds) {
            if (d.width >= 640 && d.width <= 1280) {
                if (totNhat == null || d.width > totNhat.width) {
                    totNhat = d;
                }
            }
        }
        if (totNhat != null) {
            return totNhat;
        }
        // Nếu thiết bị không nằm trong [640..1280], chọn mức gần 640 nhất
        Dimension ganNhat = ds[0];
        int lechMin = Math.abs(ganNhat.width - 640);
        for (Dimension d : ds) {
            int lech = Math.abs(d.width - 640);
            if (lech < lechMin) {
                lechMin = lech;
                ganNhat = d;
            }
        }
        return ganNhat;
    }

    /**
     * Giải mã chuỗi QR/Barcode từ 1 khung hình camera (trả về null nếu khung hình chưa thấy mã).
     * Tự thu nhỏ khung hình 4K/FullHD về tối đa 960px để giải mã siêu nhanh (~10ms),
     * thử HybridBinarizer rồi dự phòng GlobalHistogramBinarizer để bắt tốt cả khi chói sáng.
     */
    public static String giaiMaHinhAnh(BufferedImage anh) {
        if (anh == null) {
            return null;
        }
        BufferedImage anhXuLy = thuNhoNeuQuaLon(anh, 960);
        LuminanceSource nguon = new BufferedImageLuminanceSource(anhXuLy);
        MultiFormatReader boDoc = BO_DOC_THEO_LUONG.get();

        String ketQua = thuGiaiMa(boDoc, new BinaryBitmap(new HybridBinarizer(nguon)));
        if (ketQua != null) {
            return ketQua;
        }
        return thuGiaiMa(boDoc, new BinaryBitmap(new GlobalHistogramBinarizer(nguon)));
    }

    private static BufferedImage thuNhoNeuQuaLon(BufferedImage goc, int chieuRongToiDa) {
        int w = goc.getWidth();
        int h = goc.getHeight();
        if (w <= chieuRongToiDa || w <= 0 || h <= 0) {
            return goc;
        }
        int hMoi = Math.max(1, (int) Math.round((double) h * chieuRongToiDa / w));
        BufferedImage ketQua = new BufferedImage(chieuRongToiDa, hMoi, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = ketQua.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(goc, 0, 0, chieuRongToiDa, hMoi, null);
        g2.dispose();
        return ketQua;
    }

    private static String thuGiaiMa(MultiFormatReader boDoc, BinaryBitmap bitmap) {
        try {
            Result res = boDoc.decodeWithState(bitmap);
            if (res != null && res.getText() != null && !res.getText().isBlank()) {
                return res.getText().trim();
            }
        } catch (NotFoundException ignored) {
            return null;
        } catch (RuntimeException ignored) {
            return null;
        } finally {
            boDoc.reset();
        }
        return null;
    }
}
