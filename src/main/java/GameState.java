public class GameState {

    private Board board;
    private int currentPlayer;

    public GameState(Board b, int currentPlayer) {
        this.board = b;
        this.currentPlayer = currentPlayer;
    }

    public boolean isDraw() {
        // optional für später
        return false;
    }

    public boolean isKingOnCorner(Board b) {

        if (b.get(0, 0) == Piece.KING
            || b.get(0, 8) == Piece.KING
            || b.get(8, 0) == Piece.KING
            || b.get(8, 8) == Piece.KING
            ) {
            return true;
        }
        return false;
    }

    public boolean isKingDead(Board b) {
        int count = 0;
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) { //ganzes Board durchsuchen -> König gefunden -> count + 1
                if (b.get(r, c) == Piece.KING) count++;
            }
        }
        if (count >= 1) {
            return false;
        } else {
            return true;
        }
    }

    public boolean noMovesAvailable(int player) {
        // generiere Züge → wenn leer → Remis
        Zuggenerator gen = new Zuggenerator();
        return gen.generateMoves(board, player).isEmpty();
    }

    public void switchPlayer() {
        currentPlayer = (currentPlayer == Piece.WHITE ? Piece.BLACK : Piece.WHITE);
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public Board getBoard() {
        return board;
    }
}
