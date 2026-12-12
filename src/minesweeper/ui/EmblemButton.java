package minesweeper.ui;

import minesweeper.audio.SoundManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/** Nút Reset: biểu tượng pha lê trong khung bát giác, sáng lên khi rê chuột. */
public class EmblemButton extends JButton {

    private static final String EMBLEM = "/images/logo/emblem_white.png";

    private boolean hovering = false;
    private float progress = 0f;
    private final Timer animation;

    public EmblemButton() {
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("New game (R / F2)");
        setPreferredSize(new Dimension(84, 72));

        animation = new Timer(15, e -> {
            float target = hovering ? 1f : 0f;
            progress += (target - progress) * 0.25f;
            if (Math.abs(target - progress) < 0.01f) {
                progress = target;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                animation.start();
                SoundManager.playSfx(SoundManager.SFX_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                animation.start();
            }
        });
    }

    @Override
    protected void fireActionPerformed(ActionEvent event) {
        SoundManager.playSfx(SoundManager.SFX_PRESS);
        super.fireActionPerformed(event);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        Theme theme = ThemeManager.getTheme();
        float p = progress;
        boolean pressed = getModel().isArmed() && getModel().isPressed();

        int m = 6;                                   // chừa chỗ cho quầng sáng
        int w = getWidth() - m * 2 - 1;
        int h = getHeight() - m * 2 - 1;
        Shape frame = Gfx.octagon(m, m, w, h, 14);

        // Quầng sáng (luôn có một chút, rê chuột thì sáng hơn)
        for (int i = 3; i >= 1; i--) {
            g2.setColor(Gfx.withAlpha(theme.accent, (int) ((18 + 30 * p) / i)));
            g2.setStroke(new BasicStroke(i * 4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(frame);
        }

        Color fill = Gfx.mix(theme.button, theme.accent, 0.12f + 0.12f * p);
        if (pressed) {
            fill = Gfx.mix(fill, theme.accent, 0.4f);
        }
        g2.setColor(fill);
        g2.fill(frame);
        g2.setColor(theme.accent);
        g2.setStroke(new BasicStroke(1.5f + p));
        g2.draw(frame);

        // Biểu tượng ở giữa: to lên một chút khi rê chuột
        float size = (h - 14) * (1f + 0.08f * p);
        double scale = g2.getTransform().getScaleX();
        BufferedImage emblem = tinted((int) Math.ceil(size * scale), theme.text);
        if (emblem != null) {
            int ex = Math.round(m + (w - size) / 2f);
            int ey = Math.round(m + (h - size) / 2f);
            g2.drawImage(emblem, ex, ey, Math.round(size), Math.round(size), null);
        }
        g2.dispose();
    }

    // Nhớ lại ảnh đã tô màu, để không phải tô lại mỗi lần vẽ
    private BufferedImage cachedImage;
    private int cachedSize = -1;
    private int cachedColor = 0;

    /** Biểu tượng trắng được tô lại theo màu chữ của theme (trắng ở theme tối, đen ở theme sáng). */
    private BufferedImage tinted(int size, Color color) {
        if (cachedImage != null && cachedSize == size && cachedColor == color.getRGB()) {
            return cachedImage;
        }
        BufferedImage source = Images.scaled(EMBLEM, size, size);
        if (source == null) {
            return null;
        }
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.setComposite(AlphaComposite.SrcAtop);     // chỉ tô lên phần đã có hình
        g.setColor(color);
        g.fillRect(0, 0, size, size);
        g.dispose();

        cachedImage = result;
        cachedSize = size;
        cachedColor = color.getRGB();
        return result;
    }
}