package KI;

import KI.TT.BoundType;
import KI.TT.TTEntry;
import KI.TT.TranspositionTable;
import spielregeln.Zuggenerator;
import tablut.*;
import KI.evoLernen.EvaluationWeights;

import java.util.List;

public class AlphaBeta {

    public static int nodes;
    public static boolean completed;
    public static int bestValue;
    private static long endTime;
    private static final TranspositionTable tt = new TranspositionTable();

    private static final int WIN_SCORE = 1_000_000; // Added KI: Technik Order
    private static final int[][] DIRS = {{1,0},{-1,0},{0,1},{0,-1}}; // Added KI: Technik Order

    private static class TimeoutException extends RuntimeException {
    }
    private static final EvaluationWeights DEFAULT_WEIGHTS = new EvaluationWeights();
    private static EvaluationWeights weights = DEFAULT_WEIGHTS;

    public static void setWeights(EvaluationWeights newWeights) {
        EvaluationWeights next = newWeights != null ? newWeights : DEFAULT_WEIGHTS;

        if (weights != next) {
            weights = next;
            clearTT();
        }
    }

    public static Zug search(GameState s, int depth, long timeMs) {
        nodes = 0;
        completed = false;
        bestValue = Bewertungsfunktion.evaluateWeighted(s, weights);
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

            orderMoves(s, moves, null); // Added KI: Technik Order

            if (s.getCurrentPlayer() == Piece.WHITE) {
                int bestVal = Integer.MIN_VALUE;
                int alpha = Integer.MIN_VALUE;
                int beta = Integer.MAX_VALUE;

                for (Zug z : moves) {
                    checkTime();

                    GameState.Undo undo = s.makeMove(z);
                    int value = min(s, depth - 1, alpha, beta);
                    s.undoMove(undo);

                    if (value > bestVal) {
                        bestVal = value;
                        best = z;
                    }

                    if (bestVal > alpha) {
                        alpha = bestVal;
                    }

                    if (alpha >= beta) {
                        break;
                    }
                }

                bestValue = bestVal;

            } else {
                int bestVal = Integer.MAX_VALUE;
                int alpha = Integer.MIN_VALUE;
                int beta = Integer.MAX_VALUE;

                for (Zug z : moves) {
                    checkTime();

                    GameState.Undo undo = s.makeMove(z);
                    int value = max(s, depth - 1, alpha, beta);
                    s.undoMove(undo);

                    if (value < bestVal) {
                        bestVal = value;
                        best = z;
                    }

                    if (bestVal < beta) {
                        beta = bestVal;
                    }

                    if (alpha >= beta) {
                        break;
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

    private static int max(GameState s, int depth, int alpha, int beta) {
        checkTime();
        nodes++;

        int originalAlpha = alpha;
        int originalBeta = beta;

        // GEÄNDERT (Fix 2 - inkrementelles Zobrist):
        // Vorher: ZobristHashing.hash(s) iterierte alle 81 Felder bei jedem Aufruf → O(81)
        // Jetzt: s.getZobristHash() gibt den bereits gespeicherten Hash direkt zurück → O(1)
        long hash = s.getZobristHash();

        TTEntry entry = tt.get(hash);

        if (entry != null && entry.depth >= depth) {

            if (entry.boundType == BoundType.EXACT) {
                return entry.value;

            } else if (entry.boundType == BoundType.LOWER_BOUND) {
                alpha = Math.max(alpha, entry.value);

            } else if (entry.boundType == BoundType.UPPER_BOUND) {
                beta = Math.min(beta, entry.value);
            }

            if (alpha >= beta) {
                return entry.value;
            }
        }

        if (s.isTerminal() || depth == 0) {
            return quiescenceMax(s, alpha, beta);
        }

        List<Zug> moves = s.getPossibleMoves();

        if (moves.isEmpty()) {
            return Bewertungsfunktion.evaluateWeighted(s,weights);
        }

        // GEÄNDERT (Fix 3 - doppelter Sort entfernt):
        // Vorher: moveToFront() + orderMoves() wurden beide aufgerufen → 2 Durchläufe.
        //   moveToFront(moves, entry != null ? entry.bestMove : null);
        //   if (depth >= 2) { orderMoves(s, moves, entry != null ? entry.bestMove : null); }
        // Jetzt: Nur noch orderMoves(), das den TT-Bestmove bereits mit WIN_SCORE+10
        // bewertet und ihn dadurch automatisch an Position 0 sortiert.
        // moveToFront() war damit überflüssige doppelte Arbeit.
        orderMoves(s, moves, entry != null ? entry.bestMove : null);

        int value = Integer.MIN_VALUE;
        Zug bestMove = null;

        for (Zug z : moves) {
            checkTime();

            GameState.Undo undo = s.makeMove(z);
            int childValue = min(s, depth - 1, alpha, beta);
            s.undoMove(undo);

            if (childValue > value) {
                value = childValue;
                bestMove = z;
            }

            alpha = Math.max(alpha, value);

            if (alpha >= beta) {
                break;
            }
        }

        BoundType type;

        if (value <= originalAlpha) {
            type = BoundType.UPPER_BOUND;
        } else if (value >= originalBeta) {
            type = BoundType.LOWER_BOUND;
        } else {
            type = BoundType.EXACT;
        }

        tt.put(new TTEntry(hash, depth, value, type, bestMove));

        return value;
    }

    private static int min(GameState s, int depth, int alpha, int beta) {
        checkTime();
        nodes++;

        int originalAlpha = alpha;
        int originalBeta = beta;

        // GEÄNDERT (Fix 2 - inkrementelles Zobrist): siehe Kommentar in max()
        long hash = s.getZobristHash();

        TTEntry entry = tt.get(hash);

        if (entry != null && entry.depth >= depth) {

            if (entry.boundType == BoundType.EXACT) {
                return entry.value;

            } else if (entry.boundType == BoundType.LOWER_BOUND) {
                alpha = Math.max(alpha, entry.value);

            } else if (entry.boundType == BoundType.UPPER_BOUND) {
                beta = Math.min(beta, entry.value);
            }

            if (alpha >= beta) {
                return entry.value;
            }
        }

        if (s.isTerminal() || depth == 0) {
            return quiescenceMin(s, alpha, beta);
        }

        List<Zug> moves = s.getPossibleMoves();

        if (moves.isEmpty()) {
            return Bewertungsfunktion.evaluateWeighted(s, weights);
        }

        // GEÄNDERT (Fix 3 - doppelter Sort entfernt): siehe Kommentar in max()
        orderMoves(s, moves, entry != null ? entry.bestMove : null);

        int value = Integer.MAX_VALUE;
        Zug bestMove = null;

        for (Zug z : moves) {
            checkTime();

            GameState.Undo undo = s.makeMove(z);
            int childValue = max(s, depth - 1, alpha, beta);
            s.undoMove(undo);

            if (childValue < value) {
                value = childValue;
                bestMove = z;
            }

            beta = Math.min(beta, value);

            if (alpha >= beta) {
                break;
            }
        }

        BoundType type;

        if (value <= originalAlpha) {
            type = BoundType.UPPER_BOUND;
        } else if (value >= originalBeta) {
            type = BoundType.LOWER_BOUND;
        } else {
            type = BoundType.EXACT;
        }

        tt.put(new TTEntry(hash, depth, value, type, bestMove));

        return value;
    }

    //EINGEFÜGT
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

    //EINGEFÜGT
    private static int moveOrderScore(GameState s, Zug z, Zug preferredMove) {
        if (preferredMove != null && sameMove(z, preferredMove)) {
            return s.getCurrentPlayer() == Piece.WHITE
                    ? WIN_SCORE + 10
                    : -WIN_SCORE - 10;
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

    //EINGEFÜGT
    private static int countPossibleCapturesAfterMove(Board b, Zug z, int player, int movingPiece) {
        int count = 0;

        for (int[] d : DIRS) {
            int er = z.toRow + d[0];
            int ec = z.toCol + d[1];
            int br = z.toRow + 2 * d[0];
            int bc = z.toCol + 2 * d[1];

            if (!b.isInside(er, ec) || !b.isInside(br, bc)) {
                continue;
            }

            int victim = getAfterMove(b, z, er, ec, movingPiece);

            if (!isEnemy(victim, player)) {
                continue;
            }

            int behind = getAfterMove(b, z, br, bc, movingPiece);

            if (behind == movingPiece || b.isThrone(br, bc) || b.isCorner(br, bc)) {
                count++;
            }
        }

        return count;
    }

    //EINGEFÜGT
    private static int getAfterMove(Board b, Zug z, int r, int c, int movingPiece) {
        if (r == z.fromRow && c == z.fromCol) {
            return Piece.EMPTY;
        }

        if (r == z.toRow && c == z.toCol) {
            return movingPiece;
        }

        return b.get(r, c);
    }

    //EINGEFÜGT
    private static boolean isEnemy(int piece, int player) {
        if (player == Piece.BLACK) {
            return piece == Piece.WHITE || piece == Piece.KING;
        }

        return piece == Piece.BLACK;
    }

    //EINGEFÜGT
    private static int distanceToClosestCorner(int r, int c) {
        int d1 = r + c;
        int d2 = r + (8 - c);
        int d3 = (8 - r) + c;
        int d4 = (8 - r) + (8 - c);

        return Math.min(Math.min(d1, d2), Math.min(d3, d4));
    }

    //EINGEFÜGT
    private static boolean sameMove(Zug a, Zug b) {
        return a.fromRow == b.fromRow &&
                a.fromCol == b.fromCol &&
                a.toRow == b.toRow &&
                a.toCol == b.toCol;
    }

    // GEÄNDERT (Fix 3): moveToFront() wird nicht mehr aufgerufen, da orderMoves()
    // den TT-Bestmove bereits automatisch an erste Stelle sortiert.
    // Die Methode bleibt im Code erhalten, wird aber nirgendwo mehr genutzt.
    private static void moveToFront(List<Zug> moves, Zug bestMove) {
        if (bestMove == null) {
            return;
        }

        for (int i = 0; i < moves.size(); i++) {
            Zug z = moves.get(i);

            if (sameMove(z, bestMove)) {
                moves.remove(i);
                moves.add(0, z);
                return;
            }
        }
    }

    private static void checkTime() {
        if (System.currentTimeMillis() >= endTime) {
            throw new TimeoutException();
        }
    }

    public static int getTTHits() { return tt.hits; }
    public static int getTTMisses() { return tt.misses; }
    public static int getTTStores() { return tt.stores; }
    public static int getTTSize() { return tt.size(); }

    public static void clearTT() {
        tt.clear();
        tt.clearStats();
    }

    // GEÄNDERT (Bugfix - Quiescence-Tiefenlimit):
    // Vorher: quiescenceMax/Min riefen sich gegenseitig ohne Abbruchbedingung auf.
    // Das führte zu einem StackOverflowError sobald die KI schnell genug war
    // um tatsächlich tief in die Quiescence zu laufen (durch Fix 2+3 ausgelöst).
    // Jetzt: MAX_QUIESCENCE_DEPTH = 4 begrenzt die Rekursionstiefe auf 4 weitere
    // Schlag-Halbzüge nach dem Blattknoten. Bei qdepth <= 0 wird sofort die
    // statische Bewertung zurückgegeben.
    private static final int MAX_QUIESCENCE_DEPTH = 4;

    private static int quiescenceMax(GameState state, int alpha, int beta) {
        return quiescenceMax(state, alpha, beta, MAX_QUIESCENCE_DEPTH);
    }

    private static int quiescenceMax(GameState state, int alpha, int beta, int qdepth) {
        checkTime();
        nodes++;

        int stand = Bewertungsfunktion.evaluateWeighted(state, weights);

        if (stand >= beta) return beta;
        if (stand > alpha) alpha = stand;

        // GEÄNDERT: Tiefenlimit-Abbruch
        if (qdepth <= 0) return alpha;

        List<Zug> captures = Zuggenerator.generateCaptureMoves(
                state.getBoard(), state.getCurrentPlayer());

        for (Zug move : captures) {
            checkTime();

            GameState.Undo undo = state.makeMove(move);
            int score = quiescenceMin(state, alpha, beta, qdepth - 1);
            state.undoMove(undo);

            if (score > alpha) alpha = score;
            if (alpha >= beta)  return beta;
        }

        return alpha;
    }

    private static int quiescenceMin(GameState state, int alpha, int beta) {
        return quiescenceMin(state, alpha, beta, MAX_QUIESCENCE_DEPTH);
    }

    private static int quiescenceMin(GameState state, int alpha, int beta, int qdepth) {
        checkTime();
        nodes++;

        int stand = Bewertungsfunktion.evaluateWeighted(state, weights);

        if (stand <= alpha) return alpha;
        if (stand < beta)   beta = stand;

        // GEÄNDERT: Tiefenlimit-Abbruch
        if (qdepth <= 0) return beta;

        List<Zug> captures = Zuggenerator.generateCaptureMoves(
                state.getBoard(), state.getCurrentPlayer());

        for (Zug move : captures) {
            checkTime();

            GameState.Undo undo = state.makeMove(move);
            int score = quiescenceMax(state, alpha, beta, qdepth - 1);
            state.undoMove(undo);

            if (score < beta)  beta = score;
            if (alpha >= beta) return alpha;
        }

        return beta;
    }
}
