package minesweeper.ui;

import minesweeper.StatsManager;
import minesweeper.game.Board;
import minesweeper.game.GameState;
import minesweeper.game.Difficulty;

import javax.swing.*;
import java.awt.*;

public class GamePanel extends JPanel {

    private final MainWindow window;
    private final BoardPanel boardPanel = new BoardPanel();
    private final JLabel mineLabel = new JLabel();
    private final JLabel timeLabel = new JLabel();
    private final JLabel modeLabel = new JLabel();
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

        JPanel boardHolder = new JPanel(new BorderLayout());
        boardHolder.setOpaque(false);
        boardHolder.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        boardHolder.add(boardPanel, BorderLayout.CENTER);
        add(boardHolder, BorderLayout.CENTER);

        boardPanel.setOnBoardChanged(this::onBoardChanged);
    }

    private JPanel createTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        CrystalButton menuButton = new CrystalButton("Menu", CrystalButton.Kind.NORMAL, CrystalButton.Style.COMPACT);
        menuButton.setPreferredSize(new Dimension(84, 38));
        menuButton.addActionListener(e -> backToMenu());

        CrystalButton resetButton = new CrystalButton("Reset", CrystalButton.Kind.PRIMARY, CrystalButton.Style.COMPACT);
        resetButton.setFont(new Font("SansSerif", Font.BOLD, 16));
        resetButton.setPreferredSize(new Dimension(104, 42));
        resetButton.addActionListener(e -> resetGame());

        Font infoFont = new Font("Monospaced", Font.BOLD, 22);
        mineLabel.setFont(infoFont);
        timeLabel.setFont(infoFont);

        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 0));
        center.setOpaque(false);
        center.add(mineLabel);
        center.add(resetButton);
        center.add(timeLabel);

        modeLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        modeLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        // Left and right sides get the same width, so the middle part stays centered
        Dimension sideSize = new Dimension(120, menuButton.getPreferredSize().height);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.setPreferredSize(sideSize);
        left.add(menuButton);
        modeLabel.setPreferredSize(sideSize);

        bar.add(left, BorderLayout.WEST);
        bar.add(center, BorderLayout.CENTER);
        bar.add(modeLabel, BorderLayout.EAST);
        return bar;
    }

    // ================= GAME FLOW =================

    public void newGame(int rows, int cols, int mines) {
        this.rows = rows;
        this.cols = cols;
        this.mines = mines;
        this.difficulty = findDifficulty(rows, cols, mines);
        modeLabel.setText(difficulty == null ? "Custom" : difficulty.getDisplayName());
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

            SwingUtilities.invokeLater(this::showResult);
        }
    }

    private void tick() {
        if (seconds < 999) {
            seconds++;
        }
        updateLabels();
    }

    private void updateLabels() {
        mineLabel.setText(String.format("Mines: %03d", board.getRemainingMines()));
        timeLabel.setText(String.format("Time: %03d", seconds));
    }

    private void showResult() {
        boolean won = board.getState() == GameState.WON;
        String title = won ? "You Win!" : "Game Over";
        String message = won
                ? "You cleared the field in " + seconds + " seconds!"
                : "Boom! You hit a mine.";

        if (won && difficulty != null) {
            String name = difficulty.getDisplayName();
            if (newRecord) {
                message += "\nNew record for " + name + "!";
            } else {
                int best = StatsManager.getBestTime(difficulty.name());
                message += "\nBest time (" + name + "): " + best + " seconds";
            }
        }

        Object[] options = {"Play Again", "Close"};
        int choice = JOptionPane.showOptionDialog(window, message, title,
                JOptionPane.DEFAULT_OPTION,
                won ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE,
                null, options, options[0]);

        if (choice == 0) {
            resetGame();
        }
    }

    private void backToMenu() {
        timer.stop();
        window.showScreen(MainWindow.SCREEN_MENU);
    }
}