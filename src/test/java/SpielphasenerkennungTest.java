import KI.Spielphase;
import KI.evoLernen.EvaluationWeights;
import fen.TablutFEN;
import org.junit.jupiter.api.Test;
import tablut.Bewertungsfunktion;
import tablut.Board;
import tablut.GameState;
import tablut.Piece;

import static org.junit.jupiter.api.Assertions.*;

public class SpielphasenerkennungTest {

    @Test
    public void phaseAwareEvaluationDiffersFromNormalEvaluation() {
        GameState state = new GameState(Board.initialBoard(), Piece.WHITE);

        int normal = Bewertungsfunktion.evaluateWeighted(state, EvaluationWeights.DEFAULT);
        int phaseAware = Bewertungsfunktion.evaluatePhaseAware(state, EvaluationWeights.DEFAULT);

        assertNotEquals(normal, phaseAware);
    }

    @Test
    public void endspielEvaluationWorks() {
        Board board = TablutFEN.fromFEN("x3s3x/9/4w4/8s/s1sk1w1ss/s1wsw4/9/9/x7x");
        GameState state = new GameState(board, Piece.WHITE);

        int value = Bewertungsfunktion.evaluatePhaseAware(state, EvaluationWeights.DEFAULT);

        assertTrue(value != 0);
    }


        @Test
        public void detectsMidgame() {
            Board board = TablutFEN.fromFEN("x2sss2x/9/4w4/s3w3s/ssr1kww1s/s3w3s/3w5/4s4/x2sss2x");

            GameState state = new GameState(board, Piece.BLACK);

            assertEquals( Spielphase.MITTELSPIEL, Bewertungsfunktion.detectPhase(state)
            );
        }



}
