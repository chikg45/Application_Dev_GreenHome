package ui.theme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.text.Collator;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collection;
import java.util.Comparator;
import java.util.Locale;
import java.util.TreeSet;
import java.awt.FlowLayout;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Bo mau sac, font chu va ham tao component Java Swing dung chung cho Green Home (Studio Light Mode).
 */
public final class UiTheme {

    // Bảng màu Studio Light Mode chuẩn Green Home (tương phản WCAG >= 4.5:1)
    public static final Color BG_APP = new Color(0xF8, 0xFA, 0xFC);
    public static final Color BG_SIDEBAR = new Color(0xFF, 0xFF, 0xFF);
    public static final Color BG_SURFACE = new Color(0xFF, 0xFF, 0xFF);
    public static final Color BG_SURFACE_ALT = new Color(0xF1, 0xF5, 0xF9);
    public static final Color BG_HEADER = new Color(0xF1, 0xF5, 0xF9);
    public static final Color BG_ROW_ALT = new Color(0xF8, 0xFA, 0xFC);
    public static final Color BG_ROW_SELECTED = new Color(0xDB, 0xEA, 0xFE);
    public static final Color TEXT_ROW_SELECTED = new Color(0x1E, 0x3A, 0x8A);
    public static final Color BG_INPUT = new Color(0xFF, 0xFF, 0xFF);

    public static final Color BORDER = new Color(0xE2, 0xE8, 0xF0);
    public static final Color BORDER_INPUT = new Color(0xCB, 0xD5, 0xE1);
    public static final Color BORDER_FOCUS = new Color(0x25, 0x63, 0xEB);

    public static final Color BRAND_EMERALD = new Color(0x05, 0x96, 0x69);
    public static final Color BRAND_EMERALD_DARK = new Color(0x04, 0x78, 0x57);
    public static final Color BRAND_EMERALD_SOFT = new Color(0xEC, 0xFD, 0xF5);
    public static final Color ACCENT_BLUE = new Color(0x25, 0x63, 0xEB);
    public static final Color ACCENT_BLUE_HOVER = new Color(0x1D, 0x4E, 0xD8);
    public static final Color SUCCESS_GREEN = new Color(0x16, 0xA3, 0x4A);
    public static final Color SUCCESS_GREEN_HOVER = new Color(0x15, 0x80, 0x3D);
    public static final Color WARN_AMBER = new Color(0xD9, 0x77, 0x06);
    public static final Color WARN_AMBER_TEXT = new Color(0xB4, 0x53, 0x09);
    public static final Color WARN_AMBER_SOFT = new Color(0xFF, 0xFB, 0xEB);
    public static final Color DANGER_RED = new Color(0xDC, 0x26, 0x26);
    public static final Color DANGER_RED_HOVER = new Color(0xB9, 0x1C, 0x1C);

    public static final Color TEXT_PRIMARY = new Color(0x0F, 0x17, 0x2A);
    public static final Color TEXT_HEADER = new Color(0x33, 0x41, 0x55);
    public static final Color TEXT_MUTED = new Color(0x47, 0x55, 0x69);
    public static final Color TEXT_SUBTLE = new Color(0x64, 0x74, 0x8B);
    public static final Color WHITE = new Color(0xFF, 0xFF, 0xFF);

    public static final Color SIDEBAR_ACTIVE_BG = new Color(0xEC, 0xFD, 0xF5);
    public static final Color SIDEBAR_ACTIVE_TEXT = new Color(0x04, 0x78, 0x57);
    public static final Color SIDEBAR_ACTIVE_ACCENT = new Color(0x05, 0x96, 0x69);
    public static final Color SIDEBAR_HOVER_BG = new Color(0xF8, 0xFA, 0xFC);

    public static final Color BTN_SECONDARY_BG = new Color(0xFF, 0xFF, 0xFF);
    public static final Color BTN_SECONDARY_HOVER = new Color(0xF1, 0xF5, 0xF9);
    public static final Color BTN_DISABLED_BG = new Color(0xE2, 0xE8, 0xF0);

    public static final Color GUIDE_BTN_BG = new Color(0xF1, 0xF5, 0xF9);
    public static final Color GUIDE_BTN_HOVER = new Color(0xE2, 0xE8, 0xF0);
    public static final Color GUIDE_BTN_TEXT = new Color(0x1E, 0x40, 0xAF);
    public static final Color GUIDE_BTN_BORDER = new Color(0xCB, 0xD5, 0xE1);

    public static final Color DATE_BADGE_BG = new Color(0xEF, 0xF6, 0xFF);
    public static final Color DATE_BADGE_FG = new Color(0x1D, 0x4E, 0xD8);
    public static final Color DATE_BADGE_BORDER = new Color(0xBF, 0xDB, 0xFE);

    public static final String FONT_NAME = "Segoe UI";
    public static final String HEX_TEXT_SUBTLE = "#64748B";

    private UiTheme() {
    }

    public static Font font(int size, int style) {
        return new Font(FONT_NAME, style, size);
    }

    public static JLabel taoNhan(String text, int size, int style, Color color) {
        JLabel lbl = new JLabel(text) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(d.width + 12, d.height);
            }
        };
        lbl.setFont(font(size, style));
        lbl.setForeground(color);
        return lbl;
    }

    public static JLabel taoNhanTrai(String text, int size, int style, Color color) {
        JLabel lbl = taoNhan(text, size, style, color);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    public static JPanel taoBoxDoc() {
        JPanel pnl = new JPanel();
        pnl.setOpaque(false);
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        return pnl;
    }

    /** Tao DefaultTableModel chi doc (khong cho sua truc tiep tren o bang). */
    public static DefaultTableModel taoModelBang(String... cot) {
        return new DefaultTableModel(cot, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Gan su kien lang nghe moi khi noi dung JTextField thay doi. */
    public static void khiThayDoiText(JTextField txt, Runnable hanhDong) {
        txt.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { hanhDong.run(); }
            @Override public void removeUpdate(DocumentEvent e) { hanhDong.run(); }
            @Override public void changedUpdate(DocumentEvent e) { hanhDong.run(); }
        });
    }

    /** Tao nut chinh (#2563EB). */
    public static JButton taoNutChinh(String text) {
        return taoNut(text, null, ACCENT_BLUE, ACCENT_BLUE_HOVER, WHITE, null);
    }

    /** Tao nut chinh kem icon. */
    public static JButton taoNutChinh(String text, Icon icon) {
        return taoNut(text, icon, ACCENT_BLUE, ACCENT_BLUE_HOVER, WHITE, null);
    }

    /** Tao nut phu (nen trang #FFFFFF, vien #CBD5E1, chu #0F172A). */
    public static JButton taoNutPhu(String text) {
        return taoNut(text, null, BTN_SECONDARY_BG, BTN_SECONDARY_HOVER,
                TEXT_PRIMARY, BORDER_INPUT);
    }

    /** Tao nut phu nho cho goc card. */
    public static JButton taoNutNho(String text, Icon icon) {
        JButton btn = taoNut(text, icon, BTN_SECONDARY_BG, BTN_SECONDARY_HOVER,
                TEXT_HEADER, BORDER_INPUT);
        btn.setFont(font(12, Font.BOLD));
        btn.setBorder(new EmptyBorder(6, 10, 6, 10));
        return btn;
    }

    /** Tao nut hanh dong nguy hiem (#DC2626). */
    public static JButton taoNutNguyHiem(String text) {
        return taoNut(text, null, DANGER_RED, DANGER_RED_HOVER, WHITE, null);
    }

    /** Tao nut xac nhan tich cuc (#16A34A). */
    public static JButton taoNutXanhLa(String text) {
        return taoNut(text, null, SUCCESS_GREEN, SUCCESS_GREEN_HOVER, WHITE, null);
    }

    private static JButton taoNut(String text, Icon icon, Color nen, Color nenHover, Color chu, Color vien) {
        JButton btn = new JButton(text, icon) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = isEnabled() ? getBackground() : BTN_DISABLED_BG;
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                if (vien != null) {
                    g2.setColor(isEnabled() ? vien : BORDER);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(font(13, Font.BOLD));
        btn.setForeground(chu);
        btn.setBackground(nen);
        btn.setIconTextGap(6);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 15, 8, 15));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(nenHover);
                    btn.repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(nen);
                btn.repaint();
            }
        });
        return btn;
    }

    /** Tao nut Huong dan o footer sidebar (nen #F1F5F9, chu #1E40AF, vien #CBD5E1). */
    public static JPanel taoFooterGuideButton(String text, Icon icon, Runnable action) {
        RoundedPanel pnlRow = new RoundedPanel(GUIDE_BTN_BG, GUIDE_BTN_BORDER, 10);
        pnlRow.setLayout(new BorderLayout());
        pnlRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        JButton btn = new JButton(text, icon);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setIconTextGap(10);
        btn.setFont(font(12, Font.BOLD));
        btn.setForeground(GUIDE_BTN_TEXT);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 10, 8, 8));
        btn.addActionListener(e -> action.run());
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                pnlRow.setNen(GUIDE_BTN_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                pnlRow.setNen(GUIDE_BTN_BG);
            }
        });

        pnlRow.add(btn, BorderLayout.CENTER);
        return pnlRow;
    }

    /** Tao o thong bao / ghi chu sang dep (#F1F5F9, chu #1E40AF, vien #CBD5E1). */
    public static JPanel taoOThongBao(String noiDung) {
        RoundedPanel pnl = new RoundedPanel(GUIDE_BTN_BG, GUIDE_BTN_BORDER, 10);
        pnl.setLayout(new BorderLayout());
        pnl.setBorder(new EmptyBorder(10, 14, 10, 14));
        pnl.add(taoNhan(noiDung, 12, Font.PLAIN, GUIDE_BTN_TEXT), BorderLayout.CENTER);
        return pnl;
    }

    /** Dinh dang o nhap lieu chuan Studio Light Mode co vong focus xanh. */
    public static void dinhDangInput(JTextField txt) {
        txt.setBackground(BG_INPUT);
        txt.setForeground(TEXT_PRIMARY);
        txt.setCaretColor(TEXT_PRIMARY);
        txt.setSelectionColor(BG_ROW_SELECTED);
        txt.setSelectedTextColor(TEXT_ROW_SELECTED);
        txt.setFont(font(13, Font.PLAIN));
        CompoundBorder vienMacDinh = new CompoundBorder(
                new LineBorder(BORDER_INPUT, 1, true), new EmptyBorder(7, 11, 7, 11));
        CompoundBorder vienFocus = new CompoundBorder(
                new LineBorder(BORDER_FOCUS, 2, true), new EmptyBorder(6, 10, 6, 10));
        txt.putClientProperty("greenhome.vienMacDinh", vienMacDinh);
        txt.putClientProperty("greenhome.vienFocus", vienFocus);
        txt.setBorder(vienMacDinh);
        txt.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (!Boolean.TRUE.equals(txt.getClientProperty("greenhome.hasError"))) {
                    txt.setBorder(vienFocus);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (!Boolean.TRUE.equals(txt.getClientProperty("greenhome.hasError"))) {
                    txt.setBorder(vienMacDinh);
                }
            }
        });
    }

    /** Hien thi hoac xoa trang thai loi truc tiep tren o nhap va nhan dau *. */
    public static void datTrangThaiLoi(JTextField txt, JLabel lblNhan, String nhanGoc, String thongBaoLoi) {
        boolean coLoi = (thongBaoLoi != null && !thongBaoLoi.isBlank());
        txt.putClientProperty("greenhome.hasError", coLoi);
        if (coLoi) {
            txt.setBorder(new CompoundBorder(
                    new LineBorder(DANGER_RED, 2, true), new EmptyBorder(6, 10, 6, 10)));
            txt.setToolTipText(thongBaoLoi);
            if (lblNhan != null) {
                String textLoi = nhanGoc.contains("*")
                        ? nhanGoc + " (" + thongBaoLoi + ")"
                        : nhanGoc + " * (" + thongBaoLoi + ")";
                lblNhan.setText(textLoi);
                lblNhan.setForeground(DANGER_RED);
            }
        } else {
            Object border = txt.isFocusOwner()
                    ? txt.getClientProperty("greenhome.vienFocus")
                    : txt.getClientProperty("greenhome.vienMacDinh");
            if (border instanceof javax.swing.border.Border b) {
                txt.setBorder(b);
            }
            txt.setToolTipText(null);
            if (lblNhan != null) {
                lblNhan.setText(nhanGoc);
                lblNhan.setForeground(TEXT_MUTED);
            }
        }
    }

    /** Chan nhap ky tu khong phai so va gioi han do dai toi da (0 = khong gioi han). */
    public static void chiChoNhapSo(JTextField txt, int maxLength) {
        if (!(txt.getDocument() instanceof AbstractDocument doc)) {
            return;
        }
        doc.setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                replace(fb, offset, 0, string, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                String incoming = (text == null) ? "" : text;
                if (!incoming.chars().allMatch(Character::isDigit)) {
                    return;
                }
                int newLen = fb.getDocument().getLength() - length + incoming.length();
                if (maxLength > 0 && newLen > maxLength) {
                    return;
                }
                super.replace(fb, offset, length, incoming, attrs);
            }
        });
    }

    /** Chan nhap so va ky tu dac biet, chi cho phep chu cai va khoang trang. */
    public static void chiChoNhapChu(JTextField txt, int maxLength) {
        if (!(txt.getDocument() instanceof AbstractDocument doc)) {
            return;
        }
        doc.setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                replace(fb, offset, 0, string, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                String incoming = (text == null) ? "" : text;
                for (int i = 0; i < incoming.length(); i++) {
                    char ch = incoming.charAt(i);
                    if (!Character.isLetter(ch) && ch != ' ') {
                        return;
                    }
                }
                int newLen = fb.getDocument().getLength() - length + incoming.length();
                if (maxLength > 0 && newLen > maxLength) {
                    return;
                }
                super.replace(fb, offset, length, incoming, attrs);
            }
        });
    }

    /** Gắn chữ gợi ý (placeholder) nhẹ cho JTextField, tự ẩn khi focus và hiện lại khi rỗng. */
    public static void datPlaceholder(JTextField txt, String goiY) {
        txt.setText(goiY);
        txt.setForeground(TEXT_SUBTLE);
        txt.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (goiY.equals(txt.getText())) {
                    txt.setText("");
                    txt.setForeground(TEXT_PRIMARY);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (txt.getText().trim().isEmpty()) {
                    txt.setText(goiY);
                    txt.setForeground(TEXT_SUBTLE);
                }
            }
        });
    }

    /** Dinh dang JTextArea sang. */
    public static void dinhDangTextArea(JTextArea txa) {
        txa.setBackground(BG_INPUT);
        txa.setForeground(TEXT_PRIMARY);
        txa.setCaretColor(TEXT_PRIMARY);
        txa.setSelectionColor(BG_ROW_SELECTED);
        txa.setSelectedTextColor(TEXT_ROW_SELECTED);
        txa.setFont(font(13, Font.PLAIN));
        txa.setBorder(new EmptyBorder(8, 10, 8, 10));
    }

    /** Dinh dang ComboBox dong bo giao dien sang. */
    public static void dinhDangComboBox(JComboBox<?> cmb) {
        cmb.setBackground(BG_INPUT);
        cmb.setForeground(TEXT_PRIMARY);
        cmb.setFont(font(13, Font.PLAIN));
        cmb.setBorder(new LineBorder(BORDER_INPUT, 1, true));
        cmb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                lbl.setBorder(new EmptyBorder(4, 10, 4, 10));
                lbl.setFont(font(13, Font.PLAIN));
                if (isSelected) {
                    lbl.setBackground(BG_ROW_SELECTED);
                    lbl.setForeground(TEXT_ROW_SELECTED);
                } else {
                    lbl.setBackground(BG_INPUT);
                    lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        });
    }

    /** Dinh dang JCheckBox sang. */
    public static void dinhDangCheckBox(JCheckBox chk) {
        chk.setOpaque(false);
        chk.setForeground(TEXT_PRIMARY);
        chk.setFont(font(13, Font.PLAIN));
        chk.setFocusPainted(false);
    }

    /** Dinh dang JSpinner sang. */
    public static void dinhDangSpinner(JSpinner spn) {
        spn.setFont(font(13, Font.PLAIN));
        spn.setBorder(new LineBorder(BORDER_INPUT, 1, true));
        if (spn.getEditor() instanceof JSpinner.DefaultEditor editor) {
            editor.getTextField().setBackground(BG_INPUT);
            editor.getTextField().setForeground(TEXT_PRIMARY);
            editor.getTextField().setFont(font(13, Font.PLAIN));
        }
    }

    /** Dinh dang JList sang. */
    public static void dinhDangDanhSach(JList<String> lst) {
        lst.setBackground(BG_INPUT);
        lst.setForeground(TEXT_PRIMARY);
        lst.setSelectionBackground(BG_ROW_SELECTED);
        lst.setSelectionForeground(TEXT_ROW_SELECTED);
        lst.setFont(font(12, Font.PLAIN));
    }

    /** Dinh dang JTable: header #F1F5F9 chu #334155, dong 38px xen ke trang/#F8FAFC, chon dac #DBEAFE. */
    public static void dinhDangBang(JTable tbl) {
        tbl.setBackground(BG_SURFACE);
        tbl.setForeground(TEXT_PRIMARY);
        tbl.setSelectionBackground(BG_ROW_SELECTED);
        tbl.setSelectionForeground(TEXT_ROW_SELECTED);
        tbl.setGridColor(BORDER);
        tbl.setRowHeight(38);
        tbl.setShowVerticalLines(false);
        tbl.setShowHorizontalLines(true);
        tbl.setIntercellSpacing(new Dimension(0, 1));
        tbl.setFont(font(13, Font.PLAIN));

        JTableHeader header = tbl.getTableHeader();
        header.setBackground(BG_HEADER);
        header.setForeground(TEXT_HEADER);
        header.setFont(font(12, Font.BOLD));
        header.setPreferredSize(new Dimension(0, 38));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        table, value, false, false, row, column);
                lbl.setBackground(BG_HEADER);
                lbl.setForeground(TEXT_HEADER);
                lbl.setFont(font(12, Font.BOLD));
                lbl.setBorder(new CompoundBorder(
                        new MatteBorder(0, 0, 1, 0, BORDER_INPUT),
                        new EmptyBorder(0, 10, 0, 10)));
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
                lbl.setOpaque(true);
                return lbl;
            }
        });

        tbl.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setOpaque(true);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (isSelected) {
                    c.setBackground(BG_ROW_SELECTED);
                    c.setForeground(TEXT_ROW_SELECTED);
                } else {
                    c.setBackground(row % 2 == 0 ? BG_SURFACE : BG_ROW_ALT);
                    c.setForeground(TEXT_PRIMARY);
                }
                return c;
            }
        });
    }

    /** Dinh dang JScrollPane bao quanh bang. */
    public static JScrollPane bocScrollPane(Component comp) {
        JScrollPane scr = new JScrollPane(comp);
        scr.setBorder(new LineBorder(BORDER, 1, true));
        scr.getViewport().setBackground(BG_SURFACE);
        scr.setBackground(BG_SURFACE);
        return scr;
    }

    /** Tao duong phan cach manh chuan Studio Light Mode. */
    public static JSeparator taoDuongKe() {
        JSeparator sep = new JSeparator();
        sep.setForeground(BORDER);
        sep.setBackground(BORDER);
        return sep;
    }

    /** Tao mot the KPI bo goc sang dep co vien nhan mau tinh te o canh tren. */
    public static RoundedPanel taoTheKpi(String tieuDe, JLabel lblGiaTri, String moTa, Color mauGiaTri) {
        RoundedPanel pnl = new RoundedPanel(BG_SURFACE, BORDER, 12, mauGiaTri);
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setBorder(new EmptyBorder(16, 18, 14, 18));

        JLabel lblTieuDe = taoNhan(tieuDe, 12, Font.BOLD, TEXT_MUTED);
        lblGiaTri.setFont(font(22, Font.BOLD));
        lblGiaTri.setForeground(mauGiaTri);
        JLabel lblMoTa = taoNhan(moTa, 12, Font.PLAIN, TEXT_SUBTLE);

        pnl.add(lblTieuDe);
        pnl.add(Box.createVerticalStrut(7));
        pnl.add(lblGiaTri);
        pnl.add(Box.createVerticalStrut(6));
        pnl.add(lblMoTa);
        return pnl;
    }

    /** Dinh dang so tien VND. */
    public static String dinhDangTien(double soTien) {
        return dinhDangTien(BigDecimal.valueOf(soTien));
    }

    /** So sanh chuoi tieng Viet khong phan biet hoa/thuong (phuc vu sap xep A -> Z / Z -> A). */
    public static int soSanhChuoiVN(String a, String b) {
        String s1 = (a == null) ? "" : a.trim();
        String s2 = (b == null) ? "" : b.trim();
        Collator col = Collator.getInstance(Locale.forLanguageTag("vi-VN"));
        col.setStrength(Collator.SECONDARY);
        return col.compare(s1, s2);
    }

    /** Tao cum nhan + hop chon Sap xep dong bo cho thanh bo loc cac man hinh. */
    public static JPanel taoCumSapXep(JComboBox<String> cmb, int chieuRong) {
        dinhDangComboBox(cmb);
        cmb.setPreferredSize(new Dimension(chieuRong, 36));
        JPanel pnl = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnl.setOpaque(false);
        pnl.add(taoNhan("Sắp xếp:", 13, Font.BOLD, TEXT_MUTED));
        pnl.add(cmb);
        return pnl;
    }

    /** Bo loc theo Ngay / Thang / Nam dung chung cho Hoa don, Khach hang, Khuyen mai va Doi/tra. */
    public static final class BoLocNgay extends JPanel {
        private final JComboBox<String> cmbNgay = new JComboBox<>();
        private final JComboBox<String> cmbThang = new JComboBox<>();
        private final JComboBox<String> cmbNam = new JComboBox<>();
        private boolean dangCapNhat;
        private Runnable khiThayDoi;

        public BoLocNgay() {
            super(new FlowLayout(FlowLayout.LEFT, 6, 0));
            setOpaque(false);

            dinhDangComboBox(cmbNgay);
            dinhDangComboBox(cmbThang);
            dinhDangComboBox(cmbNam);
            cmbNgay.setPreferredSize(new Dimension(112, 36));
            cmbThang.setPreferredSize(new Dimension(118, 36));
            cmbNam.setPreferredSize(new Dimension(112, 36));

            cmbThang.addItem("Tất cả tháng");
            for (int t = 1; t <= 12; t++) {
                cmbThang.addItem("Tháng " + t);
            }
            capNhatDanhSachNam(null);
            capNhatSoNgayTrongThang();

            cmbNam.addActionListener(e -> {
                if (dangCapNhat) return;
                capNhatSoNgayTrongThang();
                thongBaoThayDoi();
            });
            cmbThang.addActionListener(e -> {
                if (dangCapNhat) return;
                capNhatSoNgayTrongThang();
                thongBaoThayDoi();
            });
            cmbNgay.addActionListener(e -> {
                if (!dangCapNhat) thongBaoThayDoi();
            });

            add(taoNhan("Lọc thời gian:", 12, Font.BOLD, TEXT_MUTED));
            add(cmbNgay);
            add(cmbThang);
            add(cmbNam);
        }

        public void khiThayDoi(Runnable hanhDong) {
            this.khiThayDoi = hanhDong;
        }

        public void capNhatDanhSachNam(Collection<LocalDate> cacNgay) {
            dangCapNhat = true;
            try {
                Object daChon = cmbNam.getSelectedItem();
                TreeSet<Integer> dsNam = new TreeSet<>(Comparator.reverseOrder());
                dsNam.add(LocalDate.now().getYear());
                if (cacNgay != null) {
                    for (LocalDate d : cacNgay) {
                        if (d != null) dsNam.add(d.getYear());
                    }
                }
                cmbNam.removeAllItems();
                cmbNam.addItem("Tất cả năm");
                for (int nam : dsNam) {
                    cmbNam.addItem("Năm " + nam);
                }
                if (daChon != null) {
                    cmbNam.setSelectedItem(daChon);
                }
            } finally {
                dangCapNhat = false;
            }
        }

        public boolean dangLoc() {
            return layNgayChon() != null || layThangChon() != null || layNamChon() != null;
        }

        public boolean khop(LocalDate ngay) {
            if (!dangLoc()) {
                return true;
            }
            if (ngay == null) {
                return false;
            }
            Integer nam = layNamChon();
            Integer thang = layThangChon();
            Integer ng = layNgayChon();
            return (nam == null || ngay.getYear() == nam)
                    && (thang == null || ngay.getMonthValue() == thang)
                    && (ng == null || ngay.getDayOfMonth() == ng);
        }

        /** Kiem tra khoang [batDau..ketThuc] co giao voi Ngay/Thang/Nam dang chon khong (dung cho Khuyen mai). */
        public boolean khopKhoang(LocalDate batDau, LocalDate ketThuc) {
            if (!dangLoc()) {
                return true;
            }
            if (batDau == null || ketThuc == null) {
                return false;
            }
            Integer nam = layNamChon();
            Integer thang = layThangChon();
            Integer ng = layNgayChon();
            if (nam != null && thang != null && ng != null) {
                LocalDate moc = LocalDate.of(nam, thang, Math.min(ng, YearMonth.of(nam, thang).lengthOfMonth()));
                return !moc.isBefore(batDau) && !moc.isAfter(ketThuc);
            }
            if (nam != null && thang != null) {
                YearMonth ym = YearMonth.of(nam, thang);
                return !ketThuc.isBefore(ym.atDay(1)) && !batDau.isAfter(ym.atEndOfMonth());
            }
            if (nam != null) {
                return batDau.getYear() <= nam && ketThuc.getYear() >= nam;
            }
            return khop(batDau) || khop(ketThuc);
        }

        private Integer layNgayChon() {
            int idx = cmbNgay.getSelectedIndex();
            return idx > 0 ? idx : null;
        }

        private Integer layThangChon() {
            int idx = cmbThang.getSelectedIndex();
            return idx > 0 ? idx : null;
        }

        private Integer layNamChon() {
            Object item = cmbNam.getSelectedItem();
            if (item instanceof String s && s.startsWith("Năm ")) {
                return Integer.parseInt(s.substring(4).trim());
            }
            return null;
        }

        private void capNhatSoNgayTrongThang() {
            dangCapNhat = true;
            try {
                int ngayCu = cmbNgay.getSelectedIndex();
                Integer nam = layNamChon();
                Integer thang = layThangChon();
                int soNgay = (thang != null)
                        ? YearMonth.of(nam != null ? nam : LocalDate.now().getYear(), thang).lengthOfMonth()
                        : 31;
                cmbNgay.removeAllItems();
                cmbNgay.addItem("Tất cả ngày");
                for (int d = 1; d <= soNgay; d++) {
                    cmbNgay.addItem("Ngày " + d);
                }
                if (ngayCu > 0 && ngayCu <= soNgay) {
                    cmbNgay.setSelectedIndex(ngayCu);
                }
            } finally {
                dangCapNhat = false;
            }
        }

        private void thongBaoThayDoi() {
            if (khiThayDoi != null) {
                khiThayDoi.run();
            }
        }
    }

    public static String dinhDangTien(BigDecimal soTien) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(soTien == null ? BigDecimal.ZERO : soTien) + " đ";
    }

    /** Hien thi hop thoai bao loi (luon gan dung cua so cha dang mo de khong bi chim sau MainFrame). */
    public static void hienThiLoi(Component parent, Exception ex) {
        String thongBao = (ex == null || ex.getMessage() == null || ex.getMessage().isBlank())
                ? "Đã xảy ra lỗi trong quá trình xử lý."
                : ex.getMessage();
        JOptionPane.showMessageDialog(timCuaSoCha(parent), thongBao, "Green Home - Thông báo lỗi", JOptionPane.ERROR_MESSAGE);
    }

    /** Hien thi thong bao thong tin. */
    public static void hienThiThongBao(Component parent, String noiDung) {
        JOptionPane.showMessageDialog(timCuaSoCha(parent), noiDung, "Green Home", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Hien thi canh bao. */
    public static void hienThiCanhBao(Component parent, String noiDung) {
        JOptionPane.showMessageDialog(timCuaSoCha(parent), noiDung, "Green Home - Cảnh báo", JOptionPane.WARNING_MESSAGE);
    }

    private static Component timCuaSoCha(Component parent) {
        if (parent != null && javax.swing.SwingUtilities.getWindowAncestor(parent) != null) {
            return parent;
        }
        for (java.awt.Window w : java.awt.Window.getWindows()) {
            if (w.isShowing()) {
                return w;
            }
        }
        return parent;
    }

    /** Panel bo goc nhe dung chung cho cac Card tren giao dien. */
    public static class RoundedPanel extends JPanel {
        private Color nen;
        private final Color vien;
        private final Color vienNhanTren;
        private final int banKinh;

        public RoundedPanel(Color nen, Color vien, int banKinh) {
            this(nen, vien, banKinh, null);
        }

        public RoundedPanel(Color nen, Color vien, int banKinh, Color vienNhanTren) {
            this.nen = nen;
            this.vien = vien;
            this.banKinh = banKinh;
            this.vienNhanTren = vienNhanTren;
            setOpaque(false);
        }

        public void setNen(Color nenMoi) {
            this.nen = nenMoi;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D shape = new RoundRectangle2D.Float(
                    0, 0, getWidth() - 1f, getHeight() - 1f, banKinh, banKinh);
            g2.setColor(nen);
            g2.fill(shape);
            if (vienNhanTren != null) {
                Graphics2D gClip = (Graphics2D) g2.create();
                gClip.setClip(shape);
                gClip.setColor(vienNhanTren);
                gClip.fillRect(0, 0, getWidth(), 3);
                gClip.dispose();
            }
            if (vien != null) {
                g2.setColor(vien);
                g2.draw(shape);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
