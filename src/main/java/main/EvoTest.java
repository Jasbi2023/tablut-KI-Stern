package main;

import KI.evoLernen.EvaluationWeights;
import KI.evoLernen.Fitness;
import KI.evoLernen.GeneticAlgorithm;
import KI.evoLernen.Individual;

import java.io.IOException;

public class EvoTest {
    public static void main(String[] args) throws IOException {
        EvaluationWeights w = new EvaluationWeights();
        w.escapeBonus = 6000;
        w.kingDistance = 80;
        w.kingMobility = 20;

        System.out.println("Fitness = " + Fitness.evaluate(w));
        long start = System.currentTimeMillis();

        Individual best = new GeneticAlgorithm().run();



        long end = System.currentTimeMillis();

        System.out.println("Bester Fitnesswert: " + best.fitness);
        System.out.println("Laufzeit: " + (end - start) + " ms");
    }

}