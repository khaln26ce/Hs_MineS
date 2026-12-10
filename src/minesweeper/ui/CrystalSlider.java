package minesweeper.ui;

import javax.swing.*;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.*;
import java.awt.geom.Path2D;

/** Thanh trượt kiểu pha lê: rãnh mảnh, phần đã kéo màu nhấn, nút kéo là viên đá quý. */
public class CrystalSlider extends JSlider {

    public CrystalSlider(int min, int max, int value) {
        super(min, max, value);
        setOpaque(false);
        setFocusable(false);
    }

    /** Mỗi lần đổi theme, Swing gọi updateUI(): luôn gắn lại giao diện pha lê. */
    @Override
    public void updateUI() {
        setUI(new CrystalSliderUI(this));
    }

    /** Phần "vẽ" của thanh trượt. */
    private static class CrystalSliderUI extends BasicSliderUI {

        CrystalSliderUI(JSlider slider) {
            super(slider);
        }

        @Override
        protected Dimension getThumbSize() {
            return new Dimension(20, 20);
        }

        @Override
        public void paintTrack(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Theme theme = ThemeManager.getTheme();

            int cy = trackRect.y + trackRect.height / 2;
            int left = trackRect.x;
            int right = trackRect.x + trackRect.width;
            int thumbX = thumbRect.x + thumbRect.width / 2;

            // Rãnh mảnh
            g2.setColor(theme.border);
            g2.fillRect(left, cy - 1, right - left, 3);

            // Phần đã kéo: màu nhấn, dày hơn
            g2.setColor(theme.accent);
            g2.fillRect(left, cy - 2, thumbX - left, 5);

            // Vạch chia ở 0%, 25%, 50%, 75%, 100%
            g2.setColor(theme.border);
            for (int i = 0; i <= 4; i++) {
                int tx = left + (right - left) * i / 4;
                g2.fillRect(tx - 1, cy + 7, 2, 4);
            }
            g2.dispose();
        }

        @Override
        public void paintThumb(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Theme theme = ThemeManager.getTheme();

            float cx = thumbRect.x + thumbRect.width / 2f;
            float cy = thumbRect.y + thumbRect.height / 2f;

            Path2D outer = diamond(cx, cy, 9);
            g2.setColor(theme.accent);
            g2.fill(outer);
            g2.setColor(theme.text);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(outer);

            g2.setColor(theme.button);                 // lõi nhỏ ở giữa
            g2.fill(diamond(cx, cy, 3));
            g2.dispose();
        }

        @Override
        public void paintFocus(Graphics g) {
            // không vẽ khung chấm chấm khi được chọn
        }

        private static Path2D diamond(float cx, float cy, float r) {
            Path2D d = new Path2D.Float();
            d.moveTo(cx, cy - r);
            d.lineTo(cx + r, cy);
            d.lineTo(cx, cy + r);
            d.lineTo(cx - r, cy);
            d.closePath();
            return d;
        }
    }
}