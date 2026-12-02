package minesweeper.ui;

import minesweeper.GameInfo;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class MainMenuPanel extends JPanel {

    private final MainWindow window;

    public MainMenuPanel(MainWindow window) {
        this.window = window;
        setLayout(new GridBagLayout());

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel title = new JLabel(GameInfo.TITLE);
        title.setFont(new Font("SansSerif", Font.BOLD, 48));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(title);
        box.add(Box.createVerticalStrut(40));

        addMenuButton(box, "Play", e -> window.showScreen(MainWindow.SCREEN_DIFFICULTY));
        addMenuButton(box, "Records", e -> window.showScreen(MainWindow.SCREEN_RECORDS));
        addMenuButton(box, "Settings", e -> window.showScreen(MainWindow.SCREEN_SETTINGS));
        addMenuButton(box, "Exit", e -> confirmExit());

        add(box);
    }

    private void addMenuButton(JPanel box, String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.PLAIN, 22));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);

        Dimension size = new Dimension(260, 50);
        button.setPreferredSize(size);
        button.setMaximumSize(size);

        button.setFocusPainted(false);
        button.addActionListener(action);

        box.add(button);
        box.add(Box.createVerticalStrut(15));
    }

    /////Hàm này để dành khi nào update thì dùng xd/////
    //private void comingSoon(String feature) {
    //    JOptionPane.showMessageDialog(window,
    //            feature + " is coming soon!",
    //            "Coming soon",
    //            JOptionPane.INFORMATION_MESSAGE);
    //} close.comingSoon;

    private void confirmExit() {
        int choice = JOptionPane.showConfirmDialog(window,
                "Do you really want to quit?",
                "Exit",
                JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            window.exitGame();
        }
    }
}