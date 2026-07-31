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

        assertEquals(a.getZobristHash(), b.getZobristHash());
    }

    @Test
    public void moveChangesHash() {
        GameState state = new GameState(Board.initialBoard(), Piece.WHITE);
        Zug firstMove = state.getPossibleMoves().get(0);

        long before = state.getZobristHash();

        state.makeMove(firstMove);

        assertNotEquals(before, state.getZobristHash());
    }

    @Test
    public void clonedStateHasSameHash() {
        GameState state = new GameState(Board.initialBoard(), Piece.WHITE);

        GameState clone = state.clone();

        assertEquals(state.getZobristHash(), clone.getZobristHash());
    }

    @Test
    public void incrementalHashEqualsFullHashAfterMove() {
        GameState state = new GameState(Board.initialBoard(), Piece.WHITE);
        Zug move = state.getPossibleMoves().get(0);

        state.makeMove(move);

        assertEquals(ZobristHashing.hash(state), state.getZobristHash());
    }

    @Test
    public void undoRestoresHash() {
        GameState state = new GameState(Board.initialBoard(), Piece.WHITE);

        long before = state.getZobristHash();

        Zug move = state.getPossibleMoves().get(0);
        GameState.Undo undo = state.makeMove(move);

        state.undoMove(undo);

        assertEquals(before, state.getZobristHash());
    }

    @Test
    public void applyMoveHashEqualsFullHash() {
        GameState state = new GameState(Board.initialBoard(), Piece.WHITE);
        Zug move = state.getPossibleMoves().get(0);

        GameState next = state.applyMove(move);

        assertEquals(ZobristHashing.hash(next), next.getZobristHash());
    }


}