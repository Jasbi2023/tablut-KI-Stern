import java.util.List;

public class Minimax {

    public static int nodes;
    public static boolean completed;
    public static int bestValue;
    private static long endTime;

    private static class TimeoutException extends RuntimeException {}

    public static Zug search(GameState s, int depth, long timeMs) {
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

            if (s.getCurrentPlayer() == Piece.WHITE) {
                int bestVal = Integer.MIN_VALUE;

                for (Zug z : moves) {
                    checkTime();

                    GameState.MoveRecord record = s.applyMoveInPlace(z);
                    int val = min(s, depth - 1);
                    s.undoMoveInPlace(record);

                    if (val > bestVal) {
                        bestVal = val;
                        best = z;
                    }
                }

                bestValue = bestVal;

            } else {
                int bestVal = Integer.MAX_VALUE;

                for (Zug z : moves) {
                    checkTime();

                    GameState.MoveRecord record = s.applyMoveInPlace(z);
                    int val = max(s, depth - 1);
                    s.undoMoveInPlace(record);

                    if (val < bestVal) {
                        bestVal = val;
                        best = z;
                    }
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

    private static int max(GameState s, int depth) {
        nodes++;

        if ((nodes & 2047) == 0) {
            checkTime();
        }

        if (s.isTerminal() || depth == 0) {
            return Bewertungsfunktion.evaluate(s);
        }

        List<Zug> moves = s.getPossibleMoves();

        if (moves.isEmpty()) {
            return Bewertungsfunktion.evaluate(s);
        }

        int value = Integer.MIN_VALUE;

        for (Zug z : moves) {
            GameState.MoveRecord record = s.applyMoveInPlace(z);
            int childValue = min(s, depth - 1);
            s.undoMoveInPlace(record);

            if (childValue > value) {
                value = childValue;
            }
        }

        return value;
    }

    private static int min(GameState s, int depth) {
        nodes++;

        if ((nodes & 2047) == 0) {
            checkTime();
        }

        if (s.isTerminal() || depth == 0) {
            return Bewertungsfunktion.evaluate(s);
        }

        List<Zug> moves = s.getPossibleMoves();

        if (moves.isEmpty()) {
            return Bewertungsfunktion.evaluate(s);
        }

        int value = Integer.MAX_VALUE;

        for (Zug z : moves) {
            GameState.MoveRecord record = s.applyMoveInPlace(z);
            int childValue = max(s, depth - 1);
            s.undoMoveInPlace(record);

            if (childValue < value) {
                value = childValue;
            }
        }

        return value;
    }

    private static void checkTime() {
        if (System.currentTimeMillis() >= endTime) {
            throw new TimeoutException();
        }
    }
}