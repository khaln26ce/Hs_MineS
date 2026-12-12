package minesweeper.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Ô hiển thị trên thanh trên: icon + con số to + chữ nhỏ. Ví dụ [mìn] 033 MINES LEFT. */
public class HudBox extends JComponent {

    /** Loại icon bên trái. */
    public enum Icon { MINE, CLOCK }

    private final Icon icon;
    private final String label;
    private String value = "000";

    public HudBox(Icon icon, String label) {
        this.icon = icon;
        this.label = label;
        setPreferredSize(new Dimension(230, 62));
    }

    public void setValue(String value) {
        this.value = value;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.getTheme();
        int w = getWidth() - 1;
        int h = getHeight() - 1;

        // Nền: hình vát góc trên-trái & dưới-phải
        Shape box = Gfx.blade(0, 0, w, h, 12);
        g2.setColor(Gfx.mix(theme.button, theme.background, 0.3f));
        g2.fill(box);
        g2.setColor(theme.border);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(box);

        // Icon bên trái
        int iconSize = h - 26;
        int ix = 16;
        int iy = (h - iconSize) / 2;
        if (icon == Icon.MINE) {
            double scale = g2.getTransform().getScaleX();
            BufferedImage mine = Images.icon("mine", (int) Math.ceil(iconSize * scale));
            if (mine != null) {
                g2.drawImage(mine, ix, iy, iconSize, iconSize, null);
            }
        } else {
            drawClock(g2, ix + iconSize / 2f, iy + iconSize / 2f, iconSize / 2f - 2, theme.text);
        }

        // Con số to
        g2.setColor(theme.text);
        g2.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 28));
        FontMetrics fm = g2.getFontMetrics();
        int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(value, ix + iconSize + 14, textY);

        // Chữ nhỏ bên phải
        g2.setColor(Gfx.mix(theme.text, theme.border, 0.45f));
        g2.setFont(new Font(GameFonts.UI, Font.BOLD, 12));
        FontMetrics sfm = g2.getFontMetrics();
        g2.drawString(label, w - 14 - sfm.stringWidth(label), (h - sfm.getHeight()) / 2 + sfm.getAscent());

        g2.dispose();
    }

    private static void drawClock(Graphics2D g2, float cx, float cy, float r, Color color) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawOval(Math.round(cx - r), Math.round(cy - r), Math.round(r * 2), Math.round(r * 2));
        g2.drawLine(Math.round(cx), Math.round(cy), Math.round(cx), Math.round(cy - r * 0.6f));
        g2.drawLine(Math.round(cx), Math.round(cy), Math.round(cx + r * 0.45f), Math.round(cy + r * 0.25f));
    }
}