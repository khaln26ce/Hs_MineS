package minesweeper.ui;

import javax.swing.*;
import java.awt.*;

/** Thanh phím tắt dưới cùng màn chơi: [LMB] Open  [RMB] Flag  ... */
public class KeyHintBar extends JComponent {

    private static final String[][] HINTS = {
            {"LMB", "Open"},
            {"RMB", "Flag"},
            {"MMB", "Chord"},
            {"R", "Reset"},
            {"F11", "Fullscreen"},
            {"M", "Music"}
    };

    public KeyHintBar() {
        setPreferredSize(new Dimension(100, 44));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.getTheme();

        Font keyFont = new Font(GameFonts.UI, Font.BOLD, 12);
        Font labelFont = new Font(GameFonts.UI, Font.PLAIN, 13);
        FontMetrics keyFm = g2.getFontMetrics(keyFont);
        FontMetrics labelFm = g2.getFontMetrics(labelFont);

        int keyHeight = 24;
        int gapAfterKey = 8;
        int gapBetween = 26;

        // 1. Đo tổng chiều rộng để canh giữa
        int total = 0;
        for (String[] hint : HINTS) {
            total += keyWidth(keyFm, hint[0]) + gapAfterKey + labelFm.stringWidth(hint[1]) + gapBetween;
        }
        total -= gapBetween;

        // 2. Vẽ từng cặp: phím + chữ
        int x = (getWidth() - total) / 2;
        int y = (getHeight() - keyHeight) / 2;
        for (String[] hint : HINTS) {
            int kw = keyWidth(keyFm, hint[0]);
            Shape key = Gfx.octagon(x, y, kw, keyHeight, 5);
            g2.setColor(theme.button);
            g2.fill(key);
            g2.setColor(theme.border);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(key);

            g2.setFont(keyFont);
            g2.setColor(theme.text);
            g2.drawString(hint[0], x + (kw - keyFm.stringWidth(hint[0])) / 2,
                    y + (keyHeight - keyFm.getHeight()) / 2 + keyFm.getAscent());

            x += kw + gapAfterKey;
            g2.setFont(labelFont);
            g2.setColor(Gfx.mix(theme.text, theme.border, 0.45f));
            g2.drawString(hint[1], x, y + (keyHeight - labelFm.getHeight()) / 2 + labelFm.getAscent());
            x += labelFm.stringWidth(hint[1]) + gapBetween;
        }
        g2.dispose();
    }

    private static int keyWidth(FontMetrics fm, String key) {
        return Math.max(28, fm.stringWidth(key) + 16);
    }
}