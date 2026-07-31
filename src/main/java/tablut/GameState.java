package tablut;

import KI.TT.ZobristHashing;
import spielregeln.Zuggenerator;

public class GameState {

    private Board board;
    private int currentPlayer;

    private static final Zuggenerator gen = new Zuggenerator();

    public static final class Undo {
        final Zug move;
        final int movedPiece;
        final int previousPlayer;
        final int[] capturedRows = new int[4];
        final int[] capturedCols = new int[4];
        final int[] capturedPieces = new int[4];
        int capturedCount = 0;

        Undo(Zug move, int movedPiece, int previousPlayer) {
            this.move = move;
            this.movedPiece = movedPiece;
            this.previousPlayer = previousPlayer;
        }
    }

    public GameState(Board b, int currentPlayer) {
        this.board = b;
        this.currentPlayer = currentPlayer;
    }

    @Override
    public GameState clone() {
        return new GameState(this.board.clone(), this.currentPlayer);
    }

    public Board getBoard() {
        return board;
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public long getZobristHash() {
        return ZobristHashing.hash(this);
    }

    public void switchPlayer() {
        currentPlayer = currentPlayer == Piece.WHITE ? Piece.BLACK : Piece.WHITE;
    }

    public boolean whiteWins() {
        return isKingOnCorner(board);
    }

    public boolean blackWins() {
        return isKingDead(board);
    }

    public boolean isTerminal() {
        return whiteWins() || blackWins();
    }

    public boolean isKingOnCorner(Board b) {
        return b.get(0, 0) == Piece.KING ||
                b.get(0, 8) == Piece.KING ||
                b.get(8, 0) == Piece.KING ||
                b.get(8, 8) == Piece.KING;
    }

    public boolean isKingDead(Board b) {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (b.get(r, c) == Piece.KING) {
                    return false;
                }
            }
        }
        return true;
    }

    public java.util.List<Zug> getPossibleMoves() {
        return gen.generateMoves(board, currentPlayer);
    }

    public Undo makeMove(Zug z) {
        int piece = board.get(z.fromRow, z.fromCol);
        Undo undo = new Undo(z, piece, currentPlayer);

        board.set(z.fromRow, z.fromCol, Piece.EMPTY);
        board.set(z.toRow, z.toCol, piece);

        captureAround(board, z.toRow, z.toCol, piece, undo);

        switchPlayer();
        return undo;
    }

    public void undoMove(Undo undo) {
        currentPlayer = undo.previousPlayer;

        Zug z = undo.move;

        board.set(z.toRow, z.toCol, Piece.EMPTY);
        board.set(z.fromRow, z.fromCol, undo.movedPiece);

        for (int i = 0; i < undo.capturedCount; i++) {
            board.set(
                    undo.capturedRows[i],
                    undo.capturedCols[i],
                    undo.capturedPieces[i]
            );
        }
    }

    public GameState applyMove(Zug z) {
        GameState copy = new GameState(this.board.clone(), this.currentPlayer);
        copy.makeMove(z);
        return copy;
    }

    private void captureAround(Board b, int r, int c, int piece, Undo undo) {
        int[][] dirs = {
                {1, 0}, {-1, 0}, {0, 1}, {0, -1}
        };

        for (int[] d : dirs) {
            int er = r + d[0];
            int ec = c + d[1];
            int br = r + 2 * d[0];
            int bc = c + 2 * d[1];

            if (!b.isInside(er, ec)) {
                continue;
            }

            int enemy = piece == Piece.BLACK ? Piece.WHITE : Piece.BLACK;

            if (b.get(er, ec) == enemy && b.isInside(br, bc)) {
                if (b.get(br, bc) == piece || b.isThrone(br, bc)) {
                    undo.capturedRows[undo.capturedCount] = er;
                    undo.capturedCols[undo.capturedCount] = ec;
                    undo.capturedPieces[undo.capturedCount] = b.get(er, ec);
                    undo.capturedCount++;

                    b.set(er, ec, Piece.EMPTY);
                }
            }
        }
    }
}

