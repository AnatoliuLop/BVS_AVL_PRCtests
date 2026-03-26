package aus.sem_proj_1.domain;

import aus.sem_proj_1.AVLStrom;
import aus.sem_proj_1.domain.keys.PCRTestByPersonTime;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Osoba/pacient evidovaný v systéme.
 * Povinné polia podľa zadania:
 *  - meno (String)
 *  - priezvisko (String)
 *  - dátum narodenia (LocalDate)
 *  - unikátne číslo pacienta (String)
 *
 * PLUS: osobná história testov v AVL indexe podľa času vykonania (PCRTestByPersonTime).
 */
public final class Person {

    private final String meno;
    private final String priezvisko;
    private final LocalDate datumNarodenia;
    private final String pacientId; // unikátny identifikátor (String – podľa zadania)

    // Osobný index testov pacienta: usporiadané podľa (datumCas -> testId)
    private final AVLStrom<PCRTestByPersonTime, PCRTest> testsByTime = new AVLStrom<>();

    public Person(String meno, String priezvisko, LocalDate datumNarodenia, String pacientId) {
        this.meno = meno == null ? "" : meno;
        this.priezvisko = priezvisko == null ? "" : priezvisko;
        this.datumNarodenia = datumNarodenia;
        this.pacientId = Objects.requireNonNull(pacientId, "pacientId nesmie byť null");
    }

    public String getMeno() { return meno; }
    public String getPriezvisko() { return priezvisko; }
    public LocalDate getDatumNarodenia() { return datumNarodenia; }
    public String getPacientId() { return pacientId; }

    /** Vloží test do osobného AVL indexu pacienta. */
    public void pridajTest(PCRTest test) {
        if (test == null) return;
        if (!pacientId.equals(test.getPacientId())) {
            // nechráňovaný input: test nepatrí tejto osobe – rozhodni sa:
            // tu ho ticho ignorujeme; alternatívne môžeš hodiť IllegalArgumentException
            return;
        }
        testsByTime.vloz(new PCRTestByPersonTime(test), test);
    }

    /** Poskytne osobný AVL index testov (potrebné pre operácie 2,3,21). */
    public AVLStrom<PCRTestByPersonTime, PCRTest> getTestsByTime() {
        return testsByTime;
    }

    /** Detailný textový výpis osoby pre konzolové výstupy operácií. */
    public String toDetailString() {
        String dn = (datumNarodenia == null) ? "-" : datumNarodenia.toString();
        return String.format("Pacient[%s] %s %s, nar.: %s",
                pacientId,
                (meno == null || meno.isEmpty()) ? "-" : meno,
                (priezvisko == null || priezvisko.isEmpty()) ? "-" : priezvisko,
                dn
        );
    }

    // Identita podľa pacientId (unikátny String)
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Person)) return false;
        Person person = (Person) o;
        return pacientId.equals(person.pacientId);
    }
    @Override public int hashCode() {
        return pacientId.hashCode();
    }
    @Override public String toString() {
        return toDetailString();
    }
}
