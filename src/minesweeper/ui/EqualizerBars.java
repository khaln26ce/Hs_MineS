package minesweeper.ui;

import minesweeper.audio.SoundManager;

import javax.swing.*;
import java.awt.*;

/** 4 cột nhỏ nhảy lên xuống khi nhạc đang phát, đứng yên khi tạm dừng. */
public class EqualizerBars extends JComponent {

    private final float[] heights = {0.4f, 0.7f, 0.5f, 0.8f};
    private final float[] speeds = {0.9f, 1.3f, 1.1f, 1.6f};
    private float time = 0f;

    public EqualizerBars() {
        setPreferredSize(new Dimension(22, 18));
        Timer timer = new Timer(60, e -> {
            if (SoundManager.isMusicPlaying() && isShowing()) {
                time += 0.06f;
                for (int i = 0; i < heights.length; i++) {
                    heights[i] = 0.25f + 0.75f * (float) Math.abs(Math.sin(time * 4 * speeds[i] + i));
                }
                repaint();
            }
        });
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme theme = ThemeManager.getTheme();
        boolean playing = SoundManager.isMusicPlaying();
        g2.setColor(playing ? theme.accent : Gfx.mix(theme.text, theme.border, 0.5f));

        int bars = heights.length;
        float barWidth = getWidth() / (bars * 1.6f);
        for (int i = 0; i < bars; i++) {
            float h = (playing ? heights[i] : 0.2f) * getHeight();
            float x = i * barWidth * 1.6f;
            g2.fill(new Rectangle.Float(x, getHeight() - h, barWidth, h));
        }
        g2.dispose();
    }
}