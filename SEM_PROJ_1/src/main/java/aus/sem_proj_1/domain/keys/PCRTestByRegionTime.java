package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.PCRTest;
import java.time.LocalDateTime;

public final class PCRTestByRegionTime implements Comparable<PCRTestByRegionTime> {
    private final int kraj;
    private final LocalDateTime ts;
    private final int testCode;

    public PCRTestByRegionTime(PCRTest t) {
        this.kraj = t.getKrajKod();
        this.ts = t.getDatumCasTestu();
        this.testCode = t.getTestCode();
    }

    public PCRTestByRegionTime(int kraj, LocalDateTime ts, int testCode) {
        this.kraj = kraj;
        this.ts = ts;
        this.testCode = testCode;
    }

    public static PCRTestByRegionTime lowerBound(int kraj, LocalDateTime ts) {
        return new PCRTestByRegionTime(kraj, ts, Integer.MIN_VALUE);
    }

    public static PCRTestByRegionTime upperBound(int kraj, LocalDateTime ts) {
        return new PCRTestByRegionTime(kraj, ts, Integer.MAX_VALUE);
    }

    @Override
    public int compareTo(PCRTestByRegionTime o) {
        int c = Integer.compare(this.kraj, o.kraj);
        if (c != 0) return c;
        c = this.ts.compareTo(o.ts);
        if (c != 0) return c;
        return Integer.compare(this.testCode, o.testCode);
    }

    @Override public int hashCode() { return ((kraj * 31) + ts.hashCode()) * 31 + testCode; }
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PCRTestByRegionTime o)) return false;
        return this.kraj == o.kraj && this.testCode == o.testCode && this.ts.equals(o.ts);
    }
}
