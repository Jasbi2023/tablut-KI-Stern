package spielregeln;

import tablut.Board;
import tablut.Piece;
import tablut.Zug;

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

    // Ganz unten in Zuggenerator.java hinzufügen

    public static List<Zug> generateCaptureMoves(Board board, int player) {
        List<Zug> allMoves = new Zuggenerator().generateMoves(board, player);
        List<Zug> captureMoves = new ArrayList<>();

        for (Zug move : allMoves) {
            Board copy = board.clone();
            int piece = board.get(move.fromRow, move.fromCol);
            copy.set(move.fromRow, move.fromCol, Piece.EMPTY);
            copy.set(move.toRow, move.toCol, piece);

            if (isCaptureMove(copy, move, piece, player)) {
                captureMoves.add(move);
            }
        }
        return captureMoves;
    }

    private static boolean isCaptureMove(Board board, Zug move, int piece, int player) {
        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        for (int[] dir : dirs) {
            int victimRow = move.toRow + dir[0];
            int victimCol = move.toCol + dir[1];
            int behindRow = victimRow + dir[0];
            int behindCol = victimCol + dir[1];

            if (!board.isInside(victimRow, victimCol) || !board.isInside(behindRow, behindCol)) {
                continue;
            }

            int victim = board.get(victimRow, victimCol);

            // Kein Gegner = kein Schlag
            if (victim == Piece.EMPTY || victim == piece || victim == Piece.KING && player == Piece.WHITE) {
                continue;
            }

            int behind = board.get(behindRow, behindCol);

            // Einklemmung prüfen
            if (behind == piece ||                                     // eigener Stein
                    behind == Piece.KING && player == Piece.BLACK ||       // König hilft Schwarz
                    board.isThrone(behindRow, behindCol) ||                 // Thron als Wand
                    board.isCorner(behindRow, behindCol)) {                 // Ecke als Wand
                return true;
            }
        }
        return false;
    }
}
