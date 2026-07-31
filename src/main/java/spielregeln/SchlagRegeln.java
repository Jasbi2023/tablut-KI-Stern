package spielregeln;

import tablut.Board;
import tablut.Piece;
import tablut.Zug;

public class SchlagRegeln {
    private static final int[][] DIRS = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1}
    };

    public void applyMove(Board b, Zug m, int player) {
        int piece = b.get(m.fromRow, m.fromCol);

        b.set(m.fromRow, m.fromCol, Piece.EMPTY);
        b.set(m.toRow, m.toCol, piece);

        checkCapturesAround(b, m.toRow, m.toCol, player);
    }

    private void checkCapturesAround(Board b, int r, int c, int player) {
        for (int[] d : DIRS) {
            checkDirection(b, r, c, d[0], d[1], player);
        }
    }

    private void checkDirection(Board b,
                                int attackerRow,
                                int attackerCol,
                                int dirRow,
                                int dirCol,
                                int player) {

        int victimRow = attackerRow + dirRow;
        int victimCol = attackerCol + dirCol;

        if (!b.isInside(victimRow, victimCol)) {
            return;
        }

        int victimPiece = b.get(victimRow, victimCol);

        if (!isEnemyPiece(victimPiece, player)) {
            return;
        }

        /*
         * König hat eigene Schlagregeln.
         * Nur Schwarz kann den König schlagen.
         */
        if (victimPiece == Piece.KING) {
            if (player == Piece.BLACK) {
                checkKingCapture(b, victimRow, victimCol);
            }
            return;
        }

        /*
         * Normale Figur:
         * Sie wird geschlagen, wenn direkt hinter ihr eine eigene Figur steht.
         */
        int behindRow = victimRow + dirRow;
        int behindCol = victimCol + dirCol;

        if (!b.isInside(behindRow, behindCol)) {
            return;
        }

        if (isOwnCaptureSupport(b, behindRow, behindCol, player)) {
            b.set(victimRow, victimCol, Piece.EMPTY);
        }
    }

    private boolean isEnemyPiece(int piece, int player) {
        if (player == Piece.BLACK) {
            return piece == Piece.WHITE || piece == Piece.KING;
        }

        if (player == Piece.WHITE) {
            return piece == Piece.BLACK;
        }

        return false;
    }

    private boolean isOwnCaptureSupport(Board b, int r, int c, int player) {
        if (!b.isInside(r, c)) {
            return false;
        }

        int piece = b.get(r, c);

        // Eigene normale Figur reicht
        if (piece == player) {
            return true;
        }

        // König zählt für Weiß als eigene Figur
        if (player == Piece.WHITE && piece == Piece.KING) {
            return true;
        }

        // Eckfelder zählen als Joker / Schlaghilfe für beide Seiten
        if (b.isCorner(r, c)) {
            return true;
        }

        return false;
    }

    private void checkKingCapture(Board b, int kingRow, int kingCol) {

        /*
         * Fall 1:
         * König steht auf dem Thron.
         * Dann braucht Schwarz vier schwarze Nachbarn.
         */
        if (b.isThrone(kingRow, kingCol)) {
            boolean surrounded =
                    isBlack(b, kingRow - 1, kingCol) &&
                            isBlack(b, kingRow + 1, kingCol) &&
                            isBlack(b, kingRow, kingCol - 1) &&
                            isBlack(b, kingRow, kingCol + 1);

            if (surrounded) {
                b.set(kingRow, kingCol, Piece.EMPTY);
            }

            return;
        }

        /*
         * Fall 2:
         * König steht direkt neben dem Thron.
         * Dann reichen drei schwarze Nachbarn.
         */
        if (isAdjacentToThrone(kingRow, kingCol)) {
            int blackNeighbors = countBlackNeighbors(b, kingRow, kingCol);

            if (blackNeighbors >= 3) {
                b.set(kingRow, kingCol, Piece.EMPTY);
            }

            return;
        }

        /*
         * Fall 3:
         * König ist nicht auf und nicht direkt neben dem Thron.
         * Dann reichen zwei schwarze Figuren auf gegenüberliegenden Seiten.
         */
        boolean verticalCapture =
                isBlackOrCorner(b, kingRow - 1, kingCol) &&
                        isBlackOrCorner(b, kingRow + 1, kingCol);

        boolean horizontalCapture =
                isBlackOrCorner(b, kingRow, kingCol - 1) &&
                        isBlackOrCorner(b, kingRow, kingCol + 1);

        if (verticalCapture || horizontalCapture) {
            b.set(kingRow, kingCol, Piece.EMPTY);
        }
    }

    private int countBlackNeighbors(Board b, int r, int c) {
        int count = 0;

        if (isBlack(b, r - 1, c)) count++;
        if (isBlack(b, r + 1, c)) count++;
        if (isBlack(b, r, c - 1)) count++;
        if (isBlack(b, r, c + 1)) count++;

        return count;
    }

    private boolean isAdjacentToThrone(int r, int c) {
        return (r == 3 && c == 4) ||
                (r == 5 && c == 4) ||
                (r == 4 && c == 3) ||
                (r == 4 && c == 5);
    }
    private boolean isBlackOrCorner(Board b, int r, int c) {
        if (b.isCorner(r, c)) {
            return true;
        }

        return b.isInside(r, c) && b.get(r, c) == Piece.BLACK;
    }

    private boolean isBlack(Board b, int r, int c) {
        return b.isInside(r, c) && b.get(r, c) == Piece.BLACK;
    }

}