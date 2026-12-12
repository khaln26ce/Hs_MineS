package minesweeper.ui;

import minesweeper.game.Difficulty;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class DifficultyPanel extends JPanel {

    private final MainWindow window;

    private int customRows = 20;
    private int customCols = 20;
    private int customMines = 60;

    public DifficultyPanel(MainWindow window) {
        this.window = window;
        setLayout(new GridBagLayout());

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("SELECT DIFFICULTY");
        title.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 40));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(title);
        box.add(Box.createVerticalStrut(30));

        for (Difficulty d : Difficulty.values()) {
            String detail = d.getRows() + " x " + d.getCols() + ", " + d.getMines() + " mines";
            addButton(box, d.getDisplayName(), detail,
                    e -> window.startGame(d.getRows(), d.getCols(), d.getMines()));
        }
        addButton(box, "Custom", "Choose rows, columns and mines", e -> openCustomDialog());

        box.add(Box.createVerticalStrut(10));
        addButton(box, "Back", null, e -> window.showScreen(MainWindow.SCREEN_MENU));

        add(box);
    }

    /** Thêm một nút. "detail" là dòng chữ nhỏ bên dưới (null = không có). */
    private void addButton(JPanel box, String text, String detail, ActionListener action) {
        CrystalButton.Style style = detail == null ? CrystalButton.Style.BACK : CrystalButton.Style.TILE;
        CrystalButton button = new CrystalButton(text, CrystalButton.Kind.NORMAL, style);
        button.setSubtitle(detail);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);

        Dimension size = detail == null ? new Dimension(200, 60) : new Dimension(360, 82);
        button.setPreferredSize(size);
        button.setMaximumSize(size);

        button.addActionListener(action);
        box.add(button);
        box.add(Box.createVerticalStrut(4));
    }

    public int getCustomRows() {
        return customRows;
    }

    public int getCustomCols() {
        return customCols;
    }

    public int getCustomMines() {
        return customMines;
    }

    /** Restores saved Custom values, fixing any number that is out of range. */
    public void setCustom(int rows, int cols, int mines) {
        customRows = Math.max(CustomGameDialog.MIN_SIZE, Math.min(CustomGameDialog.MAX_ROWS, rows));
        customCols = Math.max(CustomGameDialog.MIN_SIZE, Math.min(CustomGameDialog.MAX_COLS, cols));
        customMines = Math.max(1, Math.min(customRows * customCols - 1, mines));
    }

    private void openCustomDialog() {
        CustomGameDialog dialog = new CustomGameDialog(window, customRows, customCols, customMines);
        int[] result = dialog.showDialog();
        if (result == null) {
            return;
        }

        customRows = result[0];
        customCols = result[1];
        customMines = result[2];
        window.startGame(customRows, customCols, customMines);
    }
}