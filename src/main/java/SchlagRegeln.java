public class SchlagRegeln {

    public void applyMove(Board b, Zug m, int player) {
        int piece = b.get(m.fromRow, m.fromCol);

        b.set(m.fromRow, m.fromCol, Piece.EMPTY);
        b.set(m.toRow, m.toCol, piece);

        checkCapturesAround(b, m.toRow, m.toCol, player);
    }

    private void checkCapturesAround(Board b, int r, int c, int player) {
        checkDirection(b, r, c, -1, 0, player);
        checkDirection(b, r, c, 1, 0, player);
        checkDirection(b, r, c, 0, -1, player);
        checkDirection(b, r, c, 0, 1, player);
    }

    private void checkDirection(Board b, int r, int c, int dr, int dc, int player) {
        int victimRow = r + dr;
        int victimCol = c + dc;

        if (!b.isInside(victimRow, victimCol)) return;

        int victim = b.get(victimRow, victimCol);

        if (!isEnemyPiece(victim, player)) return;

        if (victim == Piece.KING) {
            checkKingCapture(b, victimRow, victimCol);
            return;
        }

        int behindRow = victimRow + dr;
        int behindCol = victimCol + dc;

        if (!b.isInside(behindRow, behindCol)) return;

        int behind = b.get(behindRow, behindCol);

        if (behind == player || behind == Piece.KING) {
            b.set(victimRow, victimCol, Piece.EMPTY);
            return;
        }

        if (player == Piece.BLACK && b.isCorner(behindRow, behindCol)) {
            b.set(victimRow, victimCol, Piece.EMPTY);
            return;
        }

        if (player == Piece.WHITE && b.isThrone(behindRow, behindCol)) {
            b.set(victimRow, victimCol, Piece.EMPTY);
        }
    }

    private boolean isEnemyPiece(int piece, int player) {
        if (player == Piece.BLACK) {
            return piece == Piece.WHITE || piece == Piece.KING;
        }
        return piece == Piece.BLACK;
    }

    private void checkKingCapture(Board b, int kingRow, int kingCol) {
        if (b.isThrone(kingRow, kingCol)) {
            if (isBlack(b, kingRow - 1, kingCol) &&
                    isBlack(b, kingRow + 1, kingCol) &&
                    isBlack(b, kingRow, kingCol - 1) &&
                    isBlack(b, kingRow, kingCol + 1)) {

                b.set(kingRow, kingCol, Piece.EMPTY);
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
                b.set(kingRow, kingCol, Piece.EMPTY);
            }
            return;
        }

        if (isBetweenBlackAndCorner(b, kingRow, kingCol)) {
            b.set(kingRow, kingCol, Piece.EMPTY);
            return;
        }

        boolean vertical =
                isBlack(b, kingRow - 1, kingCol) &&
                        isBlack(b, kingRow + 1, kingCol);

        boolean horizontal =
                isBlack(b, kingRow, kingCol - 1) &&
                        isBlack(b, kingRow, kingCol + 1);

        if (vertical || horizontal) {
            b.set(kingRow, kingCol, Piece.EMPTY);
        }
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