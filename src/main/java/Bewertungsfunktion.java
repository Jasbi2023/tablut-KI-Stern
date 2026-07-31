public class Bewertungsfunktion {

    private static final int[][] DIRS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };

    public static int evaluate(GameState state) {
        Board b = state.getBoard();

        if (state.whiteWins()) return 10000;
        if (state.blackWins()) return -10000;

        int white = 0;
        int black = 0;
        int kingR = -1;
        int kingC = -1;

        int score = 0;
        //int whiteMobility = 0;
        //int blackMobility = 0;

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                int p = b.get(r, c);

                if (p == Piece.WHITE) {
                    white++;
                    score += PST.pst_white[r][c];
                    //whiteMobility += Zuggenerator.countMovesForPiece(b, r, c);

                } else if (p == Piece.BLACK) {
                    black++;
                    score -= PST.pst_black[r][c];
                    //blackMobility += Zuggenerator.countMovesForPiece(b, r, c);

                } else if (p == Piece.KING) {
                    kingR = r;
                    kingC = c;
                    score += PST.pst_king[r][c];
                }
            }
        }

        if (kingR == -1) return -10000;

        score += white * 5;
        score -= black * 5;

        int dist = distanceToClosestCorner(kingR, kingC);
        score -= dist * 3;

        int blackNeighbors = countAdjBlack(b, kingR, kingC);
        score -= blackNeighbors * 10;

        //score += whiteMobility / 2;
        //score -= blackMobility / 2;

        if (kingCanReachCorner(b, kingR, kingC)) {
            score += 50;
        }

        score += evaluateKingSafety(kingR, kingC, blackNeighbors);
        score += evaluateBlackWalls(b) / 2;
        score += evaluateSandwichDanger(b, kingR, kingC);
        score += evaluateOpenLines(b, kingR, kingC);

        return score;
    }

    private static int distanceToClosestCorner(int r, int c) {
        int d1 = r + c;
        int d2 = r + (8 - c);
        int d3 = (8 - r) + c;
        int d4 = (8 - r) + (8 - c);

        int min1 = Math.min(d1, d2);
        int min2 = Math.min(d3, d4);

        return Math.min(min1, min2);
    }

    private static int countAdjBlack(Board b, int r, int c) {
        int count = 0;

        if (r > 0 && b.get(r - 1, c) == Piece.BLACK) count++;
        if (r < 8 && b.get(r + 1, c) == Piece.BLACK) count++;
        if (c > 0 && b.get(r, c - 1) == Piece.BLACK) count++;
        if (c < 8 && b.get(r, c + 1) == Piece.BLACK) count++;

        return count;
    }

    private static int evaluateKingSafety(int kingR, int kingC, int blackNeighbors) {
        if (Board.tronNichtVerlassen) {
            if (blackNeighbors >= 1) {
                return -blackNeighbors * blackNeighbors * 10;
            } else {
                return 10;
            }
        }

        if (isKingNextToThrone(kingR, kingC)) {
            int value = blackNeighbors + 10;
            return -value * value * 10;
        }

        return -blackNeighbors * blackNeighbors * 30;
    }

    private static boolean isKingNextToThrone(int kingR, int kingC) {
        return (kingR == 3 && kingC == 4) ||
                (kingR == 5 && kingC == 4) ||
                (kingR == 4 && kingC == 3) ||
                (kingR == 4 && kingC == 5);
    }

    private static boolean kingCanReachCorner(Board b, int kingR, int kingC) {
        return canReachCornerInDirection(b, kingR, kingC, -1, 0) ||
                canReachCornerInDirection(b, kingR, kingC, 1, 0) ||
                canReachCornerInDirection(b, kingR, kingC, 0, -1) ||
                canReachCornerInDirection(b, kingR, kingC, 0, 1);
    }

    private static boolean canReachCornerInDirection(Board b, int r, int c, int dr, int dc) {
        int nr = r + dr;
        int nc = c + dc;

        while (b.isInside(nr, nc)) {
            if (!b.isEmpty(nr, nc)) return false;

            if (b.isCorner(nr, nc)) return true;

            nr += dr;
            nc += dc;
        }

        return false;
    }

    public static int evaluateBlackWalls(Board b) {
        int wallScore = 0;

        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 8; j++) {
                if (b.get(i, j) == Piece.BLACK && b.get(i, j + 1) == Piece.BLACK) {
                    wallScore += 20;
                } else if (j < 7 &&
                        b.get(i, j) == Piece.BLACK &&
                        b.get(i, j + 1) == Piece.EMPTY &&
                        b.get(i, j + 2) == Piece.BLACK) {
                    wallScore += 10;
                }

                if (b.get(j, i) == Piece.BLACK && b.get(j + 1, i) == Piece.BLACK) {
                    wallScore += 20;
                } else if (j < 7 &&
                        b.get(j, i) == Piece.BLACK &&
                        b.get(j + 1, i) == Piece.EMPTY &&
                        b.get(j + 2, i) == Piece.BLACK) {
                    wallScore += 10;
                }
            }
        }

        return -wallScore;
    }

    private static int evaluateSandwichDanger(Board b, int kingR, int kingC) {
        if (Board.tronNichtVerlassen) return 0;

        int dangerScore = 0;

        for (int[] d : DIRS) {
            int pr = kingR + d[0];
            int pc = kingC + d[1];

            int ar = kingR - d[0];
            int ac = kingC - d[1];

            if (b.isInside(pr, pc) && b.isInside(ar, ac)) {
                if (b.get(pr, pc) == Piece.BLACK && b.get(ar, ac) == Piece.EMPTY) {
                    if (canBlackReach(b, ar, ac)) {
                        dangerScore -= 400;
                    }
                }
            }
        }

        return dangerScore;
    }

    private static boolean canBlackReach(Board b, int targetR, int targetC) {
        for (int[] d : DIRS) {
            int nr = targetR + d[0];
            int nc = targetC + d[1];

            while (b.isInside(nr, nc)) {
                int piece = b.get(nr, nc);

                if (piece == Piece.BLACK) return true;
                if (piece != Piece.EMPTY) break;

                nr += d[0];
                nc += d[1];
            }
        }

        return false;
    }

    private static int evaluateOpenLines(Board b, int kingR, int kingC) {
        int lineScore = 0;

        for (int[] d : DIRS) {
            int nr = kingR + d[0];
            int nc = kingC + d[1];

            boolean lineClear = true;

            while (b.isInside(nr, nc)) {
                if (b.get(nr, nc) == Piece.BLACK) {
                    lineClear = false;
                    break;
                }

                nr += d[0];
                nc += d[1];
            }

            if (lineClear) {
                lineScore += 150;
            }
        }

        return lineScore;
    }
}