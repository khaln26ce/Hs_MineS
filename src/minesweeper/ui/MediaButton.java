package minesweeper.ui;

import java.awt.*;
import java.awt.geom.Path2D;

/** Nút nhỏ có icon vẽ bằng code: lùi bài, phát, tạm dừng, qua bài, nốt nhạc, thu nhỏ. */
public class MediaButton extends CrystalButton {

    public enum Glyph { PREVIOUS, PLAY, PAUSE, NEXT, NOTE, MINIMIZE }

    private Glyph glyph;

    public MediaButton(Glyph glyph, Kind kind) {
        super("", kind, Style.COMPACT);
        this.glyph = glyph;
    }

    public void setGlyph(Glyph glyph) {
        this.glyph = glyph;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);                     // vẽ khung nút như bình thường (chữ rỗng)

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (!isEnabled()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
        }
        Theme theme = ThemeManager.getTheme();
        Color base = getKind() == Kind.PRIMARY ? theme.accent : theme.text;
        g2.setColor(Gfx.mix(base, theme.accent, hoverProgress()));

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float s = Math.min(getWidth(), getHeight()) * 0.22f;   // nửa cỡ icon

        switch (glyph) {
            case PLAY -> g2.fill(triangle(cx - s * 0.7f, cy, s * 1.6f, s, true));
            case PAUSE -> {
                g2.fill(new Rectangle.Float(cx - s * 0.75f, cy - s, s * 0.5f, s * 2));
                g2.fill(new Rectangle.Float(cx + s * 0.25f, cy - s, s * 0.5f, s * 2));
            }
            case NEXT -> {
                g2.fill(triangle(cx - s * 1.0f, cy, s * 1.1f, s * 0.9f, true));
                g2.fill(triangle(cx - s * 0.1f, cy, s * 1.1f, s * 0.9f, true));
                g2.fill(new Rectangle.Float(cx + s * 0.9f, cy - s * 0.9f, s * 0.3f, s * 1.8f));
            }
            case PREVIOUS -> {
                g2.fill(triangle(cx + s * 1.0f, cy, s * 1.1f, s * 0.9f, false));
                g2.fill(triangle(cx + s * 0.1f, cy, s * 1.1f, s * 0.9f, false));
                g2.fill(new Rectangle.Float(cx - s * 1.2f, cy - s * 0.9f, s * 0.3f, s * 1.8f));
            }
            case NOTE -> {
                // Gộp 2 đầu nốt + thân nốt thành 1 hình, rồi dời cho tâm hình trùng tâm nút
                java.awt.geom.Area note = new java.awt.geom.Area();
                note.add(new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Float(-1.1f, 0.2f, 1.0f, 0.8f)));
                note.add(new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Float(0.3f, -0.1f, 1.0f, 0.8f)));
                Path2D stem = new Path2D.Float();
                stem.moveTo(-0.2f, 0.5f);
                stem.lineTo(-0.2f, -1.1f);
                stem.lineTo(1.2f, -1.4f);
                stem.lineTo(1.2f, 0.2f);
                note.add(new java.awt.geom.Area(new BasicStroke(0.25f).createStrokedShape(stem)));

                java.awt.geom.Rectangle2D bounds = note.getBounds2D();
                java.awt.geom.AffineTransform move = new java.awt.geom.AffineTransform();
                move.translate(cx, cy);
                move.scale(s, s);
                move.translate(-bounds.getCenterX(), -bounds.getCenterY());
                g2.fill(move.createTransformedShape(note));
            }
            case MINIMIZE -> g2.fill(new Rectangle.Float(cx - s * 0.9f, cy - s * 0.15f, s * 1.8f, s * 0.3f));
        }
        g2.dispose();
    }

    /** Tam giác nhọn. right = true: mũi chỉ sang phải, false: sang trái. */
    private static Shape triangle(float tipX, float cy, float length, float halfHeight, boolean right) {
        float backX = right ? tipX : tipX - length;
        float frontX = right ? tipX + length : tipX;
        Path2D t = new Path2D.Float();
        if (right) {
            t.moveTo(backX, cy - halfHeight);
            t.lineTo(frontX, cy);
            t.lineTo(backX, cy + halfHeight);
        } else {
            t.moveTo(frontX, cy - halfHeight);
            t.lineTo(backX, cy);
            t.lineTo(frontX, cy + halfHeight);
        }
        t.closePath();
        return t;
    }
}