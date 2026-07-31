package fen;

import tablut.Board;
import tablut.Piece;

public class TablutFEN {

    public static Board fromFEN(String fen) {

        Board b = new Board();
        String[] rows = fen.split("/");

        for (int r = 0; r < 9; r++) {
            int col = 0;

            for (char c : rows[r].toCharArray()) {

                if (Character.isDigit(c)) {
                    int emptyCount = c - '0';
                    for (int i = 0; i < emptyCount; i++) {
                        b.set(r, col, Piece.EMPTY);
                        col++;
                    }
                } else {
                    switch (c) {
                        case 'w': b.set(r, col, Piece.WHITE); break;
                        case 's': b.set(r, col, Piece.BLACK); break;
                        case 'k': b.set(r, col, Piece.KING); break;
                        case 't': b.set(r, col, Piece.THRONE); break;
                        case 'x': b.set(r, col, Piece.CORNER); break;
                        case '.': b.set(r, col, Piece.EMPTY); break;
                    }
                    col++;
                }
            }
        }

        return b;
    }
}
