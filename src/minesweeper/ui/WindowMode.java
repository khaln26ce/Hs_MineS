package minesweeper.ui;

public enum WindowMode {
    WINDOWED("Windowed"),
    MAXIMIZED("Maximized"),
    FULLSCREEN("Fullscreen");

    private final String displayName;

    WindowMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** The next mode in the list (used by the Settings button to cycle). */
    public WindowMode next() {
        WindowMode[] all = values();
        return all[(ordinal() + 1) % all.length];
    }
}