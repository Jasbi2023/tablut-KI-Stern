package KI;

import tablut.Bewertungsfunktion;
import tablut.GameState;
import tablut.Zug;

public class IterativeDeepening {

    public static int lastCompletedDepth;
    public static int lastBestValue;
    public static int lastNodes;

    public static Zug searchAlphaBeta(GameState s, long timeMs) {
        AlphaBeta.clearTT(); // TT einmal pro vollständigem Iterative-Deepening-Lauf leeren

        long end = System.currentTimeMillis() + timeMs;
        Zug best = null;

        lastCompletedDepth=0;
        lastBestValue= Bewertungsfunktion.evaluate(s);
        lastNodes=0;

        for (int depth=1; ; depth++) { //keine feste obere Grenze

            long remaining = end - System.currentTimeMillis();
            if (remaining <= 0) break;

            Zug z = AlphaBeta.search(s, depth, remaining);

            if (AlphaBeta.completed && z != null) {
                best = z;
                lastCompletedDepth = depth;
                lastBestValue = AlphaBeta.bestValue;
                lastNodes += AlphaBeta.nodes;
            } else {
                break;
            }
        }
        return best;
    }


    public static Zug searchMinimax(GameState s, long timeMs) {

        long end = System.currentTimeMillis() + timeMs;
        Zug best = null;

        lastCompletedDepth=0;
        lastBestValue=Bewertungsfunktion.evaluate(s);
        lastNodes=0;

        for (int depth=1; ; depth++) {

            long remaining = end - System.currentTimeMillis();
            if (remaining <= 0) break;

            Zug z = Minimax.search(s, depth, remaining);

            if (Minimax.completed && z != null) {
                best = z;
                lastCompletedDepth=depth;
                lastBestValue=Minimax.bestValue;
                lastNodes+=Minimax.nodes;
            } else {
                break;
            }
        }
        return best;
    }
}

