package ui.theme;

import java.awt.Color;

/**
 * Bang mau va hang so Studio Light Mode chuan Green Home (tuong phan WCAG >= 4.5:1).
 */
public final class LightTheme {

    // Nen chinh & be mat sang
    public static final Color BG_MAIN = new Color(0xF8, 0xFA, 0xFC);
    public static final Color BG_SIDEBAR = new Color(0xFF, 0xFF, 0xFF);
    public static final Color BG_CARD = new Color(0xFF, 0xFF, 0xFF);
    public static final Color BG_SURFACE = BG_CARD;
    public static final Color BG_HEADER = new Color(0xF1, 0xF5, 0xF9);
    public static final Color BG_SURFACE_ALT = BG_HEADER;
    public static final Color BG_ROW_ALT = new Color(0xF8, 0xFA, 0xFC);
    public static final Color BG_INPUT = new Color(0xFF, 0xFF, 0xFF);

    // Duong vien
    public static final Color BORDER = new Color(0xE2, 0xE8, 0xF0);
    public static final Color BORDER_INPUT = new Color(0xCB, 0xD5, 0xE1);
    public static final Color BORDER_FOCUS = new Color(0x25, 0x63, 0xEB);

    // Chu & phan cap noi dung
    public static final Color TEXT_PRIMARY = new Color(0x0F, 0x17, 0x2A);
    public static final Color TEXT_HEADER = new Color(0x33, 0x41, 0x55);
    public static final Color TEXT_MUTED = new Color(0x47, 0x55, 0x69);
    public static final Color TEXT_SUBTLE = new Color(0x64, 0x74, 0x8B);
    public static final Color WHITE = new Color(0xFF, 0xFF, 0xFF);
    public static final String HEX_TEXT_SUBTLE = "#64748B";

    // Mau thuong hieu & trang thai
    public static final Color PRIMARY_BLUE = new Color(0x25, 0x63, 0xEB);
    public static final Color PRIMARY_BLUE_HOVER = new Color(0x1D, 0x4E, 0xD8);
    public static final Color BRAND_EMERALD = new Color(0x05, 0x96, 0x69);
    public static final Color BRAND_EMERALD_DARK = new Color(0x04, 0x78, 0x57);
    public static final Color BRAND_EMERALD_SOFT = new Color(0xEC, 0xFD, 0xF5);
    public static final Color SUCCESS_GREEN = new Color(0x16, 0xA3, 0x4A);
    public static final Color SUCCESS_GREEN_HOVER = new Color(0x15, 0x80, 0x3D);
    public static final Color WARN_AMBER = new Color(0xD9, 0x77, 0x06);
    public static final Color WARN_AMBER_TEXT = new Color(0xB4, 0x53, 0x09);
    public static final Color WARN_AMBER_SOFT = new Color(0xFF, 0xFB, 0xEB);
    public static final Color DANGER_RED = new Color(0xDC, 0x26, 0x26);
    public static final Color DANGER_RED_HOVER = new Color(0xB9, 0x1C, 0x1C);

    // Thanh dieu huong ben trai
    public static final Color SIDEBAR_ACTIVE_BG = new Color(0xEC, 0xFD, 0xF5);
    public static final Color SIDEBAR_ACTIVE_TEXT = new Color(0x04, 0x78, 0x57);
    public static final Color SIDEBAR_ACTIVE_ACCENT = new Color(0x05, 0x96, 0x69);
    public static final Color SIDEBAR_HOVER_BG = new Color(0xF8, 0xFA, 0xFC);

    // Bang du lieu (mau chon dac khong alpha)
    public static final Color TABLE_SELECT_BG = new Color(0xDB, 0xEA, 0xFE);
    public static final Color TABLE_SELECT_FG = new Color(0x1E, 0x3A, 0x8A);

    // Nut bam & huy hieu
    public static final Color BTN_SECONDARY_BG = new Color(0xFF, 0xFF, 0xFF);
    public static final Color BTN_SECONDARY_HOVER = new Color(0xF1, 0xF5, 0xF9);
    public static final Color BTN_DISABLED_BG = new Color(0xE2, 0xE8, 0xF0);
    public static final Color BTN_DISABLED_FG = new Color(0x64, 0x74, 0x8B);

    public static final Color GUIDE_BTN_BG = new Color(0xF1, 0xF5, 0xF9);
    public static final Color GUIDE_BTN_HOVER = new Color(0xE2, 0xE8, 0xF0);
    public static final Color GUIDE_BTN_TEXT = new Color(0x1E, 0x40, 0xAF);
    public static final Color GUIDE_BTN_BORDER = new Color(0xCB, 0xD5, 0xE1);

    public static final Color DATE_BADGE_BG = new Color(0xEF, 0xF6, 0xFF);
    public static final Color DATE_BADGE_FG = new Color(0x1D, 0x4E, 0xD8);
    public static final Color DATE_BADGE_BORDER = new Color(0xBF, 0xDB, 0xFE);

    // Font chu chuan
    public static final String FONT_NAME = "Segoe UI";

    private LightTheme() {
    }
}
