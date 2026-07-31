package KI.evoLernen;

import java.util.Random;

public class EvaluationWeights {

    public int whiteMaterial = 5;
    public int blackMaterial = 5;
    public int kingDistance = 40;
    public int kingLeaveThrone = 250;
    public int blackNeighbor = 10;
    public int whiteMobility = 2;
    public int blackMobility = 2;
    public int kingMobility = 10;
    public int kingSafety = 120;
    public int kingThroneDanger = 80;
    public int escapeBonus = 3000;
    public int whiteDangerPenalty = 250;
    public int blackWallWeight = 2;
    public int openLineBonus = 500;
    public int sandwichDanger = 1000;

    //stärkt unsere KI
    // -->  gibt dem Genetic Algorithm aber deutlich mehr Möglichkeiten, die BF zu optimieren
    public int whitePST = 1;
    public int blackPST = 1;
    public int kingPST = 1;
    public static EvaluationWeights DEFAULT = new EvaluationWeights();

    //NEW: Teamplay Weiß
    public int whiteKingSupport = 90;
    public int whiteEscort = 25;
    public int whiteConnection = 15;
    public int whiteIsolationPenalty = 35;
    public int whiteBlocksKingPenalty = 80;


    //NEW: Teamplay Schwarz
    public int blackKingPressure = 35;
    public int blackEncirclement = 180;
    public int blackConnection = 12;
    public int blackIsolationPenalty = 25;
    public int blackEscapeBlock = 140;

    // NEW: Gene-Vektor-Darstellung für den Genetic Algorithm
    private static final class GeneSpec {
        final String name;
        final int defaultValue;
        final int min;
        final int max;

        GeneSpec(String name, int defaultValue, int min, int max) {
            this.name = name;
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
        }
    }

    // Reihenfolge MUSS exakt der Reihenfolge in toArray()/fromArray() entsprechen
    private static final GeneSpec[] GENES = {
            new GeneSpec("whiteMaterial", 5, 1, 30),
            new GeneSpec("blackMaterial", 5, 1, 30),
            new GeneSpec("kingDistance", 40, 5, 120),
            new GeneSpec("kingLeaveThrone", 250, 0, 800),
            new GeneSpec("blackNeighbor", 10, 0, 100),
            new GeneSpec("whiteMobility", 2, 1, 20),
            new GeneSpec("blackMobility", 2, 1, 20),
            new GeneSpec("kingMobility", 10, 0, 60),
            new GeneSpec("kingSafety", 120, 20, 400),
            new GeneSpec("kingThroneDanger", 80, 20, 300),
            new GeneSpec("escapeBonus", 3000, 500, 8000),
            new GeneSpec("whiteDangerPenalty", 250, 0, 1000),
            new GeneSpec("blackWallWeight", 2, 0, 20),
            new GeneSpec("openLineBonus", 500, 100, 2000),
            new GeneSpec("sandwichDanger", 1000, 100, 4000),
            new GeneSpec("whitePST", 1, 0, 5),
            new GeneSpec("blackPST", 1, 0, 5),
            new GeneSpec("kingPST", 1, 0, 5),
            new GeneSpec("whiteKingSupport", 90, 0, 300),
            new GeneSpec("whiteEscort", 25, 0, 120),
            new GeneSpec("whiteConnection", 15, 0, 80),
            new GeneSpec("whiteIsolationPenalty", 35, 0, 200),
            new GeneSpec("whiteBlocksKingPenalty", 80, 0, 300),
            new GeneSpec("blackKingPressure", 35, 0, 150),
            new GeneSpec("blackEncirclement", 180, 0, 600),
            new GeneSpec("blackConnection", 12, 0, 80),
            new GeneSpec("blackIsolationPenalty", 25, 0, 200),
            new GeneSpec("blackEscapeBlock", 140, 0, 500)
    };

    public static final int GENE_COUNT = GENES.length;
    public int[] toArray() {
        return new int[]{
                whiteMaterial, blackMaterial,
                kingDistance, kingLeaveThrone,
                blackNeighbor,
                whiteMobility, blackMobility, kingMobility,
                kingSafety, kingThroneDanger,
                escapeBonus,
                whiteDangerPenalty,
                blackWallWeight,
                openLineBonus,
                sandwichDanger,
                whitePST, blackPST, kingPST,
                whiteKingSupport, whiteEscort, whiteConnection, whiteIsolationPenalty, whiteBlocksKingPenalty,
                blackKingPressure, blackEncirclement, blackConnection, blackIsolationPenalty, blackEscapeBlock
        };
    }

    public static EvaluationWeights fromArray(int[] g) {
        if (g.length != GENE_COUNT) {
            throw new IllegalArgumentException("Expected " + GENE_COUNT + " genes, got " + g.length);
        }

        int[] x = new int[GENE_COUNT];
        for (int i = 0; i < GENE_COUNT; i++) {
            x[i] = clampGene(i, g[i]);
        }

        EvaluationWeights w = new EvaluationWeights();

        w.whiteMaterial = x[0];
        w.blackMaterial = x[1];
        w.kingDistance = x[2];
        w.kingLeaveThrone = x[3];
        w.blackNeighbor = x[4];
        w.whiteMobility = x[5];
        w.blackMobility = x[6];
        w.kingMobility = x[7];
        w.kingSafety = x[8];
        w.kingThroneDanger = x[9];
        w.escapeBonus = x[10];
        w.whiteDangerPenalty = x[11];
        w.blackWallWeight = x[12];
        w.openLineBonus = x[13];
        w.sandwichDanger = x[14];
        w.whitePST = x[15];
        w.blackPST = x[16];
        w.kingPST = x[17];

        w.whiteKingSupport = x[18];
        w.whiteEscort = x[19];
        w.whiteConnection = x[20];
        w.whiteIsolationPenalty = x[21];
        w.whiteBlocksKingPenalty = x[22];

        w.blackKingPressure = x[23];
        w.blackEncirclement = x[24];
        w.blackConnection = x[25];
        w.blackIsolationPenalty = x[26];
        w.blackEscapeBlock = x[27];

        return w;
    }

    //benötigt für Elitismus
    public EvaluationWeights copy() {
        return fromArray(this.toArray());
    }
    public static int clampGene(int index, int value) {
        return Math.max(GENES[index].min, Math.min(GENES[index].max, value));
    }

    public static int minGene(int index) {
        return GENES[index].min;
    }

    public static int maxGene(int index) {
        return GENES[index].max;
    }

    public static String geneName(int index) {
        return GENES[index].name;
    }


    public static EvaluationWeights randomUniform(Random rng) {
        int[] genes = new int[GENE_COUNT];
        for (int i = 0; i < GENE_COUNT; i++) {
            int min = minGene(i);
            int max = maxGene(i);
            genes[i] = min + rng.nextInt(max - min + 1);
        }
        return fromArray(genes);
    }

    public EvaluationWeights mutate(Random rng, double perGeneRate, double sigmaFraction) {
        int[] genes = this.toArray();

        for (int i = 0; i < genes.length; i++) {
            if (rng.nextDouble() < perGeneRate) {
                int min = minGene(i);
                int max = maxGene(i);
                int range = max - min;

                int change = (int) Math.round(rng.nextGaussian() * range * sigmaFraction);
                genes[i] = clampGene(i, genes[i] + change);
            }
        }

        return fromArray(genes);
    }
}