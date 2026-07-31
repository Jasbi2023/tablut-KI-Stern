package KI.evoLernen;

import KI.AlphaBeta;
import tablut.*;

public class Fitness {

    /**
     * Gegner, gegen den Fitness.evaluate() jede Kandidatenlösung testet.
     * Startet mit den Default-Gewichten, kann aber über setBaseline()
     * auf das bisher beste gefundene Individuum umgestellt werden (siehe
     * GeneticAlgorithm.run()), damit der GA nicht nur "besser als der
     * ursprüngliche Default" optimiert, sondern kontinuierlich gegen
     * den jeweils stärksten bekannten Gegner antritt.
     */
    private static EvaluationWeights baseline = new EvaluationWeights();
    private static final double TIMEOUT_PENALTY = -500;
    public static int lastWins;
    public static int lastDraws;
    public static int lastLosses;
    public static int lastTimeouts;

    private enum Outcome { WIN, DRAW, LOSS, TIMEOUT }

    /**
     * Stellt den Gegner für alle künftigen Fitness-Auswertungen um.
     *
     * WICHTIG: Alle bereits berechneten fitness-Werte (auch die von
     * bereits als "evaluated" markierten Elite-Individuen) wurden gegen
     * den ALTEN Gegner gemessen und sind danach nicht mehr vergleichbar
     * mit neu berechneten Werten. Wer setBaseline() aufruft, muss dafür
     * sorgen, dass evaluated auf der aktuellen Population zurückgesetzt
     * wird (siehe GeneticAlgorithm.run()) - das übernimmt diese Methode
     * bewusst NICHT selbst, damit Fitness keine Kenntnis von Population/
     * Individual braucht.
     */
    public static void setBaseline(EvaluationWeights newBaseline) {
        baseline = newBaseline != null ? newBaseline : new EvaluationWeights();
    }

    public static double evaluate(EvaluationWeights candidate) {
        return evaluateFast(candidate, false);
    }

    public static double evaluateFast(EvaluationWeights candidate, boolean verbose) {
        int maxTurns = 90;
        int searchDepth = 2;
        long timePerMoveMs = 250;

        resetOutcomeCounters();

        double whiteGame = playMatch(candidate, baseline, Piece.WHITE, maxTurns, searchDepth, timePerMoveMs, verbose);
        double blackGame = playMatch(candidate, baseline, Piece.BLACK, maxTurns, searchDepth, timePerMoveMs, verbose);

        if (verbose) {
            System.out.println("Candidate als Weiß: " + whiteGame);
            System.out.println("Candidate als Schwarz: " + blackGame);
        }

        return whiteGame + blackGame;
    }

    public static double evaluateFinal(EvaluationWeights candidate) {
        int maxTurns = 150;
        int searchDepth = 3;
        long timePerMoveMs = 1000;

        resetOutcomeCounters();

        double whiteGame = playMatch(candidate, baseline, Piece.WHITE, maxTurns, searchDepth, timePerMoveMs, true);
        double blackGame = playMatch(candidate, baseline, Piece.BLACK, maxTurns, searchDepth, timePerMoveMs, true);

        System.out.println("FINAL Candidate als Weiß: " + whiteGame);
        System.out.println("FINAL Candidate als Schwarz: " + blackGame);

        return whiteGame + blackGame;
    }

    private static void resetOutcomeCounters() {
        lastWins = 0;
        lastDraws = 0;
        lastLosses = 0;
        lastTimeouts = 0;
    }

    private static void recordOutcome(Outcome outcome) {
        switch (outcome) {
            case WIN -> lastWins++;
            case DRAW -> lastDraws++;
            case LOSS -> lastLosses++;
            case TIMEOUT -> lastTimeouts++;
        }
    }

    private static double playMatch(EvaluationWeights candidate,
                                    EvaluationWeights baseline,
                                    int candidateColor,
                                    int maxTurns,
                                    int searchDepth,
                                    long timePerMoveMs,
                                    boolean verbose) {

        GameState state = new GameState(Board.initialBoard(), Piece.WHITE);
        AlphaBeta.clearTT();

        int turn = 0;

        for (; turn < maxTurns && !state.isTerminal(); turn++) {

            if (state.getCurrentPlayer() == candidateColor) {
                AlphaBeta.setWeights(candidate);
            } else {
                AlphaBeta.setWeights(baseline);
            }

            Zug move = AlphaBeta.search(state, searchDepth, timePerMoveMs);

            if (move == null) {
                if (AlphaBeta.completed) {
                    // Echtes Stalemate: kein legaler Zug, aber isTerminal() false.
                    // Zählt als Remis (Ausgang ist offen, keine Aussage über
                    // die Qualität von candidate).
                    if (verbose) {
                        System.out.println("Stalemate bei Zug " + turn
                                + " (kein legaler Zug für Spieler " + state.getCurrentPlayer() + ")");
                    }
                    recordOutcome(Outcome.DRAW);
                    return evaluateDrawishPosition(state, candidate, candidateColor);
                } else {
                    if (verbose) {
                        System.out.println("Timeout bei Zug " + turn + " - AlphaBeta lieferte keinen Zug");
                    }
                    recordOutcome(Outcome.TIMEOUT);
                    return TIMEOUT_PENALTY;
                }
            }

            state.makeMove(move);
        }

        if (state.whiteWins()) {
            if (candidateColor == Piece.WHITE) {
                recordOutcome(Outcome.WIN);
                return 1000 + (maxTurns - turn) * 5;
            } else {
                recordOutcome(Outcome.LOSS);
                return -1000 + turn * 5;
            }
        }

        if (state.blackWins()) {
            if (candidateColor == Piece.BLACK) {
                recordOutcome(Outcome.WIN);
                return 1000 + (maxTurns - turn) * 5;
            } else {
                recordOutcome(Outcome.LOSS);
                return -1000 + turn * 5;
            }
        }

        if (verbose) {
            System.out.println("Kein Gewinner nach " + maxTurns + " Zügen");
        }
        recordOutcome(Outcome.DRAW);
        return evaluateDrawishPosition(state, candidate, candidateColor);
    }

    private static double evaluateDrawishPosition(GameState state,
                                                  EvaluationWeights candidate,
                                                  int candidateColor) {
        int score = Bewertungsfunktion.evaluateWeighted(state, candidate);

        if (candidateColor == Piece.WHITE) {
            return score / 100.0;
        } else {
            return -score / 100.0;
        }
    }
}