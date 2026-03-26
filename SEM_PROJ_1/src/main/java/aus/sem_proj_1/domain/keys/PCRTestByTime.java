package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.PCRTest;
import java.time.LocalDateTime;

public final class PCRTestByTime implements Comparable<PCRTestByTime> {
    private final LocalDateTime ts;
    private final int testCode;

    public PCRTestByTime(PCRTest t) {
        this.ts = t.getDatumCasTestu();
        this.testCode = t.getTestCode();
    }

    public PCRTestByTime(LocalDateTime ts, int testCode) {
        this.ts = ts;
        this.testCode = testCode;
    }

    public static PCRTestByTime lowerBound(LocalDateTime ts) {
        return new PCRTestByTime(ts, Integer.MIN_VALUE);
    }

    public static PCRTestByTime upperBound(LocalDateTime ts) {
        return new PCRTestByTime(ts, Integer.MAX_VALUE);
    }

    @Override
    public int compareTo(PCRTestByTime o) {
        int c = this.ts.compareTo(o.ts);
        if (c != 0) return c;
        return Integer.compare(this.testCode, o.testCode);
    }

    @Override public int hashCode() { return ts.hashCode() * 31 + testCode; }
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PCRTestByTime o)) return false;
        return this.testCode == o.testCode && this.ts.equals(o.ts);
    }
}
