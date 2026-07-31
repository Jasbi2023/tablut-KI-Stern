package tablut;

import KI.Spielphase;
import KI.evoLernen.EvaluationWeights;
import spielregeln.Zuggenerator;

public class Bewertungsfunktion {

    private static final int[][] DIRS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };



    public static int evaluate(GameState state) {
        return evaluateWeighted(state, EvaluationWeights.DEFAULT);
    }
    public static int evaluateWeighted(GameState state, EvaluationWeights w) {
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
                    score += PST.pst_white[r][c] * w.whitePST;
                    whiteMobility += Zuggenerator.countMovesForPiece(b, r, c);

                } else if (p == Piece.BLACK) {
                    black++;
                    score -= PST.pst_black[r][c] * w.blackPST;
                    blackMobility += Zuggenerator.countMovesForPiece(b, r, c);

                } else if (p == Piece.KING) {
                    kingR = r;
                    kingC = c;
                    score += PST.pst_king[r][c] * w.kingPST;
                     kingMobility += Zuggenerator.countMovesForPiece(b, r, c);
                }
            }
        }

        if (kingR == -1) return -10000;

        // Material
        score += white * w.whiteMaterial;
        score -= black * w.blackMaterial;

        // König Richtung Ecke
        int dist = distanceToClosestCorner(kingR, kingC);
        score -= dist * w.kingDistance;

        // König soll den Thron verlassen
        if (!(kingR == 4 && kingC == 4)) {
            score += w.kingLeaveThrone;
        }

        // Schwarze Nachbarn
        int blackNeighbors = countAdjBlack(b, kingR, kingC);
        score -= blackNeighbors * w.blackNeighbor;

        // Mobilität
        score += whiteMobility / w.whiteMobility;
        score -= blackMobility / w.blackMobility;
        score += kingMobility * w.kingMobility;

        // Freier Fluchtweg
        if (kingCanReachCorner(b, kingR, kingC)) {
            score += w.escapeBonus;
        }

        score += evaluateWhiteSoldierDanger(b, w);
        score += evaluateKingSafety(kingR, kingC, blackNeighbors, w);
        score += evaluateBlackWalls(b, w);
        score += evaluateSandwichDanger(b, kingR, kingC, w);
        score += evaluateOpenLines(b, kingR, kingC, w);
        score += evaluateWhiteTeamplay(b, kingR, kingC, w); //NEW
        score += evaluateBlackTeamplay(b, kingR, kingC, w); //NEW

        return score;
    }
    public static int evaluatePhaseAware(GameState state, EvaluationWeights w) {
        Spielphase phase = detectPhase(state);
        Board b = state.getBoard();

        int score = evaluateWeighted(state, w);

        int[] king = Board.findKing(b);
        if (king == null) {
            return -10000;
        }

        int kingDistance = distanceToClosestCorner(king[0], king[1]);

        switch (phase) {
            case STARTSTELLUNG:
                // Früh: König nicht zu lange auf dem Thron lassen,
                // aber Material und Struktur bleiben wichtig.
                if (king[0] == 4 && king[1] == 4) {
                    score -= 300;
                }
                score += evaluateBlackWalls(b, w) / 2;
                break;

            case MITTELSPIEL:
                // Mittelspiel: normale Bewertung reicht meistens.
                score += evaluateOpenLines(b, king[0], king[1], w);
                break;

            case ENDSPIEL:
                // Endspiel: Königsnähe zur Ecke und Fluchtwege stärker gewichten.
                score -= kingDistance * w.kingDistance;
                score += evaluateOpenLines(b, king[0], king[1], w) * 2;

                if (kingCanReachCorner(b, king[0], king[1])) {
                    score += w.escapeBonus * 2;
                }
                break;
        }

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

    private static boolean isKingNextToThrone(int kingR, int kingC) {
        return (kingR == 3 && kingC == 4) ||
                (kingR == 5 && kingC == 4) ||
                (kingR == 4 && kingC == 3) ||
                (kingR == 4 && kingC == 5);
    }

    //NEW
    private static boolean isBlackAt(Board b, int r, int c){
        return b.isInside(r,c) && b.get(r,c) == Piece.BLACK;
    }


    private static int evaluateKingSafety(int kingR, int kingC, int blackNeighbors, EvaluationWeights w){
        // König auf dem Thron: nicht positiv belohnen,
        // sonst bleibt die KI mit dem König zu lange stehen.
        if (kingR == 4 && kingC == 4) {
            return -blackNeighbors * w.kingThroneDanger;
        }

        //NEW: König neben Thron weniger gefährdet
        if(isKingNextToThrone(kingR,kingC)){
            return -blackNeighbors * blackNeighbors * w.kingSafety * 2;
        }

        // Normalfall: schwarze Nachbarn sind sehr gefährlich.
        return -blackNeighbors * blackNeighbors * w.kingSafety;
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

    public static int evaluateBlackWalls(Board b, EvaluationWeights w){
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
        return -(wallScore * w.blackWallWeight);    }

    private static int evaluateSandwichDanger(Board b, int kingR, int kingC,  EvaluationWeights w) {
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
                        dangerScore -= w.sandwichDanger;;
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

    private static int evaluateOpenLines(Board b, int kingR, int kingC, EvaluationWeights w) {
        int lineScore = 0;

        for (int[] d : DIRS) {
            int nr = kingR + d[0];
            int nc = kingC + d[1];

            while (b.isInside(nr, nc)) {
                if (b.isCorner(nr, nc)) {
                    lineScore += w.openLineBonus;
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

    private static int evaluateWhiteSoldierDanger(Board b, EvaluationWeights w) {
        int penalty = 0;

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (b.get(r, c) == Piece.WHITE) {
                    if (whiteSoldierCanBeCapturedNext(b, r, c)) {
                        penalty -= w.whiteDangerPenalty;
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

    //======================================================
    // NEW: TEAM PLAY FOR WHITE
    // - weiße Figur soll den König unterstützen
    // - weiße Figur sollen nicht isoliert rumstehen
    // - weiße Figur sollen den König nicht blockieren
    //======================================================

    private static int evaluateWhiteTeamplay(Board b, int kingR, int kingC, EvaluationWeights w) {
        int score = 0;
        int adjacentWhiteToKing = 0;

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (b.get(r, c) != Piece.WHITE) {
                    continue;
                }
                int distToKing = Math.abs(r - kingR) + Math.abs(c - kingC);

                // Weiße Figuren in Königsnähe sind nützlich als Eskorte.
                // Je näher, desto stärker der Bonus.
                if (distToKing <= 2) {
                    score += (3 - distToKing) * w.whiteEscort;
                }

                // Direkt angrenzende weiße Figuren schützen den König.
                if (distToKing == 1) {
                    adjacentWhiteToKing++;
                    score += w.whiteKingSupport;
                }

                // Verbundene weiße Figuren sind besser als Einzelkämpfer.
                int friendlyNeighbors = countFriendlyNeighbors(b, r, c, Piece.WHITE);

                if (friendlyNeighbors > 0) {
                    score += friendlyNeighbors * w.whiteConnection;
                } else {
                    score -= w.whiteIsolationPenalty;
                }
            }
        }

            /*
             * 1-2 weiße Figuren direkt neben dem König sind gut.
             * 3-4 können aber seine Beweglichkeit blockieren.
             */
            if (adjacentWhiteToKing >= 3) {
                score -= (adjacentWhiteToKing - 2) * w.whiteBlocksKingPenalty;
            }
            return score;
    }

    // ================================================================
    // NEU: Teamplay Schwarz
    // - Schwarze Figuren sollen nicht einzeln jagen.
    // - sollen Druckzonen bilden
    // - sollen Fluchtlinien des Königs blockieren
    // - sollen gegenüberliegende Druckpaare erzeugen
    // ================================================================

    private static int evaluateBlackTeamplay(Board b, int kingR, int kingC, EvaluationWeights w) {
        int score = 0;
        int blackNearKing = 0;

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {

                if (b.get(r, c) != Piece.BLACK) {
                    continue;
                }
                int distToKing = Math.abs(r - kingR) + Math.abs(c - kingC);

                // Schwarze Figuren in Königsnähe erhöhen Druck.
                if (distToKing <= 3) {
                    score -= (4 - distToKing) * w.blackKingPressure;
                    blackNearKing++;
                }

                // Schwarze Figuren sollen ebenfalls verbunden agieren.
                int friendlyNeighbors = countFriendlyNeighbors(b, r, c, Piece.BLACK);

                if (friendlyNeighbors > 0) {
                    score -= friendlyNeighbors * w.blackConnection;
                } else {
                    score += w.blackIsolationPenalty;
                }
            }
        }
        // Je mehr schwarze Figuren nahe am König sind, desto stärker der koordinierte Druck.
        score -= blackNearKing * blackNearKing * w.blackKingPressure;

        // Gegenüberliegende schwarze Figuren um den König sind sehr gefährlich.
        score += evaluateOppositeBlackPressure(b, kingR, kingC, w);

        // Schwarz soll offene Fluchtlinien blockieren können.
        score += evaluateBlackEscapeBlocking(b, kingR, kingC, w);

        return score;
    }

    // ================================================================
    // NEU: Verbundene Figuren zählen
    // ================================================================

    private static int countFriendlyNeighbors(Board b, int r, int c, int color) {
        int count = 0;

        for (int[] d : DIRS) {
            int nr = r + d[0];
            int nc = c + d[1];
            if (!b.isInside(nr, nc)) {
                continue;
            }
            int p = b.get(nr, nc);
            if (p == color) {
                count++;
            }

            // Für Weiß zählt der König als verbundene eigene Figur.
            if (color == Piece.WHITE && p == Piece.KING) {
                count++;
            }
        }
        return count;
    }

    // ================================================================
    // NEU: Schwarze Druckpaare um den König
    // ================================================================

    private static int evaluateOppositeBlackPressure(Board b, int kingR, int kingC, EvaluationWeights w) {
        int score = 0;
        boolean up = isBlackAt(b, kingR - 1, kingC);
        boolean down = isBlackAt(b, kingR + 1, kingC);
        boolean left = isBlackAt(b, kingR, kingC - 1);
        boolean right = isBlackAt(b, kingR, kingC + 1);

        if (up && down) {score -= w.blackEncirclement;}

        if (left && right) {score -= w.blackEncirclement;}

        int blackNeighbors = 0;
        if (up) blackNeighbors++;
        if (down) blackNeighbors++;
        if (left) blackNeighbors++;
        if (right) blackNeighbors++;

        /*
            * Wenn der König neben dem Thron steht, ist hoher Nachbarschaftsdruck
            * besonders gefährlich.
            */
        if (isKingNextToThrone(kingR, kingC) && blackNeighbors >= 2) {
            score -= blackNeighbors * w.blackEncirclement;
        } else if (blackNeighbors >= 2) {
            score -= blackNeighbors * w.blackEncirclement / 2;
        }
        return score;
    }

    // ================================================================
    // NEU: Schwarz blockiert Fluchtlinien
    // ================================================================

    private static int evaluateBlackEscapeBlocking(Board b, int kingR, int kingC, EvaluationWeights w) {
        int score = 0;

        for (int[] d : DIRS) {
            int nr = kingR + d[0];
            int nc = kingC + d[1];

            boolean lineTowardsCorner = false;

            while (b.isInside(nr, nc)) {

                if (b.isCorner(nr, nc)) {
                    lineTowardsCorner = true;
                    break;
                }

                if (!b.isEmpty(nr, nc)) {break;}
                nr += d[0];
                nc += d[1];
            }

            /*
                * Falls eine Richtung zur Ecke offen ist, prüft die Bewertung,
                * ob schwarze Figuren Felder auf dieser Linie erreichen und blockieren könnten.
                */
            if (lineTowardsCorner) {
                int blockableSquares = countBlackReachableSquaresOnLine(b, kingR, kingC, d[0], d[1]);
                score -= blockableSquares * w.blackEscapeBlock;
            }
        }
        return score;
    }

    private static int countBlackReachableSquaresOnLine(Board b, int kingR, int kingC, int dr, int dc) {
        int count = 0;
        int r = kingR + dr;
        int c = kingC + dc;

        while (b.isInside(r, c)) {
            if (b.isCorner(r, c)) break;
            if (!b.isEmpty(r, c)) break;
            if (canBlackReach(b, r, c)) count++;

            r += dr;
            c += dc;
        }
        return count;
    }

    public static Spielphase detectPhase(GameState state) {
        Board b = state.getBoard();

        int whiteCount = 0;
        int blackCount = 0;
        int kingR = -1;
        int kingC = -1;

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                int piece = b.get(r, c);

                if (piece == Piece.WHITE) {
                    whiteCount++;
                } else if (piece == Piece.BLACK) {
                    blackCount++;
                } else if (piece == Piece.KING) {
                    kingR = r;
                    kingC = c;
                }
            }
        }

        if (kingR == -1) {
            return Spielphase.ENDSPIEL;
        }

        int totalPieces = whiteCount + blackCount + 1;
        int capturedPieces = 25 - totalPieces;
        int kingDistance = distanceToClosestCorner(kingR, kingC);

        boolean kingOnOrNearThrone =
                (kingR == 4 && kingC == 4) ||
                        (kingR == 3 && kingC == 4) ||
                        (kingR == 5 && kingC == 4) ||
                        (kingR == 4 && kingC == 3) ||
                        (kingR == 4 && kingC == 5);

        boolean fewPiecesCaptured = capturedPieces <= 3;
        boolean almostAllPiecesPresent = totalPieces >= 22;

        boolean fewPiecesLeft = totalPieces <= 12;
        boolean kingNearCorner = kingDistance <= 2;
        boolean kingStronglySurrounded = countAdjBlack(b, kingR, kingC) >= 3;

        if (fewPiecesLeft || kingNearCorner || kingStronglySurrounded) {
            return Spielphase.ENDSPIEL;
        }

        if (almostAllPiecesPresent && fewPiecesCaptured && kingOnOrNearThrone) {
            return Spielphase.STARTSTELLUNG;
        }

        return Spielphase.MITTELSPIEL;
    }


}