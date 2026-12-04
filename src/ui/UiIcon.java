package ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import javax.swing.Icon;
import javax.swing.JComponent;
import ui.theme.UiTheme;

/**
 * Bo icon vector 2D va huy hieu Avatar dung chung cho giao dien Green Home.
 */
public class UiIcon implements Icon {

    private final String kind;
    private final Color color;
    private final int size;

    public UiIcon(String kind, Color color, int size) {
        this.kind = kind;
        this.color = color;
        this.size = size;
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D p = (Graphics2D) g.create();
        p.translate(x, y);
        p.scale(size / 20.0, size / 20.0);
        p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        p.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        p.setColor(color);
        switch (kind) {
            case "grid" -> {
                for (int a = 2; a <= 11; a += 9) {
                    for (int b = 2; b <= 11; b += 9) {
                        p.drawRoundRect(a, b, 7, 7, 2, 2);
                    }
                }
            }
            case "users" -> {
                p.drawOval(7, 2, 6, 6);
                p.drawArc(3, 10, 14, 10, 0, 180);
                p.drawArc(0, 2, 5, 9, 90, 180);
                p.drawArc(15, 2, 5, 9, 270, 180);
            }
            case "cart" -> {
                p.drawLine(1, 2, 4, 2);
                p.drawLine(4, 2, 6, 13);
                p.drawLine(6, 13, 17, 13);
                p.drawLine(5, 5, 19, 5);
                p.drawLine(19, 5, 17, 11);
                p.drawOval(7, 16, 1, 1);
                p.drawOval(15, 16, 1, 1);
            }
            case "box" -> {
                p.draw(new Rectangle2D.Double(3, 6, 14, 11));
                p.drawLine(3, 6, 10, 2);
                p.drawLine(10, 2, 17, 6);
                p.drawLine(3, 6, 10, 10);
                p.drawLine(17, 6, 10, 10);
                p.drawLine(10, 10, 10, 17);
            }
            case "tag" -> {
                Path2D tag = new Path2D.Double();
                tag.moveTo(3, 3);
                tag.lineTo(11, 3);
                tag.lineTo(18, 10);
                tag.lineTo(10, 18);
                tag.lineTo(3, 11);
                tag.closePath();
                p.draw(tag);
                p.drawOval(5, 5, 2, 2);
            }
            case "return" -> {
                p.drawArc(4, 3, 12, 11, 30, 240);
                p.drawLine(2, 9, 4, 15);
                p.drawLine(4, 15, 9, 12);
            }
            case "calendar" -> {
                p.drawRoundRect(2, 4, 16, 14, 2, 2);
                p.drawLine(2, 9, 18, 9);
                p.drawLine(6, 2, 6, 6);
                p.drawLine(14, 2, 14, 6);
                p.drawLine(6, 13, 9, 13);
            }
            case "chart" -> {
                p.drawLine(2, 18, 18, 18);
                p.drawLine(2, 18, 2, 3);
                p.drawRect(5, 11, 2, 7);
                p.drawRect(10, 7, 2, 11);
                p.drawRect(15, 3, 2, 15);
            }
            case "wallet" -> {
                p.drawRoundRect(2, 5, 16, 12, 2, 2);
                p.drawLine(2, 8, 18, 8);
                p.drawRoundRect(12, 10, 6, 4, 1, 1);
            }
            case "clipboard" -> {
                p.drawRoundRect(4, 4, 12, 14, 2, 2);
                p.drawRoundRect(7, 2, 6, 4, 1, 1);
                p.drawLine(7, 10, 13, 10);
                p.drawLine(7, 14, 13, 14);
            }
            case "history" -> {
                p.drawArc(3, 3, 14, 14, 0, 285);
                p.drawLine(3, 3, 3, 8);
                p.drawLine(3, 8, 8, 7);
                p.drawLine(10, 6, 10, 10);
                p.drawLine(10, 10, 13, 12);
            }
            case "logout" -> {
                p.drawLine(11, 3, 3, 3);
                p.drawLine(3, 3, 3, 17);
                p.drawLine(3, 17, 11, 17);
                p.drawLine(9, 10, 19, 10);
                p.drawLine(15, 6, 19, 10);
                p.drawLine(19, 10, 15, 14);
            }
            case "help" -> {
                p.drawOval(2, 2, 16, 16);
                p.drawArc(7, 5, 6, 7, 0, 180);
                p.drawLine(10, 11, 10, 13);
                p.fillOval(9, 15, 2, 2);
            }
            default -> {
                p.drawLine(4, 10, 16, 10);
                p.drawLine(12, 6, 16, 10);
                p.drawLine(16, 10, 12, 14);
            }
        }
        p.dispose();
    }

    /** Huy hieu chu cai bo goc dung cho logo thuong hieu va avatar nhan vien. */
    public static class Avatar extends JComponent {
        private final String value;
        private final Color fill;
        private final Color textColor;
        private final int size;
        private final int arc;

        public Avatar(String value, Color fill, int size, int arc) {
            this(value, fill, UiTheme.WHITE, size, arc);
        }

        public Avatar(String value, Color fill, Color textColor, int size, int arc) {
            this.value = value;
            this.fill = fill;
            this.textColor = textColor;
            this.size = size;
            this.arc = arc;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, size, size, arc, arc);
            g2.setColor(textColor);
            g2.setFont(UiTheme.font(Math.max(12, size * 2 / 5), Font.BOLD));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(value, (size - fm.stringWidth(value)) / 2,
                    (size + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
