package tablut;
import fen.TablutFEN;

import java.util.ArrayList;
import java.util.List;


public class Board {

    //public static boolean tronNichtVerlassen = true;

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
        return board[r][c] == Piece.EMPTY || board[r][c] == Piece.CORNER;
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
    public static int side(int piece) {
        if (piece == Piece.BLACK) {
            return 0;
        }
        if (piece == Piece.WHITE || piece == Piece.KING) {
            return 1;
        }
        return -1;
    }

    public boolean isCaptureSupport(int r, int c, int moverPiece, int kingBlackNeighborCount) {
        if (!isInside(r, c)) {
            return false;
        }

        int supportPiece = get(r, c);
        int moverSide = side(moverPiece);

        if (isThrone(r, c)) {
            if (supportPiece == Piece.EMPTY) {
                return true;
            }
            if (supportPiece == Piece.KING) {
                if (moverSide == 0) {
                    return kingBlackNeighborCount == 3;
                }
                return true;
            }
        }

        if (isCorner(r, c)) {
            return true;
        }

        return side(supportPiece) == moverSide;
    }

    public int blackNeighborCount(int r, int c) {
        int count = 0;
        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] d : dirs) {
            int nr = r + d[0];
            int nc = c + d[1];
            if (isInside(nr, nc) && get(nr, nc) == Piece.BLACK) {
                count++;
            }
        }
        return count;
    }

    public int kingBlackNeighborCount() {
        int[] king = findKing(this);
        if (king == null) {
            return 0;
        }
        return blackNeighborCount(king[0], king[1]);
    }

    //14.06 GEÄNDERT
    public boolean isForbiddenFor(int r, int c, int piece) {
        if (piece == Piece.KING) {
            // König darf in die Ecke, aber nicht auf Thron zurückkehren
            //return isCorner(r,c);
            return isThrone(r, c);
        } else {
            // alle normalen Steine dürfen NIE Thron oder Ecken betreten
            return isThrone(r, c) || isCorner(r, c);
        }

    }


    public void printBoard() {
        // Spaltenüberschrift
        System.out.print("  ");
        for (int c = 0; c < 9; c++) {
            System.out.print((char) ('A' + c) + " ");
        }
        System.out.println();

        // Brett
        for (int r = 0; r < 9; r++) {
            System.out.print((r + 1) + " ");

            for (int c = 0; c < 9; c++) {
                // SICHERHEITS-CHECK: Falls das interne Array beschädigt
                // oder kürzer als 9 Elemente ist, drucke ein leeres Feld
                if (board[r] == null || c >= board[r].length) {
                    System.out.print("- ");
                    continue;
                }

                int piece = board[r][c];

                // 1. Spezieller Thron- und Ecken-Check
                if (piece == Piece.KING && isThrone(r, c)) {
                    System.out.print("X ");
                } else if (piece == Piece.EMPTY && (isThrone(r, c) || isCorner(r, c))) {
                    System.out.print("H ");
                } else {
                    // 2. Regulärer Figuren-Check mit default-Absicherung
                    switch (piece) {
                        case Piece.EMPTY: System.out.print("- "); break;
                        case Piece.BLACK: System.out.print("1 "); break;
                        case Piece.WHITE: System.out.print("0 "); break;
                        case Piece.KING:  System.out.print("X "); break;
                        default:          System.out.print("- "); break; // Falls ein ungültiger Int-Wert im Board liegt
                    }
                }
            }
            System.out.println(); // Beendet die aktuelle Zeile sauber
        }
    }
}
