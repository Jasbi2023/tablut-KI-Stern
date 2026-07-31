import java.util.List;

public class GameState {

    private Board board;
    private int currentPlayer;

    private static final Zuggenerator gen = new Zuggenerator();

    public static class MoveRecord {
        private int fromRow, fromCol, toRow, toCol;
        private int movedPiece;
        private int capturedCount;
        private final int[] capturedRows = new int[4];
        private final int[] capturedCols = new int[4];
        private final int[] capturedPieces = new int[4];
    }

    public GameState(Board b, int currentPlayer) {
        this.board = b;
        this.currentPlayer = currentPlayer;
    }

    public GameState clone() {
        return new GameState(this.board.clone(), this.currentPlayer);
    }

    public Board getBoard() {
        return board;
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public void switchPlayer() {
        currentPlayer = (currentPlayer == Piece.WHITE ? Piece.BLACK : Piece.WHITE);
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

    public List<Zug> getPossibleMoves() {
        return gen.generateMoves(board, currentPlayer);
    }

    public GameState applyMove(Zug z) {
        GameState ns = this.clone();
        ns.applyMoveInPlace(z);
        return ns;
    }

    public MoveRecord applyMoveInPlace(Zug z) {
        MoveRecord record = new MoveRecord();

        record.fromRow = z.fromRow;
        record.fromCol = z.fromCol;
        record.toRow = z.toRow;
        record.toCol = z.toCol;

        int player = currentPlayer;
        int piece = board.get(z.fromRow, z.fromCol);

        record.movedPiece = piece;

        board.set(z.fromRow, z.fromCol, Piece.EMPTY);
        board.set(z.toRow, z.toCol, piece);

        captureAround(board, z.toRow, z.toCol, player, record);

        switchPlayer();

        return record;
    }

    public void undoMoveInPlace(MoveRecord record) {
        switchPlayer();

        board.set(record.toRow, record.toCol, Piece.EMPTY);
        board.set(record.fromRow, record.fromCol, record.movedPiece);

        for (int i = 0; i < record.capturedCount; i++) {
            board.set(
                    record.capturedRows[i],
                    record.capturedCols[i],
                    record.capturedPieces[i]
            );
        }
    }

    private void captureAround(Board b, int r, int c, int player, MoveRecord record) {
        captureDirection(b, r, c, -1, 0, player, record);
        captureDirection(b, r, c, 1, 0, player, record);
        captureDirection(b, r, c, 0, -1, player, record);
        captureDirection(b, r, c, 0, 1, player, record);
    }

    private void captureDirection(Board b, int r, int c, int dr, int dc,
                                  int player, MoveRecord record) {

        int victimRow = r + dr;
        int victimCol = c + dc;

        if (!b.isInside(victimRow, victimCol)) return;

        int victim = b.get(victimRow, victimCol);

        if (!isEnemyPiece(victim, player)) return;

        if (victim == Piece.KING) {
            checkKingCapture(b, victimRow, victimCol, record);
            return;
        }

        int behindRow = victimRow + dr;
        int behindCol = victimCol + dc;

        if (!b.isInside(behindRow, behindCol)) return;

        int behind = b.get(behindRow, behindCol);

        if (behind == player || behind == Piece.KING) {
            capturePiece(b, victimRow, victimCol, record);
            return;
        }

        if (player == Piece.BLACK && b.isCorner(behindRow, behindCol)) {
            capturePiece(b, victimRow, victimCol, record);
            return;
        }

        if (player == Piece.WHITE && b.isThrone(behindRow, behindCol)) {
            capturePiece(b, victimRow, victimCol, record);
        }
    }

    private boolean isEnemyPiece(int piece, int player) {
        if (player == Piece.BLACK) {
            return piece == Piece.WHITE || piece == Piece.KING;
        }
        return piece == Piece.BLACK;
    }

    private void checkKingCapture(Board b, int kingRow, int kingCol, MoveRecord record) {
        if (b.isThrone(kingRow, kingCol)) {
            if (isBlack(b, kingRow - 1, kingCol) &&
                    isBlack(b, kingRow + 1, kingCol) &&
                    isBlack(b, kingRow, kingCol - 1) &&
                    isBlack(b, kingRow, kingCol + 1)) {

                capturePiece(b, kingRow, kingCol, record);
            }
            return;
        }

        if (isAdjacentToThrone(kingRow, kingCol)) {
            int blackNeighbors = 0;

            if (isBlack(b, kingRow - 1, kingCol)) blackNeighbors++;
            if (isBlack(b, kingRow + 1, kingCol)) blackNeighbors++;
            if (isBlack(b, kingRow, kingCol - 1)) blackNeighbors++;
            if (isBlack(b, kingRow, kingCol + 1)) blackNeighbors++;

            if (blackNeighbors >= 3) {
                capturePiece(b, kingRow, kingCol, record);
            }
            return;
        }

        if (isBetweenBlackAndCorner(b, kingRow, kingCol)) {
            capturePiece(b, kingRow, kingCol, record);
            return;
        }

        boolean vertical =
                isBlack(b, kingRow - 1, kingCol) &&
                        isBlack(b, kingRow + 1, kingCol);

        boolean horizontal =
                isBlack(b, kingRow, kingCol - 1) &&
                        isBlack(b, kingRow, kingCol + 1);

        if (vertical || horizontal) {
            capturePiece(b, kingRow, kingCol, record);
        }
    }

    private void capturePiece(Board b, int r, int c, MoveRecord record) {
        int index = record.capturedCount;

        record.capturedRows[index] = r;
        record.capturedCols[index] = c;
        record.capturedPieces[index] = b.get(r, c);

        record.capturedCount++;

        b.set(r, c, Piece.EMPTY);
    }

    private boolean isBlack(Board b, int r, int c) {
        return b.isInside(r, c) && b.get(r, c) == Piece.BLACK;
    }

    private boolean isAdjacentToThrone(int r, int c) {
        return Math.abs(r - 4) + Math.abs(c - 4) == 1;
    }

    private boolean isBetweenBlackAndCorner(Board b, int kr, int kc) {
        if (b.isCorner(kr, kc + 1) && isBlack(b, kr, kc - 1)) return true;
        if (b.isCorner(kr, kc - 1) && isBlack(b, kr, kc + 1)) return true;
        if (b.isCorner(kr + 1, kc) && isBlack(b, kr - 1, kc)) return true;
        if (b.isCorner(kr - 1, kc) && isBlack(b, kr + 1, kc)) return true;

        return false;
    }
}