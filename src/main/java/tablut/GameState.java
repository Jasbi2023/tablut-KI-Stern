package tablut;

import KI.TT.ZobristHashing;
import spielregeln.Zuggenerator;
import spielregeln.SchlagRegeln;

public class GameState {

    private Board board;
    private int currentPlayer;
    private long zobristHash;
    private static final SchlagRegeln schlagRegeln = new SchlagRegeln();

    private static final Zuggenerator gen = new Zuggenerator();

    public static final class Undo {
        final Zug move;
        final int movedPiece;
        final int previousPlayer;
        final int[] capturedRows = new int[4];
        final int[] capturedCols = new int[4];
        final int[] capturedPieces = new int[4];
        int capturedCount = 0;
        final long previousHash;

        Undo(Zug move, int movedPiece, int previousPlayer, long previousHash) {
            this.move = move;
            this.movedPiece = movedPiece;
            this.previousPlayer = previousPlayer;
            this.previousHash = previousHash;
        }
    }

    public GameState(Board b, int currentPlayer) {
        this.board = b;
        this.currentPlayer = currentPlayer;
        this.zobristHash = ZobristHashing.hash(this);
    }

    @Override
    public GameState clone() {
        GameState copy = new GameState(this.board.clone(), this.currentPlayer);
        copy.zobristHash = this.zobristHash;
        return copy;
    }
    public Board getBoard() {
        return board;
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public long getZobristHash() {
        return zobristHash;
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

        Undo undo = new Undo(z, piece, currentPlayer, zobristHash);

        // Figur vom Startfeld aus dem Hash entfernen
        zobristHash ^= ZobristHashing.pieceKey(z.fromRow, z.fromCol, piece);

        board.set(z.fromRow, z.fromCol, Piece.EMPTY);

        // Figur auf Zielfeld setzen und in Hash hinzufügen
        board.set(z.toRow, z.toCol, piece);
        zobristHash ^= ZobristHashing.pieceKey(z.toRow, z.toCol, piece);

        captureAround(board, z.toRow, z.toCol, piece, undo);

        // Spielerwechsel im Hash
        zobristHash ^= ZobristHashing.playerKey(currentPlayer);
        switchPlayer();
        zobristHash ^= ZobristHashing.playerKey(currentPlayer);

        return undo;
    }

    public void undoMove(Undo undo) {
        currentPlayer = undo.previousPlayer;
        zobristHash = undo.previousHash;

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
        GameState copy = this.clone();
        copy.makeMove(z);
        return copy;
    }

    private void captureAround(Board b, int r, int c, int piece, Undo undo) {
        int[][] dirs = {
                {1, 0}, {-1, 0}, {0, 1}, {0, -1}
        };

        int kingBlackNeighbors = b.kingBlackNeighborCount();

        for (int[] d : dirs) {
            int er = r + d[0];
            int ec = c + d[1];
            int br = r + 2 * d[0];
            int bc = c + 2 * d[1];

            if (!b.isInside(er, ec)) {
                continue;
            }

            int victim = b.get(er, ec);

            // König-Sonderregel: nur Schwarz kann König schlagen
            if (piece == Piece.BLACK && victim == Piece.KING) {
                if (kingCapturedInGameState(b, er, ec)) {
                    capturePiece(b, er, ec, undo);
                }
                continue;
            }

            // Normale Figuren: eigene Figur, Ecke, leerer Thron oder
            // besetzter Thron (König + 3 schwarze Nachbarn, nur Schwarz)
            // als Schlaghilfe.
            if (Board.side(victim) != -1
                    && Board.side(victim) != Board.side(piece)
                    && b.isCaptureSupport(br, bc, piece, kingBlackNeighbors)) {
                capturePiece(b, er, ec, undo);
            }
        }
    }

    private void capturePiece(Board b, int r, int c, Undo undo) {
        undo.capturedRows[undo.capturedCount] = r;
        undo.capturedCols[undo.capturedCount] = c;
        undo.capturedPieces[undo.capturedCount] = b.get(r, c);
        undo.capturedCount++;

        zobristHash ^= ZobristHashing.pieceKey(r, c, b.get(r, c));
        b.set(r, c, Piece.EMPTY);
    }

    private boolean kingCapturedInGameState(Board b, int kingRow, int kingCol) {
        if (b.isThrone(kingRow, kingCol)) {
            return isBlackGS(b, kingRow - 1, kingCol)
                    && isBlackGS(b, kingRow + 1, kingCol)
                    && isBlackGS(b, kingRow, kingCol - 1)
                    && isBlackGS(b, kingRow, kingCol + 1);
        }

        if (isAdjacentToThroneGS(kingRow, kingCol)) {
            return countBlackNeighborsGS(b, kingRow, kingCol) >= 3;
        }

        boolean vertical =
                isBlackOrCornerGS(b, kingRow - 1, kingCol)
                        && isBlackOrCornerGS(b, kingRow + 1, kingCol);

        boolean horizontal =
                isBlackOrCornerGS(b, kingRow, kingCol - 1)
                        && isBlackOrCornerGS(b, kingRow, kingCol + 1);

        return vertical || horizontal;
    }

    private int countBlackNeighborsGS(Board b, int r, int c) {
        int count = 0;

        if (isBlackGS(b, r - 1, c)) count++;
        if (isBlackGS(b, r + 1, c)) count++;
        if (isBlackGS(b, r, c - 1)) count++;
        if (isBlackGS(b, r, c + 1)) count++;

        return count;
    }

    private boolean isAdjacentToThroneGS(int r, int c) {
        return (r == 3 && c == 4)
                || (r == 5 && c == 4)
                || (r == 4 && c == 3)
                || (r == 4 && c == 5);
    }

    private boolean isBlackOrCornerGS(Board b, int r, int c) {
        if (b.isCorner(r, c)) {
            return true;
        }

        return b.isInside(r, c) && b.get(r, c) == Piece.BLACK;
    }

    private boolean isBlackGS(Board b, int r, int c) {
        return b.isInside(r, c) && b.get(r, c) == Piece.BLACK;
    }
}