package minesweeper.ui;

import minesweeper.audio.SoundManager;
import minesweeper.game.Board;
import minesweeper.game.Cell;
import minesweeper.game.GameState;

import javax.swing.*;
import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class BoardPanel extends JPanel {

    private static final int PREFERRED_CELL_SIZE = 32;
    private static final int FRAME_PAD = 18;   // chừa chỗ quanh bàn chơi cho khung pha lê

    private Board board;
    private Runnable onBoardChanged = () -> { };
    private int hoverRow = -1;
    private int hoverCol = -1;

    // ----- Chuyển động -----
    private static final int REVEAL_MS = 170;   // thời gian 1 ô lật ra
    private static final int RIPPLE_MS = 22;    // độ trễ mỗi ô khi lan như gợn sóng
    private static final int FLAG_MS = 260;     // thời gian cờ rơi xuống
    private long[][] revealStart = new long[0][0];   // lúc ô bắt đầu lật (0 = không có hiệu ứng)
    private long[][] flagStart = new long[0][0];     // lúc cờ bắt đầu rơi
    private long animationEnd = 0;
    private long shakeStart = 0;                     // lúc bắt đầu rung màn hình (0 = không rung)
    private static final int SHAKE_MS = 420;
    private final Timer animationTimer = new Timer(15, e -> onAnimationTick());

    // ----- Bấm giữ chuột -----
    private boolean pressing = false;
    private boolean pressMiddle = false;
    private int pressRow = -1;
    private int pressCol = -1;

    public BoardPanel() {
        setOpaque(false);   // trong suốt, để thấy nền của màn chơi phía sau

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                startPress(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                clearPress();
                handleClick(e);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                updateHover(e);
                if (pressing) {
                    movePress(e);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverRow = -1;
                hoverCol = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    public void setBoard(Board board) {
        this.board = board;
        revealStart = new long[board.getRows()][board.getCols()];
        flagStart = new long[board.getRows()][board.getCols()];
        animationEnd = 0;
        clearPress();
        revalidate();
        repaint();
    }

    public void setOnBoardChanged(Runnable onBoardChanged) {
        this.onBoardChanged = onBoardChanged;
    }

    @Override
    public Dimension getPreferredSize() {
        if (board == null) {
            return new Dimension(300, 300);
        }
        return new Dimension(board.getCols() * PREFERRED_CELL_SIZE + FRAME_PAD * 2,
                board.getRows() * PREFERRED_CELL_SIZE + FRAME_PAD * 2);
    }

    // ================= SIZE & POSITION =================

    private int cellSize() {
        int byWidth = (getWidth() - FRAME_PAD * 2) / board.getCols();
        int byHeight = (getHeight() - FRAME_PAD * 2) / board.getRows();
        return Math.max(1, Math.min(byWidth, byHeight));
    }

    private int offsetX() {
        return (getWidth() - cellSize() * board.getCols()) / 2;
    }

    private int offsetY() {
        return (getHeight() - cellSize() * board.getRows()) / 2;
    }

    private int[] cellAt(int x, int y) {
        int size = cellSize();
        int col = Math.floorDiv(x - offsetX(), size);
        int row = Math.floorDiv(y - offsetY(), size);
        if (!board.isInside(row, col)) {
            return null;
        }
        return new int[]{row, col};
    }

    // ================= MOUSE =================

    private void handleClick(MouseEvent e) {
        if (board == null) {
            return;
        }
        int[] pos = cellAt(e.getX(), e.getY());
        if (pos == null) {
            return;
        }
        int row = pos[0];
        int col = pos[1];
        Cell cell = board.getCell(row, col);
        GameState before = board.getState();
        boolean[][][] snap = snapshot();
        String sound;

        if (SwingUtilities.isLeftMouseButton(e)) {
            if (cell.isRevealed()) {
                board.chord(row, col);
            } else if (!cell.isFlagged()) {
                board.reveal(row, col);
            }
            sound = SoundManager.SFX_CLICK;
        } else if (SwingUtilities.isRightMouseButton(e)) {
            if (cell.isRevealed()) {
                return;
            }
            board.toggleFlag(row, col);
            sound = SoundManager.SFX_FLAG;
        } else if (SwingUtilities.isMiddleMouseButton(e)) {
            board.chord(row, col);
            sound = SoundManager.SFX_CLICK;
        } else {
            return;
        }

        if (board.getState() != before) {
            if (board.getState() == GameState.LOST) {
                sound = null;
            } else if (board.getState() == GameState.WON) {
                sound = SoundManager.SFX_WIN;
            }
        }
        if (sound != null && before != GameState.WON && before != GameState.LOST) {
            SoundManager.playSfx(sound);
        }

        startAnimations(snap, row, col);
        repaint();
        onBoardChanged.run();
    }

    // ================= CHUYỂN ĐỘNG =================

    /** Rung bàn chơi khoảng 0,4 giây (khi đạp mìn). */
    public void shake() {
        shakeStart = System.currentTimeMillis();
        animationEnd = Math.max(animationEnd, shakeStart + SHAKE_MS);
        animationTimer.start();
    }

    /** Chụp lại ô nào đang mở, ô nào đang cắm cờ (trước khi bấm). */
    private boolean[][][] snapshot() {
        boolean[][][] snap = new boolean[2][board.getRows()][board.getCols()];
        for (int r = 0; r < board.getRows(); r++) {
            for (int c = 0; c < board.getCols(); c++) {
                snap[0][r][c] = board.getCell(r, c).isRevealed();
                snap[1][r][c] = board.getCell(r, c).isFlagged();
            }
        }
        return snap;
    }

    /** So với lúc trước khi bấm: ô nào mới mở / mới cắm cờ thì cho chạy hiệu ứng, lan ra từ chỗ bấm. */
    private void startAnimations(boolean[][][] before, int fromRow, int fromCol) {
        long now = System.currentTimeMillis();
        for (int r = 0; r < board.getRows(); r++) {
            for (int c = 0; c < board.getCols(); c++) {
                Cell cell = board.getCell(r, c);
                long delay = Math.round(Math.hypot(r - fromRow, c - fromCol) * RIPPLE_MS);
                if (cell.isRevealed() && !before[0][r][c]) {
                    revealStart[r][c] = now + delay;
                    animationEnd = Math.max(animationEnd, revealStart[r][c] + REVEAL_MS);
                }
                if (cell.isFlagged() && !before[1][r][c]) {
                    flagStart[r][c] = now + delay;
                    animationEnd = Math.max(animationEnd, flagStart[r][c] + FLAG_MS);
                }
            }
        }
        if (animationEnd > now) {
            animationTimer.start();
        }
    }

    private void onAnimationTick() {
        repaint();
        if (System.currentTimeMillis() > animationEnd) {
            animationTimer.stop();
        }
    }

    /** -1 = chưa tới lượt, 0..1 = đang chạy, 1 = xong (hoặc ô không có hiệu ứng). */
    private static float animationProgress(long start, int duration, long now) {
        if (start == 0) {
            return 1f;
        }
        if (now < start) {
            return -1f;
        }
        return Math.min(1f, (now - start) / (float) duration);
    }

    /** Chạy nhanh lúc đầu, chậm dần về cuối. */
    private static float easeOut(float t) {
        float u = 1f - t;
        return 1f - u * u * u;
    }

    /** Giống easeOut nhưng vượt quá đích một chút rồi lùi về (cảm giác "nảy"). */
    private static float easeOutBack(float t) {
        float c = 1.7f;
        float u = t - 1f;
        return 1f + (c + 1f) * u * u * u + c * u * u;
    }

    // ================= BẤM GIỮ CHUỘT (XEM TRƯỚC) =================

    private void startPress(MouseEvent e) {
        if (board == null || board.isGameOver()) {
            return;
        }
        boolean left = SwingUtilities.isLeftMouseButton(e);
        boolean middle = SwingUtilities.isMiddleMouseButton(e);
        if (!left && !middle) {
            return;
        }
        pressing = true;
        pressMiddle = middle;
        movePress(e);
    }

    private void movePress(MouseEvent e) {
        int[] pos = cellAt(e.getX(), e.getY());
        pressRow = pos == null ? -1 : pos[0];
        pressCol = pos == null ? -1 : pos[1];
        repaint();
    }

    private void clearPress() {
        pressing = false;
        pressRow = -1;
        pressCol = -1;
    }

    /** Ô này có đang "lún xuống" vì người chơi bấm giữ chuột không? */
    private boolean isPressedLook(int row, int col) {
        if (!pressing || pressRow < 0) {
            return false;
        }
        Cell cell = board.getCell(row, col);
        if (cell.isRevealed() || cell.isFlagged()) {
            return false;
        }
        boolean chord = pressMiddle || board.getCell(pressRow, pressCol).isRevealed();
        if (chord) {
            // Bấm giữ trên 1 con số: 8 ô xung quanh lún xuống
            return Math.abs(row - pressRow) <= 1 && Math.abs(col - pressCol) <= 1;
        }
        return row == pressRow && col == pressCol;
    }

    private void updateHover(MouseEvent e) {
        if (board == null) {
            return;
        }
        int[] pos = cellAt(e.getX(), e.getY());
        int newRow = pos == null ? -1 : pos[0];
        int newCol = pos == null ? -1 : pos[1];
        if (newRow != hoverRow || newCol != hoverCol) {
            hoverRow = newRow;
            hoverCol = newCol;
            repaint();
        }
    }

    // ================= DRAWING =================

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (board == null) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Rung màn hình: dịch cả bàn chơi qua lại, biên độ nhỏ dần
        long shakeTime = System.currentTimeMillis() - shakeStart;
        if (shakeStart != 0 && shakeTime < SHAKE_MS) {
            float amp = 10f * (1f - shakeTime / (float) SHAKE_MS);
            g2.translate(amp * Math.sin(shakeTime * 0.09), amp * 0.6 * Math.cos(shakeTime * 0.077));
        }

        int size = cellSize();
        int ox = offsetX();
        int oy = offsetY();
        Font numberFont = GameFonts.numbers(Math.max(8f, size * 0.40f));

        paintFrame(g2, ox, oy, size * board.getCols(), size * board.getRows());

        for (int r = 0; r < board.getRows(); r++) {
            for (int c = 0; c < board.getCols(); c++) {
                int x = ox + c * size;
                int y = oy + r * size;
                drawCell(g2, r, c, x, y, size, numberFont);
            }
        }
        g2.dispose();
    }

    private void drawCell(Graphics2D g2, int row, int col, int x, int y, int size, Font numberFont) {
        Theme theme = ThemeManager.getTheme();
        Cell cell = board.getCell(row, col);
        boolean lost = board.getState() == GameState.LOST;
        long now = System.currentTimeMillis();

        // Khe hở giữa các ô (thay cho đường kẻ lưới)
        int gap = Math.max(2, size / 15);
        int ix = x + gap / 2;
        int iy = y + gap / 2;
        int is = size - gap;
        float cx = x + size / 2f;
        float cy = y + size / 2f;

        if (cell.isRevealed()) {
            float t = animationProgress(revealStart[row][col], REVEAL_MS, now);
            if (t < 0f) {
                // Gợn sóng chưa lan tới ô này: vẫn vẽ như ô chưa mở
                drawStone(g2, ix, iy, is, false, true);
                return;
            }

            // Ô đã mở: phẳng, tối hơn, như bị "lún xuống"
            boolean exploded = board.isExplodedCell(row, col);
            g2.setColor(exploded ? theme.exploded : theme.cellRevealed);
            g2.fillRect(ix, iy, is, is);

            // Nội dung (số / mìn) "bật" ra: từ 55% cỡ lên hơi quá 100% rồi về đúng cỡ
            Graphics2D content = (Graphics2D) g2.create();
            if (t < 1f) {
                float scale = 0.55f + 0.45f * easeOutBack(t);
                content.translate(cx, cy);
                content.scale(scale, scale);
                content.translate(-cx, -cy);
            }
            drawRevealedContent(content, cell, exploded, x, y, size, numberFont);
            content.dispose();

            // Viên đá cũ thu nhỏ và mờ dần đi
            if (t < 1f) {
                float k = 1f - easeOut(t);
                Graphics2D old = (Graphics2D) g2.create();
                old.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, k));
                float scale = 0.6f + 0.4f * k;
                old.translate(cx, cy);
                old.scale(scale, scale);
                old.translate(-cx, -cy);
                drawStone(old, ix, iy, is, false, true);
                old.dispose();
            }
        } else {
            if (isPressedLook(row, col)) {
                // Đang bấm giữ chuột: ô "lún xuống" để xem trước
                g2.setColor(Gfx.mix(theme.cellHidden, theme.cellRevealed, 0.55f));
                g2.fillRect(ix, iy, is, is);
            } else {
                boolean hover = row == hoverRow && col == hoverCol && !board.isGameOver();
                drawStone(g2, ix, iy, is, hover, !cell.isFlagged());
            }

            if (cell.isFlagged()) {
                // Cờ rơi từ trên xuống rồi nảy nhẹ
                float t = animationProgress(flagStart[row][col], FLAG_MS, now);
                Graphics2D flagG = (Graphics2D) g2.create();
                if (t >= 0f && t < 1f) {
                    flagG.translate(0, -size * 0.45f * (1f - easeOutBack(t)));
                    flagG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, t * 3f)));
                }
                if (t >= 0f) {
                    boolean wrongFlag = lost && !cell.isMine();
                    if (wrongFlag) {
                        if (!drawIcon(flagG, "flag_wrong", x, y, size)) {
                            drawFlag(flagG, x, y, size);
                            drawCross(flagG, x, y, size);
                        }
                    } else {
                        if (!drawIcon(flagG, "flag", x, y, size)) {
                            drawFlag(flagG, x, y, size);
                        }
                    }
                }
                flagG.dispose();
            }
        }
    }

    /** Vẽ thứ nằm trong ô đã mở: cờ (khi thắng/thua), mìn, mìn nổ hoặc con số. */
    private void drawRevealedContent(Graphics2D g2, Cell cell, boolean exploded, int x, int y, int size, Font numberFont) {
        if (cell.isMine()) {
            if (cell.isFlagged()) {
                if (!drawIcon(g2, "flag", x, y, size)) {
                    drawFlag(g2, x, y, size);
                }
            } else if (exploded) {
                if (!drawIcon(g2, "mine_exploded", x, y, size)) {
                    drawMine(g2, x, y, size);
                }
            } else {
                if (!drawIcon(g2, "mine", x, y, size)) {
                    drawMine(g2, x, y, size);
                }
            }
        } else if (cell.getAdjacentMines() > 0) {
            drawNumber(g2, cell.getAdjacentMines(), x, y, size, numberFont);
        }
    }

    /** Ô chưa mở: viên đá góc vát, cạnh trên-trái sáng, cạnh dưới-phải tối. */
    private void drawStone(Graphics2D g2, int x, int y, int s, boolean hover, boolean showFacet) {
        Theme theme = ThemeManager.getTheme();
        Color base = hover ? theme.cellHiddenHover : theme.cellHidden;
        int cut = Math.max(2, s / 7);
        Shape stone = chamfer(x, y, s, s, cut);

        g2.setColor(base);
        g2.fill(stone);

        g2.setStroke(new BasicStroke(Math.max(1f, s / 22f)));
        g2.setColor(mix(base, Color.WHITE, 0.22f));          // cạnh sáng
        g2.drawLine(x + cut, y, x + s, y);
        g2.drawLine(x, y + cut, x, y + s);
        g2.drawLine(x, y + cut, x + cut, y);
        g2.setColor(mix(base, Color.BLACK, 0.30f));          // cạnh tối
        g2.drawLine(x, y + s, x + s - cut, y + s);
        g2.drawLine(x + s, y, x + s, y + s - cut);
        g2.drawLine(x + s - cut, y + s, x + s, y + s - cut);

        if (showFacet && s >= 24) {                          // viên đá nhỏ ở góc trên-phải
            float cx = x + s * 0.78f;
            float cy = y + s * 0.22f;
            float r = s * 0.08f;
            Path2D facet = new Path2D.Float();
            facet.moveTo(cx, cy - r);
            facet.lineTo(cx + r, cy);
            facet.lineTo(cx, cy + r);
            facet.lineTo(cx - r, cy);
            facet.closePath();
            g2.setColor(mix(base, Color.WHITE, 0.14f));
            g2.fill(facet);
        }

        if (hover) {                                         // viền tím + quầng sáng khi rê chuột
            g2.setColor(withAlpha(theme.accent, 70));
            g2.setStroke(new BasicStroke(4f));
            g2.draw(stone);
            g2.setColor(theme.accent);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(stone);
        }
        g2.setStroke(new BasicStroke(1f));
    }

    /** Khung pha lê bao quanh bàn chơi. */
    private void paintFrame(Graphics2D g2, int x, int y, int w, int h) {
        Theme theme = ThemeManager.getTheme();
        int pad = 8;
        int fx = x - pad;
        int fy = y - pad;
        int fw = w + pad * 2;
        int fh = h + pad * 2;
        Shape frame = chamfer(fx, fy, fw, fh, 14);

        for (int i = 3; i >= 1; i--) {                       // quầng sáng tím mờ
            g2.setColor(withAlpha(theme.accent, 22 / i));
            g2.setStroke(new BasicStroke(i * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(frame);
        }

        g2.setColor(theme.gridLine);                         // màu "vữa" giữa các viên đá
        g2.fill(frame);
        g2.setColor(mix(theme.border, theme.accent, 0.5f));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(frame);

        g2.setColor(theme.accent);                           // 2 góc có vạch tím đậm
        g2.setStroke(new BasicStroke(3f));
        int len = 22;
        g2.drawLine(fx + fw - len, fy, fx + fw, fy);
        g2.drawLine(fx + fw, fy, fx + fw, fy + len);
        g2.drawLine(fx, fy + fh - len, fx, fy + fh);
        g2.drawLine(fx, fy + fh, fx + len, fy + fh);
        g2.setStroke(new BasicStroke(1f));
    }

    /** Hình chữ nhật vát góc trên-trái và dưới-phải. */
    private static Shape chamfer(int x, int y, int w, int h, int cut) {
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

    private static Color mix(Color a, Color b, float t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    /** Vẽ icon PNG vào giữa ô. Trả về false nếu không tìm thấy ảnh (để vẽ kiểu cũ thay thế). */
    private boolean drawIcon(Graphics2D g2, String name, int x, int y, int size) {
        int iconSize = Math.max(1, size - 4);

        // Windows phóng to 125% / 150% => cần ảnh nhiều điểm ảnh hơn thì mới nét
        double scale = g2.getTransform().getScaleX();
        int pixels = (int) Math.ceil(iconSize * scale);

        BufferedImage image = Images.icon(name, pixels);
        if (image == null) {
            return false;
        }
        int offset = (size - iconSize) / 2;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.drawImage(image, x + offset, y + offset, iconSize, iconSize, null);
        return true;
    }

    private void drawNumber(Graphics2D g2, int number, int x, int y, int size, Font font) {
        Theme theme = ThemeManager.getTheme();
        Color color = theme.numberColors[number];

        // 1. Viên đá quý mờ phía sau, cùng màu với con số
        float cx = x + size / 2f;
        float cy = y + size / 2f;
        float r = size * 0.36f;
        Path2D gem = new Path2D.Float();
        gem.moveTo(cx, cy - r);
        gem.lineTo(cx + r, cy);
        gem.lineTo(cx, cy + r);
        gem.lineTo(cx - r, cy);
        gem.closePath();
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), theme.dark ? 38 : 30));
        g2.fill(gem);

        // 2. Biến chữ số thành một "hình" để vừa viền vừa tô được
        TextLayout layout = new TextLayout(String.valueOf(number), font, g2.getFontRenderContext());
        Shape raw = layout.getOutline(null);              // hình chữ số, chưa đặt vào ô
        Rectangle2D bounds = raw.getBounds2D();              // khung bao sát nét chữ thật
        double tx = cx - bounds.getCenterX();                // dời tâm chữ trùng tâm ô
        double ty = cy - bounds.getCenterY();
        Shape shape = AffineTransform.getTranslateInstance(tx, ty).createTransformedShape(raw);

        // 3. Viền: tối ở theme tối (giống viền icon), trắng ở theme sáng
        float outline = Math.max(2f, size / 14f);
        g2.setColor(theme.dark ? new Color(0x0D0E12) : Color.WHITE);
        g2.setStroke(new BasicStroke(outline, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(shape);
        g2.setStroke(new BasicStroke(1f));   // trả lại nét mảnh cho đường kẻ ô

        // 4. Tô màu con số
        g2.setColor(color);
        g2.fill(shape);
    }

    private void drawMine(Graphics2D g2, int x, int y, int size) {
        int pad = size / 4;
        int d = size - 2 * pad;
        int cx = x + size / 2;
        int cy = y + size / 2;

        g2.setColor(ThemeManager.getTheme().mine);
        g2.setStroke(new BasicStroke(Math.max(1f, size / 14f)));
        int spike = d / 2 + pad / 2;
        g2.drawLine(cx - spike, cy, cx + spike, cy);
        g2.drawLine(cx, cy - spike, cx, cy + spike);
        int diag = (int) (spike * 0.7);
        g2.drawLine(cx - diag, cy - diag, cx + diag, cy + diag);
        g2.drawLine(cx - diag, cy + diag, cx + diag, cy - diag);
        g2.fillOval(x + pad, y + pad, d, d);

        g2.setColor(ThemeManager.getTheme().mineShine);
        int shine = Math.max(2, d / 4);
        g2.fillOval(x + pad + d / 4, y + pad + d / 4, shine, shine);
        g2.setStroke(new BasicStroke(1f));
    }

    private void drawFlag(Graphics2D g2, int x, int y, int size) {
        int poleX = x + (int) (size * 0.58);
        int top = y + (int) (size * 0.2);
        int bottom = y + (int) (size * 0.78);

        g2.setColor(ThemeManager.getTheme().mine);
        g2.setStroke(new BasicStroke(Math.max(1f, size / 16f)));
        g2.drawLine(poleX, top, poleX, bottom);
        g2.fillRect(x + (int) (size * 0.3), bottom - 1, (int) (size * 0.45), Math.max(2, size / 12));

        g2.setColor(ThemeManager.getTheme().flag);
        int[] xs = {poleX, poleX, x + (int) (size * 0.22)};
        int[] ys = {top, y + (int) (size * 0.52), y + (int) (size * 0.36)};
        g2.fillPolygon(xs, ys, 3);
        g2.setStroke(new BasicStroke(1f));
    }

    private void drawCross(Graphics2D g2, int x, int y, int size) {
        int pad = size / 5;
        g2.setColor(ThemeManager.getTheme().cross);
        g2.setStroke(new BasicStroke(Math.max(1.5f, size / 12f)));
        g2.drawLine(x + pad, y + pad, x + size - pad, y + size - pad);
        g2.drawLine(x + pad, y + size - pad, x + size - pad, y + pad);
        g2.setStroke(new BasicStroke(1f));
    }
}