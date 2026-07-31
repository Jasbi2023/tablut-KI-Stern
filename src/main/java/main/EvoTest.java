package main;

import KI.evoLernen.EvaluationWeights;
import KI.evoLernen.Fitness;

public class EvoTest {
    public static void main(String[] args) {
        EvaluationWeights w = new EvaluationWeights();
        w.escapeBonus = 6000;
        w.kingDistance = 80;
        w.kingMobility = 20;

        System.out.println("Fitness = " + Fitness.evaluate(w));
    }
}