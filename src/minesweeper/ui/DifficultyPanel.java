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
        title.setFont(new Font("SansSerif", Font.BOLD, 40));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(title);
        box.add(Box.createVerticalStrut(30));

        for (Difficulty d : Difficulty.values()) {
            String detail = d.getRows() + " x " + d.getCols() + ", " + d.getMines() + " mines";
            addButton(box, twoLineText(d.getDisplayName(), detail),
                    e -> window.startGame(d.getRows(), d.getCols(), d.getMines()));
        }
        addButton(box, twoLineText("Custom", "Choose rows, columns and mines"),
                e -> openCustomDialog());

        box.add(Box.createVerticalStrut(15));
        addButton(box, "Back", e -> window.showScreen(MainWindow.SCREEN_MENU));

        add(box);
    }

    private String twoLineText(String title, String detail) {
        return "<html><center>" + title + "<br><small>" + detail + "</small></center></html>";
    }

    private void addButton(JPanel box, String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.PLAIN, 20));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);

        Dimension size = new Dimension(320, 64);
        button.setPreferredSize(size);
        button.setMaximumSize(size);

        button.setFocusPainted(false);
        button.addActionListener(action);

        box.add(button);
        box.add(Box.createVerticalStrut(12));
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