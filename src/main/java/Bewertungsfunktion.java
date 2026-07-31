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
        int whiteMobility = 0;
        int blackMobility = 0;
        int kingMobility = 0;

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                int p = b.get(r, c);

                if (p == Piece.WHITE) {
                    white++;
                    score += PST.pst_white[r][c];
                    whiteMobility += Zuggenerator.countMovesForPiece(b, r, c);

                } else if (p == Piece.BLACK) {
                    black++;
                    score -= PST.pst_black[r][c];
                    blackMobility += Zuggenerator.countMovesForPiece(b, r, c);

                } else if (p == Piece.KING) {
                    kingR = r;
                    kingC = c;
                    score += PST.pst_king[r][c];
                    kingMobility += Zuggenerator.countMovesForPiece(b, r, c);
                }
            }
        }

        if (kingR == -1) return -10000;

        // Material
        score += white * 5;
        score -= black * 5;

        // König soll Richtung Ecke gehen
        int dist = distanceToClosestCorner(kingR, kingC);
        score -= dist * 40;

        // König soll nicht dauerhaft auf dem Thron bleiben
        if (!(kingR == 4 && kingC == 4)) {
            score += 250;
        }

        // Königssicherheit
        int blackNeighbors = countAdjBlack(b, kingR, kingC);
        score -= blackNeighbors * 10;

        // Mobilität
        score += whiteMobility / 2;
        score -= blackMobility / 2;
        score += kingMobility * 10;

        // Direkter Fluchtweg ist fast Gewinn
        if (kingCanReachCorner(b, kingR, kingC)) {
            score += 3000;
        }

        // Normale weiße Figuren sollen nicht freiwillig in Schlaggefahr laufen
        score += evaluateWhiteSoldierDanger(b);

        // Weitere Heuristiken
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

        // König auf dem Thron: nicht positiv belohnen,
        // sonst bleibt die KI mit dem König zu lange stehen.
        if (kingR == 4 && kingC == 4) {
            return -blackNeighbors * 80;
        }

        /*
        // Neben dem Thron ist gefährlich, aber nicht automatisch katastrophal.
        if (isKingNextToThrone(kingR, kingC)) {
            return -blackNeighbors * 120;
        }

         */

        // Normalfall: schwarze Nachbarn sind sehr gefährlich.
        return -blackNeighbors * blackNeighbors * 120;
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
            if (b.isCorner(nr, nc)) {
                return true;
            }

            if (!b.isEmpty(nr, nc)) {
                return false;
            }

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
                    wallScore += 40;
                } else if (j < 7 &&
                        b.get(i, j) == Piece.BLACK &&
                        b.get(i, j + 1) == Piece.EMPTY &&
                        b.get(i, j + 2) == Piece.BLACK) {
                    wallScore += 30;
                }

                if (b.get(j, i) == Piece.BLACK && b.get(j + 1, i) == Piece.BLACK) {
                    wallScore += 40;
                } else if (j < 7 &&
                        b.get(j, i) == Piece.BLACK &&
                        b.get(j + 1, i) == Piece.EMPTY &&
                        b.get(j + 2, i) == Piece.BLACK) {
                    wallScore += 20;
                }
            }
        }

        // Schwarze Mauern sind gut für Schwarz, also negativ für Weiß.
        return -wallScore;
    }

    private static int evaluateSandwichDanger(Board b, int kingR, int kingC) {
        if (kingR == 4 && kingC == 4) return 0;

        int dangerScore = 0;

        for (int[] d : DIRS) {
            int pr = kingR + d[0];
            int pc = kingC + d[1];

            int ar = kingR - d[0];
            int ac = kingC - d[1];

            if (b.isInside(pr, pc) && b.isInside(ar, ac)) {
                if (b.get(pr, pc) == Piece.BLACK && b.isEmpty(ar, ac)) {
                    if (canBlackReach(b, ar, ac)) {
                        dangerScore -= 1000;
                    }
                }
            }
        }

        return dangerScore;
    }

    private static boolean canBlackReach(Board b, int targetR, int targetC) {
        if (!b.isInside(targetR, targetC)) return false;
        if (!b.isEmpty(targetR, targetC)) return false;
        if (b.isForbiddenFor(targetR, targetC, Piece.BLACK)) return false;

        for (int[] d : DIRS) {
            int nr = targetR + d[0];
            int nc = targetC + d[1];

            while (b.isInside(nr, nc)) {

                if (b.get(nr, nc) == Piece.BLACK) {
                    return true;
                }

                if (b.isThrone(nr, nc)) {
                    nr += d[0];
                    nc += d[1];
                    continue;
                }

                if (!b.isEmpty(nr, nc)) {
                    break;
                }

                if (b.isForbiddenFor(nr, nc, Piece.BLACK)) {
                    break;
                }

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

            while (b.isInside(nr, nc)) {
                if (b.isCorner(nr, nc)) {
                    lineScore += 500;
                    break;
                }

                if (!b.isEmpty(nr, nc)) {
                    break;
                }

                nr += d[0];
                nc += d[1];
            }
        }

        return lineScore;
    }

    // ================================================================
    // Gefahr normaler weißer Figuren
    // ================================================================

    private static int evaluateWhiteSoldierDanger(Board b) {
        int penalty = 0;

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (b.get(r, c) == Piece.WHITE) {
                    if (whiteSoldierCanBeCapturedNext(b, r, c)) {
                        penalty -= 250;
                    }
                }
            }
        }

        return penalty;
    }

    private static boolean whiteSoldierCanBeCapturedNext(Board b, int r, int c) {
        for (int[] d : DIRS) {
            int r1 = r + d[0];
            int c1 = c + d[1];

            int r2 = r - d[0];
            int c2 = c - d[1];

            if (isHostileForWhiteSoldier(b, r1, c1) && canBlackMoveTo(b, r2, c2)) {
                return true;
            }

            if (isHostileForWhiteSoldier(b, r2, c2) && canBlackMoveTo(b, r1, c1)) {
                return true;
            }
        }

        return false;
    }

    private static boolean isHostileForWhiteSoldier(Board b, int r, int c) {
        if (!b.isInside(r, c)) {
            return false;
        }

        return b.get(r, c) == Piece.BLACK;
    }

    private static boolean canBlackMoveTo(Board b, int targetR, int targetC) {
        if (!b.isInside(targetR, targetC)) {
            return false;
        }

        if (!b.isEmpty(targetR, targetC)) {
            return false;
        }

        if (b.isForbiddenFor(targetR, targetC, Piece.BLACK)) {
            return false;
        }

        for (int[] d : DIRS) {
            int r = targetR + d[0];
            int c = targetC + d[1];

            while (b.isInside(r, c)) {

                if (b.get(r, c) == Piece.BLACK) {
                    return true;
                }

                if (b.isThrone(r, c)) {
                    r += d[0];
                    c += d[1];
                    continue;
                }

                if (!b.isEmpty(r, c)) {
                    break;
                }

                if (b.isForbiddenFor(r, c, Piece.BLACK)) {
                    break;
                }

                r += d[0];
                c += d[1];
            }
        }

        return false;
    }
}