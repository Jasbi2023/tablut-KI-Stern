package KI;

import spielregeln.Zuggenerator;
import tablut.Board;
import tablut.Zug;

import java.util.List;
import java.util.Random;

public class DummyKI {

    private Random rng = new Random();
    private Zuggenerator generator = new Zuggenerator();

    public Zug chooseMove(Board b, int player) {
        List<Zug> moves = generator.generateMoves(b, player);
        if (moves.isEmpty()) return null;
        return moves.get(rng.nextInt(moves.size()));
    }
}

