package aus.sem_proj_1;

// Uzol pre AVL – drží výšku vrcholu
public class UzolAVL<K extends Comparable<K>, V> extends UzolStromu<K, V> {
    private int vyska;

    public UzolAVL(K kluc, V hodnota) {
        super(kluc, hodnota);
        this.vyska = 0; // výška listu = 0 (pri konvencii height(null) = -1)
    }

    @Override public int  getVyska()        { return vyska; }
    @Override public void setVyska(int v)   { this.vyska = v; }
}
