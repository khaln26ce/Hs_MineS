package minesweeper.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

public class Board {

    private final int rows;
    private final int cols;
    private final int mineCount;
    private final Cell[][] cells;

    private GameState state = GameState.READY;
    private int flagCount = 0;
    private int revealedCount = 0;
    private int explodedRow = -1;
    private int explodedCol = -1;

    public Board(int rows, int cols, int mineCount) {
        if (rows < 2 || cols < 2) {
            throw new IllegalArgumentException("Board must be at least 2x2.");
        }
        if (mineCount < 1 || mineCount > rows * cols - 1) {
            throw new IllegalArgumentException("Mines must be between 1 and " + (rows * cols - 1) + ".");
        }

        this.rows = rows;
        this.cols = cols;
        this.mineCount = mineCount;
        this.cells = new Cell[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                cells[r][c] = new Cell();
            }
        }
    }

    // ================= PUBLIC ACTIONS =================

    public void reveal(int row, int col) {
        if (isGameOver() || !isInside(row, col)) {
            return;
        }

        Cell cell = cells[row][col];
        if (cell.isRevealed() || cell.isFlagged()) {
            return;
        }

        if (state == GameState.READY) {
            placeMines(row, col);
            state = GameState.PLAYING;
        }

        if (cell.isMine()) {
            cell.setRevealed(true);
            explodedRow = row;
            explodedCol = col;
            state = GameState.LOST;
            revealAllMines();
            return;
        }

        floodReveal(row, col);
        checkWin();
    }

    public void toggleFlag(int row, int col) {
        if (isGameOver() || !isInside(row, col)) {
            return;
        }

        Cell cell = cells[row][col];
        if (cell.isRevealed()) {
            return;
        }

        cell.setFlagged(!cell.isFlagged());
        flagCount += cell.isFlagged() ? 1 : -1;
    }

    public void chord(int row, int col) {
        if (isGameOver() || !isInside(row, col)) {
            return;
        }

        Cell cell = cells[row][col];
        if (!cell.isRevealed() || cell.getAdjacentMines() == 0) {
            return;
        }

        int flagsAround = 0;
        for (int[] n : neighbors(row, col)) {
            if (cells[n[0]][n[1]].isFlagged()) {
                flagsAround++;
            }
        }

        if (flagsAround == cell.getAdjacentMines()) {
            for (int[] n : neighbors(row, col)) {
                reveal(n[0], n[1]);
            }
        }
    }

    // ================= INTERNAL LOGIC =================

    private void placeMines(int safeRow, int safeCol) {
        List<int[]> candidates = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                boolean nearFirstClick = Math.abs(r - safeRow) <= 1 && Math.abs(c - safeCol) <= 1;
                if (!nearFirstClick) {
                    candidates.add(new int[]{r, c});
                }
            }
        }

        if (candidates.size() < mineCount) {
            candidates.clear();
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (r != safeRow || c != safeCol) {
                        candidates.add(new int[]{r, c});
                    }
                }
            }
        }

        Collections.shuffle(candidates);
        for (int i = 0; i < mineCount; i++) {
            int[] pos = candidates.get(i);
            cells[pos[0]][pos[1]].setMine(true);
        }

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int count = 0;
                for (int[] n : neighbors(r, c)) {
                    if (cells[n[0]][n[1]].isMine()) {
                        count++;
                    }
                }
                cells[r][c].setAdjacentMines(count);
            }
        }
    }

    private void floodReveal(int startRow, int startCol) {
        Deque<int[]> toVisit = new ArrayDeque<>();
        toVisit.push(new int[]{startRow, startCol});

        while (!toVisit.isEmpty()) {
            int[] pos = toVisit.pop();
            Cell cell = cells[pos[0]][pos[1]];

            if (cell.isRevealed() || cell.isFlagged() || cell.isMine()) {
                continue;
            }

            cell.setRevealed(true);
            revealedCount++;

            if (cell.getAdjacentMines() == 0) {
                for (int[] n : neighbors(pos[0], pos[1])) {
                    if (!cells[n[0]][n[1]].isRevealed()) {
                        toVisit.push(n);
                    }
                }
            }
        }
    }

    private void checkWin() {
        if (revealedCount == rows * cols - mineCount) {
            state = GameState.WON;
            for (Cell[] row : cells) {
                for (Cell cell : row) {
                    if (cell.isMine() && !cell.isFlagged()) {
                        cell.setFlagged(true);
                        flagCount++;
                    }
                }
            }
        }
    }

    private void revealAllMines() {
        for (Cell[] row : cells) {
            for (Cell cell : row) {
                if (cell.isMine()) {
                    cell.setRevealed(true);
                }
            }
        }
    }

    private List<int[]> neighbors(int row, int col) {
        List<int[]> result = new ArrayList<>(8);
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                int r = row + dr;
                int c = col + dc;
                if (isInside(r, c)) {
                    result.add(new int[]{r, c});
                }
            }
        }
        return result;
    }

    // ================= GETTERS =================

    public boolean isInside(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }

    public Cell getCell(int row, int col) {
        return cells[row][col];
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public int getMineCount() {
        return mineCount;
    }

    /** Số ô an toàn đã mở. */
    public int getRevealedCount() {
        return revealedCount;
    }

    /** Tổng số ô an toàn (không có mìn). */
    public int getSafeCellCount() {
        return rows * cols - mineCount;
    }

    public int getRemainingMines() {
        return mineCount - flagCount;
    }

    public GameState getState() {
        return state;
    }

    /** Hàng / cột của ô mìn vừa đạp phải (-1 nếu chưa đạp). */
    public int getExplodedRow() {
        return explodedRow;
    }

    public int getExplodedCol() {
        return explodedCol;
    }

    public boolean isExplodedCell(int row, int col) {
        return row == explodedRow && col == explodedCol;
    }

    public boolean isGameOver() {
        return state == GameState.WON || state == GameState.LOST;
    }
}