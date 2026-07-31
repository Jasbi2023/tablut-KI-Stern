package KI.TT;

import tablut.Zug;

public class TTEntry { //repräsentiert einen Eintrag in der Tabelle
    public final long hash; //Zu welcher Stellung gehört der Eintrag?
    public final int depth;//Wie tief wurde gesucht?
    public final int value; // berechnete Bewertungswert
    public final BoundType boundType;
    public final Zug bestMove;


    public TTEntry(long hash, int depth, int value, BoundType boundType, Zug bestMove) {
        this.hash = hash;
        this.depth = depth;
        this.value = value;
        this.boundType = boundType;
        this.bestMove = bestMove;
    }
}
