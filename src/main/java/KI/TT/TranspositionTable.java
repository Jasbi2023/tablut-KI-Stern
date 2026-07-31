package KI.TT;

import java.util.HashMap;
import java.util.Map;

public class TranspositionTable {

    private final Map<Long, TTEntry> table = new HashMap<>();


    public void clear() {
        table.clear();
    }

    public int size() {
        return table.size();
    }

    public int hits = 0;
    public int misses = 0;
    public int stores = 0;

    public TTEntry get(long hash) {
        TTEntry entry = table.get(hash);

        if (entry == null) {
            misses++;
        } else {
            hits++;
        }

        return entry;
    }

    public void put(TTEntry entry) {
        TTEntry old = table.get(entry.hash);

        if (old == null || entry.depth >= old.depth) {
            table.put(entry.hash, entry);
            stores++;
        }
    }

    public void clearStats() {
        hits = 0;
        misses = 0;
        stores = 0;
    }
}
