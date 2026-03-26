package aus.sem_proj_1.io;

/**
 * Režim importu CSV do stromu.
 */
public enum CsvImportMode {
    /**
     * Rýchly import z usporiadaného CSV (O(n) bez vkladania po jednom).
     * Vyžaduje, aby CSV bolo usporiadané podľa kľúča.
     */
    SORTED,
    
    /**
     * Univerzálny import z neusporiadaného CSV (O(n log n)).
     * Vkladá každý riadok postupne pomocou vloz().
     */
    UNSORTED
}