package minesweeper.ui;

import minesweeper.audio.SoundManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;

/** Nút kiểu pha lê, có 5 kiểu dáng cho từng màn, hiệu ứng hover mượt + âm thanh. */
public class CrystalButton extends JButton {

    /** Màu của nút: thường, chính (tím), nguy hiểm (đỏ). */
    public enum Kind { NORMAL, PRIMARY, DANGER }

    /** Kiểu dáng của nút, mỗi màn một kiểu. */
    public enum Style {
        MENU,     // menu chính: to, góc vát, vết khoét, viên đá, gạch chân
        TILE,     // chọn độ khó: dạng thẻ, chữ canh trái, mũi tên bên phải
        BACK,     // nút quay lại: đầu nhọn bên trái như mũi tên
        SETTING,  // nút trong Settings: hình bình hành, mũi tên 2 bên khi hover
        COMPACT   // nút nhỏ: thanh trên trong game, popup nhạc
    }

    private static long lastHoverSound = 0;  // tránh phát tiếng hover dồn dập

    private final Kind kind;
    private final Style style;
    private final int margin;                // chừa chỗ quanh nút cho quầng sáng
    private String subtitle;                 // dòng chữ nhỏ bên dưới (có thể null)
    private boolean hovering = false;
    private float progress = 0f;             // 0 = bình thường, 1 = hover hoàn toàn
    private final Timer animation;

    public CrystalButton(String text) {
        this(text, Kind.NORMAL, Style.MENU);
    }

    public CrystalButton(String text, Kind kind) {
        this(text, kind, Style.MENU);
    }

    public CrystalButton(String text, Kind kind, Style style) {
        super(text);
        this.kind = kind;
        this.style = style;
        this.margin = style == Style.COMPACT ? 4 : 8;

        // Tắt cách vẽ mặc định của Swing, mình tự vẽ hết
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        int fontSize = switch (style) {
            case MENU, TILE -> 18;
            case BACK -> 16;
            case SETTING -> 14;
            case COMPACT -> 13;
        };
        setFont(new Font(GameFonts.UI, Font.BOLD, fontSize));

        // Mỗi 15ms nhích "progress" về phía 0 hoặc 1 => hiệu ứng chuyển mượt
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
                if (!isEnabled()) {
                    return;
                }
                hovering = true;
                animation.start();
                playHoverSound();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                animation.start();
            }
        });
    }

    /** Màu của nút (NORMAL / PRIMARY / DANGER), cho lớp con dùng. */
    protected Kind getKind() {
        return kind;
    }

    /** Mức hover hiện tại: 0 = bình thường, 1 = hover hoàn toàn (cho lớp con dùng). */
    protected float hoverProgress() {
        return progress;
    }

    /** Thêm dòng chữ nhỏ bên dưới, ví dụ "9 x 9, 10 mines". */
    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
        repaint();
    }

    private static void playHoverSound() {
        long now = System.currentTimeMillis();
        if (now - lastHoverSound > 60) {
            lastHoverSound = now;
            SoundManager.playSfx(SoundManager.SFX_HOVER);
        }
    }

    /** Bấm nút (bằng chuột hoặc bàn phím) thì phát âm thanh bấm trước. */
    @Override
    protected void fireActionPerformed(ActionEvent event) {
        SoundManager.playSfx(SoundManager.SFX_PRESS);
        super.fireActionPerformed(event);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();   // đã đặt kích thước bằng setPreferredSize thì dùng luôn
        }
        int textWidth = getFontMetrics(getFont()).stringWidth(getText());
        Dimension size = switch (style) {
            case MENU -> new Dimension(Math.max(200, textWidth + 110), subtitle == null ? 48 : 64);
            case TILE -> new Dimension(340, 64);
            case BACK -> new Dimension(Math.max(150, textWidth + 80), 44);
            case SETTING -> new Dimension(Math.max(150, textWidth + 60), 34);
            case COMPACT -> new Dimension(Math.max(44, textWidth + 30), 30);
        };
        return new Dimension(size.width + margin * 2, size.height + margin * 2);
    }

    // ================= VẼ NÚT =================

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (!isEnabled()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
        }

        Theme theme = ThemeManager.getTheme();
        float p = progress;
        boolean pressed = getModel().isArmed() && getModel().isPressed();

        Color main = switch (kind) {
            case PRIMARY -> theme.accent;
            case DANGER -> theme.danger;
            default -> theme.text;
        };

        int x = margin;
        int y = margin;
        int w = getWidth() - margin * 2 - 1;
        int h = getHeight() - margin * 2 - 1;
        Shape shape = buildShape(x, y, w, h);

        // 1. Quầng sáng khi hover
        if (p > 0.01f) {
            int layers = (style == Style.COMPACT || style == Style.SETTING) ? 2 : 4;
            for (int i = layers; i >= 1; i--) {
                g2.setColor(withAlpha(main, (int) (34 * p / i)));
                g2.setStroke(new BasicStroke(2 + i * 3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(shape);
            }
        }

        // 2. Nền
        Color fill = mix(theme.button, theme.buttonHover, p);
        if (kind == Kind.PRIMARY) {
            fill = mix(fill, theme.accent, 0.18f * (1 - p));
        }
        if (pressed) {
            fill = mix(fill, main, 0.45f);
        }
        g2.setColor(fill);
        g2.fill(shape);

        // 3. Viền
        Color baseBorder = kind == Kind.PRIMARY ? theme.accent : theme.border;
        g2.setColor(mix(baseBorder, main, p));
        g2.setStroke(new BasicStroke(1.5f + p));
        g2.draw(shape);

        // 4. Phần trang trí + chữ: mỗi kiểu một khác
        Color accentColor = kind == Kind.NORMAL ? mix(theme.border, main, p) : main;
        Color textColor = kind == Kind.NORMAL ? theme.text : mix(theme.text, main, p);
        g2.setFont(getFont());
        switch (style) {
            case MENU -> paintMenu(g2, x, y, w, h, p, main, accentColor, textColor);
            case TILE -> paintTile(g2, x, y, w, h, p, accentColor, textColor, theme);
            case BACK -> paintBack(g2, x, y, w, h, p, accentColor, textColor);
            case SETTING -> paintSetting(g2, x, y, w, h, p, accentColor, textColor);
            case COMPACT -> drawCenteredText(g2, getText(), x, y, w, h, 0, textColor);
        }

        g2.dispose();
    }

    /** MENU: viên đá bên trái, chữ giữa trượt phải, gạch chân đứt quãng. */
    private void paintMenu(Graphics2D g2, int x, int y, int w, int h, float p,
                           Color main, Color accentColor, Color textColor) {
        drawGem(g2, x + 26, y + h / 2f, 5 + 2 * p, p, accentColor);
        drawCenteredText(g2, getText(), x, y, w, h, (int) (6 * p), textColor);

        if (p > 0.01f) {
            g2.setColor(withAlpha(main, (int) (255 * p)));
            g2.setStroke(new BasicStroke(2f));
            int ux = x + w / 2 - 54 + (int) (6 * p);
            int uy = y + h - 8;
            int[][] parts = {{0, 34}, {42, 84}, {92, 110}};
            for (int[] part : parts) {
                g2.drawLine(ux + (int) (part[0] * p), uy, ux + (int) (part[1] * p), uy);
            }
        }
    }

    /** TILE: viên đá to bên trái, chữ canh trái + dòng phụ, mũi tên trượt vào bên phải. */
    private void paintTile(Graphics2D g2, int x, int y, int w, int h, float p,
                           Color accentColor, Color textColor, Theme theme) {
        drawGem(g2, x + 30, y + h / 2f, 7 + 2 * p, p, accentColor);

        FontMetrics fm = g2.getFontMetrics();
        int textX = x + 56 + (int) (6 * p);
        g2.setColor(textColor);
        if (subtitle == null) {
            g2.drawString(getText(), textX, y + (h - fm.getHeight()) / 2 + fm.getAscent());
        } else {
            int titleY = y + h / 2 - 2;
            g2.drawString(getText(), textX, titleY);
            g2.setFont(getFont().deriveFont(Font.PLAIN, getFont().getSize2D() * 0.65f));
            g2.setColor(mix(theme.text, theme.border, 0.35f));
            g2.drawString(subtitle, textX, titleY + g2.getFontMetrics().getHeight() + 2);
        }

        if (p > 0.01f) {   // mũi tên lưỡi dao bên phải
            float ax = x + w - 22 - 10 * (1 - p);
            float ay = y + h / 2f;
            g2.setColor(withAlpha(accentColor, (int) (255 * p)));
            Path2D arrow = new Path2D.Float();
            arrow.moveTo(ax - 10, ay - 6);
            arrow.lineTo(ax + 4, ay);
            arrow.lineTo(ax - 10, ay + 6);
            arrow.lineTo(ax - 6, ay);
            arrow.closePath();
            g2.fill(arrow);
        }
    }

    /** BACK: hai mũi nhọn "‹‹" hiện ra bên trái, chữ trượt sang trái. */
    private void paintBack(Graphics2D g2, int x, int y, int w, int h, float p,
                           Color accentColor, Color textColor) {
        drawCenteredText(g2, getText(), x + 6, y, w, h, (int) (-4 * p), textColor);
        if (p > 0.01f) {
            g2.setColor(withAlpha(accentColor, (int) (255 * p)));
            float cy = y + h / 2f;
            for (int i = 0; i < 2; i++) {
                float cx = x + 30 + i * 9 - 6 * p;
                Path2D chevron = new Path2D.Float();
                chevron.moveTo(cx + 5, cy - 6);
                chevron.lineTo(cx - 3, cy);
                chevron.lineTo(cx + 5, cy + 6);
                chevron.lineTo(cx + 2, cy);
                chevron.closePath();
                g2.fill(chevron);
            }
        }
    }

    /** SETTING: chữ ở giữa, 2 mũi tên nhỏ "◂ ▸" hiện ra 2 bên khi hover. */
    private void paintSetting(Graphics2D g2, int x, int y, int w, int h, float p,
                              Color accentColor, Color textColor) {
        drawCenteredText(g2, getText(), x, y, w, h, 0, textColor);
        if (p > 0.01f) {
            g2.setColor(withAlpha(accentColor, (int) (255 * p)));
            float cy = y + h / 2f;
            float inset = 18 - 4 * p;
            for (int side = -1; side <= 1; side += 2) {
                float cx = side < 0 ? x + inset : x + w - inset;
                Path2D tri = new Path2D.Float();
                tri.moveTo(cx + side * 4, cy);
                tri.lineTo(cx - side * 3, cy - 5);
                tri.lineTo(cx - side * 3, cy + 5);
                tri.closePath();
                g2.fill(tri);
            }
        }
    }

    // ================= HÌNH DẠNG =================

    private Shape buildShape(int x, int y, int w, int h) {
        Path2D s = new Path2D.Float();
        switch (style) {
            case MENU -> {               // vát trên-trái & dưới-phải + vết khoét bậc thang
                int c = 11;
                s.moveTo(x + c, y);
                if (w > 140) {
                    int notch = x + w - 50;
                    s.lineTo(notch, y);
                    s.lineTo(notch, y + 4);
                    s.lineTo(notch + 12, y + 4);
                    s.lineTo(notch + 12, y + 2);
                    s.lineTo(notch + 20, y + 2);
                    s.lineTo(notch + 20, y);
                }
                s.lineTo(x + w, y);
                s.lineTo(x + w, y + h - c);
                s.lineTo(x + w - c, y + h);
                s.lineTo(x, y + h);
                s.lineTo(x, y + c);
            }
            case TILE -> {               // vát 2 góc trên + vết khoét ở giữa cạnh dưới
                int c = 12;
                int m = x + w / 2;
                s.moveTo(x + c, y);
                s.lineTo(x + w - c, y);
                s.lineTo(x + w, y + c);
                s.lineTo(x + w, y + h);
                s.lineTo(m + 30, y + h);
                s.lineTo(m + 30, y + h - 4);
                s.lineTo(m - 30, y + h - 4);
                s.lineTo(m - 30, y + h);
                s.lineTo(x, y + h);
                s.lineTo(x, y + c);
            }
            case BACK -> {               // đầu nhọn bên trái như mũi tên
                int tip = 14;
                int c = 8;
                s.moveTo(x, y + h / 2f);
                s.lineTo(x + tip, y);
                s.lineTo(x + w, y);
                s.lineTo(x + w, y + h - c);
                s.lineTo(x + w - c, y + h);
                s.lineTo(x + tip, y + h);
            }
            case SETTING -> {            // hình bình hành nghiêng
                int slant = 8;
                s.moveTo(x + slant, y);
                s.lineTo(x + w, y);
                s.lineTo(x + w - slant, y + h);
                s.lineTo(x, y + h);
            }
            case COMPACT -> {            // bát giác nhỏ: vát cả 4 góc
                int c = 5;
                s.moveTo(x + c, y);
                s.lineTo(x + w - c, y);
                s.lineTo(x + w, y + c);
                s.lineTo(x + w, y + h - c);
                s.lineTo(x + w - c, y + h);
                s.lineTo(x + c, y + h);
                s.lineTo(x, y + h - c);
                s.lineTo(x, y + c);
            }
        }
        s.closePath();
        return s;
    }

    // ================= TIỆN ÍCH VẼ =================

    private void drawCenteredText(Graphics2D g2, String text, int x, int y, int w, int h, int shift, Color color) {
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(color);
        g2.drawString(text, x + (w - fm.stringWidth(text)) / 2 + shift, y + (h - fm.getHeight()) / 2 + fm.getAscent());
    }

    /** Viên đá quý: rỗng khi bình thường, đầy + mọc 2 gai khi hover. */
    private static void drawGem(Graphics2D g2, float cx, float cy, float r, float p, Color color) {
        Path2D gem = new Path2D.Float();
        gem.moveTo(cx, cy - r);
        gem.lineTo(cx + r, cy);
        gem.lineTo(cx, cy + r);
        gem.lineTo(cx - r, cy);
        gem.closePath();
        g2.setColor(color);
        g2.setStroke(new BasicStroke(2f));
        g2.draw(gem);
        if (p > 0.01f) {
            g2.setColor(withAlpha(color, (int) (255 * p)));
            g2.fill(gem);
            float spike = 8 * p;
            for (int side = -1; side <= 1; side += 2) {
                Path2D blade = new Path2D.Float();
                blade.moveTo(cx + side * (r + 3), cy - 2);
                blade.lineTo(cx + side * (r + 3 + spike), cy);
                blade.lineTo(cx + side * (r + 3), cy + 2);
                blade.closePath();
                g2.fill(blade);
            }
        }
    }

    /** Trộn 2 màu: amount = 0 ra màu a, amount = 1 ra màu b. */
    private static Color mix(Color a, Color b, float amount) {
        amount = Math.max(0f, Math.min(1f, amount));
        int r = (int) (a.getRed() + (b.getRed() - a.getRed()) * amount);
        int g = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * amount);
        int bl = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * amount);
        return new Color(r, g, bl);
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
}