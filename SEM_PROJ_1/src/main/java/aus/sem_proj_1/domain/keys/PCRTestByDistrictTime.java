package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.PCRTest;
import java.time.LocalDateTime;

public final class PCRTestByDistrictTime implements Comparable<PCRTestByDistrictTime> {
    private final int okres;
    private final LocalDateTime ts;
    private final int testCode;

    public PCRTestByDistrictTime(PCRTest t) {
        this.okres = t.getOkresKod();
        this.ts = t.getDatumCasTestu();
        this.testCode = t.getTestCode();
    }

    public PCRTestByDistrictTime(int okres, LocalDateTime ts, int testCode) {
        this.okres = okres;
        this.ts = ts;
        this.testCode = testCode;
    }

    public static PCRTestByDistrictTime lowerBound(int okres, LocalDateTime ts) {
        return new PCRTestByDistrictTime(okres, ts, Integer.MIN_VALUE);
    }

    public static PCRTestByDistrictTime upperBound(int okres, LocalDateTime ts) {
        return new PCRTestByDistrictTime(okres, ts, Integer.MAX_VALUE);
    }

    @Override
    public int compareTo(PCRTestByDistrictTime o) {
        int c = Integer.compare(this.okres, o.okres);
        if (c != 0) return c;
        c = this.ts.compareTo(o.ts);
        if (c != 0) return c;
        return Integer.compare(this.testCode, o.testCode);
    }

    @Override public int hashCode() { return ((okres * 31) + ts.hashCode()) * 31 + testCode; }
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PCRTestByDistrictTime o)) return false;
        return this.okres == o.okres && this.testCode == o.testCode && this.ts.equals(o.ts);
    }
}
