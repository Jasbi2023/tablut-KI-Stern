import java.util.ArrayList;
import java.util.List;

public class Zuggenerator {

    public List<Zug> generateMoves(Board b, int player) {
        List<Zug> moves = new ArrayList<>(64);

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {

                int piece = b.get(r, c);

                if (player == Piece.WHITE) {
                    if (piece == Piece.WHITE || piece == Piece.KING) {
                        addMovesForPiece(b, r, c, moves); //Züge für eine Figure generieren
                    }
                } else if (piece == Piece.BLACK) {
                    addMovesForPiece(b, r, c, moves);
                }
            }
        }

        return moves;
    }

    public static List<Zug> generateMovesForPiece(Board b, int r, int c) {
        List<Zug> moves = new ArrayList<>(16);
        addMovesForPiece(b, r, c, moves);
        return moves;
    }

    public static int countMovesForPiece(Board b, int r, int c) {
        int piece = b.get(r, c);
        int count = 0;
        count += countMovesInDirection(b, r, c, -1, 0, piece);
        count += countMovesInDirection(b, r, c, 1, 0, piece);
        count += countMovesInDirection(b, r, c, 0, -1, piece);
        count += countMovesInDirection(b, r, c, 0, 1, piece);
        return count;
    }

    private static void addMovesForPiece(Board b, int r, int c, List<Zug> moves) {
        int piece = b.get(r, c);
        addMovesInDirection(b, r, c, -1, 0, piece, moves);
        addMovesInDirection(b, r, c, 1, 0, piece, moves);
        addMovesInDirection(b, r, c, 0, -1, piece, moves);
        addMovesInDirection(b, r, c, 0, 1, piece, moves);
    }

    private static void addMovesInDirection(Board board, int startRow, int startCol,
                                            int dirRow, int dirCol, int piece,
                                            List<Zug> moves) {
        int currentRow = startRow + dirRow;
        int currentCol = startCol + dirCol;

        while (board.isInside(currentRow, currentCol)) {
            if (!board.isEmpty(currentRow, currentCol)) break;

            if (board.isThrone(currentRow, currentCol)) {
                currentRow += dirRow;
                currentCol += dirCol;
                continue;
            }

            if (board.isForbiddenFor(currentRow, currentCol, piece)) break;

            moves.add(new Zug(startRow, startCol, currentRow, currentCol));
            currentRow += dirRow;
            currentCol += dirCol;
        }
    }
    private static int countMovesInDirection(Board board, int startRow, int startCol,
                                             int dirRow, int dirCol, int piece) {
        int count = 0;
        int currentRow = startRow + dirRow;
        int currentCol = startCol + dirCol;

        while (board.isInside(currentRow, currentCol)) {
            if (!board.isEmpty(currentRow, currentCol)) break;

            if (board.isThrone(currentRow, currentCol)) {
                currentRow += dirRow;
                currentCol += dirCol;
                continue;
            }

            if (board.isForbiddenFor(currentRow, currentCol, piece)) break;

            count++;
            currentRow += dirRow;
            currentCol += dirCol;
        }
        return count;
    }
}