package minesweeper.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;

/** Lớp trong suốt phủ lên toàn cửa sổ, dùng để làm hiệu ứng: mờ dần khi chuyển màn, loé sáng. */
public class EffectLayer extends JComponent {

    private Color color = Color.BLACK;
    private float alpha = 0f;          // 0 = trong suốt hoàn toàn, 1 = phủ kín
    private Timer timer;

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
        if (alpha <= 0f) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        g2.setColor(color);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }
}