public class Main {
    public static void main(String[] args) {
        //Board b = Board.initialBoard();
        //  b.printBoard();
/*
        Board board = Board.initialBoard();  // falls static
        Zuggenerator gen = new Zuggenerator();
        // Beispiel: Weiß ist am Zug
        List<Zug> movesWhite = gen.generateMoves(board, Piece.WHITE);
        System.out.println("Weiß hat " + movesWhite.size() + " Züge:");
        for (Zug z : movesWhite) {
            System.out.println("(" + z.fromRow + "," + z.fromCol + ") -> (" + z.toRow + "," + z.toCol + ")");
        }
        System.out.println();
        // Beispiel: Schwarz ist am Zug
        List<Zug> movesBlack = gen.generateMoves(board, Piece.BLACK);
        System.out.println("Schwarz hat " + movesBlack.size() + " Züge:");
        for (Zug z : movesBlack) {
            System.out.println("(" + z.fromRow + "," + z.fromCol + ") -> (" + z.toRow + "," + z.toCol + ")");
        }


    }


        System.out.println("=== Test: Normaler Capture ===");
        Board b = TablutFEN.fromFEN("3s1ws2/9/9/9/9/9/9/9/9");
        schlagRegeln cap = new schlagRegeln();
        // Zug: Schwarz zieht von (0,0) nach (0,1)
        Zug m = new Zug(0, 3, 0, 4); //Figur steht auf (0,3) --> bewegt sich 1 Feld nach rechts --> landet auf (0,4)
        cap.applyMove(b, m, Piece.BLACK);
        b.printBoard();
        if (b.get(0,5) == Piece.EMPTY) {
            System.out.println("OK → weißer Stein wurde geschlagen");
        } else {
            System.out.println("FEHLER → weißer Stein steht noch!");
        }

 */


        Board board = Board.initialBoard();
        GameState state = new GameState(board, Piece.WHITE); // Schwarz beginnt
        DummyKI ai = new DummyKI();
        SchlagRegeln cap = new SchlagRegeln();

        System.out.println("=== Startstellung ===");
        board.printBoard();
        System.out.println();


        for (int i = 0; i < 50; i++) {
            Zug m = ai.chooseMove(board, state.getCurrentPlayer());
            if (m == null) {
                System.out.println("Keine Züge mehr möglich.");
                break;
            }
            String player = (state.getCurrentPlayer() == Piece.BLACK) ? "Schwarz" : "Weiß";
            System.out.printf("%3d. %s zieht: (%d,%d) -> (%d,%d)%n",
                    i + 1, player, m.fromRow, m.fromCol, m.toRow, m.toCol);

            // Zug ausführen
            cap.applyMove(board, m, state.getCurrentPlayer());
            
            //Zustand überprüfen

            //König tod? --> Schwarz gewinnt
            if (state.isKingDead(board)) {
                System.out.println("\n >>> König wurde geschlagen, Schwarz gewinnt im Zug " + (i + 1) + "!");
                break;
            }

            //König auf Ecken --> Weiß gewinnt
            if (state.isKingOnCorner(board)) {
                System.out.println("\n >>> Weiß gewinnt im Zug " + (i + 1) + "!");
                break;
            }

            state.switchPlayer();

            board.printBoard();

            if (i == 49) {
                System.out.println("\n Das Spiel wird nach 50 Zügen abgebrochen");
            }


        }

            System.out.println("\n=== Endzustand ===");
            board.printBoard();


        benchmark(TablutFEN.fromFEN("x2sss2x/4s4/4w4/s3w3s/sswwkwwss/s3w3s/4w4/4s4/x2sss2x"), Piece.WHITE, "Startstellung");
        benchmark(TablutFEN.fromFEN("x2sss2x/9/4w4/s3w3s/ssr1kww1s/s3w3s/3w5/4s4/x2sss2x"), Piece.BLACK, "Mittelspiel");
        benchmark(TablutFEN.fromFEN("xs6x/9/5s3/9/9/9/3w5/2k5s/xs2s3x"), Piece.WHITE, "Endspiel");


    }
    private static void benchmark(Board b, int player, String name) {
        Zuggenerator gen = new Zuggenerator();
        long start = System.nanoTime();

        for (int i = 0; i < 10_000; i++) {
            gen.generateMoves(b, player);
        }

        long end = System.nanoTime();
        double seconds = (end - start) / 1_000_000_000.0;
        System.out.printf("%s: %.6f s / 10_000%n", name, seconds);
    }

}
