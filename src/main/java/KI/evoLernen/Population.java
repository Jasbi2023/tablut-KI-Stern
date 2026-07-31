package KI.evoLernen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Population {

    private final List<Individual> individuals;

    public Population(int size, Random rng) {
        this.individuals = new ArrayList<>(size);
        for (int i = 0; i < size; i++) individuals.add(new Individual(EvaluationWeights.randomUniform(rng)));
    }

    private Population(List<Individual> individuals) {
        this.individuals = individuals;
    }

    public static Population fromIndividuals(List<Individual> individuals) {
        return new Population(individuals);
    }

    public List<Individual> getIndividuals() {
        return individuals;
    }

    public int size() {
        return individuals.size();
    }

    // Population absteigend nach Fitness sortiert, Original bleibt unverändert
    public List<Individual> sortedByFitnessDescending() {
        List<Individual> sorted = new ArrayList<>(individuals);
        sorted.sort(Comparator.comparingDouble((Individual ind) -> ind.fitness).reversed());
        return sorted;
    }

    public double averageFitness() {
        return individuals.stream().mapToDouble(ind -> ind.fitness).average().orElse(0.0);
    }

    public Individual best() {
        return individuals.stream().max(Comparator.comparingDouble(ind -> ind.fitness)).orElse(null);
    }

    public Individual worst() {
        return individuals.stream().min(Comparator.comparingDouble(ind -> ind.fitness)).orElse(null);
    }

    //Konvergenz-Check nach Beasley Kap. 2.4 -> Bericht nicht vergessen
    public boolean isConverged(double geneConvergenceThreshold) {
        int n = individuals.size();
        if (n == 0) return false;


        int[][] allGenes = new int[n][];
        for (int i = 0; i < n; i++) allGenes[i] = individuals.get(i).weights.toArray();


        for (int geneIndex = 0; geneIndex < EvaluationWeights.GENE_COUNT; geneIndex++) {
            Map<Integer, Integer> valueCounts = new HashMap<>();

            for (int[] genes : allGenes) {
                valueCounts.merge(genes[geneIndex], 1, Integer::sum);
            }
            int maxCount = 0;
            for (int count : valueCounts.values()) {
                if (count > maxCount) maxCount = count;
            }
            double convergedFraction = (double) maxCount / n;
            if (convergedFraction < geneConvergenceThreshold) return false;
        }
        return true;
    }
}