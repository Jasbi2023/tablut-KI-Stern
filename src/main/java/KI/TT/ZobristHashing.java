package KI.TT;

import tablut.Board;
import tablut.GameState;
import tablut.Piece;

import java.util.Random;

public final class ZobristHashing {

    private static final int SIZE = 9;
    private static final int PIECE_TYPES = 3;

    /**
     * Grundidee von Zobrist Hashing
     *
     * Für jede Kombination aus
     *
     * Feld (r,c)
     * Figurentyp
     *
     * wird eine zufällige 64-Bit-Zahl erzeugt.
     */

    private static final long[][][] PIECE_KEYS = new long[SIZE][SIZE][PIECE_TYPES];
    private static final long WHITE_TO_MOVE;
    private static final long BLACK_TO_MOVE;

    static { //long erzeugen ist schneller als das komplette Board zu vergleichen deshalb ZorbistHashing
        Random random = new Random(123456789L); //Random-Generator mit festem Seed erzeugt. --> Dadurch entstehen bei jedem Programmstart dieselben Schlüssel.

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                for (int p = 0; p < PIECE_TYPES; p++) {
                    PIECE_KEYS[r][c][p] = random.nextLong();
                }
            }
        }

        WHITE_TO_MOVE = random.nextLong();
        BLACK_TO_MOVE = random.nextLong();
    }

    private ZobristHashing() {}

    public static long hash(GameState state) { //Spielzustand als long
        long hash = 0L;
        Board board = state.getBoard();

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                int value = board.get(r, c);

                switch (value) {
                    case Piece.WHITE:
                        hash ^= PIECE_KEYS[r][c][0];
                        break;
                    case Piece.BLACK:
                        hash ^= PIECE_KEYS[r][c][1];
                        break;
                    case Piece.KING:
                        hash ^= PIECE_KEYS[r][c][2];
                        break;
                    case Piece.EMPTY:
                    case Piece.THRONE:
                    case Piece.CORNER:
                        break;
                    default:
                        throw new IllegalStateException("Unbekannter Board-Wert: " + value);
                }
            }
        }

        //Entsprechenden Schlüssel --> in XOR wandeln
        if (state.getCurrentPlayer() == Piece.WHITE) {
            hash ^= WHITE_TO_MOVE;
        } else if (state.getCurrentPlayer() == Piece.BLACK) {
            hash ^= BLACK_TO_MOVE;
        } else {
            throw new IllegalStateException("Unbekannter Spieler: " + state.getCurrentPlayer());
        }

        return hash;
    }
}
