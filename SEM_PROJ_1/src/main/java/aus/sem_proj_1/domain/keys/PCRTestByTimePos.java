package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.PCRTest;
import java.time.LocalDateTime;

public final class PCRTestByTimePos implements Comparable<PCRTestByTimePos> {
    private final LocalDateTime ts;
    private final int testCode; 

    public PCRTestByTimePos(PCRTest t) {
        if (!t.isVysledok())
            throw new IllegalArgumentException("Key TimePos requires positive test");
        this.ts = t.getDatumCasTestu();
        this.testCode = t.getTestCode();
    }

    public PCRTestByTimePos(LocalDateTime ts, int testCode) {
        this.ts = ts;
        this.testCode = testCode;
    }

    public static PCRTestByTimePos lowerBound(LocalDateTime ts) {
        return new PCRTestByTimePos(ts, Integer.MIN_VALUE);
    }

    public static PCRTestByTimePos upperBound(LocalDateTime ts) {
        return new PCRTestByTimePos(ts, Integer.MAX_VALUE);
    }

    @Override
    public int compareTo(PCRTestByTimePos o) {
        int c = this.ts.compareTo(o.ts);
        if (c != 0) return c;
        return Integer.compare(this.testCode, o.testCode);
    }

    @Override public int hashCode() { return ts.hashCode() * 31 + testCode; }
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PCRTestByTimePos o)) return false;
        return this.testCode == o.testCode && this.ts.equals(o.ts);
    }
}
