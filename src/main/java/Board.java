import java.util.ArrayList;
import java.util.List;

public class Board {

    public static boolean tronNichtVerlassen = true;

    private int[][] board = new int[9][9];


    public Board() {}

    public static Board initialBoard() {
        return TablutFEN.fromFEN("x2sss2x/4s4/4w4/s3w3s/sswwkwwss/s3w3s/4w4/4s4/x2sss2x ");
    }

    public static int[] findKing(Board board) {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (board.get(r, c) == Piece.KING) {
                    return new int[]{r, c};
                }
            }
        }
        return null;  // König nicht gefunden (sollte nie passieren)
    }

    public Board clone() {
        Board b = new Board();
        for (int r = 0; r < 9; r++) {
            System.arraycopy(this.board[r], 0, b.board[r], 0, 9);
        }
        return b;
    }

    public int get(int r, int c) {
        return board[r][c];
    }

    public void set(int r, int c, int piece) {
        board[r][c] = piece;
    }

    public boolean isInside(int r, int c) {
        return r >= 0 && r < 9 && c >= 0 && c < 9;
    }

    public boolean isEmpty(int r, int c) {
        return board[r][c] == Piece.EMPTY;
    }

    public boolean isCorner(int r, int c) {
        return (r == 0 && c == 0) ||
                (r == 0 && c == 8) ||
                (r == 8 && c == 0) ||
                (r == 8 && c == 8);
    }

    public boolean isThrone(int r, int c) {
        return (r == 4 && c == 4);
    }

    public boolean isForbiddenFor(int r, int c, int piece) {
        if (piece == Piece.KING && tronNichtVerlassen) {
            // König darf den Start-Thron betreten
            return isCorner(r, c);
        } else {
            // alle normalen Steine dürfen NIE Thron oder Ecken betreten
            return isThrone(r, c) || isCorner(r, c);
        }

    }

    public void printBoard() {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                System.out.print(board[r][c] + " ");
            }
            System.out.println();
        }
    }
}
