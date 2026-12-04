package dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Goi du lieu ban hang va doi/tra lay tu CSDL de thong ke.
 */
public class DuLieuThongKeDTO {
    private List<DongBanThongKeDTO> danhSachBan;
    private List<PhieuTraThongKeDTO> danhSachTra;

    public DuLieuThongKeDTO(List<DongBanThongKeDTO> danhSachBan, List<PhieuTraThongKeDTO> danhSachTra) {
        this.danhSachBan = new ArrayList<>(danhSachBan);
        this.danhSachTra = new ArrayList<>(danhSachTra);
    }

    public List<DongBanThongKeDTO> getDanhSachBan() {
        return new ArrayList<>(danhSachBan);
    }

    public List<PhieuTraThongKeDTO> getDanhSachTra() {
        return new ArrayList<>(danhSachTra);
    }
}
