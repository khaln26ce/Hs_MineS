package minesweeper.ui;

import minesweeper.GameInfo;
import minesweeper.SettingConfig;
import minesweeper.audio.SoundManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

public class MainWindow extends JFrame {

    public static final String SCREEN_MENU = "menu";
    public static final String SCREEN_DIFFICULTY = "difficulty";
    public static final String SCREEN_GAME = "game";
    public static final String SCREEN_SETTINGS = "settings";
    public static final String SCREEN_HOW_TO_PLAY = "howToPlay";
    public static final String SCREEN_RECORDS = "records";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel screens = new JPanel(cardLayout);
    private final GamePanel gamePanel;
    private final HowToPlayPanel howToPlayPanel;
    private final DifficultyPanel difficultyPanel;
    private final RecordPanel recordsPanel;
    private final NowPlayingPanel nowPlaying = new NowPlayingPanel();
    private final EffectLayer effects = new EffectLayer();
    private final ConfirmOverlay confirm = new ConfirmOverlay();
    private final GameOverOverlay gameOver = new GameOverOverlay();
    private final CustomGameOverlay customGame = new CustomGameOverlay();
    private String currentScreen = SCREEN_MENU;

    // Window mode (windowed / maximized / fullscreen)
    private WindowMode windowMode = WindowMode.WINDOWED;
    private WindowMode modeBeforeFullscreen = WindowMode.WINDOWED;
    private Rectangle windowedBounds;
    private final List<Runnable> windowModeListeners = new ArrayList<>();

    public MainWindow() {
        super(GameInfo.TITLE);

        // Icon của cửa sổ (góc trên trái + thanh taskbar)
        Image appIcon = Images.load("/images/app_icon.png");
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        // Closing the window (X button) saves the settings first, then quits
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                askToQuit();
            }
        });

        gamePanel = new GamePanel(this);
        howToPlayPanel = new HowToPlayPanel(this);
        difficultyPanel = new DifficultyPanel(this);
        recordsPanel = new RecordPanel(this);

        screens.add(new MainMenuPanel(this), SCREEN_MENU);
        screens.add(difficultyPanel, SCREEN_DIFFICULTY);
        screens.add(gamePanel, SCREEN_GAME);
        screens.add(new SettingsPanel(this), SCREEN_SETTINGS);
        screens.add(howToPlayPanel, SCREEN_HOW_TO_PLAY);
        screens.add(recordsPanel, SCREEN_RECORDS);
        setContentPane(screens);

        // "Now Playing" popup floats above every screen
        JLayeredPane layers = getLayeredPane();
        layers.add(nowPlaying, JLayeredPane.PALETTE_LAYER);
        layers.add(gameOver, Integer.valueOf(JLayeredPane.PALETTE_LAYER - 1));   // màn kết quả, nằm dưới popup nhạc
        layers.add(customGame, Integer.valueOf(JLayeredPane.MODAL_LAYER - 1));   // bảng Custom Game
        layers.add(confirm, JLayeredPane.MODAL_LAYER);      // bảng hỏi "có chắc không?"
        layers.add(effects, JLayeredPane.DRAG_LAYER);       // lớp hiệu ứng nằm trên cùng
        layers.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                nowPlaying.reposition();
                effects.setBounds(0, 0, layers.getWidth(), layers.getHeight());
                confirm.setBounds(0, 0, layers.getWidth(), layers.getHeight());
                customGame.setBounds(0, 0, layers.getWidth(), layers.getHeight());
                gameOver.reposition();
            }
        });

        // If the player maximizes / restores with the title bar buttons, keep windowMode correct
        addWindowStateListener(e -> {
            if (windowMode == WindowMode.FULLSCREEN) {
                return;
            }
            boolean maximized = (e.getNewState() & MAXIMIZED_BOTH) == MAXIMIZED_BOTH;
            WindowMode actual = maximized ? WindowMode.MAXIMIZED : WindowMode.WINDOWED;
            if (actual != windowMode) {
                windowMode = actual;
                notifyWindowModeListeners();
            }
        });

        // Keyboard shortcuts
        addShortcut(KeyEvent.VK_M, "toggleNowPlaying", nowPlaying::togglePopupShown);
        addShortcut(KeyEvent.VK_F11, "toggleFullscreen", this::toggleFullscreen);
        addShortcut(KeyEvent.VK_ESCAPE, "leaveFullscreen", () -> {
            if (confirm.isOpen()) {
                confirm.cancel();                 // đang hỏi thoát: Esc = ở lại
            } else if (customGame.isOpen()) {
                customGame.cancel();              // đang mở Custom Game: Esc = huỷ
            } else if (windowMode == WindowMode.FULLSCREEN) {
                toggleFullscreen();
            }
        });
        addShortcut(KeyEvent.VK_ENTER, "confirmDialog", () -> {
            if (confirm.isOpen()) {
                confirm.confirm();                // đang hỏi thoát: Enter = đồng ý
            } else if (customGame.isOpen()) {
                customGame.start();               // đang mở Custom Game: Enter = bắt đầu
            }
        });
        addShortcut(KeyEvent.VK_F2, "newGameF2", this::resetIfPlaying);
        addShortcut(KeyEvent.VK_R, "newGameR", this::resetIfPlaying);

        // Paint the window frame itself with the theme color (hides white edges when maximized)
        applyFrameColors();
        ThemeManager.addListener(this::applyFrameColors);

        setMinimumSize(new Dimension(780, 680));
        setSize(960, 720);
        setLocationRelativeTo(null);

        showScreen(SCREEN_MENU);
    }

    private void addShortcut(int keyCode, String name, Runnable action) {
        JRootPane root = getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyCode, 0), name);
        root.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private void applyFrameColors() {
        Color background = ThemeManager.getTheme().background;
        setBackground(background);
        getRootPane().setBackground(background);
        getLayeredPane().setBackground(background);
    }

    // ================= SAVE / LOAD SETTINGS =================

    /** Call once after the window is visible: restores what was saved last time. */
    public void applySavedSettings() {
        Point popupLocation = null;
        if (SettingConfig.has("popupX") && SettingConfig.has("popupY")) {
            popupLocation = new Point(SettingConfig.getInt("popupX", 0), SettingConfig.getInt("popupY", 0));
        }
        nowPlaying.restoreState(
                SettingConfig.getBoolean("popupShown", false),
                SettingConfig.getBoolean("popupCollapsed", false),
                popupLocation);

        difficultyPanel.setCustom(
                SettingConfig.getInt("customRows", 20),
                SettingConfig.getInt("customCols", 20),
                SettingConfig.getInt("customMines", 60));

        try {
            setWindowMode(WindowMode.valueOf(SettingConfig.getString("windowMode", "WINDOWED")));
        } catch (IllegalArgumentException e) {
            setWindowMode(WindowMode.WINDOWED);
        }
    }

    /** Writes every setting into the settings file. */
    public void saveSettings() {
        SettingConfig.put("darkMode", ThemeManager.isDark());
        SettingConfig.put("menuMusicVolume", SoundManager.getMenuMusicVolume());
        SettingConfig.put("gameMusicVolume", SoundManager.getGameMusicVolume());
        SettingConfig.put("sfxVolume", SoundManager.getSfxVolume());
        SettingConfig.put("windowMode", windowMode.name());

        SettingConfig.put("popupShown", nowPlaying.isPopupShown());
        SettingConfig.put("popupCollapsed", nowPlaying.isCollapsed());
        Point location = nowPlaying.getCustomLocation();
        if (location == null) {
            SettingConfig.remove("popupX");
            SettingConfig.remove("popupY");
        } else {
            SettingConfig.put("popupX", location.x);
            SettingConfig.put("popupY", location.y);
        }

        SettingConfig.put("customRows", difficultyPanel.getCustomRows());
        SettingConfig.put("customCols", difficultyPanel.getCustomCols());
        SettingConfig.put("customMines", difficultyPanel.getCustomMines());

        SettingConfig.save();
    }

    /** Hỏi người chơi có chắc muốn thoát không. Hỏi lần 2 (bấm X khi đang hỏi) thì thoát luôn. */
    public void askToQuit() {
        if (confirm.isOpen()) {
            quitWithFade();
            return;
        }
        confirm.ask("LEAVE THE GAME?", "Your settings and records are saved.", "Quit", this::quitWithFade);
    }

    /** Màn hình mờ dần rồi mới thoát, không tắt cái "phụt". */
    private void quitWithFade() {
        effects.fadeThrough(this::exitGame);
    }

    /** Save, then quit. Used by the Exit button and the window's X button. */
    public void exitGame() {
        saveSettings();
        System.exit(0);
    }

    // ================= SCREENS =================

    /** Chuyển màn có hiệu ứng mờ dần (nếu cửa sổ đang hiện trên màn hình). */
    public void showScreen(String name) {
        if (isShowing()) {
            effects.fadeThrough(() -> switchScreen(name));
        } else {
            switchScreen(name);
        }
    }

    /** Đổi màn ngay lập tức, không hiệu ứng. */
    private void switchScreen(String name) {
        if (SCREEN_RECORDS.equals(name)) {
            recordsPanel.refresh();   // đọc lại kỷ lục mới nhất
        }
        currentScreen = name;
        cardLayout.show(screens, name);
        SoundManager.setGameMode(SCREEN_GAME.equals(name));
    }

    public GameOverOverlay getGameOver() {
        return gameOver;
    }

    /** Hiệu ứng trúng đòn khi đạp mìn. */
    public void playDamage() {
        effects.damage();
    }

    /** Loé xanh khi thắng. */
    public void playWinFlash() {
        effects.flash(new Color(170, 255, 190), 700);
    }

    /** Loé trắng khi vừa mở game. */
    public void playIntroFlash() {
        effects.flash(Color.WHITE, 600);
    }

    /** Mở bảng Custom Game. Bấm Start thì gọi onStart với {hàng, cột, mìn}. */
    public void openCustomGame(int rows, int cols, int mines, java.util.function.Consumer<int[]> onStart) {
        customGame.open(rows, cols, mines, onStart);
    }

    public void startGame(int rows, int cols, int mines) {
        gamePanel.newGame(rows, cols, mines);
        showScreen(SCREEN_GAME);
    }

    /** Opens How to Play. The Back button returns to 'returnScreen'. */
    public void showHowToPlay(String returnScreen) {
        howToPlayPanel.setReturnScreen(returnScreen);
        showScreen(SCREEN_HOW_TO_PLAY);
    }

    private void resetIfPlaying() {
        if (SCREEN_GAME.equals(currentScreen)) {
            gamePanel.resetGame();
        }
    }

    public NowPlayingPanel getNowPlaying() {
        return nowPlaying;
    }

    // ================= WINDOW MODE =================

    public WindowMode getWindowMode() {
        return windowMode;
    }

    public void toggleFullscreen() {
        if (windowMode == WindowMode.FULLSCREEN) {
            setWindowMode(modeBeforeFullscreen);
        } else {
            setWindowMode(WindowMode.FULLSCREEN);
        }
    }

    public void setWindowMode(WindowMode mode) {
        if (mode == windowMode) {
            return;
        }
        if (windowMode == WindowMode.WINDOWED) {
            windowedBounds = getBounds();
        }
        if (mode == WindowMode.FULLSCREEN) {
            modeBeforeFullscreen = windowMode;
        }
        WindowMode oldMode = windowMode;
        windowMode = mode;

        // The title bar can only be added/removed while the window is closed
        boolean wantTitleBar = mode != WindowMode.FULLSCREEN;
        if (isUndecorated() == wantTitleBar) {
            dispose();
            setUndecorated(!wantTitleBar);
        }

        switch (mode) {
            case WINDOWED -> {
                setExtendedState(NORMAL);
                if (oldMode == WindowMode.FULLSCREEN && windowedBounds != null) {
                    setBounds(windowedBounds);
                }
            }
            case MAXIMIZED -> setExtendedState(MAXIMIZED_BOTH);
            case FULLSCREEN -> {
                setExtendedState(NORMAL);
                setBounds(getGraphicsConfiguration().getBounds());
            }
        }

        setVisible(true);
        notifyWindowModeListeners();
    }

    public void addWindowModeListener(Runnable listener) {
        windowModeListeners.add(listener);
    }

    private void notifyWindowModeListeners() {
        for (Runnable listener : windowModeListeners) {
            listener.run();
        }
    }
}