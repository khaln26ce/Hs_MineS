package minesweeper.ui;

import javax.swing.*;
import java.awt.*;

/** Thẻ nhỏ màu tím hiện chế độ chơi, ví dụ "NORMAL · 16×16". */
public class ModeChip extends JComponent {

    private String text = "";

    public ModeChip() {
        setPreferredSize(new Dimension(200, 40));
    }

    public void setText(String text) {
        this.text = text;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.getTheme();

        g2.setFont(new Font(GameFonts.UI, Font.BOLD, 14));
        FontMetrics fm = g2.getFontMetrics();
        int w = Math.min(getWidth() - 1, fm.stringWidth(text) + 36);
        int h = getHeight() - 1;
        int x = getWidth() - 1 - w;              // canh sát bên phải

        Shape chip = Gfx.blade(x, 0, w, h, 8);
        g2.setColor(Gfx.mix(theme.button, theme.accent, 0.15f));
        g2.fill(chip);
        g2.setColor(theme.accent);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(chip);

        g2.drawString(text, x + (w - fm.stringWidth(text)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}