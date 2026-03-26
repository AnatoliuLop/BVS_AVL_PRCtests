package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.PCRTest;
import java.time.LocalDateTime;

public final class PCRTestByDistrictTimePos implements Comparable<PCRTestByDistrictTimePos> {
    private final int okres;
    private final LocalDateTime ts;
    private final int testCode;

    public PCRTestByDistrictTimePos(PCRTest t) {
        if (!t.isVysledok())
            throw new IllegalArgumentException("Key DistrictTimePos requires positive test");
        this.okres = t.getOkresKod();
        this.ts = t.getDatumCasTestu();
        this.testCode = t.getTestCode();
    }

    public PCRTestByDistrictTimePos(int okres, LocalDateTime ts, int testCode) {
        this.okres = okres;
        this.ts = ts;
        this.testCode = testCode;
    }

    public static PCRTestByDistrictTimePos lowerBound(int okres, LocalDateTime ts) {
        return new PCRTestByDistrictTimePos(okres, ts, Integer.MIN_VALUE);
    }

    public static PCRTestByDistrictTimePos upperBound(int okres, LocalDateTime ts) {
        return new PCRTestByDistrictTimePos(okres, ts, Integer.MAX_VALUE);
    }

    @Override
    public int compareTo(PCRTestByDistrictTimePos o) {
        int c = Integer.compare(this.okres, o.okres);
        if (c != 0) return c;
        c = this.ts.compareTo(o.ts);
        if (c != 0) return c;
        return Integer.compare(this.testCode, o.testCode);
    }

    @Override public int hashCode() { return ((okres * 31) + ts.hashCode()) * 31 + testCode; }
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PCRTestByDistrictTimePos o)) return false;
        return this.okres == o.okres && this.testCode == o.testCode && this.ts.equals(o.ts);
    }
}
