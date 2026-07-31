import KI.TT.ZobristHashing;
import org.junit.jupiter.api.Test;
import tablut.Board;
import tablut.GameState;
import tablut.Piece;
import tablut.Zug;

import static org.junit.jupiter.api.Assertions.*;

public class ZobristHashingTest {

    @Test
    public void samePositionHasSameHash() {
        GameState a = new GameState(Board.initialBoard(), Piece.WHITE);
        GameState b = new GameState(Board.initialBoard(), Piece.WHITE);

        assertEquals(ZobristHashing.hash(a), ZobristHashing.hash(b));
    }



    @Test
    public void moveChangesHash() {
        GameState state = new GameState(Board.initialBoard(), Piece.WHITE);
        Zug firstMove = state.getPossibleMoves().get(0);
        GameState next = state.applyMove(firstMove);

        assertNotEquals(ZobristHashing.hash(state), ZobristHashing.hash(next));
    }

    @Test
    public void clonedStateHasSameHash() {
        GameState state = new GameState(Board.initialBoard(), Piece.WHITE);

        GameState clone = state.clone();

        assertEquals(ZobristHashing.hash(state), ZobristHashing.hash(clone));
    }

}
