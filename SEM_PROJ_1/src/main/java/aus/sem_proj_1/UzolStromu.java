package aus.sem_proj_1;

public abstract class UzolStromu<K extends Comparable<K>, V> {
    protected K kluc;
    protected V hodnota;
    protected UzolStromu<K, V> lavy;
    protected UzolStromu<K, V> pravy;
    protected UzolStromu<K, V> rodic;

    public UzolStromu(K kluc, V hodnota) {
        this.kluc = kluc;
        this.hodnota = hodnota;
    }

    public K getKluc() { return kluc; }
    public V getHodnota() { return hodnota; }
    public void setHodnota(V hodnota) { this.hodnota = hodnota; }

    public UzolStromu<K, V> getLavy() { return lavy; }
    public void setLavy(UzolStromu<K, V> lavy) {
        this.lavy = lavy;
        if (lavy != null) lavy.rodic = this;
    }

    public UzolStromu<K, V> getPravy() { return pravy; }
    public void setPravy(UzolStromu<K, V> pravy) {
        this.pravy = pravy;
        if (pravy != null) pravy.rodic = this;
    }

    public UzolStromu<K, V> getRodic() { return rodic; }
    public void setRodic(UzolStromu<K, V> rodic) { this.rodic = rodic; }

   
    public abstract int getVyska();
    public abstract void setVyska(int vyska);
}
