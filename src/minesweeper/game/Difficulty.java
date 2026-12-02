package minesweeper.game;

public enum Difficulty {
    EASY("Easy", 9, 9, 10),
    NORMAL("Normal", 16, 16, 40),
    HARD("Hard", 16, 30, 99);

    private final String displayName;
    private final int rows;
    private final int cols;
    private final int mines;

    Difficulty(String displayName, int rows, int cols, int mines) {
        this.displayName = displayName;
        this.rows = rows;
        this.cols = cols;
        this.mines = mines;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public int getMines() {
        return mines;
    }
}