package KI;

import KI.TT.BoundType;
import KI.TT.TTEntry;
import KI.TT.TranspositionTable;
import KI.evoLernen.EvaluationWeights;
import spielregeln.Zuggenerator;
import tablut.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AlphaBeta {

    private AlphaBeta() {
    }

    // Öffentliche Ergebnisse und Statistiken
    public static int nodes;
    public static boolean completed;
    public static int bestValue;
    public static int quiescenceCalls;
    public static int getMaxQuiescenceDepth;
    // Diagnose: wie oft Delta-Pruning in der Ruhesuche einen Zug übersprungen hat
    public static int deltaPruneCount;

    // Konfiguration
    private static final int WIN_SCORE = 1_000_000;
    private static final int DRAW_SCORE = 0;
    private static final int INF = 1_500_000_000;

    private static final boolean USE_QUIESCENCE = true;
    private static final int MAX_QUIESCENCE_DEPTH = 2;
    private static final int MAX_QUIESCENCE_MOVES_PER_NODE = 4;
    private static final int FULL_ORDERING_MIN_DEPTH = 2;
    private static final int PIECE_VALUE_ESTIMATE = 300;
    private static final boolean USE_DELTA_PRUNING = true;

    // Aktuell gültige Delta-Pruning-Marge, aus den aktiven EvaluationWeights abgeleitet (siehe computeDeltaMargin())
    // Erstinitialisierung erfolgt erst im static-Block unten, nach DEFAULT_WEIGHTS
    private static int deltaMargin;

    // Sicherheitsfaktor für computeDeltaMargin(); bei Bedarf senken, falls deltaPruneCount nahe 0 bleibt
    private static final double DELTA_MARGIN_SAFETY_FACTOR = 1.5;

    private static int computeDeltaMargin(EvaluationWeights w) {
        int maxSingleSwing = PIECE_VALUE_ESTIMATE;

        maxSingleSwing = Math.max(maxSingleSwing, w.escapeBonus);
        maxSingleSwing = Math.max(maxSingleSwing, w.sandwichDanger);
        maxSingleSwing = Math.max(maxSingleSwing, w.openLineBonus);
        maxSingleSwing = Math.max(maxSingleSwing, w.whiteDangerPenalty);
        maxSingleSwing = Math.max(maxSingleSwing, w.kingSafety * 16);
        maxSingleSwing = Math.max(maxSingleSwing, w.kingThroneDanger * 16);
        maxSingleSwing = Math.max(maxSingleSwing, w.blackEncirclement * 4);

        return (int) Math.round(maxSingleSwing * DELTA_MARGIN_SAFETY_FACTOR);
    }

    private static final int TIME_CHECK_INTERVAL = 1024;

    private static final int[][] DIRS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };

    // Interner Zustand
    private static long deadlineNanos;
    private static int timeCheckCounter;

    // Eine TT pro Gewichtssatz statt einer globalen, damit Self-Play-Training (wechselnde Gewichte) warme Caches behält
    private static final Map<EvaluationWeights, TranspositionTable> ttByWeights = new HashMap<>();
    private static final Map<EvaluationWeights, TranspositionTable> qttByWeights = new HashMap<>();

    private static TranspositionTable tt = new TranspositionTable();
    // Eigene TT für die Ruhesuche, da "depth" dort etwas anderes bedeutet als in der regulären Suche.
    private static TranspositionTable qtt = new TranspositionTable();

    private static final EvaluationWeights DEFAULT_WEIGHTS = new EvaluationWeights();
    private static EvaluationWeights weights = DEFAULT_WEIGHTS;

    static {
        deltaMargin = computeDeltaMargin(DEFAULT_WEIGHTS);
    }

    // Wiederverwendeter Puffer für vorberechnete Zugwerte (orderMoves() sortiert komplett vor der Rekursion)
    private static int[] moveOrderScores = new int[128];

    private static final TimeoutException TIMEOUT = new TimeoutException();

    private static final class TimeoutException extends RuntimeException {
        private TimeoutException() {
            super(null, null, false, false);
        }
    }

    // Gewichte
    public static void setWeights(EvaluationWeights newWeights) {
        EvaluationWeights next = newWeights != null ? newWeights : DEFAULT_WEIGHTS;

        if (weights != next) {
            weights = next;
            deltaMargin = computeDeltaMargin(weights);

            tt = ttByWeights.computeIfAbsent(weights, w -> new TranspositionTable());
            qtt = qttByWeights.computeIfAbsent(weights, w -> new TranspositionTable());
        }
    }

    // Root-Suche
    public static Zug search(GameState state, int depth, long timeMs) {
        if (state == null) {
            throw new IllegalArgumentException("state darf nicht null sein");
        }

        nodes = 0;
        completed = false;
        quiescenceCalls = 0;
        getMaxQuiescenceDepth = 0;
        deltaPruneCount = 0;
        timeCheckCounter = 0;

        if (timeMs <= 0) {
            bestValue = staticEvaluation(state);
            return null;
        }

        deadlineNanos = System.nanoTime() + timeMs * 1_000_000L;

        if (state.isTerminal()) {
            bestValue = terminalScore(state);
            completed = true;
            return null;
        }

        bestValue = staticEvaluation(state);

        if (depth <= 0) {
            completed = true;
            return null;
        }

        Zug bestMove = null;

        try {
            checkTime();

            List<Zug> moves = state.getPossibleMoves();

            if (moves.isEmpty()) {
                bestValue = DRAW_SCORE;
                completed = true;
                return null;
            }

            long rootHash = state.getZobristHash();
            TTEntry rootEntry = tt.get(rootHash);
            Zug preferredMove = rootEntry != null ? rootEntry.bestMove : null;

            orderMoves(state, moves, preferredMove, true);

            int alpha = -INF;
            int beta = INF;

            if (state.getCurrentPlayer() == Piece.WHITE) {
                int best = -INF;

                for (Zug move : moves) {
                    checkTime();

                    GameState.Undo undo = state.makeMove(move);
                    int value;

                    try {
                        value = alphaBeta(state, depth - 1, alpha, beta, false);
                    } finally {
                        state.undoMove(undo);
                    }

                    if (value > best) {
                        best = value;
                        bestMove = move;
                    }

                    alpha = Math.max(alpha, best);
                    if (alpha >= beta) break;
                }

                bestValue = best;

            } else {
                int best = INF;

                for (Zug move : moves) {
                    checkTime();

                    GameState.Undo undo = state.makeMove(move);
                    int value;

                    try {
                        value = alphaBeta(state, depth - 1, alpha, beta, true);
                    } finally {
                        state.undoMove(undo);
                    }

                    if (value < best) {
                        best = value;
                        bestMove = move;
                    }

                    beta = Math.min(beta, best);
                    if (alpha >= beta) break;
                }

                bestValue = best;
            }

            completed = true;

            if (bestMove != null) {
                tt.put(new TTEntry(rootHash, depth, bestValue, BoundType.EXACT, bestMove));
            }

            return bestMove;

        } catch (TimeoutException ignored) {
            // Bei Timeout: bereits geprüfter bestMove wird zurückgegeben (ggf. null),
            // completed == false signalisiert dem Aufrufer eine unvollständige Tiefe.
            completed = false;
            return bestMove;
        }
    }

    // Alpha-Beta-Knoten (früher getrennt als max()/min()); maximizing == true -> Weiß am Zug
    private static int alphaBeta(GameState state, int depth, int alpha, int beta, boolean maximizing) {
        checkTime();

        if (state.isTerminal()) {
            nodes++;
            return terminalScore(state);
        }

        if (depth <= 0) {
            if (USE_QUIESCENCE) {
                return quiescence(state, alpha, beta, MAX_QUIESCENCE_DEPTH, maximizing);
            }
            nodes++;
            return staticEvaluation(state);
        }

        nodes++;

        int originalAlpha = alpha;
        int originalBeta = beta;

        long hash = state.getZobristHash();
        TTEntry entry = tt.get(hash);

        if (entry != null && entry.depth >= depth) {
            if (entry.boundType == BoundType.EXACT) return entry.value;
            if (entry.boundType == BoundType.LOWER_BOUND) alpha = Math.max(alpha, entry.value);
            else if (entry.boundType == BoundType.UPPER_BOUND) beta = Math.min(beta, entry.value);
            if (alpha >= beta) return entry.value;
        }

        List<Zug> moves = state.getPossibleMoves();
        if (moves.isEmpty()) return DRAW_SCORE;

        orderMoves(state, moves, entry != null ? entry.bestMove : null, depth >= FULL_ORDERING_MIN_DEPTH);

        int value = maximizing ? -INF : INF;
        Zug bestMove = null;

        for (Zug move : moves) {
            checkTime();

            GameState.Undo undo = state.makeMove(move);
            int childValue;

            try {
                childValue = alphaBeta(state, depth - 1, alpha, beta, !maximizing);
            } finally {
                state.undoMove(undo);
            }

            boolean better = maximizing ? childValue > value : childValue < value;

            if (better) {
                value = childValue;
                bestMove = move;
            }

            if (maximizing) alpha = Math.max(alpha, value);
            else beta = Math.min(beta, value);

            if (alpha >= beta) break;
        }

        BoundType boundType = classifyBound(value, originalAlpha, originalBeta);
        tt.put(new TTEntry(hash, depth, value, boundType, bestMove));

        return value;
    }

    private static BoundType classifyBound(int value, int originalAlpha, int originalBeta) {
        if (value <= originalAlpha) return BoundType.UPPER_BOUND;
        if (value >= originalBeta) return BoundType.LOWER_BOUND;
        return BoundType.EXACT;
    }

    // Zugordnung (reguläre Suche)
    private static void orderMoves(GameState state, List<Zug> moves, Zug preferredMove, boolean fullOrdering) {
        int size = moves.size();
        if (size < 2) return;

        if (!fullOrdering) {
            promotePreferredMove(moves, preferredMove);
            return;
        }

        Board board = state.getBoard();
        int player = state.getCurrentPlayer();

        int kingRow = -1;
        int kingCol = -1;

        if (player == Piece.BLACK) {
            int[] king = Board.findKing(board);
            if (king != null) {
                kingRow = king[0];
                kingCol = king[1];
            }
        }

        int[] scores = ensureScoreCapacity(size);

        for (int i = 0; i < size; i++) {
            scores[i] = moveOrderScore(board, player, moves.get(i), preferredMove, kingRow, kingCol);
        }

        boolean whiteToMove = player == Piece.WHITE;
        insertionSortByScore(moves, scores, size, whiteToMove);
    }

    // Leichte Zugordnung für die Ruhesuche: nur grobe Schlagzahl statt voller Heuristik
    private static void orderQuiescenceMoves(Board board, int player, List<Zug> moves, Zug preferredMove) {
        int size = moves.size();
        if (size < 2) return;

        int[] scores = ensureScoreCapacity(size);

        for (int i = 0; i < size; i++) {
            scores[i] = quiescenceMoveScore(board, player, moves.get(i), preferredMove);
        }

        boolean whiteToMove = player == Piece.WHITE;
        insertionSortByScore(moves, scores, size, whiteToMove);
    }

    private static void insertionSortByScore(List<Zug> moves, int[] scores, int size, boolean whiteToMove) {
        for (int i = 1; i < size; i++) {
            Zug move = moves.get(i);
            int score = scores[i];
            int j = i - 1;

            while (j >= 0 && comesBefore(score, scores[j], whiteToMove)) {
                moves.set(j + 1, moves.get(j));
                scores[j + 1] = scores[j];
                j--;
            }

            moves.set(j + 1, move);
            scores[j + 1] = score;
        }
    }

    private static boolean comesBefore(int candidate, int existing, boolean whiteToMove) {
        // Weiß: hohe Werte zuerst. Schwarz: niedrige Werte zuerst.
        return whiteToMove ? candidate > existing : candidate < existing;
    }

    private static int[] ensureScoreCapacity(int requiredSize) {
        if (moveOrderScores.length >= requiredSize) return moveOrderScores;

        int newSize = moveOrderScores.length;
        while (newSize < requiredSize) newSize *= 2;

        moveOrderScores = new int[newSize];
        return moveOrderScores;
    }

    private static void promotePreferredMove(List<Zug> moves, Zug preferredMove) {
        if (preferredMove == null) return;

        for (int i = 0; i < moves.size(); i++) {
            if (sameMove(moves.get(i), preferredMove)) {
                if (i > 0) {
                    Zug move = moves.remove(i);
                    moves.add(0, move);
                }
                return;
            }
        }
    }

    // Bewertung eines Zuges für die Reihenfolge (reguläre Suche)
    private static int moveOrderScore(Board board, int player, Zug move, Zug preferredMove, int kingRow, int kingCol) {
        if (preferredMove != null && sameMove(move, preferredMove)) {
            return player == Piece.WHITE ? WIN_SCORE + 10 : -WIN_SCORE - 10;
        }

        int movingPiece = board.get(move.fromRow, move.fromCol);
        int score = 0;

        if (movingPiece == Piece.KING && board.isCorner(move.toRow, move.toCol)) {
            return WIN_SCORE;
        }

        int captures = countPossibleCapturesAfterMove(board, move, player, movingPiece);

        if (captures > 0) {
            score += player == Piece.WHITE ? captures * 5_000 : -captures * 5_000;
        }

        if (movingPiece == Piece.KING) {
            int before = distanceToClosestCorner(move.fromRow, move.fromCol);
            int after = distanceToClosestCorner(move.toRow, move.toCol);
            score += (before - after) * 200;
        }

        if (player == Piece.BLACK && kingRow >= 0) {
            int before = Math.abs(move.fromRow - kingRow) + Math.abs(move.fromCol - kingCol);
            int after = Math.abs(move.toRow - kingRow) + Math.abs(move.toCol - kingCol);
            score -= (before - after) * 100;
        }

        if (movingPiece == Piece.WHITE) {
            score += PST.pst_white[move.toRow][move.toCol] - PST.pst_white[move.fromRow][move.fromCol];
        } else if (movingPiece == Piece.BLACK) {
            score -= PST.pst_black[move.toRow][move.toCol] - PST.pst_black[move.fromRow][move.fromCol];
        } else if (movingPiece == Piece.KING) {
            score += PST.pst_king[move.toRow][move.toCol] - PST.pst_king[move.fromRow][move.fromCol];
        }

        return score;
    }

    private static int quiescenceMoveScore(Board board, int player, Zug move, Zug preferredMove) {
        if (preferredMove != null && sameMove(move, preferredMove)) {
            return player == Piece.WHITE ? WIN_SCORE : -WIN_SCORE;
        }

        int movingPiece = board.get(move.fromRow, move.fromCol);

        if (movingPiece == Piece.KING && board.isCorner(move.toRow, move.toCol)) {
            return player == Piece.WHITE ? WIN_SCORE : -WIN_SCORE;
        }

        if (moveThreatensKing(board, move, movingPiece, player)) {
            return -WIN_SCORE;
        }

        int captures = countPossibleCapturesAfterMove(board, move, player, movingPiece);
        return player == Piece.WHITE ? captures : -captures;
    }

    private static int countPossibleCapturesAfterMove(Board board, Zug move, int player, int movingPiece) {
        int count = 0;

        for (int[] direction : DIRS) {
            int victimRow = move.toRow + direction[0];
            int victimCol = move.toCol + direction[1];
            int supportRow = victimRow + direction[0];
            int supportCol = victimCol + direction[1];

            if (!board.isInside(victimRow, victimCol)) continue;
            if (!board.isInside(supportRow, supportCol)) continue;

            int victim = getAfterMove(board, move, victimRow, victimCol, movingPiece);

            boolean enemy = player == Piece.WHITE
                    ? victim == Piece.BLACK
                    : victim == Piece.WHITE || victim == Piece.KING;

            if (!enemy) continue;

            int support = getAfterMove(board, move, supportRow, supportCol, movingPiece);

            boolean friendlySupport = player == Piece.WHITE
                    ? support == Piece.WHITE || support == Piece.KING
                    : support == Piece.BLACK;

            if (friendlySupport || board.isThrone(supportRow, supportCol) || board.isCorner(supportRow, supportCol)) {
                count++;
            }
        }

        return count;
    }

    private static int getAfterMove(Board board, Zug move, int row, int col, int movingPiece) {
        if (row == move.fromRow && col == move.fromCol) return Piece.EMPTY;
        if (row == move.toRow && col == move.toCol) return movingPiece;
        return board.get(row, col);
    }

    private static int distanceToClosestCorner(int row, int col) {
        int d1 = row + col;
        int d2 = row + (8 - col);
        int d3 = (8 - row) + col;
        int d4 = (8 - row) + (8 - col);
        return Math.min(Math.min(d1, d2), Math.min(d3, d4));
    }

    private static boolean sameMove(Zug first, Zug second) {
        return first != null && second != null
                && first.fromRow == second.fromRow
                && first.fromCol == second.fromCol
                && first.toRow == second.toRow
                && first.toCol == second.toCol;
    }

    private static boolean containsMove(List<Zug> moves, Zug move) {
        for (Zug candidate : moves) {
            if (sameMove(candidate, move)) return true;
        }
        return false;
    }

    private static List<Zug> collectQuiescenceMoves(GameState state) {
        List<Zug> captures = Zuggenerator.generateCaptureMoves(state.getBoard(), state.getCurrentPlayer());

        if (state.getCurrentPlayer() == Piece.WHITE) {
            Zug escape = findKingCornerEscape(state);
            if (escape != null && !containsMove(captures, escape)) captures.add(escape);
        }

        return captures;
    }

    private static Zug findKingCornerEscape(GameState state) {
        Board board = state.getBoard();

        for (Zug move : state.getPossibleMoves()) {
            int movingPiece = board.get(move.fromRow, move.fromCol);
            if (movingPiece == Piece.KING && board.isCorner(move.toRow, move.toCol)) return move;
        }

        return null;
    }

    // Geschätzter Materialgewinn eines Zuges für das Delta-Pruning (siehe Klassendoku für die Königs-Sonderregel)
    private static int captureGainEstimate(Board board, int player, Zug move) {
        int movingPiece = board.get(move.fromRow, move.fromCol);

        if (movingPiece == Piece.KING && board.isCorner(move.toRow, move.toCol)) return WIN_SCORE;
        if (moveThreatensKing(board, move, movingPiece, player)) return WIN_SCORE;

        int captures = countPossibleCapturesAfterMove(board, move, player, movingPiece);
        return captures * PIECE_VALUE_ESTIMATE;
    }

    private static boolean moveThreatensKing(Board board, Zug move, int movingPiece, int player) {
        if (player != Piece.BLACK) return false;

        for (int[] direction : DIRS) {
            int victimRow = move.toRow + direction[0];
            int victimCol = move.toCol + direction[1];
            if (!board.isInside(victimRow, victimCol)) continue;

            int victim = getAfterMove(board, move, victimRow, victimCol, movingPiece);
            if (victim == Piece.KING) return true;
        }

        return false;
    }

    private static void storeQuiescence(long hash, int remainingDepth, int value, BoundType boundType, Zug bestMove) {
        qtt.put(new TTEntry(hash, remainingDepth, value, boundType, bestMove));
    }

    // Ruhesuche (früher getrennt als quiescenceMax()/quiescenceMin()); maximizing == true -> Weiß am Zug
    private static int quiescence(GameState state, int alpha, int beta, int remainingDepth, boolean maximizing) {
        checkTime();
        nodes++;
        quiescenceCalls++;
        updateQuiescenceDepth(remainingDepth);

        if (state.isTerminal()) return terminalScore(state);

        int originalAlpha = alpha;
        int originalBeta = beta;

        long hash = state.getZobristHash();
        TTEntry entry = qtt.get(hash);

        if (entry != null && entry.depth >= remainingDepth) {
            if (entry.boundType == BoundType.EXACT) return entry.value;
            if (entry.boundType == BoundType.LOWER_BOUND) alpha = Math.max(alpha, entry.value);
            else if (entry.boundType == BoundType.UPPER_BOUND) beta = Math.min(beta, entry.value);
            if (alpha >= beta) return entry.value;
        }

        int standPat = staticEvaluation(state);

        if (maximizing) {
            if (standPat >= beta) return beta;
            alpha = Math.max(alpha, standPat);
        } else {
            if (standPat <= alpha) return alpha;
            beta = Math.min(beta, standPat);
        }

        if (remainingDepth <= 0) return maximizing ? alpha : beta;

        List<Zug> moves = collectQuiescenceMoves(state);
        if (moves.isEmpty()) return maximizing ? alpha : beta;

        Board board = state.getBoard();
        Zug preferredMove = entry != null ? entry.bestMove : null;
        int mover = maximizing ? Piece.WHITE : Piece.BLACK;

        orderQuiescenceMoves(board, mover, moves, preferredMove);

        int moveLimit = Math.min(moves.size(), MAX_QUIESCENCE_MOVES_PER_NODE);
        int value = maximizing ? alpha : beta;
        Zug bestMove = null;

        for (int i = 0; i < moveLimit; i++) {
            Zug move = moves.get(i);
            checkTime();

            int gain = captureGainEstimate(board, mover, move);
            boolean prunable = maximizing
                    ? standPat + gain + deltaMargin <= alpha
                    : standPat - gain - deltaMargin >= beta;

            if (USE_DELTA_PRUNING && gain < WIN_SCORE && prunable) {
                deltaPruneCount++;
                continue;
            }

            GameState.Undo undo = state.makeMove(move);
            int score;

            try {
                score = quiescence(state, alpha, beta, remainingDepth - 1, !maximizing);
            } finally {
                state.undoMove(undo);
            }

            boolean better = maximizing ? score > value : score < value;
            if (better) {
                value = score;
                bestMove = move;
            }

            if (maximizing) alpha = Math.max(alpha, value);
            else beta = Math.min(beta, value);

            if (alpha >= beta) {
                int cutoffValue = maximizing ? beta : alpha;
                BoundType cutoffBound = maximizing ? BoundType.LOWER_BOUND : BoundType.UPPER_BOUND;
                storeQuiescence(hash, remainingDepth, cutoffValue, cutoffBound, bestMove);
                return cutoffValue;
            }
        }

        BoundType boundType = classifyBound(value, originalAlpha, originalBeta);
        storeQuiescence(hash, remainingDepth, value, boundType, bestMove);
        return value;
    }

    private static void updateQuiescenceDepth(int remainingDepth) {
        int usedDepth = MAX_QUIESCENCE_DEPTH - remainingDepth;
        if (usedDepth > getMaxQuiescenceDepth) getMaxQuiescenceDepth = usedDepth;
    }

    // Bewertung
    private static int staticEvaluation(GameState state) {
        return Bewertungsfunktion.evaluatePhaseAware(state, weights);
    }

    private static int terminalScore(GameState state) {
        if (state.whiteWins()) return WIN_SCORE;
        if (state.blackWins()) return -WIN_SCORE;
        return DRAW_SCORE;
    }

    // Zeitmanagement
    private static void checkTime() {
        if (++timeCheckCounter < TIME_CHECK_INTERVAL) return;
        timeCheckCounter = 0;
        if (System.nanoTime() >= deadlineNanos) throw TIMEOUT;
    }

    // Transposition-Table-Statistiken
    public static int getTTHits() { return tt.hits; }
    public static int getTTMisses() { return tt.misses; }
    public static int getTTStores() { return tt.stores; }
    public static int getTTSize() { return tt.size(); }
    public static int getQTTSize() { return qtt.size(); }

    public static void clearTT() {
        ttByWeights.clear();
        qttByWeights.clear();
        tt = new TranspositionTable();
        qtt = new TranspositionTable();
        ttByWeights.put(weights, tt);
        qttByWeights.put(weights, qtt);
    }
}