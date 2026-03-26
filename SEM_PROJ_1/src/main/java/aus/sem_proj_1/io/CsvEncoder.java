package aus.sem_proj_1.io;

/**
 * Rozhranie pre kódovanie objektov do CSV formátu.
 * @param <T> typ objektu na zakódovanie
 */
@FunctionalInterface
public interface CsvEncoder<T> {
    /**
     * Zakóduje objekt do textového reťazca pre CSV.
     * @param value objekt na zakódovanie
     * @return textová reprezentácia
     */
    String encode(T value);
}