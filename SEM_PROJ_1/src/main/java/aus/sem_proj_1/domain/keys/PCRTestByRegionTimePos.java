package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.PCRTest;
import java.time.LocalDateTime;

public final class PCRTestByRegionTimePos implements Comparable<PCRTestByRegionTimePos> {
    private final int kraj;
    private final LocalDateTime ts;
    private final int testCode;

    public PCRTestByRegionTimePos(PCRTest t) {
        if (!t.isVysledok())
            throw new IllegalArgumentException("Key RegionTimePos requires positive test");
        this.kraj = t.getKrajKod();
        this.ts = t.getDatumCasTestu();
        this.testCode = t.getTestCode();
    }

    public PCRTestByRegionTimePos(int kraj, LocalDateTime ts, int testCode) {
        this.kraj = kraj;
        this.ts = ts;
        this.testCode = testCode;
    }

    public static PCRTestByRegionTimePos lowerBound(int kraj, LocalDateTime ts) {
        return new PCRTestByRegionTimePos(kraj, ts, Integer.MIN_VALUE);
    }

    public static PCRTestByRegionTimePos upperBound(int kraj, LocalDateTime ts) {
        return new PCRTestByRegionTimePos(kraj, ts, Integer.MAX_VALUE);
    }

    @Override
    public int compareTo(PCRTestByRegionTimePos o) {
        int c = Integer.compare(this.kraj, o.kraj);
        if (c != 0) return c;
        c = this.ts.compareTo(o.ts);
        if (c != 0) return c;
        return Integer.compare(this.testCode, o.testCode);
    }

    @Override public int hashCode() { return ((kraj * 31) + ts.hashCode()) * 31 + testCode; }
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PCRTestByRegionTimePos o)) return false;
        return this.kraj == o.kraj && this.testCode == o.testCode && this.ts.equals(o.ts);
    }
}
