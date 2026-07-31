import java.util.ArrayList;
import java.util.List;

public class Zuggenerator {

    public List<Zug> generateMoves(Board b, int player) {
        List<Zug> moves = new ArrayList<>();

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {

                int piece = b.get(r, c);

                if (player == Piece.WHITE) {
                    if (piece == Piece.WHITE || piece == Piece.KING) {
                        moves.addAll(generateMovesForPiece(b, r, c)); //Züge für eine Figure generieren
                    }
                } else {
                    if (piece == Piece.BLACK) {
                        moves.addAll(generateMovesForPiece(b, r, c));
                    }
                }
            }
        }

        return moves;
    }

    public List<Zug> generateMovesForPiece(Board b, int r, int c) { // b -> AKTUELLER Spielfeld && r,c -> position der Figur
        List<Zug> moves = new ArrayList<>();
        int piece = b.get(r, c);

        // oben:
        addMovesInDirection(b, r, c, -1, 0, piece, moves);
        // unten:
        addMovesInDirection(b, r, c, 1, 0, piece, moves);
        // links:
        addMovesInDirection(b, r, c, 0, -1, piece, moves);
        // rechts:
        addMovesInDirection(b, r, c, 0, 1, piece, moves);

        return moves;
    }
/*
    private void addMovesInDirection(Board b, int r, int c, int dr, int dc, int piece, List<Zug> moves) {
        int nr = r + dr;
        int nc = c + dc;

        while (b.isInside(nr, nc)) {

            if (!b.isEmpty(nr, nc)) {
                break;
            }

            // WICHTIG: leerer Thron darf übersprungen werden
            if (b.isThrone(nr, nc)) {
                nr += dr;
                nc += dc;
                continue;
            }

            // Ecken und Thron NICHT betretbar
            if (b.isForbiddenFor(nr, nc, piece)) {
                break;
            }

            moves.add(new Zug(r, c, nr, nc));

            nr += dr;
            nc += dc;
        }
    }

 */
private void addMovesInDirection( Board board,
        int startRow,
        int startCol,
        int dirRow,
        int dirCol,
        int piece,
        List<Zug> moves) {

    int currentRow = startRow + dirRow;
    int currentCol = startCol + dirCol;

    while (board.isInside(currentRow, currentCol)) {

        // Ein Feld blockiert die Linie
        if (!board.isEmpty(currentRow, currentCol)) {
            break;
        }

        // Leerer Thron darf übersprungen werden
        if (board.isThrone(currentRow, currentCol)) {
            currentRow += dirRow;
            currentCol += dirCol;
            continue;
        }

        // Normale Steine dürfen Thron/Ecken nicht betreten
        if (board.isForbiddenFor(currentRow, currentCol, piece)) {
            break;
        }

        // Legal: Zug hinzufügen
        moves.add(new Zug(startRow, startCol, currentRow, currentCol));

        // Weiter in derselben Richtung laufen
        currentRow += dirRow;
        currentCol += dirCol;
    }
}



}
