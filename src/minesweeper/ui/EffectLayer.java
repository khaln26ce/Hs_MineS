package minesweeper.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;

/** Lớp trong suốt phủ lên toàn cửa sổ, dùng để làm hiệu ứng: mờ dần khi chuyển màn, loé sáng. */
public class EffectLayer extends JComponent {

    private Color color = Color.BLACK;
    private float alpha = 0f;          // 0 = trong suốt hoàn toàn, 1 = phủ kín
    private Timer timer;

    // Hiệu ứng "trúng đòn" khi đạp mìn
    private long damageStart = 0;
    private Timer damageTimer;

    public EffectLayer() {
        setVisible(false);
        // Khi đang chạy hiệu ứng thì "nuốt" chuột, để người chơi không bấm nhầm giữa chừng
        addMouseListener(new MouseAdapter() { });
    }

    /** Tối dần -> chạy "middle" (ví dụ đổi màn) -> sáng dần lại. */
    public void fadeThrough(Runnable middle) {
        if (timer != null && timer.isRunning()) {   // đang có hiệu ứng khác: đổi màn ngay cho nhanh
            timer.stop();
            alpha = 0f;
            setVisible(false);
            middle.run();
            return;
        }
        color = ThemeManager.getTheme().background;
        animate(0f, 1f, 140, () -> {
            middle.run();
            animate(1f, 0f, 220, null);
        });
    }

    /** Trúng đòn: loé trắng hồng, phủ đỏ rồi nhạt dần, viền đỏ 4 góc. Kéo dài khoảng 1,6 giây. */
    public void damage() {
        damageStart = System.currentTimeMillis();
        setVisible(true);
        if (damageTimer == null) {
            damageTimer = new Timer(15, e -> {
                repaint();
                if (System.currentTimeMillis() - damageStart > 1600) {
                    ((Timer) e.getSource()).stop();
                    damageStart = 0;
                    if (timer == null || !timer.isRunning()) {
                        setVisible(false);
                    }
                }
            });
        }
        damageTimer.start();
    }

    /** Loé một màu rồi mờ dần, ví dụ flash(Color.WHITE, 500). */
    public void flash(Color flashColor, int millis) {
        color = flashColor;
        animate(0.8f, 0f, millis, null);
    }

    /** Đổi độ phủ từ "from" sang "to" trong "millis" mili-giây, xong thì gọi "done". */
    private void animate(float from, float to, int millis, Runnable done) {
        if (timer != null) {
            timer.stop();
        }
        long start = System.currentTimeMillis();
        alpha = from;
        setVisible(true);

        timer = new Timer(15, e -> {
            float t = Math.min(1f, (System.currentTimeMillis() - start) / (float) millis);
            float smooth = t * t * (3 - 2 * t);          // chậm ở đầu và cuối, nhanh ở giữa
            alpha = from + (to - from) * smooth;
            repaint();

            if (t >= 1f) {
                ((Timer) e.getSource()).stop();
                if (alpha <= 0.001f) {
                    setVisible(false);
                }
                if (done != null) {
                    done.run();
                }
            }
        });
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (damageStart != 0) {
            paintDamage((Graphics2D) g);
        }
        if (alpha <= 0f) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        g2.setColor(color);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }

    private void paintDamage(Graphics2D g) {
        Graphics2D g2 = (Graphics2D) g.create();
        float t = System.currentTimeMillis() - damageStart;          // mili-giây đã trôi
        int w = getWidth();
        int h = getHeight();

        // 1. Loé trắng hồng rất ngắn (khoảng 2 khung hình đầu)
        if (t < 70) {
            g2.setColor(new Color(255, 225, 228, (int) (190 * (1 - t / 70f))));
            g2.fillRect(0, 0, w, h);
        }

        // 2. Phủ đỏ, nhạt dần
        int red = (int) (140 * Math.exp(-t / 300.0));
        g2.setColor(new Color(170, 10, 22, red));
        g2.fillRect(0, 0, w, h);

        // 3. Viền đỏ 4 góc (giữa trong suốt), nhạt dần chậm hơn
        int edge = (int) (230 * Math.exp(-t / 700.0));
        float radius = Math.max(w, h) * 0.72f;
        g2.setPaint(new RadialGradientPaint(w / 2f, h / 2f, radius,
                new float[]{0.35f, 1f}, new Color[]{new Color(120, 0, 12, 0), new Color(120, 0, 12, edge)}));
        g2.fillRect(0, 0, w, h);
        g2.dispose();
    }
}