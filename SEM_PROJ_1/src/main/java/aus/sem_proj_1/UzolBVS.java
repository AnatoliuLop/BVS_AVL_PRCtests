package aus.sem_proj_1;

public class UzolBVS<K extends Comparable<K>, V> extends UzolStromu<K, V> {
    public UzolBVS(K kluc, V hodnota) {
        super(kluc, hodnota);
    }
    @Override public int getVyska() { return 0; }
    @Override public void setVyska(int vyska) { /* no-op for BVS */ }
}
