public class SchlagRegeln {



    public void applyMove(Board b, Zug m, int player) {
        int piece = b.get(m.fromRow, m.fromCol);
        b.set(m.fromRow, m.fromCol, Piece.EMPTY);
        b.set(m.toRow, m.toCol, piece);

        checkCapturesAround(b, m.toRow, m.toCol, player);
    }


    private void checkCapturesAround(Board b, int r, int c, int player) {
        checkDirection(b, r, c, -1, 0, player);   // oben
        checkDirection(b, r, c, 1, 0, player);    // unten
        checkDirection(b, r, c, 0, -1, player);   // links
        checkDirection(b, r, c, 0, 1, player);    // rechts
    }

    private boolean isEnemyPiece(int piece, int player) {
        if (player == Piece.BLACK) {
            return (piece == Piece.WHITE || piece == Piece.KING);
        } else {
            return (piece == Piece.BLACK);
        }
    }

    private void checkDirection(
            Board board,
            int attackerRow,
            int attackerCol,
            int dirRow,
            int dirCol,
            int player
    ) {
        // Position des möglichen Opfers
        int victimRow = attackerRow + dirRow;
        int victimCol = attackerCol + dirCol;

        if (!board.isInside(victimRow, victimCol)) return;

        int victimPiece = board.get(victimRow, victimCol);

        if (!isEnemyPiece(victimPiece, player)) return;

        // König hat eigene Regeln
        if (victimPiece == Piece.KING) {
            checkKingCapture(board, victimRow, victimCol);
            return;
        }

        // Normale Figur → prüfen, ob sie "eingeklemmt" ist
        int behindRow = victimRow + dirRow;
        int behindCol = victimCol + dirCol;

        if (!board.isInside(behindRow, behindCol)) return;

        // Bedingung 1: eigener Stein hinter Opfer
        if (board.get(behindRow, behindCol) == player || board.get(behindRow, behindCol) == Piece.KING){
            board.set(victimRow, victimCol, Piece.EMPTY);
            return;
        }

        // Bedingung 2: Ecke --> geändert
        if(player == 2) { //wenn 0 schwarz ist
            if (board.isCorner(behindRow, behindCol)) {
                board.set(victimRow, victimCol, Piece.EMPTY);
                return;
            }

        // Bedingung 3: Thron --> geändert
        } else if (player == 1){ //bzw player 1 weiß
            if (board.isThrone(behindRow, behindCol)) {
                board.set(victimRow, victimCol, Piece.EMPTY);
            }
        }
    }

    private void checkKingCapture(Board board, int kingRow, int kingCol) {

        // Fall 1: König auf Thron → 4 Schwarze nötig
        if (board.isThrone(kingRow, kingCol)) {
            boolean surrounded =
                    isBlack(board, kingRow - 1, kingCol) &&
                            isBlack(board, kingRow + 1, kingCol) &&
                            isBlack(board, kingRow, kingCol - 1) &&
                            isBlack(board, kingRow, kingCol + 1);

            if (surrounded) {
                board.set(kingRow, kingCol, Piece.EMPTY);
            }
            return;
        }

        // Fall 2: König neben dem Thron → 3 Schwarze nötig
        if (isAdjacentToThrone(kingRow, kingCol)) {

            int blackNeighbors = 0;
            if (isBlack(board, kingRow - 1, kingCol)) blackNeighbors++;
            if (isBlack(board, kingRow + 1, kingCol)) blackNeighbors++;
            if (isBlack(board, kingRow, kingCol - 1)) blackNeighbors++;
            if (isBlack(board, kingRow, kingCol + 1)) blackNeighbors++;

            if (blackNeighbors >= 3) {
                board.set(kingRow, kingCol, Piece.EMPTY);
            }
            return;
        }

        // Fall 3: König zwischen schwarzem Stein und Ecke
        if (isBetweenBlackAndCorner(board, kingRow, kingCol)) {
            board.set(kingRow, kingCol, Piece.EMPTY);
            return;
        }

        // Fall 4: König normal zwischen zwei schwarzen Steinen
        boolean verticalSandwich =
                isBlack(board, kingRow - 1, kingCol) &&
                        isBlack(board, kingRow + 1, kingCol);

        boolean horizontalSandwich =
                isBlack(board, kingRow, kingCol - 1) &&
                        isBlack(board, kingRow, kingCol + 1);

        if (verticalSandwich || horizontalSandwich) {
            board.set(kingRow, kingCol, Piece.EMPTY);
        }
    }

    private boolean isBlack(Board b, int r, int c) {
        return b.isInside(r, c) && b.get(r, c) == Piece.BLACK;
    }

    private boolean isAdjacentToThrone(int r, int c) {
        return (Math.abs(r - 4) + Math.abs(c - 4) == 1);
    }

    private boolean isBetweenBlackAndCorner(Board b, int kr, int kc) {

        if (b.isCorner(kr, kc + 1) && isBlack(b, kr, kc - 1)) return true;
        if (b.isCorner(kr, kc - 1) && isBlack(b, kr, kc + 1)) return true;
        if (b.isCorner(kr + 1, kc) && isBlack(b, kr - 1, kc)) return true;
        if (b.isCorner(kr - 1, kc) && isBlack(b, kr + 1, kc)) return true;

        return false;
    }
}
