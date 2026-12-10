package minesweeper.ui;

import minesweeper.audio.SoundManager;
import minesweeper.game.Board;
import minesweeper.game.Cell;
import minesweeper.game.GameState;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class BoardPanel extends JPanel {

    private static final int PREFERRED_CELL_SIZE = 32;

    private Board board;
    private Runnable onBoardChanged = () -> { };
    private int hoverRow = -1;
    private int hoverCol = -1;

    public BoardPanel() {

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                handleClick(e);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e);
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
        return new Dimension(board.getCols() * PREFERRED_CELL_SIZE, board.getRows() * PREFERRED_CELL_SIZE);
    }

    // ================= SIZE & POSITION =================

    private int cellSize() {
        int byWidth = getWidth() / board.getCols();
        int byHeight = getHeight() / board.getRows();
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
                sound = SoundManager.SFX_EXPLOSION;
            } else if (board.getState() == GameState.WON) {
                sound = SoundManager.SFX_WIN;
            }
        }
        if (before != GameState.WON && before != GameState.LOST) {
            SoundManager.playSfx(sound);
        }

        repaint();
        onBoardChanged.run();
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

        int size = cellSize();
        int ox = offsetX();
        int oy = offsetY();
        Font numberFont = new Font("SansSerif", Font.BOLD, Math.max(8, (int) (size * 0.6)));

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

        if (cell.isRevealed()) {
            boolean exploded = board.isExplodedCell(row, col);
            g2.setColor(exploded ? theme.exploded : theme.cellRevealed);
            g2.fillRect(x, y, size, size);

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
        } else {
            boolean hover = row == hoverRow && col == hoverCol && !board.isGameOver();
            g2.setColor(hover ? theme.cellHiddenHover : theme.cellHidden);
            g2.fillRect(x, y, size, size);

            if (cell.isFlagged()) {
                boolean wrongFlag = lost && !cell.isMine();
                if (wrongFlag) {
                    if (!drawIcon(g2, "flag_wrong", x, y, size)) {
                        drawFlag(g2, x, y, size);
                        drawCross(g2, x, y, size);
                    }
                } else {
                    if (!drawIcon(g2, "flag", x, y, size)) {
                        drawFlag(g2, x, y, size);
                    }
                }
            }
        }

        g2.setColor(theme.gridLine);
        g2.drawRect(x, y, size, size);
    }

    /** Vẽ icon PNG vào giữa ô. Trả về false nếu không tìm thấy ảnh (để vẽ kiểu cũ thay thế). */
    private boolean drawIcon(Graphics2D g2, String name, int x, int y, int size) {
        int iconSize = Math.max(1, size - 4);
        BufferedImage image = Images.icon(name, iconSize);
        if (image == null) {
            return false;
        }
        int offset = (size - iconSize) / 2;
        g2.drawImage(image, x + offset, y + offset, null);
        return true;
    }

    private void drawNumber(Graphics2D g2, int number, int x, int y, int size, Font font) {
        String text = String.valueOf(number);
        g2.setFont(font);
        g2.setColor(ThemeManager.getTheme().numberColors[number]);
        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (size - fm.stringWidth(text)) / 2;
        int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, tx, ty);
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