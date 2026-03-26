package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.PCRTest;
import java.time.LocalDateTime;

public final class PCRTestByWorkplaceTime implements Comparable<PCRTestByWorkplaceTime> {
    private final int workplace;
    private final LocalDateTime ts;
    private final int testCode;

    public PCRTestByWorkplaceTime(PCRTest t) {
        this.workplace = t.getPracoviskoId();
        this.ts = t.getDatumCasTestu();
        this.testCode = t.getTestCode();
    }

    public PCRTestByWorkplaceTime(int workplace, LocalDateTime ts, int testCode) {
        this.workplace = workplace;
        this.ts = ts;
        this.testCode = testCode;
    }

    public static PCRTestByWorkplaceTime lowerBound(int workplace, LocalDateTime ts) {
        return new PCRTestByWorkplaceTime(workplace, ts, Integer.MIN_VALUE);
    }

    public static PCRTestByWorkplaceTime upperBound(int workplace, LocalDateTime ts) {
        return new PCRTestByWorkplaceTime(workplace, ts, Integer.MAX_VALUE);
    }

    @Override
    public int compareTo(PCRTestByWorkplaceTime o) {
        int c = Integer.compare(this.workplace, o.workplace);
        if (c != 0) return c;
        c = this.ts.compareTo(o.ts);
        if (c != 0) return c;
        return Integer.compare(this.testCode, o.testCode);
    }

    @Override public int hashCode() { return ((workplace * 31) + ts.hashCode()) * 31 + testCode; }
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PCRTestByWorkplaceTime o)) return false;
        return this.workplace == o.workplace && this.testCode == o.testCode && this.ts.equals(o.ts);
    }
}
