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
    public static final EvaluationWeights DEFAULT = new EvaluationWeights();

    //======================================================AB HIER NEW

    // ================================================================
    //NEW: Teamplay Weiß
    // ================================================================
    public int whiteKingSupport = 90;
    public int whiteEscort = 25;
    public int whiteConnection = 15;
    public int whiteIsolationPenalty = 35;
    public int whiteBlocksKingPenalty = 80;

    // ================================================================
    //NEW: Teamplay Schwarz
    // ================================================================
    public int blackKingPressure = 35;
    public int blackEncirclement = 180;
    public int blackConnection = 12;
    public int blackIsolationPenalty = 25;
    public int blackEscapeBlock = 140;

    // ================================================================
    // NEW: Gene-Vektor-Darstellung für den Genetic Algorithm
    // ================================================================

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
        EvaluationWeights copy = new EvaluationWeights();

        copy.whiteMaterial = whiteMaterial;
        copy.blackMaterial = blackMaterial;
        copy.kingDistance = kingDistance;
        copy.kingLeaveThrone = kingLeaveThrone;
        copy.blackNeighbor = blackNeighbor;

        copy.whiteMobility = whiteMobility;
        copy.blackMobility = blackMobility;
        copy.kingMobility = kingMobility;

        copy.kingSafety = kingSafety;
        copy.kingThroneDanger = kingThroneDanger;
        copy.escapeBonus = escapeBonus;
        copy.whiteDangerPenalty = whiteDangerPenalty;
        copy.blackWallWeight = blackWallWeight;
        copy.openLineBonus = openLineBonus;
        copy.sandwichDanger = sandwichDanger;

        copy.whitePST = whitePST;
        copy.blackPST = blackPST;
        copy.kingPST = kingPST;

        copy.whiteKingSupport = whiteKingSupport;
        copy.whiteEscort = whiteEscort;
        copy.whiteConnection = whiteConnection;
        copy.whiteIsolationPenalty = whiteIsolationPenalty;
        copy.whiteBlocksKingPenalty = whiteBlocksKingPenalty;

        copy.blackKingPressure = blackKingPressure;
        copy.blackEncirclement = blackEncirclement;
        copy.blackConnection = blackConnection;
        copy.blackIsolationPenalty = blackIsolationPenalty;
        copy.blackEscapeBlock = blackEscapeBlock;

        return copy;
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

    /*
     * Erzeugt einen Gewichtssatz, bei dem JEDES Gen unabhängig gleichverteilt über seinen gesamten erlaubten Bereich
     * [min, max] gewürfelt wird - für maximale Diversität in der Startpopulation
       (Exploration, siehe Beasley Kap. 4.3 / MathWorks GA-Doku: die Startpopulation soll den Suchraum breit abdecken,
       nicht eng um einen einzelnen Referenzpunkt streuen)
     */
    public static EvaluationWeights randomUniform(Random rng) {
        int[] genes = new int[GENE_COUNT];
        for (int i = 0; i < GENE_COUNT; i++) {
            int min = minGene(i);
            int max = maxGene(i);
            genes[i] = min + rng.nextInt(max - min + 1);
        }
        return fromArray(genes);
    }

    ///ÄNDERUNG FÜR VERBESSERUNG:
    /// VORHER: toArray/fromArray --> massiver Garbage-Collector-Overhead
    /// JETZT: ersetzen + einführung hilsmethoden, get/setGeneValue

    /*
     * Erzeugt eine mutierte Kopie DIESES Gewichtssatzes: jedes Gen wird mit Wahrscheinlichkeit perGeneRate gaußverteilt
       um seinen AKTUELLEN Wert (nicht um DEFAULT!) verändert und an [min, max] geklemmt
     * sigmaFraction skaliert die Standardabweichung relativ zur erlaubten Spannweite des jeweiligen Gens
     * Mutation im Sinne von Beasley 2.3: sie wird NACH dem Crossover auf das fertige Kind angewendet, nicht davor, und wirkt
       lokal um die vom Crossover geerbten Werte, nicht um einen globalen Referenzpunkt.
     */
    public EvaluationWeights mutate(
            Random rng,
            double perGeneRate,
            double sigmaFraction
    ) {
        if (rng == null) {
            throw new IllegalArgumentException("rng darf nicht null sein");
        }
        if (perGeneRate < 0.0 || perGeneRate > 1.0) {
            throw new IllegalArgumentException(
                    "perGeneRate muss zwischen 0 und 1 liegen");
        }
        if (sigmaFraction < 0.0) {
            throw new IllegalArgumentException(
                    "sigmaFraction darf nicht negativ sein"
            );
        }
        EvaluationWeights child = copy();

        for (int i = 0; i < GENE_COUNT; i++) {
            if (rng.nextDouble() >= perGeneRate) {
                continue;
            }
            int min = minGene(i);
            int max = maxGene(i);
            int range = max - min;

            int change = (int) Math.round(
                    rng.nextGaussian() * range * sigmaFraction
            );
            int currentValue = child.getGeneValue(i);
            int newValue = clampGene(i, currentValue + change);
            child.setGeneValue(i, newValue);
        }
        return child;
    }

    // Hilfsmethode, um den Wert eines Gens per Index ohne Array-Erzeugung zu lesen
    int getGeneValue(int index) {
        switch (index) {
            case 0: return whiteMaterial;
            case 1: return blackMaterial;
            case 2: return kingDistance;
            case 3: return kingLeaveThrone;
            case 4: return blackNeighbor;
            case 5: return whiteMobility;
            case 6: return blackMobility;
            case 7: return kingMobility;
            case 8: return kingSafety;
            case 9: return kingThroneDanger;
            case 10: return escapeBonus;
            case 11: return whiteDangerPenalty;
            case 12: return blackWallWeight;
            case 13: return openLineBonus;
            case 14: return sandwichDanger;
            case 15: return whitePST;
            case 16: return blackPST;
            case 17: return kingPST;
            case 18: return whiteKingSupport;
            case 19: return whiteEscort;
            case 20: return whiteConnection;
            case 21: return whiteIsolationPenalty;
            case 22: return whiteBlocksKingPenalty;
            case 23: return blackKingPressure;
            case 24: return blackEncirclement;
            case 25: return blackConnection;
            case 26: return blackIsolationPenalty;
            case 27: return blackEscapeBlock;
            default: throw new IndexOutOfBoundsException();
        }
    }

    void setGeneValue(int index, int value) {
        switch (index) {
            case 0: whiteMaterial = value; break;
            case 1: blackMaterial = value; break;
            case 2: kingDistance = value; break;
            case 3: kingLeaveThrone = value; break;
            case 4: blackNeighbor = value; break;
            case 5: whiteMobility = value; break;
            case 6: blackMobility = value; break;
            case 7: kingMobility = value; break;
            case 8: kingSafety = value; break;
            case 9: kingThroneDanger = value; break;
            case 10: escapeBonus = value; break;
            case 11: whiteDangerPenalty = value; break;
            case 12: blackWallWeight = value; break;
            case 13: openLineBonus = value; break;
            case 14: sandwichDanger = value; break;
            case 15: whitePST = value; break;
            case 16: blackPST = value; break;
            case 17: kingPST = value; break;
            case 18: whiteKingSupport = value; break;
            case 19: whiteEscort = value; break;
            case 20: whiteConnection = value; break;
            case 21: whiteIsolationPenalty = value; break;
            case 22: whiteBlocksKingPenalty = value; break;
            case 23: blackKingPressure = value; break;
            case 24: blackEncirclement = value; break;
            case 25: blackConnection = value; break;
            case 26: blackIsolationPenalty = value; break;
            case 27: blackEscapeBlock = value; break;
            default:
                throw new IndexOutOfBoundsException();
        }
    }
}