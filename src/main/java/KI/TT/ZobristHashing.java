package KI.TT;

import tablut.Board;
import tablut.GameState;
import tablut.Piece;

import java.util.Random;
public final class ZobristHashing {

    private static final int SIZE = 9;
    private static final int PIECE_TYPES = 3;

    private static final long[][][] PIECE_KEYS = new long[SIZE][SIZE][PIECE_TYPES];
    private static final long WHITE_TO_MOVE;
    private static final long BLACK_TO_MOVE;

    static {
        Random random = new Random(123456789L);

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

    public static long hash(GameState state) {
        long hash = 0L;
        Board board = state.getBoard();

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                int value = board.get(r, c);

                if (isHashablePiece(value)) {
                    hash ^= pieceKey(r, c, value);
                }
            }
        }

        hash ^= playerKey(state.getCurrentPlayer());

        return hash;
    }

    public static long pieceKey(int r, int c, int piece) {
        switch (piece) {
            case Piece.WHITE:
                return PIECE_KEYS[r][c][0];
            case Piece.BLACK:
                return PIECE_KEYS[r][c][1];
            case Piece.KING:
                return PIECE_KEYS[r][c][2];
            default:
                throw new IllegalArgumentException("Keine hashbare Figur: " + piece);
        }
    }

    public static long playerKey(int player) {
        switch (player) {
            case Piece.WHITE:
                return WHITE_TO_MOVE;
            case Piece.BLACK:
                return BLACK_TO_MOVE;
            default:
                throw new IllegalArgumentException("Unbekannter Spieler: " + player);
        }
    }

    public static boolean isHashablePiece(int piece) {
        return piece == Piece.WHITE
                || piece == Piece.BLACK
                || piece == Piece.KING;
    }
}