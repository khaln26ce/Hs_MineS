package minesweeper.game;

public class BoardConsoleTest {

    public static void main(String[] args) {
        Board board = new Board(9, 9, 10);

        System.out.println("=== Before first click ===");
        print(board, false);

        board.reveal(4, 4);
        System.out.println("=== After clicking the center (row 4, col 4) ===");
        print(board, false);

        System.out.println("=== Answer key (all cells shown) ===");
        print(board, true);

        System.out.println("State: " + board.getState());
        System.out.println("Mines left: " + board.getRemainingMines());
    }

    private static void print(Board board, boolean showAll) {
        for (int r = 0; r < board.getRows(); r++) {
            StringBuilder line = new StringBuilder();
            for (int c = 0; c < board.getCols(); c++) {
                Cell cell = board.getCell(r, c);
                char symbol;
                if (cell.isFlagged() && !showAll) {
                    symbol = 'F';
                } else if (!cell.isRevealed() && !showAll) {
                    symbol = '#';
                } else if (cell.isMine()) {
                    symbol = '*';
                } else if (cell.getAdjacentMines() == 0) {
                    symbol = '.';
                } else {
                    symbol = (char) ('0' + cell.getAdjacentMines());
                }
                line.append(symbol).append(' ');
            }
            System.out.println(line);
        }
        System.out.println();
    }
}