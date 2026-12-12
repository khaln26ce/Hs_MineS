package minesweeper.ui;

import minesweeper.StatsManager;
import minesweeper.game.Difficulty;

import javax.swing.*;
import java.awt.*;

/** Màn hình hiện bảng kỷ lục. */
public class RecordPanel extends JPanel {

    // Tên các cột của bảng
    private static final String[] HEADERS = {"Mode", "Best Time", "Played", "Won", "Win Rate", "Best Streak"};

    private final MainWindow window;
    private final JPanel table = new JPanel(new GridBagLayout());

    public RecordPanel(MainWindow window) {
        this.window = window;
        setLayout(new GridBagLayout());   // để nội dung nằm giữa màn hình

        // "box" xếp các thứ từ trên xuống dưới: tiêu đề, bảng, nút
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        // ----- Tiêu đề -----
        JLabel title = new JLabel("RECORDS");
        title.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 40));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(title);
        box.add(Box.createVerticalStrut(30));   // khoảng trống 30px

        // ----- Bảng kỷ lục -----
        table.setOpaque(false);
        table.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(table);
        box.add(Box.createVerticalStrut(30));

        // ----- 2 nút: Reset và Back -----
        CrystalButton resetButton = createButton("Reset", CrystalButton.Kind.DANGER);
        resetButton.addActionListener(e -> confirmReset());

        CrystalButton backButton = new CrystalButton("Back", CrystalButton.Kind.NORMAL, CrystalButton.Style.BACK);
        backButton.setPreferredSize(new Dimension(200, 60));
        backButton.addActionListener(e -> window.showScreen(MainWindow.SCREEN_MENU));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);
        buttons.add(resetButton);
        buttons.add(backButton);
        box.add(buttons);

        add(box);
        refresh();
    }

    private CrystalButton createButton(String text, CrystalButton.Kind kind) {
        CrystalButton button = new CrystalButton(text, kind);
        button.setPreferredSize(new Dimension(200, 62));
        return button;
    }

    // ================= VẼ LẠI BẢNG =================

    /** Đọc kỷ lục mới nhất rồi vẽ lại bảng. Gọi mỗi lần mở màn hình này. */
    public void refresh() {
        table.removeAll();   // xoá bảng cũ

        // Hàng 0: tên các cột
        for (int col = 0; col < HEADERS.length; col++) {
            addCell(HEADERS[col], 0, col, true);
        }

        // Hàng 1, 2, 3: Easy, Normal, Hard
        int row = 1;
        for (Difficulty d : Difficulty.values()) {
            addRow(row, d.getDisplayName(), d.name());
            row++;
        }

        // Hàng cuối: Custom
        addRow(row, "Custom", StatsManager.CUSTOM);

        table.revalidate();
        table.repaint();
    }

    /** Thêm một hàng của bảng cho một chế độ chơi. */
    private void addRow(int row, String name, String mode) {
        int best = StatsManager.getBestTime(mode);
        int winRate = StatsManager.getWinRate(mode);

        addCell(name, row, 0, true);
        addCell(best == -1 ? "-" : best + " s", row, 1, false);
        addCell(String.valueOf(StatsManager.getPlayed(mode)), row, 2, false);
        addCell(String.valueOf(StatsManager.getWon(mode)), row, 3, false);
        addCell(winRate == -1 ? "-" : winRate + "%", row, 4, false);
        addCell(String.valueOf(StatsManager.getBestStreak(mode)), row, 5, false);
    }

    /** Thêm một ô chữ vào bảng, ở hàng "row", cột "col". */
    private void addCell(String text, int row, int col, boolean bold) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(GameFonts.UI, bold ? Font.BOLD : Font.PLAIN, 18));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = col;
        c.gridy = row;
        c.anchor = col == 0 ? GridBagConstraints.WEST : GridBagConstraints.CENTER;
        c.insets = new Insets(row == 0 ? 0 : 10, col == 0 ? 0 : 28, row == 0 ? 8 : 0, 0);
        table.add(label, c);
    }

    // ================= NÚT RESET =================

    private void confirmReset() {
        int choice = JOptionPane.showConfirmDialog(window,
                "Delete all records? This cannot be undone.",
                "Reset Records",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice == JOptionPane.YES_OPTION) {
            for (Difficulty d : Difficulty.values()) {
                StatsManager.resetMode(d.name());
            }
            StatsManager.resetMode(StatsManager.CUSTOM);
            refresh();
        }
    }
}