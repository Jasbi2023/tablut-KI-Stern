package KI.evoLernen;
public class Individual {

    public EvaluationWeights weights;
    public double fitness;
    public boolean evaluated;
    public int wins;
    public int draws;
    public int losses;
    public int timeouts;

    public Individual(EvaluationWeights weights) {
        this.weights = weights;
        this.fitness = 0.0;
        this.evaluated = false;
    }

    @Override
    public String toString() {
        return "Individual{fitness=" + fitness + ", evaluated=" + evaluated
                + ", W=" + wins + " D=" + draws + " L=" + losses + " T=" + timeouts + "}";
    }
}