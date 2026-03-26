package aus.sem_proj_1;

import java.util.List;
import java.util.Map;

public interface RozhranieStrom<K extends Comparable<K>, V> {
    void vloz(K kluc, V hodnota);
    boolean vymaz(K kluc);
    V najdi(K kluc);                     
   List<Map.Entry<K,V>> intervalovyHlad(K od, K do_);
    K najdiMinimum();
    K najdiMaximum();
    int getPocet();
    int getVyska();
    void vycisti();
}
