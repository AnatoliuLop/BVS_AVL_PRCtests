package aus.sem_proj_1.io;

/**
 * Rozhranie pre dekódovanie objektov z CSV formátu.
 * @param <T> typ objektu na dekódovanie
 */
@FunctionalInterface
public interface CsvDecoder<T> {
    /**
     * Dekóduje textový reťazec z CSV na objekt.
     * @param text textová reprezentácia
     * @return dekódovaný objekt
     * @throws IllegalArgumentException ak text nie je validný
     */
    T decode(String text) throws IllegalArgumentException;
}