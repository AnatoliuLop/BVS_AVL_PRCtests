package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.PCRTest;

public final class PCRTestByCode implements Comparable<PCRTestByCode> {
    private final int code;

    public PCRTestByCode(PCRTest t) { this.code = t.getTestCode(); }
    public PCRTestByCode(int code)   { this.code = code; }

    @Override public int compareTo(PCRTestByCode o) { return Integer.compare(this.code, o.code); }
    @Override public int hashCode() { return Integer.hashCode(code); }
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PCRTestByCode o)) return false;
        return this.code == o.code;
    }
}
