package minesweeper;

import minesweeper.audio.SoundManager;
import minesweeper.ui.GameFonts;
import minesweeper.ui.MainWindow;
import minesweeper.ui.Theme;
import minesweeper.ui.ThemeManager;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            GameFonts.install();
            SettingConfig.load();

            boolean dark = SettingConfig.getBoolean("darkMode", false);
            ThemeManager.setTheme(dark ? Theme.DARK : Theme.LIGHT);

            SoundManager.init();
            SoundManager.setMenuMusicVolume(SettingConfig.getInt("menuMusicVolume", SoundManager.getMenuMusicVolume()));
            SoundManager.setGameMusicVolume(SettingConfig.getInt("gameMusicVolume", SoundManager.getGameMusicVolume()));
            SoundManager.setSfxVolume(SettingConfig.getInt("sfxVolume", SoundManager.getSfxVolume()));

            MainWindow window = new MainWindow();
            window.setVisible(true);
            window.applySavedSettings();
            window.playIntroFlash();

            SoundManager.playMusic();
        });
    }
}