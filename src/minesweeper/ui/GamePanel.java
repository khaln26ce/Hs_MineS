package minesweeper.ui;

import minesweeper.StatsManager;
import minesweeper.audio.SoundManager;
import minesweeper.game.Board;
import minesweeper.game.GameState;
import minesweeper.game.Difficulty;

import javax.swing.*;
import java.awt.*;

public class GamePanel extends JPanel {

    private final MainWindow window;
    private final BoardPanel boardPanel = new BoardPanel();
    private final HudBox mineBox = new HudBox(HudBox.Icon.MINE, "MINES LEFT");
    private final HudBox timeBox = new HudBox(HudBox.Icon.CLOCK, "SECONDS");
    private final ModeChip modeChip = new ModeChip();
    private final StatsCard statsCard = new StatsCard();
    private final PaceCard paceCard = new PaceCard();
    private final ProgressCard progressCard = new ProgressCard();
    private Timer resultDelay;           // đợi một chút rồi mới hiện màn kết quả
    private JPanel leftColumn;
    private JPanel rightColumn;
    private final Timer timer;

    private Board board;
    private int rows;
    private int cols;
    private int mines;
    private int seconds;
    private boolean resultShown;
    private Difficulty difficulty;   // Easy/Normal/Hard, hoặc null nếu là Custom
    private boolean newRecord;       // ván vừa rồi có phá kỷ lục không

    public GamePanel(MainWindow window) {
        this.window = window;
        setLayout(new BorderLayout());

        timer = new Timer(1000, e -> tick());

        add(createTopBar(), BorderLayout.NORTH);
        add(new KeyHintBar(), BorderLayout.SOUTH);

        JPanel boardHolder = new JPanel(new BorderLayout());
        boardHolder.setOpaque(false);
        boardHolder.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        boardHolder.add(boardPanel, BorderLayout.CENTER);
        add(boardHolder, BorderLayout.CENTER);

        // ----- 2 cột thẻ ở hai bên bàn chơi -----
        leftColumn = column(statsCard, paceCard);
        rightColumn = column(progressCard);
        add(leftColumn, BorderLayout.WEST);
        add(rightColumn, BorderLayout.EAST);

        // Cửa sổ hẹp thì ẩn 2 cột để bàn chơi đủ chỗ
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                boolean wide = getWidth() >= 1180;
                leftColumn.setVisible(wide);
                rightColumn.setVisible(wide);
            }
        });

        boardPanel.setOnBoardChanged(this::onBoardChanged);
        window.getGameOver().setActions(this::resetGame, this::backToMenu);
    }

    // ================= NỀN =================

    private java.awt.image.BufferedImage backgroundCache;
    private Theme backgroundTheme;

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        double scale = g2.getTransform().getScaleX();
        int pw = (int) Math.ceil(getWidth() * scale);
        int ph = (int) Math.ceil(getHeight() * scale);
        Theme theme = ThemeManager.getTheme();

        // Chỉ vẽ lại nền khi đổi cỡ cửa sổ hoặc đổi theme, còn lại dùng ảnh đã vẽ sẵn
        if (backgroundCache == null || backgroundCache.getWidth() != pw
                || backgroundCache.getHeight() != ph || backgroundTheme != theme) {
            backgroundCache = paintBackground(pw, ph, scale, theme);
            backgroundTheme = theme;
        }
        g2.drawImage(backgroundCache, 0, 0, getWidth(), getHeight(), null);
    }

    /** Nền: lưới chấm li ti + biểu tượng pha lê rất mờ + viền tối 4 góc. */
    private java.awt.image.BufferedImage paintBackground(int w, int h, double scale, Theme theme) {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(theme.background);
        g2.fillRect(0, 0, w, h);

        // 1. Lưới chấm
        int step = (int) Math.round(28 * scale);
        int dot = Math.max(2, (int) Math.round(2 * scale));
        g2.setColor(Gfx.mix(theme.background, theme.border, 0.35f));
        for (int y = step / 2; y < h; y += step) {
            for (int x = step / 2; x < w; x += step) {
                g2.fillOval(x - dot / 2, y - dot / 2, dot, dot);
            }
        }

        // 2. Biểu tượng pha lê rất mờ ở giữa
        int size = (int) (Math.min(w, h) * 1.05);
        java.awt.image.BufferedImage emblem = Images.tinted("/images/logo/emblem_white.png", size, size, theme.text);
        if (emblem != null) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, theme.dark ? 0.04f : 0.05f));
            g2.drawImage(emblem, (w - size) / 2, (h - size) / 2 + h / 20, null);
            g2.setComposite(AlphaComposite.SrcOver);
        }

        // 3. Viền tối 4 góc (vignette)
        float radius = Math.max(w, h) * 0.75f;
        Color edge = new Color(0, 0, 0, theme.dark ? 120 : 35);
        g2.setPaint(new RadialGradientPaint(w / 2f, h / 2f, radius,
                new float[]{0.5f, 1f}, new Color[]{new Color(0, 0, 0, 0), edge}));
        g2.fillRect(0, 0, w, h);

        g2.dispose();
        return img;
    }

    private JPanel createTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(10, 14, 4, 14));

        // ----- Trái: nút Menu (kiểu BACK) -----
        CrystalButton menuButton = new CrystalButton("Menu", CrystalButton.Kind.NORMAL, CrystalButton.Style.BACK);
        menuButton.setPreferredSize(new Dimension(130, 56));
        menuButton.addActionListener(e -> backToMenu());

        // ----- Giữa: ô đếm mìn, nút Reset pha lê, ô đồng hồ -----
        EmblemButton resetButton = new EmblemButton();
        resetButton.addActionListener(e -> resetGame());

        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
        center.setOpaque(false);
        center.add(mineBox);
        center.add(resetButton);
        center.add(timeBox);

        // Hai bên rộng bằng nhau để phần giữa luôn nằm chính giữa
        Dimension sideSize = new Dimension(220, 72);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        left.setOpaque(false);
        left.setPreferredSize(sideSize);
        left.add(menuButton);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 16));
        right.setOpaque(false);
        right.setPreferredSize(sideSize);
        right.add(modeChip);

        bar.add(left, BorderLayout.WEST);
        bar.add(center, BorderLayout.CENTER);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ================= GAME FLOW =================

    public void newGame(int rows, int cols, int mines) {
        this.rows = rows;
        this.cols = cols;
        this.mines = mines;
        this.difficulty = findDifficulty(rows, cols, mines);
        String mode = difficulty == null ? "CUSTOM" : difficulty.getDisplayName().toUpperCase();
        modeChip.setText(mode + " · " + rows + "×" + cols);
        resetGame();
    }

    /** Trả về Easy/Normal/Hard nếu kích thước khớp, không khớp thì trả về null (Custom). */
    private Difficulty findDifficulty(int rows, int cols, int mines) {
        for (Difficulty d : Difficulty.values()) {
            if (d.getRows() == rows && d.getCols() == cols && d.getMines() == mines) {
                return d;
            }
        }
        return null;
    }

    public void resetGame() {
        timer.stop();
        cancelResult();
        SoundManager.stopLoseMusic();
        seconds = 0;
        resultShown = false;
        board = new Board(rows, cols, mines);
        boardPanel.setBoard(board);
        updateLabels();
    }

    private void onBoardChanged() {
        if (board.getState() == GameState.PLAYING && !timer.isRunning()) {
            timer.start();
        }
        if (board.isGameOver()) {
            timer.stop();
        }
        updateLabels();

        if (board.isGameOver() && !resultShown) {
            resultShown = true;

            boolean won = board.getState() == GameState.WON;
            String mode = difficulty == null ? StatsManager.CUSTOM : difficulty.name();
            newRecord = StatsManager.recordGame(mode, won, seconds);
            updateLabels();   // cập nhật thẻ THIS MODE với kết quả vừa lưu


            if (won) {
                window.playWinFlash();
            } else {
                // Trúng đòn: màn hình đỏ + rung, nhạc thua chạy NGAY (không có thì phát tiếng nổ)
                window.playDamage();
                boardPanel.shake();
                if (!SoundManager.playLoseMusic()) {
                    SoundManager.playSfx(SoundManager.SFX_EXPLOSION);
                }
            }

            // Đợi mìn lộ ra hết rồi mới hiện màn kết quả
            resultDelay = new Timer(won ? 900 : GameOverOverlay.LOSE_OPEN, e -> showResult());
            resultDelay.setRepeats(false);
            resultDelay.start();
        }
    }

    /** Một cột dọc gồm 2 thẻ, cách nhau 16px. */
    /** Một cột dọc gồm các thẻ, cách nhau 16px. */
    private JPanel column(SideCard... cards) {
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setBorder(BorderFactory.createEmptyBorder(28, 24, 0, 24));
        for (int i = 0; i < cards.length; i++) {
            if (i > 0) {
                col.add(Box.createVerticalStrut(16));
            }
            col.add(cards[i]);
        }
        return col;
    }

    /** Cập nhật 3 thẻ số liệu: THIS MODE, RECORD CHASE, PROGRESS. */
    private void updateSideCards() {
        String mode = difficulty == null ? StatsManager.CUSTOM : difficulty.name();

        // THIS MODE
        int best = StatsManager.getBestTime(mode);
        int winRate = StatsManager.getWinRate(mode);
        statsCard.setStats(
                best == -1 ? "-" : best + " s",
                winRate == -1 ? "-" : winRate + "%",
                String.valueOf(StatsManager.getStreak(mode)),
                String.valueOf(StatsManager.getPlayed(mode)));

        // RECORD CHASE
        if (difficulty == null) {
            paceCard.setPace("Custom board", "Records: Easy / Normal / Hard only", PaceCard.Mood.NONE);
        } else if (board.getState() == GameState.WON && newRecord) {
            paceCard.setPace("NEW RECORD!", seconds + " s", PaceCard.Mood.GOOD);
        } else if (best == -1) {
            paceCard.setPace("No record yet", "Win once to set one", PaceCard.Mood.NONE);
        } else if (seconds < best) {
            paceCard.setPace((best - seconds) + " s left", "to beat " + best + " s", PaceCard.Mood.GOOD);
        } else {
            paceCard.setPace("+" + (seconds - best + 1) + " s over", "record is " + best + " s", PaceCard.Mood.BAD);
        }

        // PROGRESS
        float cleared = board.getRevealedCount() / (float) board.getSafeCellCount();
        int flags = board.getMineCount() - board.getRemainingMines();
        progressCard.setProgress(cleared, flags, board.getMineCount());
    }

    private void tick() {
        if (seconds < 999) {
            seconds++;
        }
        updateLabels();
    }

    private void updateLabels() {
        mineBox.setValue(String.format("%03d", board.getRemainingMines()));
        timeBox.setValue(String.format("%03d", seconds));
        updateSideCards();
    }

    /** Huỷ màn kết quả đang chờ hiện / đang hiện. */
    private void cancelResult() {
        if (resultDelay != null) {
            resultDelay.stop();
        }
        window.getGameOver().close();
    }

    private void showResult() {
        boolean won = board.getState() == GameState.WON;
        String modeName = difficulty == null ? "Custom" : difficulty.getDisplayName();
        String player = System.getProperty("user.name", "player");

        if (won) {
            String note;
            if (difficulty == null) {
                note = modeName;
            } else if (newRecord) {
                note = "NEW RECORD  ·  " + modeName;
            } else {
                int best = StatsManager.getBestTime(difficulty.name());
                note = "Best " + best + " s  ·  " + modeName;
            }
            String[] lines = {
                    "Clean sweep, " + player + ".",
                    "Not a single boom, " + player + ".",
                    "The field is yours, " + player + "."
            };
            window.getGameOver().showResult(true, seconds + " s", "Finished in", note, pick(lines));
        } else {
            int percent = Math.round(board.getRevealedCount() * 100f / board.getSafeCellCount());
            int r = board.getExplodedRow() + 1;
            int c = board.getExplodedCol() + 1;
            String[] lines = {
                    "\"Goodbye " + player + ", see you at cell (" + r + ", " + c + ")\"",
                    "\"That number was lying, " + player + ".\"",
                    "\"Mine 1 – " + player + " 0\"",
                    "\"Even the flags saw that coming, " + player + ".\"",
                    "\"" + player + " is out.\"",
                    "\"" + player + " heard a door open gently from the afterlife.\"",
                    "\"" + player + " too soft for this world.\""
            };
            window.getGameOver().showResult(false, percent + "%", "You cleared...",
                    seconds + " s  ·  " + modeName, pick(lines));
        }
    }

    private static String pick(String[] options) {
        return options[(int) (Math.random() * options.length)];
    }

    private void backToMenu() {
        timer.stop();
        cancelResult();
        window.showScreen(MainWindow.SCREEN_MENU);
    }
}