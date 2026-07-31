package main;

import KI.AlphaBeta;
import KI.IterativeDeepening;
import fen.TablutFEN;
import tablut.*;

public class Main {

    private static final long ONE_SECOND = 1000;
    private static final long TWO_MINUTES = 120000;

    public static void main(String[] args) {
/*
         runAllTests(
                    TablutFEN.fromFEN("x2sss2x/4s4/4w4/s3w3s/sswwkwwss/s3w3s/4w4/4s4/x2sss2x"),
                    Piece.WHITE,
                    "Startstellung"
            );

 */



        runAllTests(
                TablutFEN.fromFEN("x2sss2x/9/4w4/s3w3s/sss1kww1s/s3w3s/3w5/4s4/x2sss2x"),
                Piece.BLACK,
                "Mittelspiel"
        );


/*
        runAllTests(
                TablutFEN.fromFEN("x3s3x/9/4w4/8s/s1sk1w1ss/s1wsw4/9/9/x7x"),
                Piece.BLACK,
                "Endspiel"
        );

 */
    }

    private static void runAllTests(Board board, int player, String name) {

        System.out.println("\n==================================================");
        System.out.println("Stellung: " + name);
        System.out.println("Spieler am Zug: " + playerName(player));
        System.out.println("==================================================");

        board.printBoard();

        System.out.println("\n--- Spalte M: Bewertungsfunktion 10.000-mal ---");
        benchmarkEvaluation(new GameState(board.clone(), player));

        System.out.println("\n--- Experiment 1: Zeitlimit 1 Sekunde ---");
        runIterativeDeepeningTest(new GameState(board.clone(), player), 1000);

        System.out.println("\n--- Experiment 2: Tiefenlimit 4, max. 2 Minuten ---");
        runDepthFourTest(new GameState(board.clone(), player));

        System.out.println("\n--- Experiment 3: Rechner ausreizen, max. 2 Minuten ---");
        runMaxSearchTest(new GameState(board.clone(), player));
    }

    private static void benchmarkEvaluation(GameState state) {

        long start = System.nanoTime();

        for (int i = 0; i < 10000; i++) {
            Bewertungsfunktion.evaluate(state);
        }

        long end = System.nanoTime();

        double seconds = (end - start) / 1_000_000_000.0;

        System.out.printf("Bewertungsfunktion: %.6f s / 10.000 Ausführungen%n", seconds);
    }

    private static void runIterativeDeepeningTest(GameState state, long timeMs) {
/*
        System.out.println("\nMinimax ohne Cutoffs:");

        long startMM = System.currentTimeMillis();
        Zug bestMM = IterativeDeepening.searchMinimax(state, timeMs);
        long endMM = System.currentTimeMillis();

        printIterativeResult(bestMM, endMM - startMM, false);
 */

        System.out.println("\nAlpha-Beta mit Cutoffs, Tiefe 4:");

        AlphaBeta.clearTT();

        long startAB = System.currentTimeMillis();
        Zug bestAB = AlphaBeta.search(state.clone(), 4, timeMs);
        long endAB = System.currentTimeMillis();

        printFixedDepthResult(bestAB, AlphaBeta.completed, AlphaBeta.bestValue, AlphaBeta.nodes, endAB - startAB);
    }

    private static void runDepthFourTest(GameState state) {
/*
        System.out.println("\nMinimax ohne Cutoffs, Tiefe 4:");

        GameState stateMM = state.clone();

        long startMM = System.currentTimeMillis();
        Zug bestMM = Minimax.search(stateMM, 4, TWO_MINUTES);
        long endMM = System.currentTimeMillis();

        printFixedDepthResult(bestMM, Minimax.completed, Minimax.bestValue, Minimax.nodes, endMM - startMM);

 */

        System.out.println("\nAlpha-Beta mit Cutoffs, Tiefe 4:");

        AlphaBeta.clearTT(); // WICHTIG: vor festem AlphaBeta-Test leeren

        GameState stateAB = state.clone();

        long startAB = System.currentTimeMillis();
        Zug bestAB = AlphaBeta.search(stateAB, 4, TWO_MINUTES);
        long endAB = System.currentTimeMillis();

        printFixedDepthResult(bestAB, AlphaBeta.completed, AlphaBeta.bestValue, AlphaBeta.nodes, endAB - startAB);
    }

    private static void runMaxSearchTest(GameState state) {
/*
            System.out.println("\nMinimax ohne Cutoffs, max. 2 Minuten:");

            long startMM = System.currentTimeMillis();
            Zug bestMM = IterativeDeepening.searchMinimax(state, TWO_MINUTES);
            long endMM = System.currentTimeMillis();

            printIterativeResult(bestMM, endMM - startMM, false);

 */

        System.out.println("\nAlpha-Beta mit Cutoffs, max. 2 Minuten:");

        long startAB = System.currentTimeMillis();
        Zug bestAB = IterativeDeepening.searchAlphaBeta(state, TWO_MINUTES);
        long endAB = System.currentTimeMillis();

        printIterativeResult(bestAB, endAB - startAB, true);
    }


    private static void printIterativeResult(Zug best, long timeUsedMs, boolean showTT) {
        System.out.println("Bester Zug: " + zugToString(best));
        System.out.println("Erreichte vollständige Tiefe: " + IterativeDeepening.lastCompletedDepth);
        System.out.println("Bewertung: " + IterativeDeepening.lastBestValue);
        System.out.println("Untersuchte Stellungen: " + IterativeDeepening.lastNodes);
        System.out.println("Zeit: " + timeUsedMs + " ms");

        if (showTT) {
            System.out.println("TT Hits: " + AlphaBeta.getTTHits());
            System.out.println("TT Misses: " + AlphaBeta.getTTMisses());
            System.out.println("TT Stores: " + AlphaBeta.getTTStores());
            System.out.println("TT Size: " + AlphaBeta.getTTSize());
        }
    }

    private static void printFixedDepthResult(Zug best, boolean completed, int value, int nodes, long timeUsedMs) {

        if (!completed) {
            System.out.println("Nicht vollständig berechnet.");
            System.out.println("Eintrag in Tabelle: -");
            return;
        }

        System.out.println("Bester Zug: " + zugToString(best));
        System.out.println("Tiefe: 4");
        System.out.println("Bewertung: " + value);
        System.out.println("Untersuchte Stellungen: " + nodes);
        System.out.println("Zeit: " + timeUsedMs + " ms");
        System.out.println("(+QS: calls=" + AlphaBeta.quiescenceCalls +
                " maxDepth=" + AlphaBeta.getMaxQuiescenceDepth +
                " deltaPrunes=" + AlphaBeta.deltaPruneCount + ")");
    }

    private static String zugToString(Zug z) {
        if (z == null) {
            return "null";
        }

        return "(" + z.fromRow + "," + z.fromCol + ") -> (" + z.toRow + "," + z.toCol + ")";
    }

    private static String playerName(int player) {
        if (player == Piece.WHITE) {
            return "Weiß";
        } else if (player == Piece.BLACK) {
            return "Schwarz";
        } else {
            return "Unbekannt";
        }
    }
}