package minesweeper.ui;

import minesweeper.GameInfo;
import minesweeper.audio.SoundManager;

import javax.swing.*;
import java.awt.*;
import java.util.function.IntConsumer;

public class SettingsPanel extends JPanel {

    private final JPanel form = new JPanel(new GridBagLayout());
    private int formRow = 0;

    private final JButton themeButton = new JButton();
    private final JButton popupButton = new JButton();
    private final JButton windowModeButton = new JButton();
    private final MainWindow window;
    private final NowPlayingPanel nowPlaying;

    public SettingsPanel(MainWindow window) {
        this.window = window;
        this.nowPlaying = window.getNowPlaying();
        setLayout(new BorderLayout());

        // ----- Title + settings form + back button (center) -----
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("SETTINGS");
        title.setFont(new Font("SansSerif", Font.BOLD, 40));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(title);
        box.add(Box.createVerticalStrut(20));

        form.setOpaque(false);
        form.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(form);

        addSection("Audio");
        addRow("Menu Music",
                createVolumeSlider(SoundManager.getMenuMusicVolume(), SoundManager::setMenuMusicVolume, false));
        addRow("Game Music",
                createVolumeSlider(SoundManager.getGameMusicVolume(), SoundManager::setGameMusicVolume, false));
        addRow("Sound Effects",
                createVolumeSlider(SoundManager.getSfxVolume(), SoundManager::setSfxVolume, true));

        popupButton.setFocusPainted(false);
        popupButton.setPreferredSize(new Dimension(160, 32));
        popupButton.addActionListener(e -> nowPlaying.togglePopupShown());
        addRow("Now Playing Popup", withHint(popupButton, "Shortcut: M"));

        JButton resetPositionButton = new JButton("Reset Position");
        resetPositionButton.setFocusPainted(false);
        resetPositionButton.setPreferredSize(new Dimension(160, 32));
        resetPositionButton.addActionListener(e -> nowPlaying.resetPosition());
        addRow("Popup Position", resetPositionButton);

        addSection("Display");
        themeButton.setFocusPainted(false);
        themeButton.setPreferredSize(new Dimension(160, 32));
        themeButton.addActionListener(e -> ThemeManager.toggle());
        addRow("Dark Mode", themeButton);

        windowModeButton.setFocusPainted(false);
        windowModeButton.setPreferredSize(new Dimension(160, 32));
        windowModeButton.addActionListener(e -> window.setWindowMode(window.getWindowMode().next()));
        addRow("Window Mode", withHint(windowModeButton, "F11: Fullscreen"));

        addSection("Help");
        JButton howToPlayButton = new JButton("Open");
        howToPlayButton.setFocusPainted(false);
        howToPlayButton.setPreferredSize(new Dimension(160, 32));
        howToPlayButton.addActionListener(e -> window.showHowToPlay(MainWindow.SCREEN_SETTINGS));
        addRow("How to Play", howToPlayButton);

        box.add(Box.createVerticalStrut(25));
        JButton backButton = new JButton("Back");
        backButton.setFont(new Font("SansSerif", Font.PLAIN, 20));
        backButton.setFocusPainted(false);
        backButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        backButton.setMaximumSize(new Dimension(200, 46));
        backButton.addActionListener(e -> window.showScreen(MainWindow.SCREEN_MENU));
        box.add(backButton);

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(box);
        add(center, BorderLayout.CENTER);

        // ----- Version in the bottom-right corner -----
        JLabel versionLabel = new JLabel(GameInfo.TITLE + " " + GameInfo.VERSION);
        versionLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        footer.setOpaque(false);
        footer.add(versionLabel);
        add(footer, BorderLayout.SOUTH);

        updateThemeButton();
        ThemeManager.addListener(this::updateThemeButton);

        updatePopupButton();
        nowPlaying.addVisibilityListener(this::updatePopupButton);

        updateWindowModeButton();
        window.addWindowModeListener(this::updateWindowModeButton);
    }

    // ================= FORM HELPERS =================

    private void addSection(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(new Font("SansSerif", Font.BOLD, 14));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = formRow++;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(formRow == 1 ? 0 : 18, 0, 6, 0);
        form.add(label, c);
    }

    private void addRow(String labelText, JComponent control) {
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("SansSerif", Font.PLAIN, 16));

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = formRow++;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(6, 0, 6, 30);

        c.gridx = 0;
        form.add(label, c);

        c.gridx = 1;
        c.insets = new Insets(6, 0, 6, 0);
        form.add(control, c);
    }

    private JComponent createVolumeSlider(int initial, IntConsumer onChange, boolean previewSfx) {
        JSlider slider = new JSlider(0, 100, initial);
        slider.setOpaque(false);
        slider.setPreferredSize(new Dimension(220, 30));

        JLabel valueLabel = new JLabel(initial + "%");
        valueLabel.setPreferredSize(new Dimension(45, 20));

        slider.addChangeListener(e -> {
            int value = slider.getValue();
            valueLabel.setText(value + "%");
            onChange.accept(value);
            if (previewSfx && !slider.getValueIsAdjusting()) {
                SoundManager.playSfx(SoundManager.SFX_CLICK);
            }
        });

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(slider);
        row.add(valueLabel);
        return row;
    }

    private JComponent withHint(JComponent control, String hint) {
        JLabel hintLabel = new JLabel(hint);
        hintLabel.setFont(new Font("SansSerif", Font.ITALIC, 12));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.add(control);
        row.add(Box.createHorizontalStrut(10));
        row.add(hintLabel);
        return row;
    }

    private void updateWindowModeButton() {
        windowModeButton.setText(window.getWindowMode().getDisplayName());
    }

    private void updatePopupButton() {
        popupButton.setText(nowPlaying.isPopupShown() ? "Shown" : "Hidden");
    }

    private void updateThemeButton() {
        themeButton.setText(ThemeManager.isDark() ? "ON" : "OFF");
    }
}