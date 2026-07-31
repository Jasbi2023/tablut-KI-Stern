package KI.TT;

public enum BoundType { //Alpha-Beta kennt oft den exakten Wert gar nicht, deshalb diese werte
    EXACT,
    LOWER_BOUND,
    UPPER_BOUND
}

/**
 * Die Transposition Table speichert bereits untersuchte Spielstellungen anhand eines Zobrist-Hashes.
 * Vor der Expansion eines Knotens wird geprüft, ob die Stellung bereits mit ausreichender Suchtiefe untersucht wurde.
 * Falls ein passender Eintrag existiert, kann das Ergebnis direkt verwendet oder zur Anpassung der Alpha-Beta-Grenzen
 * genutzt werden. Dadurch werden doppelte Berechnungen vermieden, die Anzahl untersuchter Stellungen reduziert und
 * höhere Suchtiefen innerhalb desselben Zeitlimits erreicht. Die Tabelle speichert neben dem Bewertungswert auch die
 * erreichte Suchtiefe und die Art des gespeicherten Wertes (EXACT, LOWER_BOUND, UPPER_BOUND), um die Korrektheit der
 * Alpha-Beta-Suche sicherzustellen.
 */
