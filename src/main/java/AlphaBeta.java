import java.util.List;

public class AlphaBeta {

    public static int nodes;
    public static boolean completed;
    public static int bestValue;
    private static long endTime;

    private static final int WIN_SCORE = 1_000_000;
    private static final int[][] DIRS = {{1,0},{-1,0},{0,1},{0,-1}};

    private static class TimeoutException extends RuntimeException {}

    public static Zug search(GameState s, int depth, long timeMs) {
        return search(s, depth, timeMs, null);
    }

    public static Zug search(GameState s, int depth, long timeMs, Zug preferredMove) {
        nodes = 0;
        completed = false;
        bestValue = Bewertungsfunktion.evaluate(s);
        endTime = System.currentTimeMillis() + timeMs;

        Zug best = null;

        try {
            checkTime();

            if (s.isTerminal() || depth == 0) {
                completed = true;
                return null;
            }

            List<Zug> moves = s.getPossibleMoves();
            if (moves.isEmpty()) {
                completed = true;
                return null;
            }

            orderMoves(s, moves, preferredMove);

            int alpha = Integer.MIN_VALUE;
            int beta = Integer.MAX_VALUE;

            if (s.getCurrentPlayer() == Piece.WHITE) {
                int bestVal = Integer.MIN_VALUE;

                for (Zug z : moves) {
                    checkTime();

                    GameState.MoveRecord record = s.applyMoveInPlace(z);
                    int value = min(s, depth - 1, alpha, beta);
                    s.undoMoveInPlace(record);

                    if (value > bestVal) {
                        bestVal = value;
                        best = z;
                    }

                    if (bestVal > alpha) alpha = bestVal;
                    if (alpha >= beta) break;
                }

                bestValue = bestVal;

            } else {
                int bestVal = Integer.MAX_VALUE;

                for (Zug z : moves) {
                    checkTime();

                    GameState.MoveRecord record = s.applyMoveInPlace(z);
                    int value = max(s, depth - 1, alpha, beta);
                    s.undoMoveInPlace(record);

                    if (value < bestVal) {
                        bestVal = value;
                        best = z;
                    }

                    if (bestVal < beta) beta = bestVal;
                    if (alpha >= beta) break;
                }

                bestValue = bestVal;
            }

            completed = true;
            return best;

        } catch (TimeoutException e) {
            completed = false;
            return null;
        }
    }

    private static int max(GameState s, int depth, int alpha, int beta) {
        nodes++;
        if ((nodes & 2047) == 0) checkTime();

        if (s.isTerminal() || depth == 0) {
            return Bewertungsfunktion.evaluate(s);
        }

        List<Zug> moves = s.getPossibleMoves();
        if (moves.isEmpty()) {
            return Bewertungsfunktion.evaluate(s);
        }

        if (depth >= 2) {
            orderMoves(s, moves, null);
        }

        int value = Integer.MIN_VALUE;

        for (Zug z : moves) {
            GameState.MoveRecord record = s.applyMoveInPlace(z);
            int childValue = min(s, depth - 1, alpha, beta);
            s.undoMoveInPlace(record);

            if (childValue > value) value = childValue;
            if (value > alpha) alpha = value;
            if (alpha >= beta) break;
        }

        return value;
    }

    private static int min(GameState s, int depth, int alpha, int beta) {
        nodes++;
        if ((nodes & 2047) == 0) checkTime();

        if (s.isTerminal() || depth == 0) {
            return Bewertungsfunktion.evaluate(s);
        }

        List<Zug> moves = s.getPossibleMoves();
        if (moves.isEmpty()) {
            return Bewertungsfunktion.evaluate(s);
        }

        if (depth >= 2) {
            orderMoves(s, moves, null);
        }

        int value = Integer.MAX_VALUE;

        for (Zug z : moves) {
            GameState.MoveRecord record = s.applyMoveInPlace(z);
            int childValue = max(s, depth - 1, alpha, beta);
            s.undoMoveInPlace(record);

            if (childValue < value) value = childValue;
            if (value < beta) beta = value;
            if (alpha >= beta) break;
        }

        return value;
    }

    private static void orderMoves(GameState s, List<Zug> moves, Zug preferredMove) {
        final boolean whiteToMove = s.getCurrentPlayer() == Piece.WHITE;

        moves.sort((a, b) -> {
            int scoreA = moveOrderScore(s, a, preferredMove);
            int scoreB = moveOrderScore(s, b, preferredMove);

            if (whiteToMove) {
                return Integer.compare(scoreB, scoreA);
            } else {
                return Integer.compare(scoreA, scoreB);
            }
        });
    }

    private static int moveOrderScore(GameState s, Zug z, Zug preferredMove) {
        if (preferredMove != null && sameMove(z, preferredMove)) {
            return s.getCurrentPlayer() == Piece.WHITE ? WIN_SCORE + 10 : -WIN_SCORE - 10;
        }

        Board b = s.getBoard();
        int player = s.getCurrentPlayer();
        int movingPiece = b.get(z.fromRow, z.fromCol);
        int score = 0;

        if (movingPiece == Piece.KING && b.isCorner(z.toRow, z.toCol)) {
            return WIN_SCORE;
        }

        int captures = countPossibleCapturesAfterMove(b, z, player, movingPiece);
        if (captures > 0) {
            score += captures * 5000;
        }

        if (movingPiece == Piece.KING) {
            int before = distanceToClosestCorner(z.fromRow, z.fromCol);
            int after = distanceToClosestCorner(z.toRow, z.toCol);
            score += (before - after) * 200;
        }

        if (player == Piece.BLACK) {
            int[] king = Board.findKing(b);
            if (king != null) {
                int before = Math.abs(z.fromRow - king[0]) + Math.abs(z.fromCol - king[1]);
                int after = Math.abs(z.toRow - king[0]) + Math.abs(z.toCol - king[1]);
                score -= (before - after) * 100;
            }
        }

        if (movingPiece == Piece.WHITE) {
            score += PST.pst_white[z.toRow][z.toCol] - PST.pst_white[z.fromRow][z.fromCol];
        } else if (movingPiece == Piece.BLACK) {
            score -= PST.pst_black[z.toRow][z.toCol] - PST.pst_black[z.fromRow][z.fromCol];
        } else if (movingPiece == Piece.KING) {
            score += PST.pst_king[z.toRow][z.toCol] - PST.pst_king[z.fromRow][z.fromCol];
        }

        return score;
    }

    private static int countPossibleCapturesAfterMove(Board b, Zug z, int player, int movingPiece) {
        int count = 0;

        for (int[] d : DIRS) {
            int er = z.toRow + d[0];
            int ec = z.toCol + d[1];
            int br = z.toRow + 2 * d[0];
            int bc = z.toCol + 2 * d[1];

            if (!b.isInside(er, ec) || !b.isInside(br, bc)) continue;

            int victim = getAfterMove(b, z, er, ec, movingPiece);
            if (!isEnemy(victim, player)) continue;

            int behind = getAfterMove(b, z, br, bc, movingPiece);

            if (behind == movingPiece || b.isThrone(br, bc) || b.isCorner(br, bc)) {
                count++;
            }
        }

        return count;
    }

    private static int getAfterMove(Board b, Zug z, int r, int c, int movingPiece) {
        if (r == z.fromRow && c == z.fromCol) return Piece.EMPTY;
        if (r == z.toRow && c == z.toCol) return movingPiece;
        return b.get(r, c);
    }

    private static boolean isEnemy(int piece, int player) {
        if (player == Piece.BLACK) {
            return piece == Piece.WHITE || piece == Piece.KING;
        }
        return piece == Piece.BLACK;
    }

    private static int distanceToClosestCorner(int r, int c) {
        int d1 = r + c;
        int d2 = r + (8 - c);
        int d3 = (8 - r) + c;
        int d4 = (8 - r) + (8 - c);

        return Math.min(Math.min(d1, d2), Math.min(d3, d4));
    }

    private static boolean sameMove(Zug a, Zug b) {
        return a.fromRow == b.fromRow &&
                a.fromCol == b.fromCol &&
                a.toRow == b.toRow &&
                a.toCol == b.toCol;
    }

    private static void checkTime() {
        if (System.currentTimeMillis() >= endTime) {
            throw new TimeoutException();
        }
    }
}