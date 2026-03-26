package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.PCRTest;
import java.time.LocalDateTime;

/**
 * Wrapper-kľúč pre indexovanie testov v osobnej histórii pacienta.
 * Používa sa v Person.testsByTime pre operáciu 3 (všetky testy pacienta).
 * 
 * Porovnávanie: (cas, testCode) - bez pacientId, lebo už v kontexte osoby.
 */
public class PCRTestByPersonTime implements Comparable<PCRTestByPersonTime> {
    private final PCRTest test;
    private final LocalDateTime cas;
    private final int testCode;
    
    public PCRTestByPersonTime(PCRTest test) {
        this.test = test;
        this.cas = test.getDatumCasTestu();
        this.testCode = test.getTestCode();
    }
    
    public PCRTest getTest() { return test; }
    public LocalDateTime getCas() { return cas; }
    public int getTestCode() { return testCode; }
    
    @Override
    public int compareTo(PCRTestByPersonTime other) {
        int cmp = this.cas.compareTo(other.cas);
        if (cmp != 0) return cmp;
        return Integer.compare(this.testCode, other.testCode);
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PCRTestByPersonTime)) return false;
        PCRTestByPersonTime that = (PCRTestByPersonTime) o;
        return testCode == that.testCode && cas.equals(that.cas);
    }
    
    @Override
    public int hashCode() {
        return cas.hashCode() * 31 + testCode;
    }
}