package aus.sem_proj_1.index;

import aus.sem_proj_1.AVLStrom;
import aus.sem_proj_1.domain.Person;
import aus.sem_proj_1.domain.PCRTest;
import aus.sem_proj_1.domain.keys.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Facade: all 21 WHO operations over AVL indices (console logs in EN). */
public class PCRIndexFacade {

    // ===== Main indices =====
    private final AVLStrom<PersonById, Person> osoby;
    private final AVLStrom<PCRTestByCode, PCRTest> testyByCode;

    // ===== Secondary indices =====
    private final AVLStrom<PCRTestByTime, PCRTest> allByTime;
    private final AVLStrom<PCRTestByTimePos, PCRTest> allPosByTime;
    private final AVLStrom<PCRTestByDistrictTime, PCRTest> byOkres;
    private final AVLStrom<PCRTestByDistrictTimePos, PCRTest> posByOkres;
    private final AVLStrom<PCRTestByRegionTime, PCRTest> byKraj;
    private final AVLStrom<PCRTestByRegionTimePos, PCRTest> posByKraj;
    private final AVLStrom<PCRTestByWorkplaceTime, PCRTest> byPracovisko;

    public PCRIndexFacade() {
        this.osoby = new AVLStrom<>();
        this.testyByCode = new AVLStrom<>();
        this.allByTime = new AVLStrom<>();
        this.allPosByTime = new AVLStrom<>();
        this.byOkres = new AVLStrom<>();
        this.posByOkres = new AVLStrom<>();
        this.byKraj = new AVLStrom<>();
        this.posByKraj = new AVLStrom<>();
        this.byPracovisko = new AVLStrom<>();
    }

    public AVLStrom<PersonById, Person> getOsoby() { return osoby; }
    public AVLStrom<PCRTestByCode, PCRTest> getTestyByCode() { return testyByCode; }

    // ─────────────────────────────────────────────────────────────────────────────
    // Utilities

   
    private String pickAnyPacientIdOrFail() {
        PersonById minKey = osoby.najdiMinimum();
        if (minKey == null) {
            throw new IllegalStateException("No persons loaded. Load/generate persons before interval operations.");
        }
        Person p = osoby.najdi(minKey);
        if (p == null || p.getPacientId() == null || p.getPacientId().isEmpty()) {
            throw new IllegalStateException("Cannot obtain a valid pacientId from persons index.");
        }
        return p.getPacientId();
    }

   
    private PCRTest boundaryTest(LocalDateTime dt, int testCode, int pracovisko, int okres, int kraj, boolean positive) {
        String pid = pickAnyPacientIdOrFail();
        return new PCRTest(
                dt,
                pid,                  
                testCode,
                pracovisko,
                okres,
                kraj,
                positive,
                0.0,
                ""
        );
    }

    // Helpers for unique test codes
    private boolean codeExists(int code) {
        PCRTest probe = boundaryTest(LocalDateTime.MIN, code, 0, 0, 0, false);
        return testyByCode.najdi(new PCRTestByCode(probe)) != null;
    }
    private int ensureUniqueTestCode(int code) {
        int c = code;
        while (codeExists(c)) c++;
        return c;
    }
    private PCRTest remapDuplicateCodeIfNeeded(PCRTest t) {
        int orig = t.getTestCode();
        int unique = ensureUniqueTestCode(orig);
        if (unique != orig) {
            System.out.println("[OP1] REMAP duplicate testCode " + orig + " -> " + unique);
            return new PCRTest(
                    t.getDatumCasTestu(),
                    t.getPacientId(),
                    unique,
                    t.getPracoviskoId(),
                    t.getOkresKod(),
                    t.getKrajKod(),
                    t.isVysledok(),
                    t.getHodnota(),
                    t.getPoznamka()
            );
        }
        return t;
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // 1) Insert test — updates all relevant indices
    public void op1_vlozTest(PCRTest test) {
        if (test.getPacientId() == null || test.getPacientId().isEmpty()) {
            throw new IllegalArgumentException("Pacient ID must be non-empty");
        }

        test = remapDuplicateCodeIfNeeded(test);
        System.out.println("[OP1] Insert test " + test.getTestCode());

        // main index by unique code
        testyByCode.vloz(new PCRTestByCode(test), test);

        // ensure person exists
        Person osoba = osoby.najdi(new PersonById(new Person("", "", null, test.getPacientId())));
        if (osoba == null) {
            osoba = new Person("N/A", "N/A", LocalDate.now(), test.getPacientId());
            osoby.vloz(new PersonById(osoba), osoba);
            System.out.println("      Person " + osoba.getPacientId() + " created (N/A).");
        }
        // personal timeline
        osoba.pridajTest(test);

        // global indices
        allByTime.vloz(new PCRTestByTime(test), test);
        if (test.isVysledok()) allPosByTime.vloz(new PCRTestByTimePos(test), test);

        // by district
        byOkres.vloz(new PCRTestByDistrictTime(test), test);
        if (test.isVysledok()) posByOkres.vloz(new PCRTestByDistrictTimePos(test), test);

        // by region
        byKraj.vloz(new PCRTestByRegionTime(test), test);
        if (test.isVysledok()) posByKraj.vloz(new PCRTestByRegionTimePos(test), test);

        // by workplace
        byPracovisko.vloz(new PCRTestByWorkplaceTime(test), test);
    }

    // 2) Find test for a patient (print)
    public void op2_najdiTestPrePacienta(int testCode, String pacientId) {
        System.out.println("\n[OP2] Find test by code for patient");
        System.out.println("      code=" + testCode + ", patient=" + pacientId);

        PCRTest test = op18_najdiTestPodlaKodu(testCode);
        if (test == null || !test.getPacientId().equals(pacientId)) {
            System.out.println("      ✗ Not found or belongs to another patient. Total: 0");
            return;
        }

        Person osoba = najdiOsobu(pacientId);
        System.out.println("\n— PERSON —");
        if (osoba != null) System.out.println(osoba.toDetailString());

        System.out.println("\n— TEST —");
        System.out.println(test.toDetailString());
        System.out.println("\nTotal: 1");
    }

    // 3) All tests of a patient by time (print)
    public void op3_vypisVsetkyTestyPacienta(String pacientId) {
        System.out.println("\n[OP3] All tests of patient sorted by time: " + pacientId);

        Person osoba = najdiOsobu(pacientId);
        if (osoba == null) {
            System.out.println("      ✗ Person not found. Total: 0");
            return;
        }

        System.out.println("\n— PERSON —");
        System.out.println(osoba.toDetailString());

        List<PCRTest> testy = getAllTestsFromTree(osoba.getTestsByTime());
        System.out.println("\n— TESTS (by time) —");
        int i = 1;
        for (PCRTest t : testy) System.out.printf("%d. %s%n", i++, t.toDetailString());
        System.out.println("\nTotal: " + testy.size());
    }

    // 4..9) Interval queries (print)
    public void op4_pozitivneTestyVOkrese(int okresKod, LocalDateTime od, LocalDateTime do_) {
        System.out.println("\n[OP4] Positive tests in district " + okresKod + " from " + od + " to " + do_);
        PCRTest dOd = boundaryTest(od, Integer.MIN_VALUE, 0, okresKod, 0, true);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, okresKod, 0, true);
        List<Map.Entry<PCRTestByDistrictTimePos, PCRTest>> res =
                posByOkres.intervalovyHlad(new PCRTestByDistrictTimePos(dOd),
                        new PCRTestByDistrictTimePos(dDo));
        vypisTesty(res.stream().map(Map.Entry::getValue).collect(Collectors.toList()));
    }

    public void op5_vsetkyTestyVOkrese(int okresKod, LocalDateTime od, LocalDateTime do_) {
        System.out.println("\n[OP5] All tests in district " + okresKod + " from " + od + " to " + do_);
        PCRTest dOd = boundaryTest(od, Integer.MIN_VALUE, 0, okresKod, 0, false);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, okresKod, 0, false);
        List<Map.Entry<PCRTestByDistrictTime, PCRTest>> res =
                byOkres.intervalovyHlad(new PCRTestByDistrictTime(dOd),
                        new PCRTestByDistrictTime(dDo));
        vypisTesty(res.stream().map(Map.Entry::getValue).collect(Collectors.toList()));
    }

    public void op6_pozitivneTestyVKraji(int krajKod, LocalDateTime od, LocalDateTime do_) {
        System.out.println("\n[OP6] Positive tests in region " + krajKod + " from " + od + " to " + do_);
        PCRTest dOd = boundaryTest(od, Integer.MIN_VALUE, 0, 0, krajKod, true);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, 0, krajKod, true);
        List<Map.Entry<PCRTestByRegionTimePos, PCRTest>> res =
                posByKraj.intervalovyHlad(new PCRTestByRegionTimePos(dOd),
                        new PCRTestByRegionTimePos(dDo));
        vypisTesty(res.stream().map(Map.Entry::getValue).collect(Collectors.toList()));
    }

    public void op7_vsetkyTestyVKraji(int krajKod, LocalDateTime od, LocalDateTime do_) {
        System.out.println("\n[OP7] All tests in region " + krajKod + " from " + od + " to " + do_);
        PCRTest dOd = boundaryTest(od, Integer.MIN_VALUE, 0, 0, krajKod, false);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, 0, krajKod, false);
        List<Map.Entry<PCRTestByRegionTime, PCRTest>> res =
                byKraj.intervalovyHlad(new PCRTestByRegionTime(dOd),
                        new PCRTestByRegionTime(dDo));
        vypisTesty(res.stream().map(Map.Entry::getValue).collect(Collectors.toList()));
    }

    public void op8_pozitivneTesty(LocalDateTime od, LocalDateTime do_) {
        System.out.println("\n[OP8] Positive tests (country) from " + od + " to " + do_);
        PCRTest dOd = boundaryTest(od, Integer.MIN_VALUE, 0, 0, 0, true);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, 0, 0, true);
        List<Map.Entry<PCRTestByTimePos, PCRTest>> res =
                allPosByTime.intervalovyHlad(new PCRTestByTimePos(dOd),
                        new PCRTestByTimePos(dDo));
        vypisTesty(res.stream().map(Map.Entry::getValue).collect(Collectors.toList()));
    }

    public void op9_vsetkyTesty(LocalDateTime od, LocalDateTime do_) {
        System.out.println("\n[OP9] All tests (country) from " + od + " to " + do_);
        PCRTest dOd = boundaryTest(od, Integer.MIN_VALUE, 0, 0, 0, false);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, 0, 0, false);
        List<Map.Entry<PCRTestByTime, PCRTest>> res =
                allByTime.intervalovyHlad(new PCRTestByTime(dOd),
                        new PCRTestByTime(dDo));
        vypisTesty(res.stream().map(Map.Entry::getValue).collect(Collectors.toList()));
    }

    // 10..16) Sick lists (print)
    public void op10_choreOsobyVOkrese(int okresKod, LocalDate datum, int xDni) {
        System.out.println("\n[OP10] Sick persons in district " + okresKod + " at " + datum + ", X=" + xDni);
        vypisOsoby(najdiChoreOsoby(datum, xDni, okresKod, null));
    }

    public void op11_choreOsobyVOkresePoHodnote(int okresKod, LocalDate datum, int xDni) {
        System.out.println("\n[OP11] Sick persons in district " + okresKod + " at " + datum + " (sorted by test value), X=" + xDni);
        List<Person> chore = najdiChoreOsoby(datum, xDni, okresKod, null);
        Map<String, Double> maxHodnoty = new HashMap<>();
        LocalDateTime od = datum.minusDays(xDni).atStartOfDay();
        LocalDateTime do_ = datum.atTime(23, 59, 59);
        for (Person osoba : chore) {
            double max = 0;
            for (PCRTest t : getAllTestsFromTree(osoba.getTestsByTime())) {
                if (t.isVysledok() && betweenInc(t.getDatumCasTestu(), od, do_) && t.getOkresKod() == okresKod) {
                    if (t.getHodnota() > max) max = t.getHodnota();
                }
            }
            maxHodnoty.put(osoba.getPacientId(), max);
        }
        chore.sort((a, b) -> Double.compare(
                maxHodnoty.getOrDefault(b.getPacientId(), 0.0),
                maxHodnoty.getOrDefault(a.getPacientId(), 0.0)
        ));
        vypisOsobyS_hodnotou(chore, maxHodnoty);
    }

    public void op12_choreOsobyVKraji(int krajKod, LocalDate datum, int xDni) {
        System.out.println("\n[OP12] Sick persons in region " + krajKod + " at " + datum + ", X=" + xDni);
        vypisOsoby(najdiChoreOsoby(datum, xDni, null, krajKod));
    }

    public void op13_choreOsoby(LocalDate datum, int xDni) {
        System.out.println("\n[OP13] Sick persons (country) at " + datum + ", X=" + xDni);
        vypisOsoby(najdiChoreOsoby(datum, xDni, null, null));
    }

    public void op14_naChorejaOsobaZKazdehoOkresu(LocalDate datum, int xDni) {
        System.out.println("\n[OP14] One sick person per district with max test value at " + datum + ", X=" + xDni);

        LocalDateTime od = datum.minusDays(xDni).atStartOfDay();
        LocalDateTime do_ = datum.atTime(23, 59, 59);

        Map<Integer, Person> bestPerOkres = new HashMap<>();
        Map<Integer, Double> maxVal = new HashMap<>();

        PCRTest dOd = boundaryTest(od, 0, 0, 0, 0, true);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, 0, 0, true);
        for (Map.Entry<PCRTestByTimePos, PCRTest> e :
                allPosByTime.intervalovyHlad(new PCRTestByTimePos(dOd), new PCRTestByTimePos(dDo))) {
            PCRTest t = e.getValue();
            int okres = t.getOkresKod();
            double h = t.getHodnota();
            if (!maxVal.containsKey(okres) || h > maxVal.get(okres)) {
                maxVal.put(okres, h);
                Person p = najdiOsobu(t.getPacientId());
                if (p != null) bestPerOkres.put(okres, p);
            }
        }

        System.out.println("\n— RESULTS —");
        List<Integer> keys = new ArrayList<>(bestPerOkres.keySet());
        Collections.sort(keys);
        int i = 1;
        for (Integer ok : keys) {
            System.out.printf("%d. District %d: %s (max value: %.2f)%n",
                    i++, ok, bestPerOkres.get(ok).toDetailString(), maxVal.get(ok));
        }
        System.out.println("\nCount (districts): " + bestPerOkres.size());
    }

    public void op15_okresyPodlaPoctuChorych(LocalDate datum, int xDni) {
        System.out.println("\n[OP15] District ranking by number of sick at " + datum + ", X=" + xDni);

        Map<Integer, Set<String>> sety = new HashMap<>();
        LocalDateTime od = datum.minusDays(xDni).atStartOfDay();
        LocalDateTime do_ = datum.atTime(23, 59, 59);

        PCRTest dOd = boundaryTest(od, 0, 0, 0, 0, true);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, 0, 0, true);
        for (Map.Entry<PCRTestByTimePos, PCRTest> e :
                allPosByTime.intervalovyHlad(new PCRTestByTimePos(dOd), new PCRTestByTimePos(dDo))) {
            PCRTest t = e.getValue();
            sety.computeIfAbsent(t.getOkresKod(), k -> new HashSet<>()).add(t.getPacientId());
        }

        List<Map.Entry<Integer, Set<String>>> zorad = new ArrayList<>(sety.entrySet());
        zorad.sort((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()));

        System.out.println("\n— RESULTS —");
        int i = 1;
        for (Map.Entry<Integer, Set<String>> e : zorad) {
            System.out.printf("%d. District %d: %d sick persons%n", i++, e.getKey(), e.getValue().size());
        }
        System.out.println("\nCount (districts): " + zorad.size());
    }

    public void op16_krajePodlaPoctuChorych(LocalDate datum, int xDni) {
        System.out.println("\n[OP16] Region ranking by number of sick at " + datum + ", X=" + xDni);

        Map<Integer, Set<String>> sety = new HashMap<>();
        LocalDateTime od = datum.minusDays(xDni).atStartOfDay();
        LocalDateTime do_ = datum.atTime(23, 59, 59);

        PCRTest dOd = boundaryTest(od, 0, 0, 0, 0, true);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, 0, 0, true);
        for (Map.Entry<PCRTestByTimePos, PCRTest> e :
                allPosByTime.intervalovyHlad(new PCRTestByTimePos(dOd), new PCRTestByTimePos(dDo))) {
            PCRTest t = e.getValue();
            sety.computeIfAbsent(t.getKrajKod(), k -> new HashSet<>()).add(t.getPacientId());
        }

        List<Map.Entry<Integer, Set<String>>> zorad = new ArrayList<>(sety.entrySet());
        zorad.sort((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()));

        System.out.println("\n— RESULTS —");
        int i = 1;
        for (Map.Entry<Integer, Set<String>> e : zorad) {
            System.out.printf("%d. Region %d: %d sick persons%n", i++, e.getKey(), e.getValue().size());
        }
        System.out.println("\nCount (regions): " + zorad.size());
    }

    // 17) Tests at workplace (print)
    public void op17_testyNaPracovisku(int pracoviskoId, LocalDateTime od, LocalDateTime do_) {
        System.out.println("\n[OP17] Tests at workplace " + pracoviskoId + " from " + od + " to " + do_);
        PCRTest dOd = boundaryTest(od, Integer.MIN_VALUE, pracoviskoId, 0, 0, false);
        PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, pracoviskoId, 0, 0, false);
        List<Map.Entry<PCRTestByWorkplaceTime, PCRTest>> res =
                byPracovisko.intervalovyHlad(new PCRTestByWorkplaceTime(dOd),
                        new PCRTestByWorkplaceTime(dDo));
        vypisTesty(res.stream().map(Map.Entry::getValue).collect(Collectors.toList()));
    }

    // 18) Find test BY CODE — returns object (for GUI)
    public PCRTest op18_najdiTestPodlaKodu(int testCode) {
        PCRTest probe = boundaryTest(LocalDateTime.MIN, testCode, 0, 0, 0, false);
        return testyByCode.najdi(new PCRTestByCode(probe));
    }

    // 18b) Print variant (demo)
    public void op18_vypisTest(int testCode) {
        System.out.println("\n[OP18] Find test by code: " + testCode);
        PCRTest test = op18_najdiTestPodlaKodu(testCode);
        if (test == null) {
            System.out.println("      ✗ Not found. Total: 0");
            return;
        }
        Person osoba = najdiOsobu(test.getPacientId());
        System.out.println("\n— PERSON —");
        if (osoba != null) System.out.println(osoba.toDetailString());
        System.out.println("\n— TEST —");
        System.out.println(test.toDetailString());
        System.out.println("\nTotal: 1");
    }

    // 19) Insert person
    public boolean op19_vlozOsobu(Person osoba) {
        Person exist = osoby.najdi(new PersonById(osoba));
        if (exist != null) return false;
        osoby.vloz(new PersonById(osoba), osoba);
        System.out.println("[OP19] Person inserted: " + osoba.getPacientId());
        return true;
    }

    // 20) Delete test
    public boolean op20_vymazTest(int testCode) {
        PCRTest test = op18_najdiTestPodlaKodu(testCode);
        if (test == null) {
            System.out.println("[OP20] Test " + testCode + " not found.");
            return false;
        }
        System.out.println("[OP20] Deleting test " + testCode);

        testyByCode.vymaz(new PCRTestByCode(test));
        allByTime.vymaz(new PCRTestByTime(test));
        if (test.isVysledok()) {
            allPosByTime.vymaz(new PCRTestByTimePos(test));
            posByOkres.vymaz(new PCRTestByDistrictTimePos(test));
            posByKraj.vymaz(new PCRTestByRegionTimePos(test));
        }
        byOkres.vymaz(new PCRTestByDistrictTime(test));
        byKraj.vymaz(new PCRTestByRegionTime(test));
        byPracovisko.vymaz(new PCRTestByWorkplaceTime(test));

        Person osoba = najdiOsobu(test.getPacientId());
        if (osoba != null) osoba.getTestsByTime().vymaz(new PCRTestByPersonTime(test));
        return true;
    }

    // 21) Delete person + all her tests
    public boolean op21_vymazOsobu(String pacientId) {
        Person osoba = najdiOsobu(pacientId);
        if (osoba == null) {
            System.out.println("[OP21] Person " + pacientId + " not found.");
            return false;
        }
        System.out.println("[OP21] Deleting person " + pacientId + " with all tests...");
        for (PCRTest t : getAllTestsFromTree(osoba.getTestsByTime())) {
            op20_vymazTest(t.getTestCode());
        }
        osoby.vymaz(new PersonById(osoba));
        return true;
    }

    // ─────────────── helpers ───────────────
    private Person najdiOsobu(String pacientId) {
        return osoby.najdi(new PersonById(new Person("", "", null, pacientId)));
    }

    private static boolean betweenInc(LocalDateTime t, LocalDateTime a, LocalDateTime b) {
        return !t.isBefore(a) && !t.isAfter(b);
    }

    private <K extends Comparable<K>> List<PCRTest> getAllTestsFromTree(AVLStrom<K, PCRTest> strom) {
        List<PCRTest> out = new ArrayList<>();
        K min = strom.najdiMinimum();
        if (min == null) return out;
        K max = strom.najdiMaximum();
        for (Map.Entry<K, PCRTest> e : strom.intervalovyHlad(min, max)) {
            out.add(e.getValue());
        }
        return out;
    }

    /** core for 10–13: collect sick persons inside given interval + filter by district/region */
    private List<Person> najdiChoreOsoby(LocalDate datum, int xDni, Integer okresKod, Integer krajKod) {
        LocalDateTime od = datum.minusDays(xDni).atStartOfDay();
        LocalDateTime do_ = datum.atTime(23, 59, 59);

        List<PCRTest> zdroj;
        if (okresKod != null) {
            PCRTest dOd = boundaryTest(od, 0, 0, okresKod, 0, true);
            PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, okresKod, 0, true);
            zdroj = posByOkres.intervalovyHlad(new PCRTestByDistrictTimePos(dOd),
                            new PCRTestByDistrictTimePos(dDo))
                    .stream().map(Map.Entry::getValue).collect(Collectors.toList());
        } else if (krajKod != null) {
            PCRTest dOd = boundaryTest(od, 0, 0, 0, krajKod, true);
            PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, 0, krajKod, true);
            zdroj = posByKraj.intervalovyHlad(new PCRTestByRegionTimePos(dOd),
                            new PCRTestByRegionTimePos(dDo))
                    .stream().map(Map.Entry::getValue).collect(Collectors.toList());
        } else {
            PCRTest dOd = boundaryTest(od, 0, 0, 0, 0, true);
            PCRTest dDo = boundaryTest(do_, Integer.MAX_VALUE, 0, 0, 0, true);
            zdroj = allPosByTime.intervalovyHlad(new PCRTestByTimePos(dOd),
                            new PCRTestByTimePos(dDo))
                    .stream().map(Map.Entry::getValue).collect(Collectors.toList());
        }

        Set<String> ids = zdroj.stream().map(PCRTest::getPacientId).collect(Collectors.toSet());
        List<Person> out = new ArrayList<>();
        for (String id : ids) {
            Person p = najdiOsobu(id);
            if (p != null) out.add(p);
        }
        return out;
    }

    private void vypisTesty(List<PCRTest> testy) {
        System.out.println("\n— RESULTS —");
        int i = 1;
        for (PCRTest t : testy) {
            Person osoba = najdiOsobu(t.getPacientId());
            System.out.println("\n" + i + ". TEST:");
            if (osoba != null) System.out.println("   Person: " + osoba.toDetailString());
            System.out.println("   " + t.toDetailString());
            i++;
        }
        System.out.println("\nTotal: " + testy.size());
    }

    private void vypisOsoby(List<Person> osoby) {
        System.out.println("\n— RESULTS —");
        int i = 1;
        for (Person p : osoby) System.out.printf("%d. %s%n", i++, p.toDetailString());
        System.out.println("\nTotal: " + osoby.size());
    }

    private void vypisOsobyS_hodnotou(List<Person> osoby, Map<String, Double> hodnoty) {
        System.out.println("\n— RESULTS —");
        int i = 1;
        for (Person p : osoby) {
            double h = hodnoty.getOrDefault(p.getPacientId(), 0.0);
            System.out.printf("%d. %s (max value: %.2f)%n", i++, p.toDetailString(), h);
        }
        System.out.println("\nTotal: " + osoby.size());
    }

    public void vypisStatistiky() {
        System.out.println("\n=== SYSTEM STATS ===");
        System.out.println("Persons: " + osoby.getPocet());
        System.out.println("Tests:   " + testyByCode.getPocet());
        System.out.println("AVL height (persons): " + osoby.getVyska());
        System.out.println("AVL height (tests):   " + testyByCode.getVyska());
    }
}
