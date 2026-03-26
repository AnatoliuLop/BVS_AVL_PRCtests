package aus.sem_proj_1.domain;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Reprezentácia PCR testu v systéme.
 * Obsahuje všetky údaje podľa zadania WHO.
 */
public class PCRTest {
    private final LocalDateTime datumCasTestu;
    private final String pacientId;
    private final int testCode;           // Unikátny kód testu
    private final int pracoviskoId;
    private final int okresKod;
    private final int krajKod;
    private final boolean vysledok;       // true = pozitívny, false = negatívny
    private final double hodnota;         // Numerická hodnota testu (napr. Ct value)
    private final String poznamka;
    
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    /**
     * Konštruktor PCR testu.
     */
    public PCRTest(LocalDateTime datumCasTestu, String pacientId, int testCode,
                   int pracoviskoId, int okresKod, int krajKod,
                   boolean vysledok, double hodnota, String poznamka) {
        if (pacientId == null || pacientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Pacient ID nesmie byť prázdne");
        }
        this.datumCasTestu = datumCasTestu;
        this.pacientId = pacientId;
        this.testCode = testCode;
        this.pracoviskoId = pracoviskoId;
        this.okresKod = okresKod;
        this.krajKod = krajKod;
        this.vysledok = vysledok;
        this.hodnota = hodnota;
        this.poznamka = (poznamka == null) ? "" : poznamka;
    }
    
    // Gettery
    public LocalDateTime getDatumCasTestu() { return datumCasTestu; }
    public String getPacientId() { return pacientId; }
    public int getTestCode() { return testCode; }
    public int getPracoviskoId() { return pracoviskoId; }
    public int getOkresKod() { return okresKod; }
    public int getKrajKod() { return krajKod; }
    public boolean isVysledok() { return vysledok; }
    public double getHodnota() { return hodnota; }
    public String getPoznamka() { return poznamka; }
    
    public String getVysledokText() {
        return vysledok ? "POZITÍVNY" : "NEGATÍVNY";
    }
    
    @Override
    public String toString() {
        return String.format("PCRTest{code=%d, pacient=%s, čas=%s, výsledok=%s, hodnota=%.2f}",
                testCode, pacientId, datumCasTestu.format(FMT), 
                getVysledokText(), hodnota);
    }
    
    /**
     * Detailný výpis pre systémové výstupy.
     */
    public String toDetailString() {
        return String.format(
            "Test #%d | Čas: %s | Výsledok: %s | Hodnota: %.2f | " +
            "Okres: %d | Kraj: %d | Pracovisko: %d | Poznámka: %s",
            testCode, datumCasTestu.format(FMT), getVysledokText(), hodnota,
            okresKod, krajKod, pracoviskoId, 
            poznamka.isEmpty() ? "-" : poznamka
        );
    }
}