package KI.evoLernen;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Ablauf pro Generation:
 *  1. Fitness aller Individuen berechnen (fitness.evaluate)
 *  2. Sortieren nach Fitness
 *  3. Beste X% (Elite) unverändert übernehmen
 *  4. Rest durch Turnier-Selektion + Crossover + Mutation neu erzeugen
 *  5. Logging (Konsole + CSV)
 */

public class GeneticAlgorithm {

    // ---- Parameter, bei Bedarf anpassen ----
    private static final int POPULATION_SIZE = 20;
    private static final int GENERATIONS = 20;
    private static final double ELITE_FRACTION = 0.2;      // Top 20% behalten
    private static final double MUTATION_RATE = 0.15;      // Wahrscheinlichkeit pro Gen
    private static final double MUTATION_SIGMA = 0.15;     // Sigma als Anteil der Gen-Range
    private static final int TOURNAMENT_POOL_MIN = 4;

    private static final String LOG_FILE = "evolution_log.csv";
    private static final String BEST_WEIGHTS_FILE = "best_weights.txt";

    private final Random rng = new Random();

    public static void main(String[] args) throws IOException {
        new GeneticAlgorithm().run();
    }

    private static final double CONVERGENCE_THRESHOLD = 0.95; // Beasley Kap. 2.4: 95%

    public void run() throws IOException {
        Population population = new Population(POPULATION_SIZE, rng);
        Individual overallBest = null;

        try (PrintWriter log = new PrintWriter(new FileWriter(LOG_FILE))) {
            log.println("generation,bestFitness,avgFitness,worstFitness,wins,draws,losses,timeouts,bestWeights");

            for (int generation = 1; generation <= GENERATIONS; generation++) {

                evaluatePopulation(population);

                List<Individual> sorted = population.sortedByFitnessDescending();

                Individual genBest = sorted.get(0);
                double avg = population.averageFitness();
                double worst = sorted.get(sorted.size() - 1).fitness;

                int genWins = 0, genDraws = 0, genLosses = 0, genTimeouts = 0;
                for (Individual ind : sorted) {
                    genWins += ind.wins;
                    genDraws += ind.draws;
                    genLosses += ind.losses;
                    genTimeouts += ind.timeouts;
                }

                if (overallBest == null || genBest.fitness > overallBest.fitness) {
                    overallBest = cloneAsBest(genBest);
                }

                System.out.printf(
                        "Generation %d: best=%.2f avg=%.2f worst=%.2f (W=%d D=%d L=%d T=%d)%n",
                        generation, genBest.fitness, avg, worst, genWins, genDraws, genLosses, genTimeouts);

                log.printf(
                        "%d,%.2f,%.2f,%.2f,%d,%d,%d,%d,\"%s\"%n",
                        generation, genBest.fitness, avg, worst,
                        genWins, genDraws, genLosses, genTimeouts,
                        describeWeights(genBest.weights));
                log.flush();

                // Beasley Kap. 2.4 / Figur 1
                if (population.isConverged(CONVERGENCE_THRESHOLD)) {
                    System.out.println("Population konvergiert nach Generation " + generation + " - Abbruch.");
                    break;
                }
                if (generation < GENERATIONS) {
                    population = nextGeneration(sorted);
                }
            }
        }
        saveBestWeights(overallBest);
    }

    private void evaluatePopulation(Population population) {
        for (Individual ind : population.getIndividuals()) {
            if (!ind.evaluated) {
                ind.fitness = Fitness.evaluate(ind.weights);
                ind.wins = Fitness.lastWins;
                ind.draws = Fitness.lastDraws;
                ind.losses = Fitness.lastLosses;
                ind.timeouts = Fitness.lastTimeouts;
                ind.evaluated = true;
            }
        }
    }

    private Population nextGeneration(List<Individual> sortedParents) {
        int eliteCount = Math.max(1, (int) Math.round(POPULATION_SIZE * ELITE_FRACTION));
        List<Individual> nextIndividuals = new ArrayList<>(POPULATION_SIZE);

        for (int i = 0; i < eliteCount && i < sortedParents.size(); i++) {
            Individual parent = sortedParents.get(i);
            Individual eliteCopy = new Individual(parent.weights.copy());
            eliteCopy.fitness = parent.fitness;
            eliteCopy.evaluated = true;
            eliteCopy.wins = parent.wins;
            eliteCopy.draws = parent.draws;
            eliteCopy.losses = parent.losses;
            eliteCopy.timeouts = parent.timeouts;
            nextIndividuals.add(eliteCopy);
        }

        int poolSize = Math.max(TOURNAMENT_POOL_MIN, eliteCount * 2);
        List<Individual> matingPool = sortedParents.subList(0, Math.min(poolSize, sortedParents.size()));

        while (nextIndividuals.size() < POPULATION_SIZE) {
            Individual parentA = tournamentSelect(matingPool);
            Individual parentB = tournamentSelect(matingPool);

            EvaluationWeights[] children = crossover(parentA.weights, parentB.weights);

            EvaluationWeights child1 = children[0].mutate(rng, MUTATION_RATE, MUTATION_SIGMA);
            nextIndividuals.add(new Individual(child1));

            // Zweites, komplementäres Kind nur einfügen, wenn noch Platz ist
            if (nextIndividuals.size() < POPULATION_SIZE) {
                EvaluationWeights child2 = children[1].mutate(rng, MUTATION_RATE, MUTATION_SIGMA);
                nextIndividuals.add(new Individual(child2));
            }
        }

        return Population.fromIndividuals(nextIndividuals);
    }

    // Turnier-Selektion: zwei zufällige Kandidaten, der bessere gewinnt
    private Individual tournamentSelect(List<Individual> pool) {
        Individual a = pool.get(rng.nextInt(pool.size()));
        Individual b = pool.get(rng.nextInt(pool.size()));
        return a.fitness >= b.fitness ? a : b;
    }

    private EvaluationWeights[] crossover(EvaluationWeights parentA, EvaluationWeights parentB) {
        int[] a = parentA.toArray();
        int[] b = parentB.toArray();
        int[] child1 = new int[EvaluationWeights.GENE_COUNT];
        int[] child2 = new int[EvaluationWeights.GENE_COUNT];

        for (int i = 0; i < child1.length; i++) {
            if (rng.nextBoolean()) {
                child1[i] = a[i];
                child2[i] = b[i];
            } else {
                child1[i] = b[i];
                child2[i] = a[i];
            }
        }

        return new EvaluationWeights[] {
                EvaluationWeights.fromArray(child1),
                EvaluationWeights.fromArray(child2)
        };
    }

    private Individual cloneAsBest(Individual source) {
        Individual copy = new Individual(source.weights.copy());
        copy.fitness = source.fitness;
        copy.wins = source.wins;
        copy.draws = source.draws;
        copy.losses = source.losses;
        copy.timeouts = source.timeouts;
        return copy;
    }

    private String describeWeights(EvaluationWeights weights) {
        int[] genes = weights.toArray();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < genes.length; i++) {
            if (i > 0) sb.append(";");
            sb.append(genes[i]);
        }
        return sb.toString();
    }

    /*
     * Schreibt die besten gefundenen Gewichte in eine Textdatei, formatiert für EvaluationWeights.DEFAULT
     * Nutzt EvaluationWeights.geneName(i) statt einer eigenen, separat gepflegten Namensliste
     */
    private void saveBestWeights(Individual best) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(BEST_WEIGHTS_FILE))) {
            out.println("Bestes Individuum, Fitness = " + best.fitness);
            out.println();
            out.println("// Zum Übernehmen, z.B. im Konstruktor von EvaluationWeights:");

            int[] genes = best.weights.toArray();
            for (int i = 0; i < genes.length; i++) {
                out.println(EvaluationWeights.geneName(i) + " = " + genes[i] + ";");
            }
        }
        System.out.println("Beste Gewichte gespeichert in " + BEST_WEIGHTS_FILE);
    }
}