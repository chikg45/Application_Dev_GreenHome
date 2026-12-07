package dto;

import entity.KhachHang;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Đối tượng truyền trạng thái Giỏ hàng giữa 3 màn hình Bán hàng (Chọn SP -> Khách & KM -> Thanh toán).
 * Hỗ trợ quản lý Serial/IMEI theo từng đơn vị sản phẩm (Máy #1, Máy #2, Máy #3...) khi mua số lượng > 1.
 */
public class GioHangDTO {
    private final Map<String, Integer> soLuongMap = new LinkedHashMap<>();
    private final Map<String, String> serialMap = new LinkedHashMap<>();
    private final Map<String, List<String>> serialTheoMayMap = new LinkedHashMap<>();
    private KhachHang khachHang;
    private String maKhuyenMai = "";
    private boolean dungDiem;

    public Map<String, Integer> getSoLuongMap() {
        return soLuongMap;
    }

    public Map<String, String> getSerialMap() {
        return serialMap;
    }

    public boolean isRong() {
        return soLuongMap.isEmpty();
    }

    public int tongSoLuongSanPham() {
        int tong = 0;
        for (Integer sl : soLuongMap.values()) {
            tong += sl;
        }
        return tong;
    }

    public int laySoLuong(String maSP) {
        return soLuongMap.getOrDefault(maSP, 0);
    }

    /** Chỉ giảm tự động nếu không làm mất Serial đã quét. */
    public void datSoLuong(String maSP, int soLuong) {
        if (soLuong < 0) {
            throw new IllegalArgumentException("Số lượng không được âm.");
        }
        if (soLuong < laySoLuong(maSP) && canChonMayLoaiBo(maSP, soLuong)) {
            throw new IllegalArgumentException("Hãy chọn chính xác thiết bị cần loại bỏ để không mất Serial đã quét.");
        }
        if (soLuong == 0) {
            xoaMon(maSP);
            return;
        }
        soLuongMap.put(maSP, soLuong);
        dongBoKichThuocSlot(maSP, soLuong);
    }

    /** Có phải loại bỏ ít nhất một Serial đã quét khi giảm số lượng không? */
    public boolean canChonMayLoaiBo(String maSP, int soLuongMoi) {
        if (soLuongMoi < 0) {
            throw new IllegalArgumentException("Số lượng không được âm.");
        }
        return layDanhSachSerialTungMay(maSP).stream()
                .filter(s -> !s.isBlank()).count() > soLuongMoi;
    }

    /**
     * Giảm số lượng bằng danh sách vị trí máy được người dùng chọn.
     * Kiểm tra toàn bộ trước khi cập nhật, giữ nguyên thứ tự các máy còn lại.
     * Danh sách vị trí sử dụng chỉ số từ 0.
     */
    public void giamSoLuongTheoMay(String maSP, int soLuongMoi, List<Integer> viTriLoaiBo) {
        int soLuongCu = laySoLuong(maSP);
        if (soLuongMoi < 0 || soLuongMoi >= soLuongCu || viTriLoaiBo == null
                || viTriLoaiBo.size() != soLuongCu - soLuongMoi) {
            throw new IllegalArgumentException("Số thiết bị được chọn để loại bỏ phải đúng bằng số lượng giảm.");
        }
        boolean[] loaiBo = new boolean[soLuongCu];
        for (Integer viTri : viTriLoaiBo) {
            if (viTri == null || viTri < 0 || viTri >= soLuongCu || loaiBo[viTri]) {
                throw new IllegalArgumentException("Vị trí thiết bị cần loại bỏ không hợp lệ hoặc bị trùng.");
            }
            loaiBo[viTri] = true;
        }
        List<String> cu = layDanhSachSerialTungMay(maSP);
        List<String> conLai = new ArrayList<>(soLuongMoi);
        for (int i = 0; i < soLuongCu; i++) {
            if (!loaiBo[i]) {
                conLai.add(cu.get(i));
            }
        }
        if (soLuongMoi == 0) {
            xoaMon(maSP);
            return;
        }
        soLuongMap.put(maSP, soLuongMoi);
        serialTheoMayMap.put(maSP, conLai);
        capNhatChuoiSerialGop(maSP, conLai);
    }

    public void xoaMon(String maSP) {
        soLuongMap.remove(maSP);
        serialMap.remove(maSP);
        serialTheoMayMap.remove(maSP);
    }

    /** Chuỗi Serial/IMEI đã quét của sản phẩm, phân cách bởi dấu phẩy (VD: "SN1, SN2, SN3"). */
    public String laySerial(String maSP) {
        return serialMap.getOrDefault(maSP, "");
    }

    /** Đặt lại danh sách Serial từ chuỗi phân cách bằng dấu phẩy và đồng bộ vào từng ô máy. */
    public void datSerial(String maSP, String serial) {
        int sl = laySoLuong(maSP);
        List<String> dsNhap = new ArrayList<>();
        if (serial != null && !serial.trim().isEmpty()) {
            for (String phan : serial.split(",")) {
                String s = phan.trim();
                if (!s.isEmpty()) {
                    dsNhap.add(s);
                }
            }
        }
        if (sl <= 0) {
            if (dsNhap.isEmpty()) {
                serialMap.remove(maSP);
                serialTheoMayMap.remove(maSP);
            } else {
                serialMap.put(maSP, String.join(", ", dsNhap));
            }
            return;
        }
        List<String> slots = new ArrayList<>(sl);
        for (int i = 0; i < sl; i++) {
            slots.add(i < dsNhap.size() ? dsNhap.get(i) : "");
        }
        serialTheoMayMap.put(maSP, slots);
        capNhatChuoiSerialGop(maSP, slots);
    }

    /** Lấy danh sách các ô Serial theo từng máy (độ dài đúng bằng số lượng mua; ô chưa quét là ""). */
    public List<String> layDanhSachSerialTungMay(String maSP) {
        int sl = laySoLuong(maSP);
        if (sl <= 0) {
            return Collections.emptyList();
        }
        dongBoKichThuocSlot(maSP, sl);
        return Collections.unmodifiableList(serialTheoMayMap.get(maSP));
    }

    /** Lấy Serial của máy thứ (viTri + 1), trả về "" nếu máy đó chưa quét Serial. */
    public String laySerialTaiViTri(String maSP, int viTri) {
        List<String> slots = layDanhSachSerialTungMay(maSP);
        if (viTri < 0 || viTri >= slots.size()) {
            return "";
        }
        return slots.get(viTri);
    }

    /** Gán hoặc xóa Serial tại đúng vị trí máy thứ (viTri + 1) và tự đồng bộ chuỗi gộp phân cách dấu phẩy. */
    public void datSerialTaiViTri(String maSP, int viTri, String serial) {
        int sl = laySoLuong(maSP);
        if (sl <= 0 || viTri < 0 || viTri >= sl) {
            return;
        }
        dongBoKichThuocSlot(maSP, sl);
        List<String> slots = serialTheoMayMap.get(maSP);
        slots.set(viTri, serial == null ? "" : serial.trim());
        capNhatChuoiSerialGop(maSP, slots);
    }

    private void dongBoKichThuocSlot(String maSP, int soLuongMoi) {
        List<String> hienTai = serialTheoMayMap.computeIfAbsent(maSP, k -> new ArrayList<>());
        while (hienTai.size() < soLuongMoi) {
            hienTai.add("");
        }
        while (hienTai.size() > soLuongMoi) {
            int viTriRong = -1;
            for (int i = hienTai.size() - 1; i >= 0; i--) {
                if (hienTai.get(i).isBlank()) {
                    viTriRong = i;
                    break;
                }
            }
            if (viTriRong >= 0) {
                hienTai.remove(viTriRong);
            } else {
                hienTai.remove(hienTai.size() - 1);
            }
        }
        capNhatChuoiSerialGop(maSP, hienTai);
    }

    private void capNhatChuoiSerialGop(String maSP, List<String> slots) {
        List<String> daCo = new ArrayList<>();
        for (String s : slots) {
            if (s != null && !s.isBlank()) {
                daCo.add(s.trim());
            }
        }
        if (daCo.isEmpty()) {
            serialMap.remove(maSP);
        } else {
            serialMap.put(maSP, String.join(", ", daCo));
        }
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public void setKhachHang(KhachHang khachHang) {
        this.khachHang = khachHang;
        if (khachHang == null || khachHang.laKhachVangLai() || khachHang.getDiemTichLuy() <= 0) {
            this.dungDiem = false;
        }
    }

    public String getMaKhuyenMai() {
        return maKhuyenMai == null ? "" : maKhuyenMai;
    }

    public void setMaKhuyenMai(String maKhuyenMai) {
        this.maKhuyenMai = (maKhuyenMai == null) ? "" : maKhuyenMai.trim();
    }

    public boolean isDungDiem() {
        return dungDiem;
    }

    public void setDungDiem(boolean dungDiem) {
        this.dungDiem = dungDiem;
    }

    /** Xóa sạch giỏ hàng và đưa khách hàng về hồ sơ vãng lai mặc định. */
    public void xoaSach(KhachHang khachVangLai) {
        soLuongMap.clear();
        serialMap.clear();
        serialTheoMayMap.clear();
        maKhuyenMai = "";
        dungDiem = false;
        khachHang = khachVangLai;
    }
}
