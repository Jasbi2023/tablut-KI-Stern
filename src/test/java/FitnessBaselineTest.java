import KI.evoLernen.EvaluationWeights;
import KI.evoLernen.Fitness;
import fen.TablutFEN;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tablut.Bewertungsfunktion;
import tablut.Board;
import tablut.GameState;
import tablut.Piece;

import static org.junit.jupiter.api.Assertions.*;

public class FitnessBaselineTest {

    @BeforeEach
    void resetBaseline() {
        // Fitness.baseline ist statisch - zwischen Tests immer auf
        // einen bekannten Zustand zurücksetzen, sonst beeinflusst ein
        // Test den nächsten.
        Fitness.setBaseline(new EvaluationWeights());
    }

    @Test
    void starkerKandidatSchlaegtSchwacheBaseline() {
        EvaluationWeights schwacheBaseline = new EvaluationWeights();

        schwacheBaseline.escapeBonus = 0;
        schwacheBaseline.openLineBonus = 0;
        schwacheBaseline.kingDistance = 0;
        schwacheBaseline.kingMobility = 0;
        schwacheBaseline.kingLeaveThrone = 0;
        schwacheBaseline.kingSafety = 0;

        Fitness.setBaseline(schwacheBaseline);

        double fitness = Fitness.evaluate(new EvaluationWeights());

        assertTrue(fitness > 0,
                "Default-Kandidat sollte schwache Baseline schlagen, fitness war " + fitness);
    }

    @Test
    void identischeGewichteGegenSichSelbstSindNeutral() {
        // candidate == baseline (gleiche Werte): keiner hat einen
        // echten Stärkevorteil, das Ergebnis sollte nahe 0 liegen
        // (Unentschieden/Remis in beiden Farben), nicht klar positiv
        // oder negativ.
        EvaluationWeights gleich = new EvaluationWeights();
        Fitness.setBaseline(gleich.copy());

        double fitness = Fitness.evaluate(gleich);

        assertTrue(Math.abs(fitness) < 50,
                "Erwartet nahe 0 bei identischen Gewichten, war " + fitness);
    }

    @Test
    void escapeBonusErhoehtBewertungWennKoenigFreieFluchtlinieHat() {
        Board board = TablutFEN.fromFEN( "x3k3x/" +
                "9/" +
                "9/" +
                "9/" +
                "9/" +
                "9/" +
                "9/" +
                "9/" +
                "x7x");

        GameState state = new GameState(board, Piece.WHITE);

        EvaluationWeights normal = new EvaluationWeights();

        EvaluationWeights ohneEscape = normal.copy();
        ohneEscape.escapeBonus = 0;

        int scoreMit = Bewertungsfunktion.evaluateWeighted(state, normal);
        int scoreOhne = Bewertungsfunktion.evaluateWeighted(state, ohneEscape);

        assertTrue(scoreMit > scoreOhne,
                "Mit escapeBonus sollte die Bewertung höher sein. Mit="
                        + scoreMit + ", Ohne=" + scoreOhne);
    }
}