package minesweeper.ui;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Path2D;

/** Mấy công cụ vẽ dùng chung: hình vát góc, trộn màu, màu trong suốt. */
public final class Gfx {

    private Gfx() {
    }

    /** Hình chữ nhật vát 4 góc (bát giác). */
    public static Shape octagon(float x, float y, float w, float h, float cut) {
        Path2D p = new Path2D.Float();
        p.moveTo(x + cut, y);
        p.lineTo(x + w - cut, y);
        p.lineTo(x + w, y + cut);
        p.lineTo(x + w, y + h - cut);
        p.lineTo(x + w - cut, y + h);
        p.lineTo(x + cut, y + h);
        p.lineTo(x, y + h - cut);
        p.lineTo(x, y + cut);
        p.closePath();
        return p;
    }

    /** Hình chữ nhật vát góc trên-trái và dưới-phải. */
    public static Shape blade(float x, float y, float w, float h, float cut) {
        Path2D p = new Path2D.Float();
        p.moveTo(x + cut, y);
        p.lineTo(x + w, y);
        p.lineTo(x + w, y + h - cut);
        p.lineTo(x + w - cut, y + h);
        p.lineTo(x, y + h);
        p.lineTo(x, y + cut);
        p.closePath();
        return p;
    }

    /** Trộn 2 màu: t = 0 ra màu a, t = 1 ra màu b. */
    public static Color mix(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
}