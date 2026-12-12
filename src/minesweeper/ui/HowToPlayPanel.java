package minesweeper.ui;

import javax.swing.*;
import java.awt.*;

public class HowToPlayPanel extends JPanel {

    private static final String GUIDE = """
            <html><body style='width: 560px'>
            <h2>Goal</h2>
            Open every safe square on the board <b>without hitting a mine</b>.

            <h2>Controls</h2>
            <b>Left click</b> &ndash; open a square.<br>
            <b>Right click</b> &ndash; place or remove a flag where you think a mine is.<br>
            <b>Click a number</b> &ndash; if it already has enough flags around it,
            all the other squares around it open at once.

            <h2>What the numbers mean</h2>
            A number shows <b>how many mines touch that square</b>
            (up, down, left, right and diagonally, from 1 to 8).
            An empty square has no mines around it, so the game opens its neighbours for you.

            <h2>Tips</h2>
            &bull; Your first click is always safe.<br>
            &bull; Start with numbers that have only a few closed squares around them.<br>
            &bull; The mine counter shows how many mines are left to flag.

            <h2>Shortcuts</h2>
            <b>F2</b> or <b>R</b> &ndash; new game &nbsp;&nbsp;
            <b>F11</b> &ndash; fullscreen &nbsp;&nbsp;
            <b>Esc</b> &ndash; leave fullscreen &nbsp;&nbsp;
            <b>M</b> &ndash; show / hide music popup
            </body></html>
            """;

    private String returnScreen = MainWindow.SCREEN_MENU;

    public HowToPlayPanel(MainWindow window) {
        setLayout(new GridBagLayout());

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("HOW TO PLAY");
        title.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 40));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(title);
        box.add(Box.createVerticalStrut(10));

        JLabel guide = new JLabel(GUIDE);
        guide.setFont(new Font(GameFonts.UI, Font.PLAIN, 15));
        guide.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(guide);
        box.add(Box.createVerticalStrut(20));

        CrystalButton backButton = new CrystalButton("Back", CrystalButton.Kind.NORMAL, CrystalButton.Style.BACK);
        backButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        backButton.setPreferredSize(new Dimension(200, 60));
        backButton.setMaximumSize(new Dimension(200, 60));
        backButton.addActionListener(e -> window.showScreen(returnScreen));
        box.add(backButton);

        add(box);
    }

    /** Which screen the Back button goes to (Menu or Settings). */
    public void setReturnScreen(String screen) {
        this.returnScreen = screen;
    }
}