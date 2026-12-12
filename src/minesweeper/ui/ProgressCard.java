package minesweeper.ui;

import java.awt.*;

/** Thẻ "PROGRESS": vòng tròn % ô đã mở + số cờ đã cắm. */
public class ProgressCard extends SideCard {

    private float fraction = 0f;      // 0..1 (đích cần tới)
    private float shown = 0f;         // 0..1 (đang hiển thị, chạy dần tới "fraction")
    private final javax.swing.Timer smooth = new javax.swing.Timer(15, e -> step());
    private int flags = 0;
    private int mines = 0;

    public ProgressCard() {
        super("PROGRESS", 262);
    }

    public void setProgress(float fraction, int flags, int mines) {
        this.fraction = Math.max(0f, Math.min(1f, fraction));
        this.flags = flags;
        this.mines = mines;
        smooth.start();
        repaint();
    }

    /** Mỗi 15ms nhích vòng tròn 15% quãng còn lại về phía đích. */
    private void step() {
        shown += (fraction - shown) * 0.15f;
        if (Math.abs(fraction - shown) < 0.002f) {
            shown = fraction;
            smooth.stop();
        }
        repaint();
    }

    @Override
    protected void paintContent(Graphics2D g2, int w, int h, Theme theme) {
        int r = 66;
        int cx = w / 2;
        int cy = 126;

        // Vòng nền + vòng tiến độ (bắt đầu từ đỉnh, chạy theo chiều kim đồng hồ)
        g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2.setColor(Gfx.mix(theme.border, theme.background, 0.4f));
        g2.drawOval(cx - r, cy - r, r * 2, r * 2);
        g2.setColor(theme.accent);
        g2.drawArc(cx - r, cy - r, r * 2, r * 2, 90, -Math.round(360 * shown));
        g2.setStroke(new BasicStroke(1f));

        String percent = Math.round(shown * 100) + "%";
        g2.setColor(theme.text);
        g2.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 30));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(percent, cx - fm.stringWidth(percent) / 2, cy + 6);

        g2.setColor(dim(theme));
        g2.setFont(new Font(GameFonts.UI, Font.BOLD, 11));
        fm = g2.getFontMetrics();
        g2.drawString("CLEARED", cx - fm.stringWidth("CLEARED") / 2, cy + 26);

        drawRow(g2, 238, w, "Flags", flags + " / " + mines, theme.text, false);
    }
}