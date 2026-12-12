package minesweeper.ui;

import minesweeper.GameInfo;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class MainMenuPanel extends JPanel {

    private static final int LOGO_WIDTH = 520;
    private static final int LOGO_HEIGHT = 182;   // logo gốc 1200 x 420 => cùng tỉ lệ

    private final MainWindow window;
    private final JLabel logo = new JLabel();

    public MainMenuPanel(MainWindow window) {
        this.window = window;
        setLayout(new BorderLayout());

        // ----- Logo + các nút (ở giữa màn hình) -----
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        box.add(logo);
        box.add(Box.createVerticalStrut(24));

        addMenuButton(box, "Play", CrystalButton.Kind.PRIMARY, e -> window.showScreen(MainWindow.SCREEN_DIFFICULTY));
        addMenuButton(box, "Records", CrystalButton.Kind.NORMAL, e -> window.showScreen(MainWindow.SCREEN_RECORDS));
        addMenuButton(box, "Settings", CrystalButton.Kind.NORMAL, e -> window.showScreen(MainWindow.SCREEN_SETTINGS));
        addMenuButton(box, "Exit", CrystalButton.Kind.DANGER, e -> confirmExit());

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(box);
        add(center, BorderLayout.CENTER);

        // ----- Phiên bản ở góc phải dưới -----
        JLabel versionLabel = new JLabel(GameInfo.TITLE + " " + GameInfo.VERSION);
        versionLabel.setFont(new Font(GameFonts.UI, Font.PLAIN, 12));
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        footer.setOpaque(false);
        footer.add(versionLabel);
        add(footer, BorderLayout.SOUTH);

        updateLogo();
        ThemeManager.addListener(this::updateLogo);   // đổi theme thì đổi logo theo
    }

    /** Theme tối dùng logo chữ trắng, theme sáng dùng logo chữ đen. Luôn nét kể cả khi Windows phóng to. */
    private void updateLogo() {
        String file = ThemeManager.isDark() ? "/images/logo/logo_dark.png" : "/images/logo/logo_light.png";
        Icon icon = Images.sharpIcon(file, LOGO_WIDTH, LOGO_HEIGHT);
        if (icon != null) {
            logo.setIcon(icon);
            logo.setText(null);
        } else {
            // Không có file logo thì hiện chữ như cũ
            logo.setIcon(null);
            logo.setText(GameInfo.TITLE);
            logo.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 48));
        }
    }

    private void addMenuButton(JPanel box, String text, CrystalButton.Kind kind, ActionListener action) {
        CrystalButton button = new CrystalButton(text, kind);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);

        Dimension size = new Dimension(300, 64);
        button.setPreferredSize(size);
        button.setMaximumSize(size);

        button.addActionListener(action);
        box.add(button);
        box.add(Box.createVerticalStrut(6));
    }

    private void confirmExit() {
        window.askToQuit();
    }
}