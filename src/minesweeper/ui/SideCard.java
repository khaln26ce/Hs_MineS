package minesweeper.ui;

import javax.swing.*;
import java.awt.*;

/** Thẻ ở 2 bên bàn chơi: nền vát góc + tiêu đề nhỏ. Các thẻ con vẽ thêm nội dung riêng. */
public class SideCard extends JPanel {

    public static final int WIDTH = 260;

    private final String title;

    public SideCard(String title, int height) {
        this.title = title;
        setOpaque(false);
        setLayout(null);
        Dimension size = new Dimension(WIDTH, height);
        setMinimumSize(size);
        setPreferredSize(size);
        setMaximumSize(size);
        setAlignmentX(Component.CENTER_ALIGNMENT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.getTheme();
        int w = getWidth() - 1;
        int h = getHeight() - 1;

        Shape box = Gfx.blade(0, 0, w, h, 14);
        g2.setColor(Gfx.mix(theme.button, theme.background, 0.3f));
        g2.fill(box);
        g2.setColor(theme.border);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(box);

        g2.setColor(dim(theme));
        g2.setFont(new Font(GameFonts.UI, Font.BOLD, 12));
        g2.drawString(title, 20, 28);

        paintContent(g2, w, h, theme);
        g2.dispose();
    }

    /** Thẻ con viết đè hàm này để vẽ nội dung. */
    protected void paintContent(Graphics2D g2, int w, int h, Theme theme) {
    }

    /** Một dòng "tên ........ giá trị", có gạch mảnh bên dưới nếu line = true. */
    protected void drawRow(Graphics2D g2, int y, int w, String key, String value, Color valueColor, boolean line) {
        Theme theme = ThemeManager.getTheme();
        g2.setFont(new Font(GameFonts.UI, Font.PLAIN, 16));
        g2.setColor(Gfx.mix(theme.text, theme.border, 0.2f));
        g2.drawString(key, 20, y);

        g2.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 20));
        g2.setColor(valueColor);
        g2.drawString(value, w - 20 - g2.getFontMetrics().stringWidth(value), y);

        if (line) {
            g2.setColor(Gfx.mix(theme.border, theme.background, 0.5f));
            g2.drawLine(20, y + 16, w - 20, y + 16);
        }
    }

    /** Màu chữ mờ cho tiêu đề và chú thích. */
    protected static Color dim(Theme theme) {
        return Gfx.mix(theme.text, theme.border, 0.45f);
    }
}